@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.stats.full

import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import fr.harmoniamk.statsmkworld.extension.forRoster
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.flopExcludingTop
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.mkcentralUrl
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.totalShocks
import fr.harmoniamk.statsmkworld.extension.withFullStats
import fr.harmoniamk.statsmkworld.extension.windowStartId
import fr.harmoniamk.statsmkworld.extension.withFullTeamStats
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.MapDetails
import fr.harmoniamk.statsmkworld.model.local.MapStats
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.screen.stats.ranking.RankingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

/**
 * ViewModel de l'écran Statistiques : porte les vues Individuelles (joueur [userId])
 * et Équipe. Réutilise `withFullStats` — rien de recalculé côté UI.
 *
 * - [userId] non-null (`statsfull` d'un membre) ⇒ écran centré sur ce joueur, [showTabs] false
 *   (rendu Individuelles seul).
 * - [userId] null ⇒ joueur courant, [showTabs] true ⇒ onglets Individuelles / Équipe.
 * - [initialKindFilter] : filtre Amicaux/Officiels hérité de l'écran parent, défaut au pôle.
 *
 * 24p désactivé : `is24p` figé à `false`.
 */
@HiltViewModel(assistedFactory = StatsFullViewModel.Factory::class)
class StatsFullViewModel @AssistedInject constructor(
    @Assisted("userId") val userId: String?,
    @Assisted val showTabs: Boolean,
    @Assisted initialKindFilter: WarKindFilter,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("userId") userId: String?,
            showTabs: Boolean,
            initialKindFilter: WarKindFilter
        ): StatsFullViewModel
    }

    /**
     * Ligne de classement du roster : joueur, part de points, part de shocks et winrate.
     * Même modèle pour « Contributeurs » et « Meilleurs baggeurs » (tri pointsShare vs shockShare).
     * [pointsShare] et [winrate] portent sur les wars jouées en entier (null sans aucune) ;
     * [shockShare] sur toutes les wars courues : ses shocks / shocks de l'équipe.
     */
    data class Contributor(
        val player: PlayerEntity,
        val pointsShare: Double?,
        val shockShare: Double,
        val winrate: Double?,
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
        // Stats (12p) par fenêtre de période : 0 = all-time, 1 = 5, 2 = 10. Le sélecteur
        // global choisit l'index. 5 / 10 : dernières wars du joueur (vues `player*`, wars
        // jouées en entier) ou de l'équipe (vues `team*`).
        val playerStatsByWindow: Map<Int, Stats> = mapOf(),
        val teamStatsByWindow: Map<Int, Stats> = mapOf(),
        // Participation du joueur par fenêtre : % de wars de l'équipe où il est présent.
        // Numérateur et dénominateur sur la même fenêtre filtrée (saison + all-time/5/10).
        val participationRateByWindow: Map<Int, Double> = mapOf(),
        // Tables Top/Bot 2→6 par fenêtre (vue équipe, userId null) : équipe ET adversaire.
        val teamMapStatsByWindow: Map<Int, MapStats> = mapOf(),
        // Contributeurs du roster sur les fenêtres du joueur (« Ta contribution »).
        val playerContributorsByWindow: Map<Int, List<Contributor>> = mapOf(),
        val playerBaggersByWindow: Map<Int, List<Contributor>> = mapOf(),
        // Contributeurs du roster par fenêtre.
        val contributorsByWindow: Map<Int, List<Contributor>> = mapOf(),
        // Tous les membres ayant couru, triés par part de SHOCKS (« Meilleurs baggeurs »).
        val baggersByWindow: Map<Int, List<Contributor>> = mapOf(),
        // Classements adversaires top3/flop3 par fenêtre, au périmètre de la vue (équipe / joueur).
        val teamOpponentsByWindow: Map<Int, OpponentPodiums> = mapOf(),
        val playerOpponentsByWindow: Map<Int, OpponentPodiums> = mapOf(),
        // Filtre saison : `selectedSeasonNumber` null = tout l'historique, défaut = saison
        // en cours. Wars filtrées sur [start, end] avant tout calcul.
        val seasons: List<SeasonEntity> = listOf(),
        val selectedSeasonNumber: Int? = null,
        // Filtre Amicaux / Officiels, appliqué avec la saison avant tout calcul.
        val kindFilter: WarKindFilter = WarKindFilter()
    )

    /** Les 6 podiums adversaires (top/flop × occurrences/winrate/score) + la liste complète ([all]). */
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

    // 24p désactivé : l'écran ne calcule que le 12p.
    private val is24p = false

    // Fenêtres du sélecteur global : (indexUI, N dernières wars) — 0 = all-time, 1 = 5,
    // 2 = 10. Source unique partagée par tout le fenêtrage du VM (cohérence entre sections).
    private val windowSizes = listOf(0 to null, 1 to 5, 2 to 10)

    private val _kindFilter = MutableStateFlow(initialKindFilter)
    val kindFilter = _kindFilter.asStateFlow()

    private val _state = MutableStateFlow(State(kindFilter = initialKindFilter))

    val state = compute()
        .mergedStateIn(viewModelScope, _state)

    /** Sélection de saison (`number` null = tout l'historique). Pose `loading` sur le state
     * courant pour afficher le loader sans vider le header pendant le compute off-main. */
    fun onSeasonSelected(number: Int?) {
        val filter = SeasonFilter.of(number)
        // Saison inchangée : la source n'émet pas, `loading` resterait bloqué.
        if (filter == seasonRepository.seasonFilter.value) return
        _state.value = _state.value.copy(loading = true)
        seasonRepository.select(filter)
    }

    /** Filtre Amicaux / Officiels : même chargement que la saison. */
    fun onKindFilterChange(filter: WarKindFilter) {
        if (filter == _kindFilter.value) return
        _state.value = _state.value.copy(loading = true, kindFilter = filter)
        _kindFilter.value = filter
    }

    /** Sources légères combinées avant le calcul (`mapLatest` annule un calcul devenu obsolète). */
    private data class Sources(
        val warEntities: List<WarEntity>,
        val seasonFilter: SeasonFilter,
        val seasons: List<SeasonEntity>,
        val kindFilter: WarKindFilter
    )

    private fun compute() = combine(databaseRepository.getWars(), seasonRepository.seasonFilter, databaseRepository.getSeasons(), _kindFilter, ::Sources)
        .mapLatest { (warEntities, seasonFilter, seasons, kindFilter) ->
            // Saisons observées en Flow. Résolution de la saison effective (défaut = en cours).
            val activeSeason = seasonFilter.resolve(seasons)
            // Filtres saison (sur war.id) et Amicaux/Officiels appliqués avant tout calcul.
            val filteredWars = warEntities.filterBySeason(activeSeason).filterByKind(kindFilter)
            computeState(filteredWars, seasons, activeSeason?.number)
                .copy(kindFilter = kindFilter)
        }

    // Agrégats CPU-lourds déportés sur `Dispatchers.Default` via `withContext` — pas `flowOn`
    // qui déplacerait aussi les lectures de sources, faites ici avant le calcul. `seasons`/
    // `activeSeasonNumber` résolus sur le collecteur, toujours reportés dans le State.
    private suspend fun computeState(
        warEntities: List<WarEntity>,
        seasons: List<SeasonEntity>,
        activeSeasonNumber: Int?
    ): State {
        val currentPlayer = dataStoreRepository.mkcPlayer.firstOrNull()
        val targetUserId = userId ?: currentPlayer?.id?.toString()
        val team = dataStoreRepository.mkcTeam.firstOrNull()
        val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
        val rosterId = currentPlayer?.mkWorldRoster()?.rosterID?.toString()
        val playerName = targetUserId
            ?.let { databaseRepository.getPlayer(it).firstOrNull()?.name }
        // Équipes adverses et membres invariants au fenêtrage : lus une seule fois.
        val opponentTeams = databaseRepository.getTeams().firstOrNull().orEmpty()
        val members = databaseRepository.getPlayers().firstOrNull()
            .orEmpty()
            .filterNot { it.isAlly }

        return withContext(Dispatchers.Default) {
            // Wars 12p de l'équipe (host = notre roster, sauf multi-roster qui prend tout).
            val teamWarsMode = warEntities
                .forRoster(rosterId, multiRosterEnabled)
                .filter { !it.is24p }
                .map { WarDetails(War(it)) }

            val teamName = team?.name
            // Avatar joueur résoluble seulement pour le joueur courant (userSettings.avatar en
            // DataStore) ; pour un autre joueur (statsfull), fallback initiales.
            val isCurrentPlayer = userId == null || userId == currentPlayer?.id?.toString()
            val playerLogo = currentPlayer?.userSettings?.avatar
                ?.takeIf { isCurrentPlayer }
                ?.mkcentralUrl
            val teamLogo = team?.logo?.mkcentralUrl

            // Wars de l'équipe triées chrono (war.id = timestamp) : base des fenêtres équipe et joueur.
            val chronologicalWars = teamWarsMode.sortedBy { it.war.id }

            // Wars comptées au bilan du joueur, base de ses fenêtres 5 / 10.
            val playerWars = chronologicalWars.filter { it.war.playedWholeWar(targetUserId) }

            // Chaque section déclinée sur les 3 fenêtres (0/1/2), keyée par index.
            val playerStatsByWindow = mutableMapOf<Int, Stats>()
            val teamStatsByWindow = mutableMapOf<Int, Stats>()
            val teamMapStatsByWindow = mutableMapOf<Int, MapStats>()
            val teamOpponentsByWindow = mutableMapOf<Int, OpponentPodiums>()
            val playerOpponentsByWindow = mutableMapOf<Int, OpponentPodiums>()
            // Participation : wars avec au moins une course du joueur / wars d'équipe de sa fenêtre (0 % si aucune,
            // garde de `percentOf`). Calcul dans le VM (mono-consommateur).
            val participationRateByWindow = mutableMapOf<Int, Double>()
            val contributorsByWindow = mutableMapOf<Int, List<Contributor>>()
            val playerContributorsByWindow = mutableMapOf<Int, List<Contributor>>()
            windowSizes.forEach { (index, lastN) ->
                // Depuis la N-ième dernière war entière du joueur : les wars partielles de
                // l'intervalle restent comptées dans ses stats de course.
                val firstPlayerWarId = playerWars.windowStartId(lastN)
                val playerWindowWars = firstPlayerWarId
                    ?.let { first -> chronologicalWars.dropWhile { it.war.id < first } }
                    ?: chronologicalWars
                val windowWars = lastN?.let { chronologicalWars.takeLast(it) } ?: chronologicalWars
                participationRateByWindow[index] = playerWindowWars
                    .count { it.war.playedAnyTrack(targetUserId) }
                    .percentOf(playerWindowWars.size)
                playerStatsByWindow[index] = playerWindowWars.withFullStats(userId = targetUserId, is24p = is24p)
                teamStatsByWindow[index] = windowWars.withFullStats(is24p = is24p)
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
                playerOpponentsByWindow[index] = computeOpponentRankings(playerWindowWars, opponentTeams, userId = targetUserId)
                contributorsByWindow[index] = computeContributors(windowWars, members, targetUserId)
                playerContributorsByWindow[index] = lastN
                    ?.let { computeContributors(playerWindowWars, members, targetUserId) }
                    ?: contributorsByWindow.getValue(index)
            }

            // Meilleurs baggeurs : toutes les lignes, triées par part de SHOCKS.
            val baggersByWindow = contributorsByWindow.mapValues { (_, contributors) ->
                contributors.sortedByDescending { it.shockShare }
            }
            // « Ta contribution » lit la ligne `isMe` de ces deux classements, sur les fenêtres du joueur.
            val playerBaggersByWindow = playerContributorsByWindow.mapValues { (_, contributors) ->
                contributors.sortedByDescending { it.shockShare }
            }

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
                contributorsByWindow = contributorsByWindow.wholeWarRows(),
                playerContributorsByWindow = playerContributorsByWindow.wholeWarRows(),
                baggersByWindow = baggersByWindow,
                playerBaggersByWindow = playerBaggersByWindow,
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
     * top (`flopExcludingTop`). Réutilise `withFullTeamStats`.
     */
    private suspend fun computeOpponentRankings(
        wars: List<WarDetails>,
        opponentTeams: List<TeamEntity>,
        userId: String?
    ): OpponentPodiums {
        if (wars.isEmpty()) return OpponentPodiums()
        val all = opponentTeams
            .withFullTeamStats(wars = wars, unknownName = databaseRepository.unknownTeamName, userId = userId, is24p = is24p)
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
            // Liste complète des adversaires affrontés, pour le classement entier.
            all = byCount.filter { it.stats.warStats.warsPlayed > 0 }
        )
    }

    /**
     * Membres ayant couru sur les wars d'une fenêtre : part de points, part de shocks et winrate.
     */
    private suspend fun computeContributors(
        windowWars: List<WarDetails>,
        members: List<PlayerEntity>,
        meId: String?
    ): List<Contributor> {
        // Parts du joueur dans SES wars : points sur ses wars entières, éclairs sur toutes celles
        // qu'il a courues, chacun ÷ total équipe sur les mêmes wars (pas de somme à 100 %).
        return members.mapNotNull { player ->
            val playerWars = windowWars.filter { it.war.playedAnyTrack(player.id) }
            if (playerWars.isEmpty()) return@mapNotNull null
            // `withFullStats` filtre déjà les wars jouées en entier par `player.id`.
            val stats = playerWars.withFullStats(userId = player.id, is24p = is24p)
                .takeIf { it.warStats.warsPlayed > 0 }
            val wholeWars = playerWars.filter { it.war.playedWholeWar(player.id) }
            Contributor(
                player = player,
                pointsShare = stats?.let { s -> s.warScores.sumOf { it.score }.percentOf(wholeWars.sumOf { it.scoreHost }) },
                shockShare = playerWars.totalShocks(player.id).percentOf(playerWars.totalShocks()),
                winrate = stats?.allTimeForm?.winrate,
                isMe = player.id == meId
            )
        }
            .sortedByDescending { it.pointsShare }
    }

    /** « Contributeurs » : seuls les membres ayant une war jouée en entier. */
    private fun Map<Int, List<Contributor>>.wholeWarRows() =
        mapValues { (_, rows) -> rows.filter { it.pointsShare != null } }
}
