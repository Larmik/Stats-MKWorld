package fr.harmoniamk.statsmkworld.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarPenalty
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.firebase.WarTrack
import java.util.Date

@Entity
data class WarEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "teamHost") val teamHost: String?,
    @ColumnInfo(name = "teamOpponent") val teamOpponent: List<String>,
    @ColumnInfo(name = "createdDate") val createdDate: String?,
    @ColumnInfo(name = "warTracks") val warTracks: List<WarTrack>?,
    @ColumnInfo(name = "penalties") val penalties: List<WarPenalty>?,
    @ColumnInfo(name = "scores") val scores: List<WarScore>?,
    // Tournoi officiel (#103) ; null = amical.
    @ColumnInfo(name = "tournamentId") val tournamentId: String? = null,
) {
    constructor(war: War): this(
        id = war.id.toString(),
        teamHost = war.teamHost,
        teamOpponent = war.teamOpponent,
        createdDate = Date(war.id).displayedString("dd/MM/yyyy"),
        warTracks = war.tracks,
        penalties = war.penalties,
        scores = war.scores,
        tournamentId = war.tournamentId
    )

    /** War jouée en entier par le joueur ; `false` si aucune course. */
    fun playedWholeWar(playerId: String?): Boolean =
        !warTracks.isNullOrEmpty() && warTracks.all { it.hasPlayer(playerId) }
    fun hasTeam(teamId: String?): Boolean {
        return teamHost == teamId || teamOpponent.contains(teamId)
    }
}