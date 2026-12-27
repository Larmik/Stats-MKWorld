@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.stats.map

import fr.harmoniamk.statsmkworld.extension.opponentTeam
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import fr.harmoniamk.statsmkworld.extension.is24p
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.forRoster
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.rankBaggers
import fr.harmoniamk.statsmkworld.extension.rankPilots
import fr.harmoniamk.statsmkworld.extension.toCompactString
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.BaggerRanking
import fr.harmoniamk.statsmkworld.model.local.MapDetails
import fr.harmoniamk.statsmkworld.model.local.MapStats
import fr.harmoniamk.statsmkworld.model.local.Maps
import fr.harmoniamk.statsmkworld.model.local.OpponentRanking
import fr.harmoniamk.statsmkworld.model.local.PilotRanking
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

/**
 * Fiche détail d'un circuit. Deux modes : Équipe (toutes les manches) et Individuel
 * (celles du joueur courant). Mode = état réactif ([isIndiv]) semé par [initialUserId], toggle sans
 * re-nav. 12p uniquement. [trackIndex] identifie le circuit.
 */
@HiltViewModel(assistedFactory = MapDetailViewModel.Factory::class)
class MapDetailViewModel @AssistedInject constructor(
    @Assisted val trackIndex: List<Int>,
    @Assisted("initialUserId") val initialUserId: String?,
    // Saison d'origine : null = tout l'historique. Filtre les wars avant tout calcul.
    @Assisted val seasonNumber: Int?,
    // Filtre Amicaux/Officiels d'origine, appliqué avec la saison.
    @Assisted val kindFilter: WarKindFilter,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            trackIndex: List<Int>,
            @Assisted("initialUserId") initialUserId: String?,
            seasonNumber: Int?,
            kindFilter: WarKindFilter
        ): MapDetailViewModel
    }

    data class State(
        val loading: Boolean = true,
        val isIndiv: Boolean = false,
        val maps: List<Maps> = listOf(),
        val mapStats: MapStats? = null,
        // « Scores moyens » indépendants du mode : score équipe + position du joueur (« - » sans course).
        val teamScore: Double = 0.0,
        val playerPositionLabel: String = "-",
        // Shocks obtenus — suit le mode Indiv/Équipe.
        val shockCount: Int = 0,
        // Pilotes classés (membres uniquement), indépendant du mode.
        val pilots: List<PilotRanking> = listOf(),
        // Baggeurs par part de shocks, membres uniquement.
        val baggers: List<BaggerRanking> = listOf(),
        // Adversaires rencontrés, indépendant du mode.
        val opponents: List<OpponentRanking> = listOf()
    )

    private val _state = MutableStateFlow(State(isIndiv = initialUserId != null))
    private val isIndiv = MutableStateFlow(initialUserId != null)

    private val trackKey = trackIndex.map { it.toString() }

    val state = combine(databaseRepository.getWars(), databaseRepository.getSeasons(), isIndiv, ::Triple)
        .mapLatest { (wars, seasons, indiv) ->
            // Filtre saison avant tout ; `seasonNumber` null → tout l'historique.
            val season = seasonNumber?.let { number -> seasons.firstOrNull { it.number == number } }
            // Joueur courant toujours résolu (position moyenne joueur affichée en permanence) ;
            // en mode Équipe il ne scope pas les sections (scope = null).
            val currentPlayer = dataStoreRepository.mkcPlayer.firstOrNull()
            val currentUserId = currentPlayer?.id?.toString()
            // Même périmètre roster que les classements d'origine.
            val multiRoster = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
            val rosterId = currentPlayer?.mkWorldRoster()?.rosterID?.toString()
            // Lectures Room avant le calcul CPU.
            val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
            val teams = databaseRepository.getTeams().firstOrNull().orEmpty()
            // Calcul CPU-lourd déporté sur `Dispatchers.Default` — pas `flowOn`.
            withContext(Dispatchers.Default) {
            val warEntities = wars.forRoster(rosterId, multiRoster)
                .filterBySeason(season)
                .filterByKind(kindFilter)
                .filter { !it.is24p }  // 12p uniquement
            val warDetails = warEntities.map { WarDetails(War(it)) }
            val scopeUserId = if (indiv) currentUserId else null
            // Toutes les manches du circuit (scope équipe + pilotes) ; en indiv, filtrées ensuite.
            val allTrackDetails = mutableListOf<MapDetails>()
            warDetails.forEach { war ->
                war.warTracks.filter { it.index == trackKey }.forEach { track ->
                    allTrackDetails.add(MapDetails(war = war, warTrack = track, position = null))
                }
            }
            val scopedDetails = when (scopeUserId) {
                null -> allTrackDetails
                else -> allTrackDetails.filter { it.warTrack.track.positions.any { pos -> pos.playerId == scopeUserId } }
            }
            if (allTrackDetails.isEmpty()) {
                State(loading = false, isIndiv = indiv)
            } else {
                // Sections détaillées (distribution/Top-Bot) + shocks : scopées au mode.
                val mapStats = MapStats(list = scopedDetails, userId = scopeUserId, is24p = false)
                val maps = allTrackDetails.first().warTrack.maps
                // « Scores moyens » figés : score équipe + position joueur, sur toutes les manches.
                val teamMapStats = MapStats(list = allTrackDetails, userId = currentUserId, is24p = false)
                _state.value.copy(
                    loading = false,
                    isIndiv = indiv,
                    maps = maps,
                    mapStats = mapStats,
                    teamScore = teamMapStats.teamScore,
                    playerPositionLabel = teamMapStats.playerPosition?.toCompactString() ?: "-",
                    shockCount = mapStats.shockCount,
                    // Pilotes : toutes les manches, membres uniquement.
                    pilots = computePilots(allTrackDetails, players),
                    // Baggeurs : part de shocks (total/total), membres uniquement.
                    baggers = computeBaggers(allTrackDetails, players),
                    // Adversaires rencontrés, toutes les manches.
                    opponents = computeOpponents(allTrackDetails, teams)
                )
            }
            }
        }
        .mergedStateIn(viewModelScope, _state)

    /** Bascule Indiv/Équipe. */
    fun onModeChange(indiv: Boolean) {
        isIndiv.value = indiv
    }

    /** Pilotes sur ce circuit ; « joué » = manches sur le circuit. */
    private fun computePilots(details: List<MapDetails>, players: List<PlayerEntity>): List<PilotRanking> {
        val positionsByPlayer = details
            .flatMap { it.warTrack.track.positions }
            .groupBy({ it.playerId }, { it.position })
        if (positionsByPlayer.isEmpty()) return listOf()
        return rankPilots(positionsByPlayer, positionsByPlayer.mapValues { it.value.size }, players)
    }

    /** Baggeurs sur ce circuit ; « joué » = manches courues. */
    private fun computeBaggers(details: List<MapDetails>, players: List<PlayerEntity>): List<BaggerRanking> {
        val allShocks = details.flatMap { it.warTrack.track.shocks.orEmpty() }
        val totalTeamShocks = allShocks.sumOf { it.count }.takeIf { it > 0 } ?: return listOf()
        val runsByPlayer = details
            .flatMap { it.warTrack.track.positions }
            .groupingBy { it.playerId }
            .eachCount()
        val shocksByPlayer = allShocks
            .groupBy { it.playerId }
            .mapValues { (_, shocks) -> shocks.sumOf { it.count } }
        return rankBaggers(shocksByPlayer, totalTeamShocks, runsByPlayer, players)
    }

    /**
     * Adversaires rencontrés sur ce circuit (12p), triés par score moyen d'équipe décroissant.
     * Winrate = manches gagnées (`trackOutcome > 0`) / total. Adversaire non résolu →
     * `TeamEntity.unknown`. Seuil [Stats.MIN_RANKING_SAMPLE].
     */
    private fun computeOpponents(details: List<MapDetails>, teams: List<TeamEntity>): List<OpponentRanking> {
        // 12p : opposant unique par war → groupe les manches du circuit par opposant.
        val tracksByOpponent = details
            .mapNotNull { detail -> detail.war.war.teamOpponent.firstOrNull()?.let { it to detail.warTrack } }
            .groupBy({ it.first }, { it.second })
        if (tracksByOpponent.isEmpty()) return listOf()

        return tracksByOpponent
            .mapNotNull { (opponentId, tracks) ->
                if (tracks.size < Stats.MIN_RANKING_SAMPLE) return@mapNotNull null
                val averageTeamScore = tracks.sumOf { it.teamScore }.toDouble() / tracks.size
                val wonCount = tracks.count { it.trackOutcome() > 0 }
                val winrate = wonCount.percentOf(tracks.size)
                // Nom/tag du roster, logo de l'équipe parente ; non résolu → dégradé.
                val team = teams.opponentTeam(opponentId, databaseRepository.unknownTeamName)
                OpponentRanking(
                    team = team,
                    averageTeamScore = averageTeamScore,
                    played = tracks.size,
                    winrate = winrate
                )
            }
            .sortedByDescending { it.averageTeamScore }
    }
}
