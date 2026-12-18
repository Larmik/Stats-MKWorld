package fr.harmoniamk.statsmkworld.model.local

import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity

/** Un pilote de l'équipe classé sur un circuit ou face à un adversaire (12p). */
data class PilotRanking(
    val player: PlayerEntity,
    // Vraie moyenne des positions (1..12) : critère de tri croissant et valeur affichée.
    val averagePosition: Double,
    // Nb de manches ou de wars jouées selon la fiche (seuil MIN_RANKING_SAMPLE).
    val played: Int,
    val winrate: Double
)
