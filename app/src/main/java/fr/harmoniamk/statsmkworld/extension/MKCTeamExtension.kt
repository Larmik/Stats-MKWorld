package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamRoster

/** Rosters mkworld de l'équipe — domaine exclusivement mkworld (audit D28). */
fun MKCTeam.mkWorldRosters(): List<MKCTeamRoster> = rosters.filter { it.game == "mkworld" }

/** Roster hôte d'une war (`war.teamHost`). */
fun MKCTeam.hostRoster(hostRosterId: String): MKCTeamRoster = rosters.single { it.id.toString() == hostRosterId }

/** Équipe hôte affichée : avatar de l'équipe, nom et tag du roster hôte. */
fun MKCTeam.hostDisplayTeam(hostRosterId: String): TeamEntity {
    val roster = hostRoster(hostRosterId)
    return TeamEntity(this).copy(name = roster.name, tag = roster.tag)
}
