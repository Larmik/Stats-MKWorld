package fr.harmoniamk.statsmkworld.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.TournamentEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.datasource.local.PlayerLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.SeasonLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.TeamLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.TournamentLocalDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.local.WarLocalDataSource
import fr.harmoniamk.statsmkworld.model.firebase.War
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface DatabaseRepositoryInterface {
    fun getPlayers(): Flow<List<PlayerEntity>>
    fun getPlayer(playerId: String): Flow<PlayerEntity?>
    suspend fun writePlayer(player: PlayerEntity)
    suspend fun clearPlayers()
    suspend fun deletePlayer(id: String)

    suspend fun updateUser(id: String, currentWar: String)
    suspend fun updateUser(id: String, role: Int)
    suspend fun updateUserRoster(id: String, rosterId: String)

    suspend fun addAlly(entity: PlayerEntity)

    fun getTeams(): Flow<List<TeamEntity>>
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
    private val playerLocalDataSource: PlayerLocalDataSourceInterface,
    private val teamLocalDataSource: TeamLocalDataSourceInterface,
    private val warLocalDataSource: WarLocalDataSource,
    private val seasonLocalDataSource: SeasonLocalDataSourceInterface,
    private val tournamentLocalDataSource: TournamentLocalDataSourceInterface,
) : DatabaseRepositoryInterface {

    override fun getPlayers(): Flow<List<PlayerEntity>> = playerLocalDataSource.getAll().flowOn(Dispatchers.IO)
    override fun getPlayer(playerId: String): Flow<PlayerEntity?> = playerLocalDataSource.getById(playerId)
    override suspend fun writePlayer(player: PlayerEntity) = withContext(Dispatchers.IO) { playerLocalDataSource.insert(player) }
    override suspend fun clearPlayers() = withContext(Dispatchers.IO) { playerLocalDataSource.clear() }

    override suspend fun updateUser(id: String, currentWar: String) = withContext(Dispatchers.IO) { playerLocalDataSource.setCurrentWar(id, currentWar) }
    override suspend fun updateUser(id: String, role: Int) = withContext(Dispatchers.IO) { playerLocalDataSource.setRole(id, role) }
    override suspend fun updateUserRoster(id: String, rosterId: String) = withContext(Dispatchers.IO) { playerLocalDataSource.setRosterId(id, rosterId) }

    override suspend fun addAlly(entity: PlayerEntity) = withContext(Dispatchers.IO) { playerLocalDataSource.upsert(entity) }
    override suspend fun deletePlayer(id: String) = withContext(Dispatchers.IO) { playerLocalDataSource.delete(id) }

    override fun getTeams(): Flow<List<TeamEntity>> = teamLocalDataSource.getAll().flowOn(Dispatchers.IO)

    // Résout un id adverse par teamId (clé primaire), à défaut par rosterId (équipe dont
    // l'un des rosters porte cet id) → remonte à l'équipe parente.
    override suspend fun getTeam(id: String): TeamEntity? = withContext(Dispatchers.IO) {
        val teams = teamLocalDataSource.getAll().firstOrNull().orEmpty()
        teams.firstOrNull { it.id == id } ?: teams.firstOrNull { team -> team.rosters.any { it.id == id } }
    }
    override suspend fun writeTeams(list: List<TeamEntity>) = withContext(Dispatchers.IO) { teamLocalDataSource.bulkInsert(list) }
    override suspend fun clearTeams() = withContext(Dispatchers.IO) { teamLocalDataSource.clear() }

    override fun getWars(): Flow<List<WarEntity>> = warLocalDataSource.getAll().flowOn(Dispatchers.IO)
    override suspend fun writeWars(list: List<WarEntity>) = withContext(Dispatchers.IO) { warLocalDataSource.insert(list) }
    override suspend fun writeWar(war: WarEntity) = withContext(Dispatchers.IO) { warLocalDataSource.insert(war) }
    override suspend fun clearWars() = withContext(Dispatchers.IO) { warLocalDataSource.clear() }

    override fun getSeasons(): Flow<List<SeasonEntity>> = seasonLocalDataSource.getAll().flowOn(Dispatchers.IO)
    override suspend fun writeSeasons(list: List<SeasonEntity>) = withContext(Dispatchers.IO) { seasonLocalDataSource.insert(list) }
    override suspend fun clearSeasons() = withContext(Dispatchers.IO) { seasonLocalDataSource.clear() }

    override fun getTournaments(): Flow<List<TournamentEntity>> = tournamentLocalDataSource.getTournaments().flowOn(Dispatchers.IO)
    override fun getTournament(id: String): Flow<TournamentEntity?> = tournamentLocalDataSource.getTournament(id).flowOn(Dispatchers.IO)
    override suspend fun writeTournament(tournament: TournamentEntity) = withContext(Dispatchers.IO) { tournamentLocalDataSource.upsert(tournament) }

    override suspend fun opponentTeam(rosterId: String): TeamEntity =
        getTeam(rosterId)?.let { team ->
            val roster = team.rosters.firstOrNull { it.id == rosterId }
            team.copy(
                id = rosterId,
                name = roster?.name ?: team.name,
                tag = roster?.tag ?: team.tag
            )
        } ?: TeamEntity.unknown(rosterId)

    override suspend fun opponentTeams(war: War): List<TeamEntity> = war.teamOpponent.map { opponentTeam(it) }
}
