package fr.harmoniamk.statsmkworld.usecase

import kotlinx.coroutines.flow.catch
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.extension.positionToPoints
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import javax.inject.Inject
import javax.inject.Singleton
import fr.harmoniamk.statsmkworld.extension.is24p

/** Joueurs d'une war avec score, courses jouées et shocks (Room + Firebase + DataStore). */
interface WarPlayersUseCaseInterface {
    /** Liste fournie par un appelant qui boucle sur plusieurs wars ([preloadedPlayers]) : lue une seule fois. */
    suspend fun withPlayersList(war: War, preloadedPlayers: List<PlayerEntity>? = null): List<PlayerScore>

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

    override suspend fun withPlayersList(war: War, preloadedPlayers: List<PlayerEntity>?): List<PlayerScore> {
        // Liste fournie par l'appelant qui boucle sur plusieurs wars : lue une seule fois.
        val localPlayers = preloadedPlayers ?: databaseRepository.getPlayers().firstOrNull()

        // Ensemble des ids de joueurs ayant une position sur cette war (hissé hors des boucles).
        val playerIdsInWar = war.tracks.flatMap { track -> track.positions.map { it.playerId } }.toHashSet()

        val currentLocalPlayers = localPlayers
            ?.filter { player -> playerIdsInWar.contains(player.id) || player.currentWar == war.id.toString() }
            ?.map { PlayerScore(it, 0, 0, 0) }
            .orEmpty()


        // Repli RTDB pour la seule war sans course : ailleurs les lignes viennent des positions.
        val players = when (currentLocalPlayers.isEmpty() && playerIdsInWar.isEmpty()) {
            true -> {
                val team = dataStoreRepository.mkcTeam.firstOrNull()
                team?.let { firebaseRepository.getMembers(it.id.toString()) }.orEmpty()
                    .filter { player -> player.currentWar == war.id.toString() }
                    .map { user -> localPlayers?.firstOrNull { it.id == user.id } }
                    .map { PlayerScore(it, 0, 0, 0) }
            }

            else -> currentLocalPlayers
        }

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
        // Alliés en dernier : leur nœud prime sur un reliquat sous `users`.
        val members = firebaseRepository.getMembers(teamId) ?: return
        val allies = firebaseRepository.getAllies(teamId) ?: return
        (members + allies)
            .associate { it.id to it.currentWar.orEmpty() }
            .forEach { (id, currentWar) -> databaseRepository.updateUser(id, currentWar) }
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
