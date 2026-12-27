package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity

/** `rosterId` sentinelle d'un allié (joueur extérieur à l'équipe) : seule définition. */
const val ALLY_ROSTER_ID = "-1"

val PlayerEntity.isAlly: Boolean get() = rosterId == ALLY_ROSTER_ID

/** Joueur déjà engagé dans une war. */
val PlayerEntity.isEngaged: Boolean get() = currentWar.isNotEmpty()
