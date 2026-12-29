package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.MapOpponentRanking
import fr.harmoniamk.statsmkworld.model.local.RankingItem
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry

/** Adversaire d'un circuit → entrée de podium : nb joué / winrate / écart d'équipe. Nom du roster, logo de l'équipe parente. */
fun MapOpponentRanking.toPodiumEntry(): PodiumEntry =
    PodiumEntry(
        name = team.name,
        logo = team.logo,
        stats = listOf(
            R.string.times_played_short to played.toString(),
            R.string.winrate to winrate.toPercentString(),
            R.string.form_score to averageTeamScore.trackScoreToDiff(false)
        )
    )

/**
 * Adversaire d'un classement → entrée de podium : nb joué / winrate / score. [isTeam] : écart
 * d'équipe, sinon score du joueur. Nom du roster, logo de l'équipe parente.
 */
fun RankingItem.OpponentRanking.toPodiumEntry(isTeam: Boolean = true): PodiumEntry =
    PodiumEntry(
        name = team.name,
        logo = team.logo,
        stats = listOf(
            R.string.times_played_short to warsPlayedLabel,
            R.string.winrate to winrateLabel,
            R.string.form_score to if (isTeam) averageLabel else stats.averagePoints.toCompactString()
        )
    )
