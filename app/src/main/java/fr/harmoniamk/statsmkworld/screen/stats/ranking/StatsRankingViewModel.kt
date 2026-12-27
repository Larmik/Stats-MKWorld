@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.stats.ranking

import kotlinx.coroutines.ExperimentalCoroutinesApi
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.forRoster
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.extension.withFullStats
import fr.harmoniamk.statsmkworld.extension.withFullTeamStats
import fr.harmoniamk.statsmkworld.extension.withTrackStats
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.TrackStats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Onglets du pôle Classements : Joueurs / Adversaires / Circuits. */
enum class RankingTab { PLAYERS, OPPONENTS, TRACKS }

/**
 * Critères de tri (ordre = ordre des chips, COUNT défaut, tri décroissant). COUNT =
 * Participation (Joueurs) · Occurrences · Fréquence selon l'onglet.
 */
enum class SortType { COUNT, WINRATE, AVERAGE }

sealed interface RankingItem {

    /** Winrate en % (0 si aucune war jouée) — base du tri/insight winrate. */
    val winratePercent: Double

    /** Nombre de matchs de l'entrée (wars / confrontations / fois jouée) — base du seuil. */
    val sampleSize: Int

    /**
     * [participationRate] : % de wars de l'équipe où le joueur est présent
     * (`warsPlayed.percentOf(total wars équipe)`). Calculé dans le VM, absent de [Stats].
     */
    class PlayerRanking(
        val player: PlayerEntity,
        val stats: Stats,
        val participationRate: Double
    ) : RankingItem {

        override val sampleSize: Int
            get() = stats.warStats.warsPlayed

        override val winratePercent: Double
            get() = stats.warStats.warsWon.percentOf(stats.warStats.warsPlayed)

        val averageLabel: String
            get() = stats.averagePoints.toString()

        val warsPlayedLabel: String
            get() = stats.warStats.warsPlayed.toString()

        val winrateLabel: String
            get() = winratePercent.toPercentString()

        val participationRateLabel: String
            get() = participationRate.toPercentString()
    }

    class OpponentRanking(val team: TeamEntity, val stats: Stats) : RankingItem {

        override val sampleSize: Int
            get() = stats.warStats.warsPlayed

        val averageLabel: String
            get() = stats.averagePointsLabel

        val warsPlayedLabel: String
            get() = stats.warStats.warsPlayed.toString()

        override val winratePercent: Double
            get() = stats.warStats.warsWon.percentOf(stats.warStats.warsPlayed)

        val winrateLabel: String
            get() = winratePercent.toPercentString()
    }

    class TrackRanking(val stats: TrackStats) : RankingItem {
        override val sampleSize: Int
            get() = stats.totalPlayed
        override val winratePercent: Double
            get() = stats.winRate ?: 0.0
    }
}

