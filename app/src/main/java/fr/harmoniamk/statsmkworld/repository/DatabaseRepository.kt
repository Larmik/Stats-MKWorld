package fr.harmoniamk.statsmkworld.repository

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.TournamentEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.datasource.local.PlayerLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.SeasonLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.TeamLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.TournamentLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.WarLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.extension.findTeam
import fr.harmoniamk.statsmkworld.extension.opponentTeam
import fr.harmoniamk.statsmkworld.model.firebase.War
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface DatabaseRepositoryInterface {
    fun getPlayers(): Flow<List<PlayerEntity>>
    fun getPlayer(playerId: String): Flow<PlayerEntity?>
    /** À relever avant une lecture RTDB de `currentWar` recopiée ensuite en Room. */
    val lineUpVersion: Int
    /** `currentWar` écrits par une action de ce téléphone (`""` = libéré) : périme les lectures en vol. */
    suspend fun writeLineUp(currentWars: Map<String, String>)
    /** Libère les joueurs engagés dans [warId] ; périme les lectures en vol. */
    suspend fun releaseLineUp(warId: String)
    /** Recopie des `currentWar` lus à [version] ; ignorée si une action a écrit depuis. */
    suspend fun syncLineUp(version: Int, currentWars: Map<String, String>)
    /** Écrit des fiches lues à [version] ; si une action a écrit depuis, le `currentWar` de Room est gardé. */
    suspend fun syncPlayers(version: Int, players: List<PlayerEntity>)
    suspend fun clearPlayers()
    suspend fun deletePlayer(id: String)

    suspend fun updateUser(id: String, role: Int)
    suspend fun updateUserRoster(id: String, rosterId: String)

    suspend fun addAlly(entity: PlayerEntity)

    /** Libellé localisé d'une équipe irrésoluble (`TeamEntity.unknown`). */
    val unknownTeamName: String
    fun getTeams(): Flow<List<TeamEntity>>
    /** Équipes suivies en direct, lecture partagée entre les cellules de war. */
    val observedTeams: Flow<List<TeamEntity>>
    suspend fun getTeam(id: String): TeamEntity?
    /**
     * Résout les adversaires d'une war pour l'affichage. Chaque `rosterId` de `teamOpponent`
     * est remonté à son équipe parente : si le roster est identifiable, nom/tag du **roster**
     * (avatar/couleur de l'équipe conservés). L'`id` reste le **rosterId** (appariement
     * score/pénalité par identifiant, comme l'hôte).
     *
     * **Non destructif** : un id irrésoluble (roster/équipe hors cache)
     * n'est pas effacé mais dégradé via [TeamEntity.unknown].
     */
    suspend fun opponentTeams(war: War): List<TeamEntity>

    /** Roster adverse résolu : nom/tag du roster, logo de l'équipe parente ; non résolu → `TeamEntity.unknown`. */
    suspend fun opponentTeam(rosterId: String): TeamEntity
    suspend fun writeTeams(list: List<TeamEntity>)
    suspend fun clearTeams()

    fun getWars(): Flow<List<WarEntity>>
    suspend fun writeWars(list: List<WarEntity>)
    suspend fun writeWar(war: WarEntity)
    suspend fun clearWars()
    suspend fun deleteWars(ids: List<String>)

    fun getSeasons(): Flow<List<SeasonEntity>>
    suspend fun writeSeasons(list: List<SeasonEntity>)
    suspend fun clearSeasons()

    fun getTournaments(): Flow<List<TournamentEntity>>
    fun getTournament(id: String): Flow<TournamentEntity?>
    suspend fun writeTournament(tournament: TournamentEntity)
}

@Module
@InstallIn(SingletonComponent::class)
interface DatabaseRepositoryModule {
    @Binds
    @Singleton
    fun bindRepository(impl: DatabaseRepository): DatabaseRepositoryInterface
}

class DatabaseRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playerLocalDataSource: PlayerLocalDataSourceInterface,
    private val teamLocalDataSource: TeamLocalDataSourceInterface,
    private val warLocalDataSource: WarLocalDataSourceInterface,
    private val seasonLocalDataSource: SeasonLocalDataSourceInterface,
    private val tournamentLocalDataSource: TournamentLocalDataSourceInterface,
) : DatabaseRepositoryInterface {

    // Vérification de version et écriture Room indivisibles ; aucune attente réseau sous le verrou.
    private val lineUpMutex = Mutex()

    @Volatile
    override var lineUpVersion = 0
        private set

    override val unknownTeamName: String
        get() = context.getString(R.string.unknown_team)

    override fun getPlayers(): Flow<List<PlayerEntity>> = playerLocalDataSource.getAll().flowOn(Dispatchers.IO)
    override fun getPlayer(playerId: String): Flow<PlayerEntity?> = playerLocalDataSource.getById(playerId)

    override suspend fun writeLineUp(currentWars: Map<String, String>) = withContext(Dispatchers.IO) {
        lineUpMutex.withLock {
            lineUpVersion++
            currentWars.forEach { (id, currentWar) -> playerLocalDataSource.setCurrentWar(id, currentWar) }
        }
    }

    override suspend fun releaseLineUp(warId: String) = withContext(Dispatchers.IO) {
        lineUpMutex.withLock {
            lineUpVersion++
            playerLocalDataSource.releaseCurrentWar(warId)
        }
    }

    override suspend fun syncLineUp(version: Int, currentWars: Map<String, String>) = withContext(Dispatchers.IO) {
        lineUpMutex.withLock {
            if (version == lineUpVersion) currentWars.forEach { (id, currentWar) -> playerLocalDataSource.setCurrentWar(id, currentWar) }
        }
    }

    override suspend fun syncPlayers(version: Int, players: List<PlayerEntity>) = withContext(Dispatchers.IO) {
        lineUpMutex.withLock {
            players.forEach { player ->
                val kept = if (version == lineUpVersion) null else playerLocalDataSource.getById(player.id).firstOrNull()?.currentWar
                playerLocalDataSource.upsert(kept?.let { player.copy(currentWar = it) } ?: player)
            }
        }
    }

    override suspend fun clearPlayers() = withContext(Dispatchers.IO) { playerLocalDataSource.clear() }

    override suspend fun updateUser(id: String, role: Int) = withContext(Dispatchers.IO) { playerLocalDataSource.setRole(id, role) }
    override suspend fun updateUserRoster(id: String, rosterId: String) = withContext(Dispatchers.IO) { playerLocalDataSource.setRosterId(id, rosterId) }

    override suspend fun addAlly(entity: PlayerEntity) = withContext(Dispatchers.IO) { playerLocalDataSource.upsert(entity) }
    override suspend fun deletePlayer(id: String) = withContext(Dispatchers.IO) { playerLocalDataSource.delete(id) }

    override fun getTeams(): Flow<List<TeamEntity>> = teamLocalDataSource.getAll().flowOn(Dispatchers.IO)

    // Cache vidé sans abonné : jamais de liste périmée à la reprise.
    override val observedTeams: Flow<List<TeamEntity>> = teamLocalDataSource.getAll().shareIn(
        CoroutineScope(SupervisorJob() + Dispatchers.IO),
        SharingStarted.WhileSubscribed(5000, replayExpirationMillis = 0),
        replay = 1
    )

    override suspend fun getTeam(id: String): TeamEntity? = withContext(Dispatchers.IO) {
        teamLocalDataSource.getAll().firstOrNull().orEmpty().findTeam(id)
    }
    override suspend fun writeTeams(list: List<TeamEntity>) = withContext(Dispatchers.IO) { teamLocalDataSource.bulkInsert(list) }
    override suspend fun clearTeams() = withContext(Dispatchers.IO) { teamLocalDataSource.clear() }

    override fun getWars(): Flow<List<WarEntity>> = warLocalDataSource.getAll().flowOn(Dispatchers.IO)
    override suspend fun writeWars(list: List<WarEntity>) = withContext(Dispatchers.IO) { warLocalDataSource.insert(list) }
    override suspend fun writeWar(war: WarEntity) = withContext(Dispatchers.IO) { warLocalDataSource.insert(war) }
    override suspend fun clearWars() = withContext(Dispatchers.IO) { warLocalDataSource.clear() }
    // Par lots : nombre de variables limité par requête SQLite.
    override suspend fun deleteWars(ids: List<String>) = withContext(Dispatchers.IO) { ids.chunked(500).forEach { warLocalDataSource.delete(it) } }

    override fun getSeasons(): Flow<List<SeasonEntity>> = seasonLocalDataSource.getAll().flowOn(Dispatchers.IO)
    override suspend fun writeSeasons(list: List<SeasonEntity>) = withContext(Dispatchers.IO) { seasonLocalDataSource.insert(list) }
    override suspend fun clearSeasons() = withContext(Dispatchers.IO) { seasonLocalDataSource.clear() }

    override fun getTournaments(): Flow<List<TournamentEntity>> = tournamentLocalDataSource.getTournaments().flowOn(Dispatchers.IO)
    override fun getTournament(id: String): Flow<TournamentEntity?> = tournamentLocalDataSource.getTournament(id).flowOn(Dispatchers.IO)
    override suspend fun writeTournament(tournament: TournamentEntity) = withContext(Dispatchers.IO) { tournamentLocalDataSource.upsert(tournament) }

    override suspend fun opponentTeam(rosterId: String): TeamEntity =
        getTeams().firstOrNull().orEmpty().opponentTeam(rosterId, unknownTeamName)

    override suspend fun opponentTeams(war: War): List<TeamEntity> {
        val teams = getTeams().firstOrNull().orEmpty()
        return war.teamOpponent.map { teams.opponentTeam(it, unknownTeamName) }
    }
}
