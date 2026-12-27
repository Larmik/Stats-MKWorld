@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.stats.opponent

import kotlin.math.sign
import kotlinx.coroutines.ExperimentalCoroutinesApi
import fr.harmoniamk.statsmkworld.extension.is24p
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.forRoster
import fr.harmoniamk.statsmkworld.extension.flopExcludingTop
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.rankBaggers
import fr.harmoniamk.statsmkworld.extension.rankPilots
import fr.harmoniamk.statsmkworld.extension.sortedByTrackScore
import fr.harmoniamk.statsmkworld.extension.totalShocks
import fr.harmoniamk.statsmkworld.extension.withFullStats
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.BaggerRanking
import fr.harmoniamk.statsmkworld.model.local.MapDetails
import fr.harmoniamk.statsmkworld.model.local.MapStats
import fr.harmoniamk.statsmkworld.model.local.PilotRanking
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.TrackStats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.screen.stats.ranking.SortType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

/**
 * Fiche détail d'un adversaire. Deux modes : Équipe (toutes les wars face à eux)
 * et Individuel (celles du joueur courant). Mode = état réactif ([isIndiv]) semé par
 * [initialUserId], toggle sans re-nav. 12p uniquement. [teamId] = opposant (rosterId) ;
 * nom/tag du roster, avatar de l'équipe parente.
 */