@HiltViewModel
class StatsRankingViewModel @Inject constructor(
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    @ApplicationContext private val context: Context
) : ViewModel() {

    /**
     * Section de l'onglet Joueurs : membres vs alliés. Un allié a le `rosterId` sentinelle (`isAlly`).
     */
    data class PlayerSection(val titleRes: Int, val players: List<RankingItem.PlayerRanking>)

    data class State(
        // Chargement de la zone de classements : true au 1er chargement et au changement de
        // saison, le temps du recompute off-main. Interactions légères ne le touchent pas.
        val loading: Boolean = true,
        val tab: RankingTab = RankingTab.PLAYERS,
        val sort: SortType = SortType.COUNT,
        val search: String = "",
        // Onglet Joueurs : deux sections (Membres / Alliés), chacune triée.
        val playerSections: List<PlayerSection> = listOf(),
        // Onglets Adversaires / Circuits : entrées triées.
        val opponents: List<RankingItem.OpponentRanking> = listOf(),
        val tracks: List<RankingItem.TrackRanking> = listOf(),
        // Filtre « occurrences minimum » (slider) : min = 1, max = plus haut compteur de
        // l'onglet courant ; la liste ne montre que les entrées à sampleSize >= min.
        val minOccurrences: Int = 1,
        val maxOccurrences: Int = 1,
        val currentUserId: String? = null,
        val is24PEnabled: Boolean? = null,
        // Filtre saison : `selectedSeasonNumber` null = tout l'historique, défaut = saison
        // en cours. Rankings recalculés à la volée sur l'intervalle.
        val seasons: List<SeasonEntity> = listOf(),
        val selectedSeasonNumber: Int? = null,
        // Filtre Amicaux / Officiels, propagé aux fiches via `StatsType`.
        val kindFilter: WarKindFilter = WarKindFilter()
    )

    private val _kindFilter = MutableStateFlow(WarKindFilter())

    private val _state = MutableStateFlow(State())

    /**
     * Instantané immuable d'un calcul complet, publié en une seule affectation (une annulation ne
     * publie rien). Listes brutes re-filtrées à chaque interaction ; saisons + sélection
     * ré-injectées à chaque recompute() : sinon le dropdown disparaîtrait.
     */
    private data class Rankings(
        val members: List<RankingItem.PlayerRanking> = listOf(),
        val allies: List<RankingItem.PlayerRanking> = listOf(),
        val opponents: List<RankingItem.OpponentRanking> = listOf(),
        val tracks: List<RankingItem.TrackRanking> = listOf(),
        val seasons: List<SeasonEntity> = listOf(),
        val selectedSeasonNumber: Int? = null
    )

    private val _rankings = MutableStateFlow(Rankings())

    // Saison et filtre du dernier calcul : le curseur ne revient à 1 que s'ils changent.
    private var computedFilters: Pair<Int?, WarKindFilter>? = null

    /** Sources légères combinées avant le calcul (`mapLatest` annule un calcul devenu obsolète). */
    private data class Sources(
        val warEntities: List<WarEntity>,
        val seasonFilter: SeasonFilter,
        val seasons: List<SeasonEntity>,
        val kindFilter: WarKindFilter
    )

    val state = combine(databaseRepository.getWars(), seasonRepository.seasonFilter, databaseRepository.getSeasons(), _kindFilter, ::Sources)
        .mapLatest { (warEntities, seasonFilter, seasons, kindFilter) ->
            // Saisons observées en Flow : le dropdown apparaît dès l'hydratation eager.
            val currentUser = dataStoreRepository.mkcPlayer.firstOrNull()
            val is24p = dataStoreRepository.is24PEnabled.firstOrNull() == true
            val activeSeason = seasonFilter.resolve(seasons)
            // Rankings recalculés à la volée sur les wars filtrées par saison et Amicaux/Officiels
            //. Filtres : host/roster + mode 12p/24p.
            _rankings.value = computeRankings(warEntities.filterBySeason(activeSeason).filterByKind(kindFilter), is24p, currentUser)
                .copy(seasons = seasons, selectedSeasonNumber = activeSeason?.number)
            val filters = activeSeason?.number to kindFilter
            val filtersChanged = filters != computedFilters
            computedFilters = filters
            _state.value.copy(
                loading = false,
                currentUserId = currentUser?.id?.toString(),
                is24PEnabled = is24p
            ).recompute(resetOccurrences = filtersChanged)
        }
        .mergedStateIn(viewModelScope, _state)

    /**
     * Recalcule les listes brutes (membres/alliés/adversaires/circuits) sur les [wars] filtrées
     * par saison : filtre host/roster + mode 12p/24p.
     */
    private suspend fun computeRankings(warEntities: List<WarEntity>, is24p: Boolean, currentPlayer: MKCPlayer?): Rankings {
        // Lectures DataStore / Room avant le calcul CPU.
        val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
        val rosterId = currentPlayer?.mkWorldRoster()?.rosterID?.toString()
        val currentTeam = dataStoreRepository.mkcTeam.firstOrNull()
        val userList = databaseRepository.getPlayers().firstOrNull().orEmpty().sortedBy { it.name }
        val allTeams = databaseRepository.getTeams().firstOrNull().orEmpty()
        return withContext(Dispatchers.Default) {
            val warList = warEntities
                .forRoster(rosterId, multiRosterEnabled)
                .filter { it.is24p == is24p }
            val warDetailsList = warList.map { WarDetails(War(it)) }

            // Circuits (équipe).
            val tracks = warList.withTrackStats().map { RankingItem.TrackRanking(it) }

            // Joueurs : groupés membre (rattaché à un roster mkworld) / allié (Pair(1,"Allies")).
            // Dénominateur du taux de participation = wars de l'équipe ; garde-fou nul → 0 %.
            val teamWarsCount = warDetailsList.size
            val playersByGroup = userList
                .mapNotNull { user ->
                    // `withFullStats` filtre déjà les wars jouées par `userId`.
                    warDetailsList
                        .withFullStats(userId = user.id, is24p = is24p)
                        .takeIf { it.warStats.warsPlayed > 0 }
                        ?.let { stats ->
                            RankingItem.PlayerRanking(user, stats, stats.warStats.warsPlayed.percentOf(teamWarsCount))
                        }
                }
                .groupBy { ranking ->
                    if (ranking.player.isAlly) 1 else 0 // 1 = allié, 0 = membre
                }

            // Adversaires (perspective équipe : pas de switch indiv/équipe).
            val teams = allTeams
                .filterNot { it.id == currentTeam?.id?.toString() }
                .sortedBy { it.name }
            val opponents = teams
                .withFullTeamStats(wars = warDetailsList, is24p = is24p)
                .sortedByDescending { it.second.warStats.warsPlayed }
                .map { RankingItem.OpponentRanking(it.first, it.second) }
            Rankings(
                members = playersByGroup[0].orEmpty(),
                allies = playersByGroup[1].orEmpty(),
                opponents = opponents,
                tracks = tracks
            )
        }
    }

    /** Sélection de saison (`number` null = tout l'historique). Pose `loading` via `recompute()`
     * pendant le recompute off-main ; la branche `combine` émet ensuite `loading = false`. */
    fun onSeasonSelected(number: Int?) {
        val filter = SeasonFilter.of(number)
        // Saison inchangée : la source n'émet pas, `loading` resterait bloqué.
        if (filter == seasonRepository.seasonFilter.value) return
        _state.value = _state.value.copy(loading = true).recompute()
        seasonRepository.select(filter)
    }

    /** Filtre Amicaux / Officiels : même chargement que la saison. */
    fun onKindFilterChange(filter: WarKindFilter) {
        if (filter == _kindFilter.value) return
        _state.value = _state.value.copy(loading = true, kindFilter = filter).recompute()
        _kindFilter.value = filter
    }

    /** Sortie de l'écran : filtre Amicaux / Officiels remis à sa valeur par défaut. */
    fun resetKindFilter() {
        onKindFilterChange(WarKindFilter())
    }

    // Interactions légères (onglet/tri/recherche/curseur) : re-filtrage instantané, sans toucher
    // à `loading`.
    fun onTabSelected(index: Int) {
        val tab = RankingTab.entries.getOrElse(index) { RankingTab.PLAYERS }
        // Nouvel onglet : tri par défaut, recherche vide, curseur réinitialisé.
        _state.value = _state.value.copy(tab = tab, sort = SortType.COUNT, search = "")
            .recompute(resetOccurrences = true)
    }

    fun onSortSelected(index: Int) {
        val sort = SortType.entries.getOrElse(index) { SortType.COUNT }
        _state.value = _state.value.copy(sort = sort).recompute()
    }

    fun onSearch(search: String) {
        _state.value = _state.value.copy(search = search).recompute()
    }

    /** Valeur du curseur « occurrences minimum » (bornée [1, maxOccurrences]). */
    fun onMinOccurrencesChange(value: Int) {
        _state.value = _state.value.copy(
            minOccurrences = value.coerceIn(1, _state.value.maxOccurrences)
        ).recompute()
    }

    /**
     * Recherche + filtre « occurrences min » + tri sur les listes brutes de l'onglet courant.
     * [resetOccurrences] recalcule le max du curseur et remet le min à 1 (changement d'onglet, de saison ou de filtre).
     */
    private fun State.recompute(resetOccurrences: Boolean = false): State {
        val query = search.trim().lowercase()
        val rankings = _rankings.value
        // Compteur max de l'onglet (borne haute du curseur), sur les données non filtrées.
        val newMax = when (tab) {
            RankingTab.PLAYERS -> (rankings.members + rankings.allies)
            RankingTab.OPPONENTS -> rankings.opponents
            RankingTab.TRACKS -> rankings.tracks
        }.maxOfOrNull { it.sampleSize }?.coerceAtLeast(1) ?: 1
        val newMin = if (resetOccurrences) 1 else minOccurrences.coerceIn(1, newMax)

        // Saisons + sélection ré-injectées à chaque recompute → dropdown toujours renseigné.
        val base = copy(seasons = rankings.seasons, selectedSeasonNumber = rankings.selectedSeasonNumber)
        return when (tab) {
            RankingTab.PLAYERS -> {
                val sections = listOf(
                    PlayerSection(R.string.rankings_section_members,
                        rankings.members.finalize(sort, query, newMin, { it.player.name }, { it.stats.averagePoints }, { it.participationRate })),
                    PlayerSection(R.string.rankings_section_allies,
                        rankings.allies.finalize(sort, query, newMin, { it.player.name }, { it.stats.averagePoints }, { it.participationRate }))
                ).filter { it.players.isNotEmpty() }
                base.copy(playerSections = sections, opponents = listOf(), tracks = listOf(),
                    minOccurrences = newMin, maxOccurrences = newMax)
            }

            RankingTab.OPPONENTS -> base.copy(
                playerSections = listOf(),
                opponents = rankings.opponents.finalize(sort, query, newMin, { it.team.name }, { it.stats.averagePoints }),
                tracks = listOf(),
                minOccurrences = newMin, maxOccurrences = newMax
            )

            RankingTab.TRACKS -> base.copy(
                playerSections = listOf(),
                opponents = listOf(),
                tracks = rankings.tracks.finalize(sort, query, newMin, { it.trackName() }, { it.stats.teamScore ?: 0 }),
                minOccurrences = newMin, maxOccurrences = newMax
            )
        }
    }

    /**
     * Recherche (par [name]) + filtre occurrences (`sampleSize >= min`, et `MIN_RANKING_SAMPLE` hors tri COUNT) + tri [sort]. [count] =
     * valeur du tri COUNT (défaut `sampleSize` ; Joueurs = taux de participation).
     */
    private fun <T : RankingItem> List<T>.finalize(
        sort: SortType,
        query: String,
        min: Int,
        name: (T) -> String,
        average: (T) -> Int,
        count: (T) -> Double = { it.sampleSize.toDouble() }
    ): List<T> = this
        .filter { query.isEmpty() || name(it).lowercase().contains(query) }
        .filter { it.sampleSize >= min }
        // Tris de performance : sous le seuil d'échantillon, le classement serait faussé.
        .filter { sort == SortType.COUNT || it.sampleSize >= Stats.MIN_RANKING_SAMPLE }
        .let { list ->
            when (sort) {
                SortType.WINRATE -> list.sortedByDescending { it.winratePercent }
                SortType.AVERAGE -> list.sortedByDescending(average)
                SortType.COUNT -> list.sortedByDescending(count)
            }
        }

    private fun RankingItem.TrackRanking.trackName(): String =
        stats.map?.joinToString { context.getString(it.label) }.orEmpty()
}
