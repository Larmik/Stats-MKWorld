package fr.harmoniamk.statsmkworld.model.local

/** Paramètres de la war de test générée depuis le menu Debug. [penaltyAmount] 0 = aucune pénalité. */
data class TestWarParams(
    val finished: Boolean = false,
    val win: Boolean = true,
    val shocks: Int = 0,
    val penaltyAmount: Int = 0,
    val penaltyOnHost: Boolean = true,
    val withSub: Boolean = false
)
