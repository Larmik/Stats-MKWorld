package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity

/** `rosterId` sentinelle d'un allié (joueur extérieur à l'équipe) : seule définition. */
const val ALLY_ROSTER_ID = "-1"

val PlayerEntity.isAlly: Boolean get() = rosterId == ALLY_ROSTER_ID

/** Joueur déjà engagé dans une war. */
val PlayerEntity.isEngaged: Boolean get() = currentWar.isNotEmpty()

/** Un `currentWar` qui ne désigne aucune war en cours n'engage personne ; [activeWarIds] `null` = inconnues. */
fun PlayerEntity.releaseIfOrphan(activeWarIds: Set<String>?): PlayerEntity =
    if (activeWarIds == null || currentWar in activeWarIds) this else copy(currentWar = "")
