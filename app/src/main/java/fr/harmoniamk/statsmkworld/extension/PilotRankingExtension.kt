package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.PilotRanking
import fr.harmoniamk.statsmkworld.ui.cells.playerAvatarColor
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf

/** Pilote → entrée de podium : Nb joué / Winrate / Position moy. */
fun PilotRanking.toPodiumEntry(): PodiumEntry =
    PodiumEntry(
        name = player.name.displayName,
        initials = initialsOf(player.name.displayName),
        avatar = player.avatar,
        avatarColor = playerAvatarColor(player.id),
        stats = listOf(
            R.string.times_played_short to played.toString(),
            R.string.form_winrate to winrate.toPercentString(),
            R.string.average_position_short to averagePosition.toCompactString()
        )
    )
