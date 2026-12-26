package fr.harmoniamk.statsmkworld.model.local

import android.os.Parcelable
import androidx.annotation.DrawableRes
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.positionToPoints
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.firebase.WarTrack
import kotlinx.parcelize.Parcelize
import java.io.Serializable
import java.util.Date
import kotlin.math.sign


@Parcelize
data class WarDetails(val war: War): Serializable, Parcelable {



    val date = Date(war.id).displayedString("dd/MM/yyyy")

    val warTracks = war.tracks.map { WarTrackDetails(it, war.is24p) }


    /**
     *  12 players
     */
    val scoreHost = warTracks.sumOf { it.teamScore }
    val scoreOpponent = (ScoringConstants.MAX_POINTS_PER_TRACK_12P * warTracks.size) - scoreHost
    val scoreHostWithPenalties = scoreHost - penaltyOf(war.teamHost)
    val scoreOpponentWithPenalties = scoreOpponent - war.penalties.filter { war.teamOpponent.contains(it.teamId) }.sumOf { it.amount }

    private val is24p = war.is24p

    /** 12p : score net hôte - adverse ; 24p : scores nets classés (voir [scores]). */
    val displayedScore: String
        get() = when (is24p) {
            true -> scores.joinToString(" - ") { it.score.toString() }
            else -> "$scoreHostWithPenalties - $scoreOpponentWithPenalties"
        }

    /** 12p : écart net ; 24p : [scoreMargin] (hôte − meilleur adverse). */
    val displayedDiff: String = (if (is24p) scoreMargin() else scoreHostWithPenalties - scoreOpponentWithPenalties)
        .let { diff -> if (diff > 0) "+$diff" else "$diff" }

    /** Fond des tabs (local et HLorenzi) : circuit de la course au meilleur score d'équipe, repli RSL. */
    @get:DrawableRes
    val tabBackground: Int
        get() = warTracks.maxByOrNull { track -> track.teamScore }?.index?.lastOrNull()?.toIntOrNull()
            ?.let { Maps.entries.getOrNull(it) }?.background ?: R.drawable.rsl

    /**
     *  24 players
     */

    val scores = when (war.scores.isEmpty()) {
        true -> (listOf(war.teamHost) + war.teamOpponent).map { WarScore(teamId = it, score = 0) }
        else -> war.scores.map { it.copy(score = penaltyAdjustedScore(it)) }.sortedByDescending { it.score }
    }


    val diffs =
        when (war.scores.isEmpty()) {
            true -> listOf("0", "0", "0")
            else -> scores.mapIndexedNotNull { index, current ->
                scores.getOrNull(index + 1)?.let { next ->
                    "+${current.score - next.score}"
                }
        }
    }

    /**
     * Écart de score côté hôte, signé et pénalités incluses (marges V/D de [Stats]).
     * - 12p : hôte − adversaire unique.
     * - 24p : hôte − MEILLEUR score adverse ([War.scores], pénalités nettées) — même
     *   référence de podium que [WarStats].
     */
    fun scoreMargin(): Int = when (is24p) {
        false -> scoreHostWithPenalties - scoreOpponentWithPenalties
        true -> {
            val hostScore = war.scores.firstOrNull { it.teamId == war.teamHost }
                ?.let { penaltyAdjustedScore(it) } ?: 0
            val bestOpponent = war.scores
                .filter { war.teamOpponent.contains(it.teamId) }
                .maxOfOrNull { penaltyAdjustedScore(it) } ?: 0
            hostScore - bestOpponent
        }
    }

    /**
     * Issue V/N/D côté hôte : +1 victoire / -1 défaite / 0 nul. Définition unique des stats.
     * - 12p : signe de l'écart net.
     * - 24p : hôte dans le top 2 des scores nets → victoire, sinon défaite (0 si aucun score).
     */
    fun outcome(): Int = when {
        !is24p -> (scoreHostWithPenalties - scoreOpponentWithPenalties).sign
        war.scores.isEmpty() -> 0
        // égalité : l'hôte est classé derrière les adversaires à score égal
        else -> {
            val host = scores.firstOrNull { it.teamId == war.teamHost }
            if (host != null && scores.count { it.teamId != host.teamId && it.score >= host.score } < 2) 1 else -1
        }
    }

    /** Somme des pénalités d'une équipe : seule source, les scores étant stockés bruts. */
    fun penaltyOf(teamId: String?): Int = war.penalties.filter { it.teamId == teamId }.sumOf { it.amount }

    /** Score d'une équipe (24p) net de ses pénalités. */
    private fun penaltyAdjustedScore(score: WarScore): Int = score.score - penaltyOf(score.teamId)
}

@Parcelize
data class WarTrackDetails(val track: WarTrack, val is24p: Boolean): Parcelable, Serializable {

    val index
        get() = track.index

    /** Circuits de la course dans l'ordre de `index` (2 si intermission). */
    val maps: List<Maps>
        get() = track.index.mapNotNull { it.toIntOrNull()?.let(Maps.entries::getOrNull) }

    val teamScore: Int = track.positions.sumOf { it.position.positionToPoints(is24p) }

    private val opponentScore: Int = run {
        val maxPointsPerTrack = when (is24p) {
            true -> ScoringConstants.MAX_POINTS_PER_TRACK_24P
            else -> ScoringConstants.MAX_POINTS_PER_TRACK_12P
        }
        teamScore.takeIf { it != 0 }?.let { maxPointsPerTrack - it } ?: 0
    }

    private val diffScore: Int =
        opponentScore.takeIf { it != 0 }?.let { teamScore - it } ?: 0

    val displayedResult: String = "$teamScore - $opponentScore"

    val displayedDiff: String = if (diffScore > 0) "+$diffScore" else "$diffScore"

    /** Résultat d'une manche 12p côté hôte : +1 gagnée / -1 perdue / 0 nul (séries par circuit). */
    fun trackOutcome(): Int {
        val opponent = teamScore.takeIf { it != 0 }
            ?.let { ScoringConstants.MAX_POINTS_PER_TRACK_12P - it } ?: return 0
        return when {
            teamScore > opponent -> 1
            teamScore < opponent -> -1
            else -> 0
        }
    }
}