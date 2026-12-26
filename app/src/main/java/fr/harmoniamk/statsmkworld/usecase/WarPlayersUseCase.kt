package fr.harmoniamk.statsmkworld.usecase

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
import javax.inject.Inject
import javax.inject.Singleton
import fr.harmoniamk.statsmkworld.extension.is24p

/** Joueurs d'une war avec score, courses jouées et shocks (Room + Firebase + DataStore). */
interface WarPlayersUseCaseInterface {
    /** Liste fournie par un appelant qui boucle sur plusieurs wars ([preloadedPlayers]) : lue une seule fois. */
    suspend fun withPlayersList(war: War, preloadedPlayers: List<PlayerEntity>? = null): List<PlayerScore>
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


        val players = when (currentLocalPlayers.isEmpty()) {
            true -> {
                val team = dataStoreRepository.mkcTeam.firstOrNull()
                team?.let { firebaseRepository.getUsers(it.id.toString()) }.orEmpty()
                    .filter { player -> playerIdsInWar.contains(player.id) || player.currentWar == war.id.toString() }
                    .map { user -> localPlayers?.firstOrNull { it.id == user.id } }
                    .map { PlayerScore(it, 0, 0, 0) }
            }

            else -> currentLocalPlayers
        }

        val trackList = war.tracks
        val shocks = trackList.flatMap { it.shocks.orEmpty() }
        val is24p = war.is24p
        val playersById = players.mapNotNull { it.player }.associateBy { it.id }
        // Joueurs non résolus : regroupés sous la clé `null`.
        val finalList = trackList.flatMap { it.positions }
            .groupBy { playersById[it.playerId] }
            .map { (player, playerPositions) -> player to playerPositions.sumOf { it.position.positionToPoints(is24p) } }
            .sortedByDescending { it.second }
            .map { (player, score) ->
                PlayerScore(
                    player = player,
                    score = score,
                    trackPlayed = trackList.count { track -> track.positions.any { it.playerId == player?.id } },
                    shockCount = shocks.filter { it.playerId == player?.id }.sumOf { it.count }
                )
            }
        val scoredPlayerIds = finalList.mapTo(HashSet()) { it.player?.id }
        return finalList + players.filter { !scoredPlayerIds.contains(it.player?.id) }
    }
}
