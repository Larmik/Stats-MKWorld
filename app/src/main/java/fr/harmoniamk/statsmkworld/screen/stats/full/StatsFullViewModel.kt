package fr.harmoniamk.statsmkworld.screen.stats.full

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.flopExcludingTop
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.percentShares
import fr.harmoniamk.statsmkworld.extension.totalShocks
import fr.harmoniamk.statsmkworld.extension.withFullStats
import fr.harmoniamk.statsmkworld.extension.withFullTeamStats
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.MapDetails
import fr.harmoniamk.statsmkworld.model.local.MapStats
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.screen.stats.ranking.RankingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

/**
 * ViewModel de l'écran Statistiques (#25) : porte les vues Individuelles (joueur [userId])
 * et Équipe. Réutilise `withFullStats` — rien de recalculé côté UI.
 *
 * - [userId] non-null (`statsfull` d'un membre) ⇒ écran centré sur ce joueur, [showTabs] false
 *   (rendu Individuelles seul).
 * - [userId] null ⇒ joueur courant, [showTabs] true ⇒ onglets Individuelles / Équipe.
 * - [initialKindFilter] : filtre Amicaux/Officiels hérité de l'écran parent (#103), défaut au pôle.
 *
 * 24p désactivé (#37) : `is24p` figé à `false`.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel(assistedFactory = StatsFullViewModel.Factory::class)
class StatsFullViewModel @AssistedInject constructor(
    @Assisted("userId") val userId: String?,
    @Assisted val showTabs: Boolean,
    @Assisted initialKindFilter: WarKindFilter,
    @Assisted initialSeasonFilter: SeasonFilter,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("userId") userId: String?,
            showTabs: Boolean,
            initialKindFilter: WarKindFilter,
            initialSeasonFilter: SeasonFilter
        ): StatsFullViewModel
    }

    /**
     * Ligne de classement du roster : joueur, part de points, part de shocks (#69) et winrate.
     * Même modèle pour « Contributeurs » et « Meilleurs baggeurs » (tri pointsShare vs shockShare).
     * shockShare = total shocks joueur / total shocks équipe (ratio total/total).
     */
    data class Contributor(
        val player: PlayerEntity,
        val pointsShare: Double,
        val shockShare: Double,
        val winrate: Double,
        val isMe: Boolean
    )

    data class State(
        val loading: Boolean = true,
        // Nom/pastille pour l'en-tête (joueur ou équipe selon l'onglet).
        val playerName: String? = null,
        val teamName: String? = null,
        // Vignettes d'en-tête : avatar joueur (Individuelles) et logo équipe (Équipe), déjà préfixés.
        val playerLogo: String? = null,
        val teamLogo: String? = null,
        // Id du joueur affiché (userId ou joueur courant) — pour les cellules ui/stats/* réutilisées.
        val targetUserId: String? = null,
        // Stats (12p) par fenêtre de période (#68) : 0 = all-time, 1 = 5, 2 = 10. Le sélecteur
        // global choisit l'index ; toutes les sections lisent la même fenêtre.
        val playerStatsByWindow: Map<Int, Stats> = mapOf(),
        val teamStatsByWindow: Map<Int, Stats> = mapOf(),
        // Participation du joueur (#78) par fenêtre : % de wars de l'équipe où il est présent.
        // Numérateur et dénominateur sur la même fenêtre filtrée (saison + all-time/5/10).
        val participationRateByWindow: Map<Int, Double> = mapOf(),
        // Tables Top/Bot 2→6 par fenêtre (vue équipe, userId null) : équipe ET adversaire.
        val teamMapStatsByWindow: Map<Int, MapStats> = mapOf(),
        // Contributeurs du roster par fenêtre.
        val contributorsByWindow: Map<Int, List<Contributor>> = mapOf(),
        // Mêmes lignes triées par part de SHOCKS (« Meilleurs baggeurs », #69).
        val baggersByWindow: Map<Int, List<Contributor>> = mapOf(),
        // Classements adversaires top3/flop3 par fenêtre, au périmètre de la vue (équipe / joueur).
        val teamOpponentsByWindow: Map<Int, OpponentPodiums> = mapOf(),
        val playerOpponentsByWindow: Map<Int, OpponentPodiums> = mapOf(),
        // Filtre saison (#70) : `selectedSeasonNumber` null = tout l'historique, défaut = saison
        // en cours. Wars filtrées sur [start, end] avant tout calcul.
        val seasons: List<SeasonEntity> = listOf(),
        val selectedSeasonNumber: Int? = null,
        // Filtre Amicaux / Officiels (#103), appliqué avec la saison avant tout calcul.
        val kindFilter: WarKindFilter = WarKindFilter()
    )

    /** Les 6 podiums adversaires (top/flop × occurrences/winrate/score) + la liste complète ([all], #67). */
    data class OpponentPodiums(
        val topByCount: List<RankingItem.OpponentRanking> = listOf(),
        val flopByCount: List<RankingItem.OpponentRanking> = listOf(),
        val topByWinrate: List<RankingItem.OpponentRanking> = listOf(),
        val flopByWinrate: List<RankingItem.OpponentRanking> = listOf(),
        val topByScore: List<RankingItem.OpponentRanking> = listOf(),
        val flopByScore: List<RankingItem.OpponentRanking> = listOf(),
        // Liste complète (non tronquée) au périmètre de la vue, pour le classement entier.
        val all: List<RankingItem.OpponentRanking> = listOf()
    )

    // 24p désactivé (#37) : l'écran ne calcule que le 12p.
    private val is24p = false

    // Fenêtres du sélecteur global (#68) : (indexUI, N dernières wars) — 0 = all-time, 1 = 5,
    // 2 = 10. Source unique partagée par tout le fenêtrage du VM (cohérence entre sections).
    private val windowSizes = listOf(0 to null, 1 to 5, 2 to 10)

    // Sélection de saison (#70) : `combine` avec les wars → recompute à la volée.
    private val _seasonFilter = MutableStateFlow(initialSeasonFilter)
    private val _kindFilter = MutableStateFlow(initialKindFilter)

    private val _state = MutableStateFlow(State(kindFilter = initialKindFilter))

    // Dernier State complet calculé (#73/#91 pt.4) : `onSeasonSelected` pose `loading = true`
    // dessus (pas sur le `_state` vide) pour ne pas faire disparaître le header ni les données.
    @Volatile
    private var lastComputedState: State = State(kindFilter = initialKindFilter)

    val state = compute()
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State(kindFilter = initialKindFilter))

    /** Sélection de saison (`number` null = tout l'historique). Pose `loading` sur le dernier
     * state complet (via `_state`) pour afficher le loader sans vider le header (#91 pt.4)
     * pendant le compute off-main (#73). */
    fun onSeasonSelected(number: Int?) {
        _state.value = lastComputedState.copy(loading = true)
        _seasonFilter.value = SeasonFilter.of(number)
    }

    /** Filtre Amicaux / Officiels (#103) : même chargement que la saison (#91 pt.4). */
    fun onKindFilterChange(filter: WarKindFilter) {
        _state.value = lastComputedState.copy(loading = true, kindFilter = filter)
        _kindFilter.value = filter
    }

    /** Sources légères combinées avant le calcul (`mapLatest` annule un calcul devenu obsolète). */
    private data class Sources(
        val warEntities: List<WarEntity>,
        val seasonFilter: SeasonFilter,
        val seasons: List<SeasonEntity>,
        val kindFilter: WarKindFilter
    )

    private fun compute() = combine(databaseRepository.getWars(), _seasonFilter, databaseRepository.getSeasons(), _kindFilter, ::Sources)
        .mapLatest { (warEntities, seasonFilter, seasons, kindFilter) ->
            // Saisons observées en Flow (#73). Résolution de la saison effective (défaut = en cours).
            val activeSeason = seasonFilter.resolve(seasons)
            // Filtres saison (sur war.id) et Amicaux/Officiels (#103) appliqués avant tout calcul.
            val filteredWars = warEntities.filterBySeason(activeSeason).filterByKind(kindFilter)
            computeState(filteredWars, seasons, activeSeason?.number)
                .copy(kindFilter = kindFilter)
                .also { lastComputedState = it }  // dernier state complet pour `onSeasonSelected` (#91 pt.4)
        }

    // Agrégats CPU-lourds déportés sur `Dispatchers.Default` via `withContext` — pas `flowOn`
    // (#73) qui, sur la chaîne `mergeWith`/`flattenMerge`, peut réordonner les émissions. `seasons`/
    // `activeSeasonNumber` résolus sur le collecteur, toujours reportés dans le State.
    private suspend fun computeState(
        warEntities: List<WarEntity>,
        seasons: List<SeasonEntity>,
        activeSeasonNumber: Int?
    ) = withContext(Dispatchers.Default) { warEntities
        .let { warEntities ->
            val currentPlayer = dataStoreRepository.mkcPlayer.firstOrNull()
            val targetUserId = userId ?: currentPlayer?.id?.toString()
            val team = dataStoreRepository.mkcTeam.firstOrNull()
            val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
            val rosterId = currentPlayer?.rosters
                ?.firstOrNull { it.game == "mkworld" }?.rosterID?.toString()

            // Wars 12p de l'équipe (host = notre roster, sauf multi-roster qui prend tout).
            val teamWarsMode = warEntities
                .filter { (!multiRosterEnabled && it.teamHost == rosterId) || multiRosterEnabled }
                .filter { it.teamOpponent.size == 1 }
                .map { WarDetails(War(it)) }

            val playerName = targetUserId
                ?.let { databaseRepository.getPlayer(it).firstOrNull()?.name }
            val teamName = team?.name
            // Avatar joueur résoluble seulement pour le joueur courant (userSettings.avatar en
            // DataStore) ; pour un autre joueur (statsfull), fallback initiales.
            val isCurrentPlayer = userId == null || userId == currentPlayer?.id?.toString()
            val playerLogo = currentPlayer?.userSettings?.avatar
                ?.takeIf { it.isNotEmpty() && isCurrentPlayer }
                ?.let { "https://mkcentral.com$it" }
            val teamLogo = team?.logo
                ?.takeIf { it.isNotEmpty() }
                ?.let { "https://mkcentral.com$it" }

            // Wars de l'équipe triées chrono (war.id = timestamp) : base commune du fenêtrage
            // de toutes les sections (#68). Fenêtre N = N dernières wars.
            val chronologicalWars = teamWarsMode.sortedBy { it.war.id }
            val currentTeamId = team?.id?.toString()

            // Équipes adverses invariantes au fenêtrage : lues une seule fois ici (perf #73) au
            // lieu de 6× dans `computeOpponentRankings` (2 vues × 3 fenêtres).
            val opponentTeams = databaseRepository.getTeams().firstOrNull()
                .orEmpty()
                .filterNot { it.id == currentTeamId }

            // Chaque section déclinée sur les 3 fenêtres (0/1/2), keyée par index. Fenêtrage à la
            // demande via `takeLast(n)` des wars chrono.
            val playerStatsByWindow = mutableMapOf<Int, Stats>()
            val teamStatsByWindow = mutableMapOf<Int, Stats>()
            val teamMapStatsByWindow = mutableMapOf<Int, MapStats>()
            val teamOpponentsByWindow = mutableMapOf<Int, OpponentPodiums>()
            val playerOpponentsByWindow = mutableMapOf<Int, OpponentPodiums>()
            // Participation (#78) par fenêtre : wars du joueur / wars de l'équipe (0 % si aucune,
            // garde de `percentOf`). Calcul dans le VM (mono-consommateur).
            val participationRateByWindow = mutableMapOf<Int, Double>()
            windowSizes.forEach { (index, lastN) ->
                val windowWars = lastN?.let { chronologicalWars.takeLast(it) } ?: chronologicalWars
                participationRateByWindow[index] = windowWars
                    .count { it.war.playedWholeWar(targetUserId) }
                    .percentOf(windowWars.size)
                windowWars.withFullStats(userId = targetUserId, is24p = is24p)
                    .firstOrNull()?.let { playerStatsByWindow[index] = it }
                windowWars.withFullStats(is24p = is24p)
                    .firstOrNull()?.let { teamStatsByWindow[index] = it }
                // MapStats (vue équipe, userId null) : tables Top/Bot 2→6 équipe ET adversaire.
                teamMapStatsByWindow[index] = MapStats(
                    list = windowWars.flatMap { war ->
                        war.warTracks.map { track -> MapDetails(war = war, warTrack = track, position = null) }
                    },
                    userId = null,
                    is24p = is24p
                )
                // Podiums adversaires (occurrences/winrate/score) : équipe ET joueur.
                teamOpponentsByWindow[index] = computeOpponentRankings(windowWars, opponentTeams, userId = null)
                playerOpponentsByWindow[index] = computeOpponentRankings(windowWars, opponentTeams, userId = targetUserId)
            }

            // Contributeurs du roster par fenêtre. `chronologicalWars` déjà trié → pas de re-tri (perf #73).
            val contributorsByWindow = computeContributorsByWindow(chronologicalWars, targetUserId)
            // Meilleurs baggeurs (#69) : mêmes lignes triées par part de SHOCKS.
            val baggersByWindow = contributorsByWindow.mapValues { (_, contributors) ->
                contributors.sortedByDescending { it.shockShare }
            }
            // #69 : la section indiv « Ta contribution » LIT la ligne `isMe` de `contributorsByWindow`
            // (source unique) → % identique au classement équipe (recalculer sur le sous-ensemble
            // du joueur donnerait un dénominateur différent).

            State(
                loading = false,
                playerName = playerName,
                teamName = teamName,
                playerLogo = playerLogo,
                teamLogo = teamLogo,
                targetUserId = targetUserId,
                playerStatsByWindow = playerStatsByWindow,
                teamStatsByWindow = teamStatsByWindow,
                participationRateByWindow = participationRateByWindow,
                teamMapStatsByWindow = teamMapStatsByWindow,
                contributorsByWindow = contributorsByWindow,
                baggersByWindow = baggersByWindow,
                teamOpponentsByWindow = teamOpponentsByWindow,
                playerOpponentsByWindow = playerOpponentsByWindow,
                seasons = seasons,
                selectedSeasonNumber = activeSeasonNumber
            )
        }
    }

    /**
     * Top3/flop3 adversaires par occurrences, winrate ET score sur les [wars] filtrées.
     * `userId` non-null ⇒ point de vue du joueur. winrate/score filtrent à ≥
     * [Stats.MIN_RANKING_SAMPLE] ; les occurrences classent tous les adversaires. Flop privé du
     * top (`flopExcludingTop`, #102). Réutilise `withFullTeamStats`.
     */
    private suspend fun computeOpponentRankings(
        wars: List<WarDetails>,
        opponentTeams: List<TeamEntity>,
        userId: String?
    ): OpponentPodiums {
        if (wars.isEmpty()) return OpponentPodiums()
        val all = opponentTeams
            .withFullTeamStats(wars = wars, userId = userId, is24p = is24p)
            .firstOrNull()
            .orEmpty()
            .map { RankingItem.OpponentRanking(it.first, it.second) }
        val rankable = all.filter { it.stats.warStats.warsPlayed >= Stats.MIN_RANKING_SAMPLE }
        val byCount = all.sortedByDescending { it.stats.warStats.warsPlayed }
        val byWinrate = rankable.sortedByDescending { it.winratePercent }
        val byScore = rankable.sortedByDescending { it.stats.averagePoints }
        return OpponentPodiums(
            topByCount = byCount.take(3),
            flopByCount = byCount.flopExcludingTop(),
            topByWinrate = byWinrate.take(3),
            flopByWinrate = byWinrate.flopExcludingTop(),
            topByScore = byScore.take(3),
            flopByScore = byScore.flopExcludingTop(),
            // Liste complète des adversaires affrontés, pour le classement entier (#67).
            all = byCount.filter { it.stats.warStats.warsPlayed > 0 }
        )
    }

    /**
     * Contributeurs du roster pour les 3 fenêtres (keyées 0/1/2). Chaque membre : part de points
     * (÷ total membres), part de shocks (÷ total équipe) et winrate. Source unique lue aussi par
     * la section indiv « Ta contribution » (#75) → % identiques indiv ↔ équipe.
     */
    private suspend fun computeContributorsByWindow(
        wars: List<WarDetails>,
        meId: String?
    ): Map<Int, List<Contributor>> {
        val roster = dataStoreRepository.mkcTeam.firstOrNull()?.rosters
        val members = databaseRepository.getPlayers().firstOrNull()
            .orEmpty()
            // Membres du roster mkworld courant uniquement (les alliés n'ont pas de rosterId matché).
            .filter { player -> roster?.any { it.id.toString() == player.rosterId } == true }
        return windowSizes.associate { (index, lastN) ->
            index to computeContributors(wars, members, meId, lastN)
        }
    }

    /** Contributeurs sur une fenêtre : [lastN] null = all-time, sinon N dernières wars de l'équipe.
     * [wars] déjà trié chrono en amont → pas de re-tri (perf #73). */
    private suspend fun computeContributors(
        wars: List<WarDetails>,
        members: List<PlayerEntity>,
        meId: String?,
        lastN: Int?
    ): List<Contributor> {
        val windowWars = lastN?.let { wars.takeLast(it) } ?: wars
        val perPlayer = members.mapNotNull { player ->
            // `withFullStats` filtre déjà les wars jouées par `player.id`.
            windowWars.withFullStats(userId = player.id, is24p = is24p)
                .firstOrNull()
                ?.takeIf { it.warStats.warsPlayed > 0 }
                ?.let { player to it }
        }
        val pointsByPlayer = perPlayer.map { (_, stats) -> stats.warScores.sumOf { it.score } }
        if (pointsByPlayer.sum() <= 0) return listOf()
        // Plus grand reste (#99) : parts de points des membres = 100 % pile. Dénominateur shocks
        // (#69) = total équipe sur la fenêtre (les shocks des alliés forment la part implicite).
        val pointsShares = pointsByPlayer.percentShares()
        val shockShares = perPlayer
            .map { (player, _) -> windowWars.totalShocks(player.id) }
            .percentShares(windowWars.totalShocks())
        return perPlayer
            .mapIndexed { index, (player, stats) ->
                Contributor(
                    player = player,
                    pointsShare = pointsShares[index],
                    shockShare = shockShares[index],
                    winrate = stats.allTimeForm?.winrate ?: 0.0,
                    isMe = player.id == meId
                )
            }
            .sortedByDescending { it.pointsShare }
    }
}