@HiltViewModel(assistedFactory = OpponentDetailViewModel.Factory::class)
class OpponentDetailViewModel @AssistedInject constructor(
    @Assisted val teamId: String,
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
            teamId: String,
            @Assisted("initialUserId") initialUserId: String?,
            seasonNumber: Int?,
            kindFilter: WarKindFilter
        ): OpponentDetailViewModel
    }

    data class State(
        val loading: Boolean = true,
        // Mode courant : true = Individuel (joueur courant), false = Équipe.
        val isIndiv: Boolean = false,
        val team: TeamEntity? = null,
        val stats: Stats? = null,
        // Date de la dernière confrontation (la plus récente).
        val lastMeeting: String? = null,
        // 5 dernières confrontations, plus récente en dernier (V=1 / N=0 / D=-1).
        val recentOutcomes: List<Int> = listOf(),
        // Différence de score moyenne (pour − contre) par war, pénalités incluses (mode Équipe).
        val averageScoreDiff: Double = 0.0,
        // Score moyen du JOUEUR courant contre cet adversaire (points) — mode Individuel,
        // null sans war jouée en entier.
        val playerAverageScore: Double? = null,
        // Nombre de shocks obtenus (par le joueur en indiv, par l'équipe sinon).
        val shockCount: Int = 0,
        // Ratio shocks obtenus / war (affiché entre parenthèses), null sans war comptée.
        val shocksPerWar: Float? = null,
        // Tri courant des circuits (Occurrences / Winrate / Score moy. — comme Classements).
        val tracksSort: SortType = SortType.COUNT,
        // Top3 / Flop3 des circuits joués contre eux (selon [tracksSort]), disjoints ; seuil
        // MIN_RANKING_SAMPLE hors tri Occurrences.
        val topTracks: List<TrackStats> = listOf(),
        val flopTracks: List<TrackStats> = listOf(),
        // Classement complet des circuits joués contre eux (selon [tracksSort]) ; même seuil.
        val allTracks: List<TrackStats> = listOf(),
        // Stats de manche (Top/Bot 2→6, distribution) scopées à l'adversaire et au mode.
        val mapStats: MapStats? = null,
        // Pilotes (membres) face à cet adversaire — mode Équipe uniquement.
        val pilots: List<PilotRanking> = listOf(),
        // Baggeurs (membres) par part de shocks — mode Équipe uniquement.
        val baggers: List<BaggerRanking> = listOf(),
        // Historique des wars face à eux (plus récente en premier).
        val history: List<WarDetails> = listOf()
    )

    private val _state = MutableStateFlow(State(isIndiv = initialUserId != null))
    // Mode réactif : semé par initialUserId, basculé par onModeChange.
    private val isIndiv = MutableStateFlow(initialUserId != null)
    // Tri réactif des circuits (Occurrences par défaut, comme l'écran Classements).
    private val tracksSort = MutableStateFlow(SortType.COUNT)

    val state = databaseRepository.getWars()
        .combine(databaseRepository.getSeasons()) { wars, seasons -> wars to seasons }
        .mapLatest { (wars, seasons) ->
            // Filtre saison avant tout ; `seasonNumber` null → tout l'historique.
            val season = seasonNumber?.let { number -> seasons.firstOrNull { it.number == number } }
            wars to season
        }
        .combine(isIndiv) { warsAndSeason, indiv -> warsAndSeason to indiv }
        .mapLatest { (warsAndSeason, indiv) ->
            val (allWars, season) = warsAndSeason
            // Même périmètre roster que les classements d'origine.
            val multiRoster = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
            val currentPlayer = dataStoreRepository.mkcPlayer.firstOrNull()
            val rosterId = currentPlayer?.mkWorldRoster()?.rosterID?.toString()
            // userId courant seulement en mode Individuel.
            val userId = when (indiv) {
                true -> currentPlayer?.id?.toString()
                else -> null
            }
            // Lectures Room avant le calcul CPU.
            // teamId peut être un rosterId : avatar de l'équipe parente, nom/tag du roster.
            val team = databaseRepository.opponentTeam(teamId)
            val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
            withContext(Dispatchers.Default) {
                val warEntities = allWars.forRoster(rosterId, multiRoster)
                    .filterBySeason(season)
                    .filterByKind(kindFilter)
                    .filter { teamId in it.teamOpponent }
                    .filter { !it.is24p }  // 12p uniquement
                val wars = warEntities.map { WarDetails(War(it)) }
                // En indiv, stats war sur les wars jouées en entier ; circuits sur toutes les wars
                // (`withFullStats` filtre chaque course par joueur).
                val scopedWars = when (userId) {
                    null -> wars
                    else -> wars.filter { it.war.playedWholeWar(userId) }
                }
                val stats = wars.withFullStats(teamId = teamId, userId = userId)

                // Wars triées chronologiquement (war.id = timestamp).
                val chronological = scopedWars.sortedBy { it.war.id }
                val recentOutcomes = chronological.takeLast(5).map { it.scoreMargin().sign }
                // Score moyen = DIFFÉRENCE (pour − contre) par war, pénalités incluses.
                val averageDiff = chronological
                    .map { it.scoreHostWithPenalties - it.scoreOpponentWithPenalties }
                    .takeIf { it.isNotEmpty() }?.average() ?: 0.0

                // Stats de manche (équipe OU joueur selon le mode) sur toutes les manches face
                // à eux : Top/Bot 2→6, distribution des positions, shocks obtenus.
                val mapDetails = wars.sortedBy { it.war.id }.flatMap { war ->
                    war.warTracks.map { track -> MapDetails(war = war, warTrack = track, position = null) }
                }
                val mapStats = mapDetails.takeIf { it.isNotEmpty() }
                    ?.let { MapStats(list = it, userId = userId, is24p = false) }

                // Shocks obtenus (scopés au mode par MapStats) ; ratio sur les seules wars entières.
                val shockCount = mapStats?.shockCount ?: 0
                val shocksPerWar = chronological.takeIf { it.isNotEmpty() }
                    ?.let { it.totalShocks(userId).toFloat() / it.size }

                // Pilotes (membres) face à cet adversaire, mode Équipe côté UI.
                val pilots = computePilots(chronological, players)
                // Baggeurs (membres) : part de shocks (total/total), mode Équipe côté UI.
                val baggers = computeBaggers(chronological, players)

                _state.value.copy(
                    loading = false,
                    isIndiv = indiv,
                    team = team,
                    stats = stats,
                    lastMeeting = chronological.lastOrNull()?.date,
                    recentOutcomes = recentOutcomes,
                    averageScoreDiff = averageDiff,
                    // En indiv, stats.averagePoints = score moyen du JOUEUR (withFullStats userId).
                    playerAverageScore = stats.averagePoints.takeIf { stats.warScores.isNotEmpty() },
                    shockCount = shockCount,
                    shocksPerWar = shocksPerWar,
                    mapStats = mapStats,
                    pilots = pilots,
                    baggers = baggers,
                    history = chronological.reversed()
                )
            }
        }
        // Le tri ne recalcule que les listes de circuits, pas le reste de l'état.
        .combine(tracksSort) { computed, sort -> computed.withTracksSort(sort) }
        .mergedStateIn(viewModelScope, _state)

    /** Applique le tri des circuits (top / flop / liste complète) sur un état déjà calculé. */
    private fun State.withTracksSort(sort: SortType): State {
        val maps = stats?.maps.orEmpty()
        // Score = position moyenne en indiv, équipe sinon.
        val sortedTracks = when (sort) {
            SortType.WINRATE -> maps.sortedByDescending { it.winRate ?: 0.0 }
            SortType.AVERAGE -> maps.sortedByTrackScore(isIndiv = isIndiv)
            SortType.COUNT -> maps.sortedByDescending { it.totalPlayed }
        }
        // Seuil d'échantillon pour les tris de performance (podiums et liste), flop privé du top.
        val rankedTracks = when (sort) {
            SortType.COUNT -> sortedTracks
            else -> sortedTracks.filter { it.totalPlayed >= Stats.MIN_RANKING_SAMPLE }
        }
        return copy(
            tracksSort = sort,
            topTracks = rankedTracks.take(3),
            flopTracks = rankedTracks.flopExcludingTop(),
            allTracks = rankedTracks
        )
    }

    /** Bascule Indiv/Équipe : met à jour l'état réactif, l'écran se recompose. */
    fun onModeChange(indiv: Boolean) {
        isIndiv.value = indiv
    }

    /** Change le tri des circuits (index du sélecteur = ordre de `SortType.entries`). */
    fun onTracksSortSelected(index: Int) {
        tracksSort.value = SortType.entries.getOrElse(index) { SortType.COUNT }
    }

    /** Pilotes face à cet adversaire ; « joué » = wars distinctes où le pilote a couru. */
    private fun computePilots(wars: List<WarDetails>, players: List<PlayerEntity>): List<PilotRanking> {
        val positionsByPlayer = mutableMapOf<String, MutableList<Int>>()
        wars.forEach { war ->
            war.warTracks.forEach { track ->
                track.track.positions.forEach { position ->
                    positionsByPlayer.getOrPut(position.playerId) { mutableListOf() }.add(position.position)
                }
            }
        }
        return rankPilots(positionsByPlayer, wars.warsByPlayer(), players)
    }

    /** Baggeurs face à cet adversaire ; « joué » = wars vs cet adversaire. */
    private fun computeBaggers(wars: List<WarDetails>, players: List<PlayerEntity>): List<BaggerRanking> {
        val totalTeamShocks = wars.totalShocks().takeIf { it > 0 } ?: return listOf()
        val warsByPlayer = wars.warsByPlayer()
        val shocksByPlayer = warsByPlayer.keys.associateWith { wars.totalShocks(it) }
        return rankBaggers(shocksByPlayer, totalTeamShocks, warsByPlayer, players)
    }

    /** Nb de wars distinctes où chaque joueur a couru. */
    private fun List<WarDetails>.warsByPlayer(): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        forEach { war ->
            war.war.tracks.flatMap { it.positions }.map { it.playerId }.toSet()
                .forEach { result[it] = (result[it] ?: 0) + 1 }
        }
        return result
    }
}
