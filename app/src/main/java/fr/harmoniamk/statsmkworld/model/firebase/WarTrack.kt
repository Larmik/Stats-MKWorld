package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.extension.positionToPoints
import kotlinx.parcelize.Parcelize

@Parcelize
data class WarTrack(
    var id: Long = 0L,
    var index: List<String> = emptyList(),
    var positions: List<WarPosition> = emptyList(),
    var shocks: List<Shock>? = null
) : Parcelable {

    fun hasPlayer(playerId: String?) = positions.any { pos -> pos.playerId == playerId }

    /** Score adverse : complément au maximum de la course ; 0 tant qu'aucune position n'est saisie. */
    fun opponentScore(is24p: Boolean = false): Int {
        val maxPointsPerTrack = when (is24p) {
            true -> ScoringConstants.MAX_POINTS_PER_TRACK_24P
            else -> ScoringConstants.MAX_POINTS_PER_TRACK_12P
        }
        val teamScore = positions.sumOf { it.position.positionToPoints(is24p) }
        return teamScore.takeIf { it != 0 }?.let { maxPointsPerTrack - it } ?: 0
    }

    /** Écart hôte − adverse ; 0 sans score adverse. */
    fun diffScore(is24p: Boolean = false): Int = opponentScore(is24p).takeIf { it != 0 }
        ?.let { positions.sumOf { position -> position.position.positionToPoints(is24p) } - it }
        ?: 0
}
