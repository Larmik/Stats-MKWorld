package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.firebase.WarTrack
import fr.harmoniamk.statsmkworld.model.local.PlayerPosition
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.flow.firstOrNull

/**
 * War avec [tracks] et score hôte brut recalculé (somme des points de toutes les positions).
 * 12p : seul le score hôte est stocké (adverse dérivé) ; 24p : scores adverses saisis préservés.
 */
fun War.withTracks(tracks: List<WarTrack>): War {
    val is24p = teamOpponent.size > 1
    val hostScore = WarScore(
        teamId = teamHost,
        score = tracks.flatMap { it.positions }.sumOf { it.position.positionToPoints(is24p) }
    )
    val newScores = when (is24p) {
        true -> listOf(hostScore) + scores.filter { it.teamId != teamHost }
        else -> listOf(hostScore)
    }
    return copy(tracks = tracks, scores = newScores)
}

/** Le joueur est le créateur de la war ; war legacy (`playerHostId == 0`) : édition ouverte. */
fun War.isCreator(playerId: Long): Boolean = playerHostId == 0L || playerHostId == playerId

/**
 * Résout les adversaires d'une war pour l'affichage. Chaque `rosterId` de `teamOpponent`
 * est remonté à son équipe parente : si le roster est identifiable, nom/tag du **roster**
 * (avatar/couleur de l'équipe conservés). L'`id` reste le **rosterId** (appariement
 * score/pénalité par identifiant, comme l'hôte).
 *
 * **Non destructif** : un id irrésoluble (roster/équipe hors cache, war legacy)
 * n'est pas effacé mais dégradé via [TeamEntity.unknown].
 */
suspend fun War.opponentTeams(databaseRepository: DatabaseRepositoryInterface): List<TeamEntity> =
    teamOpponent.map { rosterId ->
        databaseRepository.getTeam(rosterId)?.let { team ->
            val roster = team.rosters.firstOrNull { it.id == rosterId }
            team.copy(
                id = rosterId,
                name = roster?.name ?: team.name,
                tag = roster?.tag ?: team.tag
            )
        } ?: TeamEntity.unknown(rosterId)
    }

suspend fun War.withPlayersList(databaseRepository: DatabaseRepositoryInterface, firebaseRepository: FirebaseRepositoryInterface, dataStoreRepository: DataStoreRepositoryInterface, preloadedPlayers: List<PlayerEntity>? = null): List<PlayerScore> {
    // Liste fournie par l'appelant qui boucle sur plusieurs wars : lue une seule fois.
    val localPlayers = preloadedPlayers ?: databaseRepository.getPlayers().firstOrNull()

    // Ensemble des ids de joueurs ayant une position sur cette war (hissé hors des boucles).
    val playerIdsInWar = this.tracks.flatMap { track -> track.positions.map { it.playerId } }.toHashSet()

    val currentLocalPlayers = localPlayers
        ?.filter { player -> playerIdsInWar.contains(player.id) || player.currentWar == this.id.toString() }
        ?.map { PlayerScore(it, 0, 0, 0) }
        .orEmpty()


    val players = when (currentLocalPlayers.isEmpty()) {
        true -> {
            val team = dataStoreRepository.mkcTeam.firstOrNull()
            team?.let { firebaseRepository.getUsers(it.id.toString()) }.orEmpty()
                .filter { player -> playerIdsInWar.contains(player.id) || player.currentWar == this.id.toString() }
                .map { user -> localPlayers?.firstOrNull { it.id == user.id } }
                .map { PlayerScore(it, 0, 0, 0) }
        }

        else -> currentLocalPlayers
    }

    val trackList = this.tracks
    val finalList = mutableListOf<PlayerScore>()
    val positions = mutableListOf<Pair<PlayerEntity?, Int>>()
    val shocks =  trackList.flatMap { it.shocks.orEmpty() }
    val is24p = this.teamOpponent.size > 1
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