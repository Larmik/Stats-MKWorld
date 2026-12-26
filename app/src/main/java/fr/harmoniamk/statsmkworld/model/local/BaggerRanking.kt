package fr.harmoniamk.statsmkworld.model.local

import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity

/**
 * Un baggeur de l'équipe classé sur un circuit ou face à un adversaire (12p) : [shockShare] =
 * ses shocks / total shocks équipe (critère de tri et valeur affichée), [shockCount] = nb shocks,
 * [played] = nb de manches ou de wars selon la fiche.
 */
data class BaggerRanking(
    val player: PlayerEntity,
    val shockShare: Double,
    val shockCount: Int,
    val played: Int
)
