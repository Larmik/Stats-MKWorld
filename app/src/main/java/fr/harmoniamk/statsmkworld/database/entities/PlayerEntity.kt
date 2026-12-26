package fr.harmoniamk.statsmkworld.database.entities

import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.model.firebase.Role
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamPlayer

@Entity
data class PlayerEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "country") val country: String,
    //si is_manager ou is_leader -> role = 2
    @ColumnInfo(name = "role") val role: Int,
    @ColumnInfo(name = "currentWar") val currentWar: String,
    @ColumnInfo(name = "rosterId") val rosterId: String,
    @ColumnInfo(name = "discordId") val discordId: String,
    // Chemin RELATIF de la photo MKCentral (à préfixer par https://mkcentral.com à
    // l'affichage). Null si indisponible : l'endpoint LISTE d'équipe (MKCTeamPlayer) ne
    // le fournit pas — seuls le joueur courant (DataStore) et les alliés (MKCPlayer) l'ont.
    @ColumnInfo(name = "avatar") val avatar: String? = null,
) {
    constructor(player: MKCPlayer, role: Int = Role.MEMBER.firebaseValue, isAlly: Boolean) : this(
        id = player.id.toString(),
        name = player.name,
        country = player.countryCode,
        role = role,
        currentWar = "",
        rosterId = when (isAlly) {
            true -> ALLY_ROSTER_ID
            else -> player.mkWorldRoster()?.rosterID?.toString().orEmpty()
        },
        discordId = player.discord?.discordID.orEmpty(),
        avatar = player.userSettings?.avatar?.takeIf { it.isNotEmpty() }
    )

    constructor(player: MKCTeamPlayer, role: Int = Role.MEMBER.firebaseValue, currentWar: String = "", rosterId: String, discordId: String = "", avatar: String? = null) : this(
        id = player.playerId,
        name = player.name,
        country = player.countryCode,
        role = when (player.leader || player.manager) {
            true -> Role.LEADER.firebaseValue
            else -> role
        },
        currentWar = currentWar,
        rosterId = rosterId,
        discordId = discordId,
        avatar = avatar
    )
}