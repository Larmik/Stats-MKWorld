package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.model.local.DatastoreWar
import kotlinx.parcelize.Parcelize
import java.io.Serializable

@Parcelize
data class War(
    // `var` + défauts : constructeur sans argument requis par `DataSnapshot.getValue`.
    var id: Long = 0L,
    var teamHost: String = "",
    var teamOpponent: List<String> = emptyList(),
    var tracks: List<WarTrack> = emptyList(),
    var penalties: List<WarPenalty> = emptyList(),
    var scores: List<WarScore> = emptyList(),
    /**
     * Id MKCentral du joueur créateur de la war. Vit uniquement sur Firebase
     * (nœud currentWars) et en mémoire : volontairement absent de war.proto
     * (DataStore) et de WarEntity (Room). Vaut 0L pour une war legacy ou pour
     * une war reconstruite depuis le DataStore / Room.
     */
    var playerHostId: Long = 0L,
    /** Tournoi officiel ([fr.harmoniamk.statsmkworld.model.local.Tournament.name]) ; `null` = war amicale (#103). Fixé à la création. */
    var tournamentId: String? = null
): Serializable, Parcelable {

    constructor(war: DatastoreWar) : this(
        id = war.id,
        teamHost = war.teamHost,
        teamOpponent = war.teamOpponent,
        tracks = war.tracks,
        penalties = war.penalties,
        scores = war.scores,
        tournamentId = war.tournamentId
    )

    constructor(entity: WarEntity): this(
        id = entity.id.toLong(),
        teamHost = entity.teamHost.orEmpty(),
        teamOpponent = entity.teamOpponent,
        tracks = entity.warTracks.orEmpty(),
        penalties = entity.penalties.orEmpty(),
        scores = entity.scores.orEmpty(),
        tournamentId = entity.tournamentId
    )

    /** War jouée en entier par le joueur ; `false` si aucune course. */
    fun playedWholeWar(playerId: String?): Boolean =
        tracks.isNotEmpty() && tracks.all { it.hasPlayer(playerId) }
    fun hasTeam(teamId: String?): Boolean {
        return teamHost == teamId || teamOpponent.contains(teamId)
    }

}