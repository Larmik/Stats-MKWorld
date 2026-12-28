package fr.harmoniamk.statsmkworld.model.local

import fr.harmoniamk.statsmkworld.model.firebase.War

/** Bilan de la réparation des `teamId` orphelins : [ambiguous] non modifiées, [failed] = écritures échouées. */
data class OrphanIdsReport(val repaired: Int, val failed: Int, val ambiguous: List<War>)
