package fr.harmoniamk.statsmkworld.usecase

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.PlayerPosition
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.extension.positionToPoints
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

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
        val finalList = mutableListOf<PlayerScore>()
        val positions = mutableListOf<Pair<PlayerEntity?, Int>>()
        val shocks =  trackList.flatMap { it.shocks.orEmpty() }
        val is24p = war.teamOpponent.size > 1
        trackList.forEach {
            it.positions.takeIf { it.isNotEmpty() }?.let { warPositions ->
                val trackPositions = mutableListOf<PlayerPosition>()
                warPositions.forEach { position ->
                    trackPositions.add(
                        PlayerPosition(
                            position = position,
                            player = players.map { it.player }.singleOrNull { it?.id == position.playerId }
                        )
                    )
                }
                trackPositions.groupBy { it.player }.entries.forEach { entry ->
                    positions.add(
                        Pair(
                            entry.key,
                            entry.value.sumOf { playerPos -> playerPos.position.position.positionToPoints(is24p) }
                        )
                    )
                }
            }
        }
        val temp = positions.groupBy { it.first }
            .map { Pair(it.key, it.value.sumOf { it.second }) }
            .sortedByDescending { it.second }
        temp.forEach { pair ->
            finalList.add(PlayerScore(
                player = pair.first,
                score = pair.second,
                trackPlayed = trackList.filter { it.positions.any { it.playerId == pair.first?.id } }.size,
                shockCount = shocks.filter { it.playerId == pair.first?.id }.sumOf { it.count }
            ))
        }
        val scoredPlayerIds = finalList.mapTo(HashSet()) { it.player?.id }
        players
            .filter { !scoredPlayerIds.contains(it.player?.id) }
            .forEach { finalList.add(it) }
        return finalList
    }
}
