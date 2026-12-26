package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.OpponentRanking
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry

/** Adversaire d'un circuit → entrée de podium : nb joué / winrate / écart d'équipe. Nom du roster, logo de l'équipe parente. */
fun OpponentRanking.toPodiumEntry(): PodiumEntry =
    PodiumEntry(
        name = team.name,
        logo = team.logo,
        stats = listOf(
            R.string.times_played_short to played.toString(),
            R.string.form_winrate to winrate.toPercentString(),
            R.string.form_score to averageTeamScore.trackScoreToDiff(false)
        )
    )
