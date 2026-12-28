package fr.harmoniamk.statsmkworld.usecase

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.extension.positionToPoints
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

/** Joueurs d'une war avec score, courses jouées et shocks (Room + Firebase + DataStore). */
interface WarPlayersUseCaseInterface {
    /**
     * Avec [preloadedPlayers] (liste Room déjà lue), aucune lecture RTDB. [engaged] : ids engagés déjà lus
     * sur RTDB, qui font foi pour une war en cours.
     */
    suspend fun withPlayersList(war: War, preloadedPlayers: List<PlayerEntity>? = null, engaged: Set<String>? = null): List<PlayerScore>

    /** Recopie en Room les `currentWar` RTDB des membres et alliés ; lecture en échec : Room inchangé. */
    suspend fun refreshCurrentWars()

    /** Ids des wars en cours des rosters de l'équipe ; rien n'est émis tant que tous n'ont pas répondu. */
    fun activeWarIds(): Flow<Set<String>>
}

@Module
@InstallIn(SingletonComponent::class)
interface WarPlayersUseCaseModule {
    @Binds
    @Singleton
    fun bind(impl: WarPlayersUseCase): WarPlayersUseCaseInterface
}

class WarPlayersUseCase @Inject constructor(
    private val databaseRepository: DatabaseRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface
) : WarPlayersUseCaseInterface {

    override suspend fun withPlayersList(war: War, preloadedPlayers: List<PlayerEntity>?, engaged: Set<String>?): List<PlayerScore> {
        val localPlayers = preloadedPlayers ?: databaseRepository.getPlayers().firstOrNull()

        // Ensemble des ids de joueurs ayant une position sur cette war (hissé hors des boucles).
        val playerIdsInWar = war.tracks.flatMap { track -> track.positions.map { it.playerId } }.toHashSet()

        val warId = war.id.toString()
        // War en cours lue à l'unité : RTDB fait foi sur les engagés (un autre appareil peut ignorer une
        // line-up ou un remplacement) ; Room en repli si une lecture échoue.
        val isCurrent = war.tracks.size < ScoringConstants.TRACKS_PER_WAR
        val remoteEngaged = engaged?.takeIf { isCurrent } ?: if (preloadedPlayers == null && isCurrent) {
            dataStoreRepository.mkcTeam.firstOrNull()?.id?.toString()?.let { teamId ->
                val members = firebaseRepository.getMembers(teamId)
                val allies = members?.let { firebaseRepository.getAllies(teamId) }
                allies?.let { (members + it).filter { user -> user.currentWar == warId }.map { user -> user.id }.toSet() }
            }
        } else null

        val players = localPlayers
            ?.filter { it.id in playerIdsInWar || remoteEngaged?.contains(it.id) ?: (it.currentWar == warId) }
            ?.map { PlayerScore(it, 0, 0, 0) }
            .orEmpty()

        val trackList = war.tracks
        val shocks = trackList.flatMap { it.shocks.orEmpty() }
        val is24p = war.is24p
        val playersById = players.mapNotNull { it.player }.associateBy { it.id }
        // Groupés par id : chaque joueur non résolu garde sa ligne (`player` null).
        val finalList = trackList.flatMap { it.positions }
            .groupBy { it.playerId }
            .map { (playerId, playerPositions) -> playerId to playerPositions.sumOf { it.position.positionToPoints(is24p) } }
            .sortedByDescending { it.second }
            .map { (playerId, score) ->
                PlayerScore(
                    player = playersById[playerId],
                    score = score,
                    trackPlayed = trackList.count { it.hasPlayer(playerId) },
                    shockCount = shocks.filter { it.playerId == playerId }.sumOf { it.count },
                    playerId = playerId
                )
            }
        // Joueurs sans course (entrants) : résolus seulement.
        return finalList + players.filter { it.player != null && it.player.id !in playerIdsInWar }
    }

    override suspend fun refreshCurrentWars() {
        val teamId = dataStoreRepository.mkcTeam.firstOrNull()?.id?.toString() ?: return
        // Recopie ignorée si une action de ce téléphone écrit pendant la lecture : on relit (essais bornés).
        repeat(3) {
            val lineUpVersion = databaseRepository.lineUpVersion
            // Alliés en dernier : leur nœud prime sur un reliquat sous `users`.
            val members = firebaseRepository.getMembers(teamId) ?: return
            val allies = firebaseRepository.getAllies(teamId) ?: return
            databaseRepository.syncLineUp(lineUpVersion, (members + allies).associate { it.id to it.currentWar.orEmpty() })
            if (lineUpVersion == databaseRepository.lineUpVersion) return
        }
    }

    override fun activeWarIds(): Flow<Set<String>> = flow {
        val rosters = dataStoreRepository.mkcTeam.firstOrNull()?.mkWorldRosters().orEmpty()
        // Lecture refusée : le dernier ensemble émis est conservé, aucun s'il n'y en a pas eu.
        emitAll(
            combine(rosters.map { firebaseRepository.listenToCurrentWar(it.id.toString()) }) { wars ->
                wars.mapNotNull { it?.id?.toString() }.toSet()
            }.catch {}
        )
    }
}
