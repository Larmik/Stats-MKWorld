package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.firebase.WarTrack

/** War 24p : plusieurs équipes adverses. */
val War.is24p: Boolean get() = teamOpponent.size > 1

/**
 * War avec [tracks] et score hôte brut recalculé (somme des points de toutes les positions).
 * 12p : seul le score hôte est stocké (adverse dérivé) ; 24p : scores adverses saisis préservés.
 */
fun War.withTracks(tracks: List<WarTrack>): War {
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

/** Le joueur est le créateur de la war ; `playerHostId == 0` = war du DataStore (absent du proto), propre au créateur. */
fun War.isCreator(playerId: Long): Boolean = playerHostId == 0L || playerHostId == playerId
