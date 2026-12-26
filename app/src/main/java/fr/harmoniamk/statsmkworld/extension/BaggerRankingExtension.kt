package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.BaggerRanking
import fr.harmoniamk.statsmkworld.ui.cells.playerAvatarColor
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf

/** Baggeur → entrée de podium : Nb joué / Shocks / % shocks de l'équipe. */
fun BaggerRanking.toPodiumEntry(): PodiumEntry =
    PodiumEntry(
        name = player.name.displayName,
        initials = initialsOf(player.name.displayName),
        avatar = player.avatar,
        avatarColor = playerAvatarColor(player.id),
        stats = listOf(
            R.string.times_played_short to played.toString(),
            R.string.stats_bag_share_short to shockCount.toString(),
            R.string.stats_bag_share_pct to shockShare.toPercentString()
        )
    )
