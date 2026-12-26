package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayerRoster

/** Rosters mkworld du joueur — domaine exclusivement mkworld. */
fun MKCPlayer.mkWorldRosters(): List<MKCPlayerRoster> = rosters.orEmpty().filter { it.game == MKWORLD_GAME }

/** Premier roster mkworld du joueur, `null` s'il n'en a pas. */
fun MKCPlayer.mkWorldRoster(): MKCPlayerRoster? = mkWorldRosters().firstOrNull()
