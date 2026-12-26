package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.TrackStats
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry

/**
 * Circuit → entrée de podium. Vue Équipe : écart d'équipe (`trackScoreToDiff`) ; vue Indiv :
 * position moyenne réelle.
 */
fun TrackStats.toPodiumEntry(isIndiv: Boolean): PodiumEntry {
    val displayedMap = map.orEmpty().displayedMap()
    val (scoreLabel, scoreValue) = when {
        isIndiv -> R.string.average_position_short to
                (averagePosition?.toCompactString() ?: "-")
        else -> R.string.form_score to (teamScore?.trackScoreToDiff(false) ?: "-")
    }
    return PodiumEntry(
        labelRes = displayedMap?.label,
        tag = map.orEmpty().displayedTag(),
        pictureRes = displayedMap?.picture,
        stats = listOf(
            R.string.times_played_short to totalPlayed.toString(),
            R.string.form_winrate to (winRate ?: 0.0).toPercentString(),
            scoreLabel to scoreValue
        )
    )
}
