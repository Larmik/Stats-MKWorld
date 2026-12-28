package fr.harmoniamk.statsmkworld.serializers

import fr.harmoniamk.statsmkworld.proto.ShockProto
import fr.harmoniamk.statsmkworld.proto.WarPenaltyProto
import fr.harmoniamk.statsmkworld.proto.WarPositionProto
import fr.harmoniamk.statsmkworld.proto.WarProto
import fr.harmoniamk.statsmkworld.proto.WarScoreProto
import fr.harmoniamk.statsmkworld.proto.WarTrackProto
import fr.harmoniamk.statsmkworld.model.firebase.Shock
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarPenalty
import fr.harmoniamk.statsmkworld.model.firebase.WarPosition
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.firebase.WarTrack

/** Conversion `War` ↔ `WarProto` (war en cours du DataStore). */
object WarProtoMapper {

    fun toProto(war: War): WarProto {
        val builder = WarProto.newBuilder()
            .setId(war.id)
            .setTeamHost(war.teamHost)
            .addAllTeamOpponent(war.teamOpponent)
            .addAllTracks(war.tracks.map { toProto(it) })
            .addAllPenalties(war.penalties.map { WarPenaltyProto.newBuilder().setTeamId(it.teamId).setAmount(it.amount).build() })
            .addAllScores(war.scores.map { WarScoreProto.newBuilder().setTeamId(it.teamId).setScore(it.score).build() })
        war.tournamentId?.let { builder.setTournamentId(it) }
        return builder.build()
    }

    /** `playerHostId` n'existe pas dans le proto : toujours 0L (cf. KDoc de [War]). */
    fun fromProto(proto: WarProto): War = War(
        id = proto.id,
        teamHost = proto.teamHost,
        teamOpponent = proto.teamOpponentList,
        tracks = proto.tracksList.map { fromProto(it) },
        penalties = proto.penaltiesList.map { WarPenalty(teamId = it.teamId, amount = it.amount) },
        scores = proto.scoresList.map { WarScore(teamId = it.teamId, score = it.score) },
        // proto3 : chaîne vide = champ absent → amical.
        tournamentId = proto.tournamentId.takeIf { it.isNotEmpty() }
    )

    private fun toProto(track: WarTrack): WarTrackProto = WarTrackProto.newBuilder()
        .setId(track.id)
        .addAllIndex(track.index.mapNotNull { it.toIntOrNull() })
        .addAllPositions(track.positions.map {
            WarPositionProto.newBuilder().setId(it.id).setPlayerId(it.playerId).setPosition(it.position).build()
        })
        .addAllShocks(track.shocks.orEmpty().map { ShockProto.newBuilder().setPlayerId(it.playerId).setCount(it.count).build() })
        .build()

    private fun fromProto(proto: WarTrackProto): WarTrack = WarTrack(
        id = proto.id,
        index = proto.indexList.map { it.toString() },
        positions = proto.positionsList.map { WarPosition(id = it.id, playerId = it.playerId, position = it.position) },
        shocks = proto.shocksList.map { Shock(playerId = it.playerId, count = it.count) }
    )
}
