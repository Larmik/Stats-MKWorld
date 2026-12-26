@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.stats.opponent

import kotlin.math.sign
import kotlinx.coroutines.ExperimentalCoroutinesApi
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.isAlly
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
import fr.harmoniamk.statsmkworld.extension.flopExcludingTop
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.percentShares
import fr.harmoniamk.statsmkworld.extension.sortedByTrackScore
import fr.harmoniamk.statsmkworld.extension.toPilotRanking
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
 * [initialUserId], toggle sans re-nav. 12p uniquement. [teamId] = opposant (rosterId ou teamId
 * legacy) ; nom/tag du roster, avatar de l'équipe parente.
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
        val averageScoreDiff: Int = 0,
        // Score moyen du JOUEUR courant contre cet adversaire (points) — mode Individuel.
        val playerAverageScore: Int = 0,
        // Nombre de shocks obtenus (par le joueur en indiv, par l'équipe sinon).
        val shockCount: Int = 0,
        // Ratio shocks obtenus / war (affiché entre parenthèses).
        val shocksPerWar: Float = 0f,
        // Tri courant des circuits (Occurrences / Winrate / Score moy. — comme Classements).
        val tracksSort: SortType = SortType.COUNT,
        // Top3 / Flop3 des circuits joués contre eux (selon [tracksSort]), disjoints ; seuil
        // MIN_RANKING_SAMPLE hors tri Occurrences.
        val topTracks: List<TrackStats> = listOf(),
        val flopTracks: List<TrackStats> = listOf(),
        // Classement complet des circuits joués contre eux (selon [tracksSort]).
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
            // userId courant seulement en mode Individuel.
            val userId = when (indiv) {
                true -> dataStoreRepository.mkcPlayer.firstOrNull()?.id?.toString()
                else -> null
            }
            // Lectures Room avant le calcul CPU.
            val resolvedTeam = databaseRepository.getTeam(teamId)
            val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
            withContext(Dispatchers.Default) {
                val warEntities = allWars.filterBySeason(season)
                    .filterByKind(kindFilter)
                    .filter { it.hasTeam(teamId) }
                    .filter { !it.is24p }  // 12p uniquement
                val wars = warEntities.map { WarDetails(War(it)) }
                // En indiv, stats war sur les wars jouées en entier ; circuits sur toutes les wars
                // (`withFullStats` filtre chaque course par joueur).
                val scopedWars = when (userId) {
                    null -> wars
                    else -> wars.filter { it.war.playedWholeWar(userId) }
                }
                val stats = wars.withFullStats(teamId = teamId, userId = userId)
                // teamId peut être un rosterId : avatar de l'équipe parente, nom/tag du roster.
                val team = resolvedTeam?.let { resolved ->
                    val roster = resolved.rosters.firstOrNull { it.id == teamId }
                    resolved.copy(
                        id = teamId,
                        name = roster?.name ?: resolved.name,
                        tag = roster?.tag ?: resolved.tag
                    )
                } ?: TeamEntity.unknown(teamId)

                // Wars triées chronologiquement (war.id = timestamp).
                val chronological = scopedWars.sortedBy { it.war.id }
                val recentOutcomes = chronological.takeLast(5).map { it.scoreMargin().sign }
                // Score moyen = DIFFÉRENCE (pour − contre) par war, pénalités incluses.
                val averageDiff = chronological
                    .map { it.scoreHostWithPenalties - it.scoreOpponentWithPenalties }
                    .takeIf { it.isNotEmpty() }?.let { it.sum() / it.size } ?: 0

                // Stats de manche (équipe OU joueur selon le mode) sur toutes les manches face
                // à eux : Top/Bot 2→6, distribution des positions, shocks obtenus.
                val mapDetails = wars.sortedBy { it.war.id }.flatMap { war ->
                    war.warTracks.map { track -> MapDetails(war = war, warTrack = track, position = null) }
                }
                val mapStats = mapDetails.takeIf { it.isNotEmpty() }
                    ?.let { MapStats(list = it, userId = userId, is24p = false) }

                // Shocks obtenus (scopés au mode par MapStats) + ratio par war.
                val shockCount = mapStats?.shockCount ?: 0
                val warsPlayed = chronological.size.takeIf { it > 0 } ?: 1
                val shocksPerWar = shockCount.toFloat() / warsPlayed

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
                    playerAverageScore = stats.averagePoints,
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
        // Top/flop : seuil d'échantillon pour les tris de performance, flop privé du top.
        val podiumTracks = when (sort) {
            SortType.COUNT -> sortedTracks
            else -> sortedTracks.filter { it.totalPlayed >= Stats.MIN_RANKING_SAMPLE }
        }
        return copy(
            tracksSort = sort,
            topTracks = podiumTracks.take(3),
            flopTracks = podiumTracks.flopExcludingTop(),
            allTracks = sortedTracks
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

    /**
     * Pilotes de l'équipe face à cet adversaire, sur les seules wars vs eux ([wars] déjà filtré
     * `hasTeam(teamId)` + 12p). `played` = nb de wars distinctes où le pilote a couru ;
     * `winrate` = manches en top 6 / total ; `averageScore` = critère de tri. Alliés exclus
     * (rosterId « -1 »). Seuil [Stats.MIN_RANKING_SAMPLE].
     */
    private fun computePilots(wars: List<WarDetails>, players: List<PlayerEntity>): List<PilotRanking> {
        if (wars.isEmpty()) return listOf()
        // Positions (manches) et nb de wars distinctes par pilote, sur ces wars (déjà scopées).
        val positionsByPlayer = mutableMapOf<String, MutableList<Int>>()
        val warsByPlayer = mutableMapOf<String, Int>()
        wars.forEach { war ->
            val playersInWar = mutableSetOf<String>()
            war.warTracks.forEach { track ->
                track.track.positions.forEach { position ->
                    positionsByPlayer.getOrPut(position.playerId) { mutableListOf() }.add(position.position)
                    playersInWar.add(position.playerId)
                }
            }
            playersInWar.forEach { playerId -> warsByPlayer[playerId] = (warsByPlayer[playerId] ?: 0) + 1 }
        }
        if (positionsByPlayer.isEmpty()) return listOf()

        return positionsByPlayer
            .mapNotNull { (playerId, positions) ->
                val player = players.firstOrNull { it.id == playerId } ?: return@mapNotNull null
                // Exclure les alliés (rosterId sentinelle « -1 ») — membres uniquement.
                if (player.isAlly) return@mapNotNull null
                if (positions.size < Stats.MIN_RANKING_SAMPLE) return@mapNotNull null
                // `played` = nombre de WARS vs cet adversaire (distinctes) où le pilote a couru.
                positions.toPilotRanking(player, played = warsByPlayer[playerId] ?: 0)
            }
            .sortedBy { it.averagePosition }
    }

    /**
     * Baggeurs de l'équipe face à cet adversaire, sur les wars vs eux ([wars] déjà filtré
     * `hasTeam(teamId)` + 12p). shockShare = ses shocks / total shocks équipe face à eux
     * (total/total). Alliés exclus (rosterId « -1 ») ; baggeurs avec ≥ 1 shock seulement.
     */
    private fun computeBaggers(wars: List<WarDetails>, players: List<PlayerEntity>): List<BaggerRanking> {
        val totalTeamShocks = wars.totalShocks().takeIf { it > 0 } ?: return listOf()
        // Nb de wars vs cet adversaire par joueur (info « joué »).
        val warsByPlayer = mutableMapOf<String, Int>()
        wars.forEach { war ->
            war.war.tracks
                .flatMap { it.positions }
                .map { it.playerId }
                .toSet()
                .forEach { playerId -> warsByPlayer[playerId] = (warsByPlayer[playerId] ?: 0) + 1 }
        }
        val baggers = warsByPlayer.keys
            .mapNotNull { playerId ->
                val player = players.firstOrNull { it.id == playerId } ?: return@mapNotNull null
                // Membres uniquement (alliés = rosterId sentinelle « -1 »).
                if (player.isAlly) return@mapNotNull null
                val shockCount = wars.totalShocks(playerId)
                if (shockCount == 0) return@mapNotNull null
                player to shockCount
            }
        // Plus grand reste : les parts affichées ensemble somment au total équipe (alliés = part implicite).
        val shockShares = baggers.map { it.second }.percentShares(totalTeamShocks)
        return baggers
            .mapIndexed { index, (player, shockCount) ->
                BaggerRanking(
                    player = player,
                    shockShare = shockShares[index],
                    shockCount = shockCount,
                    played = warsByPlayer[player.id] ?: 0
                )
            }
            .sortedByDescending { it.shockShare }
    }
}
