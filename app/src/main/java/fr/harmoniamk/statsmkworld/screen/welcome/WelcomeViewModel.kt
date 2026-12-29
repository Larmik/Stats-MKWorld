@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.forRoster
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.statsName
import fr.harmoniamk.statsmkworld.extension.withFullStats
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface
) : ViewModel() {

    data class State(
        // true au 1er chargement ET au changement de saison, pour un ressenti immédiat
        // pendant le compute off-main ; le compute émet ensuite `loading = false`.
        val loading: Boolean = true,
        val teamName: String? = null,
        val teamColor: Long? = null,
        val playerName: String? = null,
        val playerLogo: String? = null,
        val currentWar: War? = null,
        // Deux vues de stats 12p calculées d'emblée ; le segmenté Moi/Équipe choisit sans recalcul.
        val playerStats: Stats? = null,
        val teamStats: Stats? = null,
        // 3 dernières wars 12p, vues Équipe et Moi (participation du joueur).
        val teamRecentResults: List<WarDetails> = listOf(),
        // Au moins une war, toutes saisons et tous filtres confondus.
        val teamHasWars: Boolean = false,
        // Roster mkworld du joueur : choisit le message de bienvenue.
        val hasRoster: Boolean = true,
        val playerRecentResults: List<WarDetails> = listOf(),
        // Filtre par saison : liste + sélection (null = tout, défaut = saison en cours).
        val seasons: List<SeasonEntity> = listOf(),
        val selectedSeasonNumber: Int? = null,
        // Filtre Amicaux / Officiels, non mémorisé (écran racine → défaut).
        val kindFilter: WarKindFilter = WarKindFilter()
    )

    private val _kindFilter = MutableStateFlow(WarKindFilter())
    val kindFilter = _kindFilter.asStateFlow()

    private val _state = MutableStateFlow(State())

    /** Sources légères combinées avant le calcul (`mapLatest` annule un calcul devenu obsolète) ;
     * la war en cours, dont les stats ne dépendent pas, est ajoutée après. */
    private data class Sources(
        val player: MKCPlayer,
        val seasonFilter: SeasonFilter,
        val seasons: List<SeasonEntity>,
        val kindFilter: WarKindFilter,
        val wars: List<WarEntity>,
        val team: MKCTeam?
    )

    // War en cours : source unique de `State.currentWar`.
    val state = dataStoreRepository.mkcPlayer
        .filterNotNull()
        // Sans roster mkworld : `null`, l'Accueil se charge sans war en cours.
        .map { it.mkWorldRoster()?.rosterID?.toString() }
        // Un changement du joueur à roster égal ne relance pas les écouteurs.
        .distinctUntilChanged()
        .flatMapLatest { rosterId ->
            val stats = combine(
                dataStoreRepository.mkcPlayer.filterNotNull(),
                combine(seasonRepository.seasonFilter, _kindFilter, ::Pair),
                databaseRepository.getSeasons(),
                combine(databaseRepository.getWars(), dataStoreRepository.mkcTeam, ::Pair)
            ) { player, (seasonFilter, kindFilter), seasons, (wars, team) ->
                Sources(player, seasonFilter, seasons, kindFilter, wars, team)
            }
            .mapLatest { (player, seasonFilter, seasons, kindFilter, allWars, team) ->
                val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
                val rosterId = player.mkWorldRoster()?.rosterID?.toString()
                // Saisons observées en Flow réactif ; résolution de la saison effective
                // (défaut = saison en cours ; null = tout l'historique).
                val activeSeason = seasonFilter.resolve(seasons)
                // Toute la partie CPU-lourde (construction de `wars`, `withFullStats`,
                // résultats récents) déportée sur `Dispatchers.Default` via `withContext` (pas
                // `flowOn`) ; métadonnées et `seasons` restent sur le collecteur.
                // Le bloc renvoie un `State` partiel (stats + résultats récents) complété ensuite.
                val computed = withContext(Dispatchers.Default) {
                    // Dashboard 12p uniquement, filtres saison et Amicaux/Officiels en premier.
                    val wars = allWars
                        .filterBySeason(activeSeason)
                        .filterByKind(kindFilter)
                        .forRoster(rosterId, multiRosterEnabled)
                        .map { War(it) }
                        .map { WarDetails(it) }
                        .filter { !it.war.is24p }
                        .sortedByDescending { it.war.id }
                    // Vues équipe (userId = null) et joueur calculées d'emblée sur les wars de la saison.
                    State(
                        teamStats = wars.takeIf { it.isNotEmpty() }
                            ?.withFullStats(is24p = false),
                        playerStats = wars.takeIf { it.isNotEmpty() }
                            ?.withFullStats(userId = player.id.toString(), is24p = false),
                        teamRecentResults = wars.take(3),
                        // Vue Moi : même critère de participation que `playerStats` (`playedWholeWar`).
                        playerRecentResults = wars
                            .filter { it.war.playedWholeWar(player.id.toString()) }
                            .take(3)
                    )
                }

                computed.copy(
                    loading = false,
                    hasRoster = rosterId != null,
                    teamHasWars = allWars.forRoster(rosterId, multiRosterEnabled).isNotEmpty(),
                    teamName = team.statsName(rosterId, multiRosterEnabled),
                    teamColor = team?.color?.takeIf { it != 0L },
                    playerName = player.name,
                    playerLogo = player.userSettings?.avatar,
                    seasons = seasons,
                    selectedSeasonNumber = activeSeason?.number,
                    kindFilter = kindFilter
                )
            }
            val currentWar = (rosterId?.let { firebaseRepository.listenToCurrentWar(it) } ?: flowOf(null))
                // Lecture refusée : la dernière valeur reste.
                .catch {}
                .onEach { war -> rosterId?.let { syncLocalWar(it, war) } }
                // Hors ligne le listener peut ne jamais émettre : sans amorce, l'Accueil reste en loader.
                // Amorce = war déjà affichée, pour que la bannière ne clignote pas à la reprise.
                .onStart { emit(_state.value.currentWar?.takeIf { it.teamHost == rosterId }) }
            combine(stats, currentWar) { computed, war -> computed.copy(currentWar = war) }
        }
        .mergedStateIn(viewModelScope, _state)

    /** Écriture hors de la chaîne `state` ; un échec est tracé. */
    private fun syncLocalWar(teamId: String, war: War?) {
        viewModelScope.launch {
            runCatching { firebaseRepository.syncLocalWar(teamId, war) }
                .onFailure {
                    if (it is CancellationException) throw it
                    FirebaseCrashlytics.getInstance().recordException(it)
                }
        }
    }

    /** Sélection de saison (null = tout l'historique). Pose `loading` immédiatement ; le
     * `combine` émet ensuite `loading = false`. */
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
}
