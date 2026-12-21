package fr.harmoniamk.statsmkworld.screen.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.extension.safeSubList
import fr.harmoniamk.statsmkworld.extension.withFullStats
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val dataStoreRepository: DataStoreRepositoryInterface,
    firebaseRepository: FirebaseRepositoryInterface,
    databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface
) : ViewModel() {

    data class State(
        // true au 1er chargement ET au changement de saison (#73), pour un ressenti immédiat
        // pendant le compute off-main ; le compute émet ensuite `loading = false`.
        val loading: Boolean = true,
        val teamName: String? = null,
        val teamLogo: String? = null,
        val teamColor: Long? = null,
        val playerName: String? = null,
        val playerLogo: String? = null,
        val currentWar: War? = null,
        // Deux vues de stats 12p calculées d'emblée ; le segmenté Moi/Équipe choisit sans recalcul.
        val playerStats: Stats? = null,
        val teamStats: Stats? = null,
        // 3 dernières wars 12p, vues Équipe et Moi (participation du joueur, #98).
        val teamRecentResults: List<WarDetails> = listOf(),
        val playerRecentResults: List<WarDetails> = listOf(),
        // Filtre par saison (#70) : liste + sélection (null = tout, défaut = saison en cours).
        val seasons: List<SeasonEntity> = listOf(),
        val selectedSeasonNumber: Int? = null,
        // Filtre Amicaux / Officiels (#103), non mémorisé (écran racine → défaut).
        val kindFilter: WarKindFilter = WarKindFilter()
    )

    private val _kindFilter = MutableStateFlow(WarKindFilter())

    private val _state = MutableStateFlow(State())

    /** Sources légères combinées avant le calcul (`mapLatest` annule un calcul devenu obsolète). */
    private data class Sources(
        val player: MKCPlayer,
        val seasonFilter: SeasonFilter,
        val seasons: List<SeasonEntity>,
        val kindFilter: WarKindFilter,
        val wars: List<WarEntity>,
        val team: MKCTeam,
        val currentWar: War?
    )

    // War live en source du `combine` (comme WarListViewModel) : source unique de
    // `State.currentWar`, pas de one-shot concurrent écrasé via le `mergeWith` non ordonné.
    val state = dataStoreRepository.mkcPlayer
        .mapNotNull { it.rosters?.firstOrNull { roster -> roster.game == "mkworld" }?.rosterID?.toString() }
        .flatMapLatest { rosterId ->
            combine(
                dataStoreRepository.mkcPlayer,
                combine(seasonRepository.seasonFilter, _kindFilter, ::Pair),
                databaseRepository.getSeasons(),
                combine(databaseRepository.getWars(), dataStoreRepository.mkcTeam, ::Pair),
                firebaseRepository.listenToCurrentWar(rosterId)
                    .onEach { firebaseRepository.restoreCurrentWarIfHost(it) }
                    // Hors ligne le listener peut ne jamais émettre : sans amorce, l'Accueil reste en loader.
                    .onStart { emit(null) }
            ) { player, (seasonFilter, kindFilter), seasons, (wars, team), currentWar ->
                Sources(player, seasonFilter, seasons, kindFilter, wars, team, currentWar)
            }
        }
        .mapLatest { (player, seasonFilter, seasons, kindFilter, allWars, team, currentWar) ->
            val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
            val rosterId = player.rosters?.firstOrNull { it.game == "mkworld" }?.rosterID?.toString()
            run {
                // Saisons observées en Flow réactif (#73) ; résolution de la saison effective
                // (défaut = saison en cours ; null = tout l'historique).
                val activeSeason = seasonFilter.resolve(seasons)
                // Toute la partie CPU-lourde (construction de `wars`, `withFullStats`,
                // résultats récents) déportée sur `Dispatchers.Default` via `withContext` (pas
                // `flowOn`, #73) ; métadonnées et `seasons` restent sur le collecteur.
                // Le bloc renvoie un `State` partiel (stats + résultats récents) complété ensuite.
                val computed = withContext(Dispatchers.Default) {
                    // Dashboard 12p uniquement, filtres saison (#70) et Amicaux/Officiels (#103) en premier.
                    val wars = allWars
                        .filterBySeason(activeSeason)
                        .filterByKind(kindFilter)
                        .filter { (!multiRosterEnabled && it.teamHost == rosterId) || multiRosterEnabled }
                        .map { War(it) }
                        .map { WarDetails(it) }
                        .filter { it.war.teamOpponent.size == 1 }
                        .sortedByDescending { it.war.id }
                    // Vues équipe (userId = null) et joueur calculées d'emblée sur les wars de la saison.
                    State(
                        teamStats = wars.takeIf { it.isNotEmpty() }
                            ?.withFullStats(is24p = false)
                            ?.firstOrNull(),
                        playerStats = wars.takeIf { it.isNotEmpty() }
                            ?.withFullStats(userId = player.id.toString(), is24p = false)
                            ?.firstOrNull(),
                        teamRecentResults = wars.safeSubList(0, 3),
                        // Vue Moi (#98) : même critère de participation que `playerStats` (`playedWholeWar`).
                        playerRecentResults = wars
                            .filter { it.war.playedWholeWar(player.id.toString()) }
                            .safeSubList(0, 3)
                    )
                }

                computed.copy(
                    loading = false,
                    teamName = team.name,
                    teamLogo = team.logo?.takeIf { it.isNotEmpty() }?.let { "https://mkcentral.com$it" },
                    teamColor = team.color.takeIf { it != 0L },
                    playerName = player.name,
                    playerLogo = player.userSettings?.avatar?.takeIf { it.isNotEmpty() }?.let { "https://mkcentral.com$it" },
                    currentWar = currentWar,
                    seasons = seasons,
                    selectedSeasonNumber = activeSeason?.number,
                    kindFilter = kindFilter
                )
            }
        }
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State())

    /** Sélection de saison (null = tout l'historique). Pose `loading` immédiatement (#73) ; le
     * `combine` émet ensuite `loading = false`. */
    fun onSeasonSelected(number: Int?) {
        _state.value = _state.value.copy(loading = true)
        seasonRepository.select(SeasonFilter.of(number))
    }

    /** Filtre Amicaux / Officiels (#103) : même chargement que la saison. */
    fun onKindFilterChange(filter: WarKindFilter) {
        _state.value = state.value.copy(loading = true, kindFilter = filter)
        _kindFilter.value = filter
    }
}
