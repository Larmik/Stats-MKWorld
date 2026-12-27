package fr.harmoniamk.statsmkworld.ui.cells

import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.hostDisplayTeam
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam

/** Partie commune des `State` de cellule de war (historique et war en cours). */
data class WarCellHeader(
    val details: WarDetails? = null,
    val teamHost: TeamEntity? = null,
    val teamOpponent: List<TeamEntity>? = null,
    val score: String? = null,
    val diff: String? = null,
    val rosterId: String? = null
) {
    companion object {
        fun of(details: WarDetails, host: MKCTeam?, opponents: List<TeamEntity>, unknownName: String) = WarCellHeader(
            details = details,
            teamHost = host.hostDisplayTeam(details.war.teamHost, unknownName),
            teamOpponent = opponents,
            score = details.displayedScore,
            diff = details.displayedDiff,
            rosterId = details.war.teamHost
        )
    }
}
