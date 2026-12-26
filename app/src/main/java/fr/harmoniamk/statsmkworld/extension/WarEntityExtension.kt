package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.database.entities.WarEntity

/** War 24p : plusieurs équipes adverses. */
val WarEntity.is24p: Boolean get() = teamOpponent.size > 1
