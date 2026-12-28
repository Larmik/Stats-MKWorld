package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamRoster

/** Valeur de `game` des rosters MKCentral du domaine (exclusivement mkworld). */
internal const val MKWORLD_GAME = "mkworld"

/** Rosters mkworld de l'équipe. */
fun MKCTeam.mkWorldRosters(): List<MKCTeamRoster> = rosters.filter { it.game == MKWORLD_GAME }

/** Roster hôte d'une war (`war.teamHost`), `null` s'il n'est pas de l'équipe en cache. */
fun MKCTeam?.hostRoster(hostRosterId: String): MKCTeamRoster? = this?.rosters?.singleOrNull { it.id.toString() == hostRosterId }

/** Équipe hôte affichée : avatar de l'équipe, id (rosterId), nom et tag du roster hôte ; inconnue si roster absent. */
fun MKCTeam?.hostDisplayTeam(hostRosterId: String, unknownName: String): TeamEntity =
    this?.let { team -> hostRoster(hostRosterId)?.let { TeamEntity(team).copy(id = hostRosterId, name = it.name, tag = it.tag) } }
        ?: TeamEntity.unknown(hostRosterId, unknownName)

/** Nom en en-tête de stats : celui du roster [rosterId] si elles n'en couvrent qu'un, sinon celui de l'équipe. */
fun MKCTeam?.statsName(rosterId: String?, multiRosterEnabled: Boolean): String? =
    rosterId?.let { hostRoster(it) }?.name
        ?.takeIf { !multiRosterEnabled || this?.mkWorldRosters().orEmpty().size <= 1 }
        ?: this?.name
