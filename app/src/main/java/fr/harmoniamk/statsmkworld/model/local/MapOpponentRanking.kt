package fr.harmoniamk.statsmkworld.model.local

import fr.harmoniamk.statsmkworld.database.entities.TeamEntity

/** Un adversaire rencontré sur ce circuit (12p, opposant unique). */
data class MapOpponentRanking(
    val team: TeamEntity,
    // Score moyen d'équipe face à cet adversaire — critère de tri et valeur affichée (`trackScoreToDiff`).
    val averageTeamScore: Double,
    // Nb de manches contre cet adversaire (seuil MIN_RANKING_SAMPLE).
    val played: Int,
    val winrate: Double
)
