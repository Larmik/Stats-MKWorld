@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.warList

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.filterBySeason
import fr.harmoniamk.statsmkworld.extension.forRoster
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.screen.Routes
import fr.harmoniamk.statsmkworld.usecase.CurrentRoleUseCaseInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date

/**
 * ViewModel de l'historique des wars. [userId] `null`/`Routes.ME_ID` ⇒ toutes les wars de l'équipe
 * (filtre roster hôte) ; [userId] renseigné ⇒ wars où CE joueur a joué. La war en cours
 * n'apparaît pas (écrite dans Room seulement à la validation) ; `State.currentWar` (listener
 * temps réel) ne sert qu'au gating du bouton « Créer une war ». [initialKindFilter] : filtre
 * Amicaux/Officiels hérité de l'écran parent, défaut au pôle.
 */
@HiltViewModel(assistedFactory = WarListViewModel.Factory::class)
class WarListViewModel @AssistedInject constructor(
    @Assisted val userId: String?,
    @Assisted initialKindFilter: WarKindFilter,
    firebaseRepository: FirebaseRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val currentRoleUseCase: CurrentRoleUseCaseInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(userId: String?, initialKindFilter: WarKindFilter): WarListViewModel
    }

    data class State(
        // Historique groupé par mois (sticky headers) — TOUS les modes (12j ET 24j).
        val wars: List<Pair<String, List<WarDetails>>> = listOf(),
        // War en cours : masque le bouton « Nouvelle war ».
        val currentWar: War? = null,
        // Nom du joueur filtré (sous-titre « wars de … ») ; null = pas de filtre joueur.
        val playerName: String? = null,
        // Filtre par saison : liste + sélection (null = tout, défaut = saison en cours).
        val seasons: List<SeasonEntity> = listOf(),
        val selectedSeasonNumber: Int? = null,
        // Filtre Amicaux / Officiels.
        val kindFilter: WarKindFilter = WarKindFilter(),
        // Admin/Leader seulement : affiche le « + » de création de war.
        val canCreateWar: Boolean = false,
        // L'état vide attend le premier calcul.
        val isLoaded: Boolean = false
    )

    private val currentRosterId = dataStoreRepository.mkcPlayer
        .filterNotNull()
        // Sans roster mkworld : `null`, ni war en cours ni création.
        .map { it.mkWorldRoster()?.rosterID?.toString() }

    private val _kindFilter = MutableStateFlow(initialKindFilter)
    val kindFilter = _kindFilter.asStateFlow()

    // Dernières valeurs connues : amorces à la reprise de collecte, le « + » reste affiché.
    private var lastCurrentWar: Pair<String?, War?>? = null
    private var lastIsAdmin = false

    // Partagé une seule fois pour le VM ; valeur associée à son roster (pas de rejeu d'un autre).
    private val sharedCurrentWar = currentRosterId
        .distinctUntilChanged()
        .flatMapLatest { rosterId ->
            (rosterId?.let { firebaseRepository.listenToCurrentWar(it) } ?: emptyFlow())
                // Lecture refusée : la dernière valeur reste.
                .catch {}
                .map { rosterId to it }
        }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /** Sources légères combinées avant le calcul (`mapLatest` annule un calcul devenu obsolète). */
    private data class Sources(
        val wars: List<WarEntity>,
        // `false` tant que le listener n'a rien émis (hors ligne à froid : jamais).
        val currentWar: Pair<Boolean, War?>,
        val seasonFilter: SeasonFilter,
        val seasons: List<SeasonEntity>,
        val kindFilter: WarKindFilter
    )

    val state = currentRosterId
        // `listenToCurrentWar` alimente `State.currentWar` (gating du bouton), pas le filtrage.
        .flatMapLatest { rosterId ->
            // Un seul écouteur RTDB, partagé par la war en cours et la lecture du rôle.
            val currentWarFlow = sharedCurrentWar
                .filter { it.first == rosterId }
                .map { it.second }
            val history = combine(
                databaseRepository.getWars(),
                // Amorce : l'historique Room s'affiche sans attendre le réseau.
                currentWarFlow
                    .map {
                        lastCurrentWar = rosterId to it
                        true to it
                    }
                    .onStart { emit(lastCurrentWar?.takeIf { it.first == rosterId }?.let { true to it.second } ?: (false to null)) },
                seasonRepository.seasonFilter,
                databaseRepository.getSeasons(),
                _kindFilter,
                ::Sources
            ).mapLatest { (wars, currentWarState, seasonFilter, seasons, kindFilter) ->
                val (currentWarKnown, currentWar) = currentWarState
                val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
                // Routes.ME_ID/null = joueur courant ; sinon le joueur passé (filtre de participation).
                val currentPlayerId = dataStoreRepository.mkcPlayer.firstOrNull()?.id?.toString()
                val targetUserId = userId?.takeIf { it != Routes.ME_ID } ?: currentPlayerId
                val filterByPlayer = userId != null
                val playerName = targetUserId
                    ?.takeIf { filterByPlayer }
                    ?.let { databaseRepository.getPlayer(it).firstOrNull()?.name?.displayName }
                // Saisons observées en Flow réactif ; résolution de la saison effective
                // (défaut = saison en cours ; null = tout).
                val activeSeason = seasonFilter.resolve(seasons)
                // Filtres saison + Amicaux/Officiels + roster hôte + par joueur si
                // demandé, tous modes 12/24.
                // Seul ce mapping/groupage CPU est déporté sur `Dispatchers.Default` (withContext,
                // pas flowOn) ; lectures de sources et `seasons` sur le collecteur.
                val (details, grouped) = withContext(Dispatchers.Default) {
                    val details = wars
                        .filterBySeason(activeSeason)
                        .filterByKind(kindFilter)
                        .forRoster(rosterId, multiRosterEnabled)
                        .filter { !filterByPlayer || it.playedWholeWar(targetUserId) }
                        .map { War(it) }
                        .map { WarDetails(it) }
                        .sortedByDescending { it.war.id }
                    val grouped = details
                        .groupBy { war ->
                            val calendar = Calendar.getInstance().apply { timeInMillis = war.war.id }
                            val month = calendar.get(Calendar.MONTH)
                            val year = calendar.get(Calendar.YEAR)
                            month.toString() + year.toString()
                        }.mapNotNull {
                            it.value.firstOrNull()?.war?.id?.let { id ->
                                val date = Date(id)
                                Pair(date.displayedString("MMMM yyyy"), it.value)
                            }
                        }
                    details to grouped
                }
                State(
                    wars = grouped,
                    currentWar = currentWar,
                    playerName = playerName,
                    seasons = seasons,
                    selectedSeasonNumber = activeSeason?.number,
                    kindFilter = kindFilter,
                    // Pas de « + » tant que la war en cours est inconnue.
                    canCreateWar = currentWarKnown,
                    isLoaded = true
                )
            }
            // Rôle lu à part (RTDB, jusqu'à 10 s) : il ne retarde que le « + ».
            // Relu à chaque émission du listener ; lecture en échec (`null`) retentée, la RTDB
            // ne réémettant pas une valeur inchangée au retour du réseau.
            val isAdmin = currentWarFlow
                .mapLatest {
                    var role = currentRoleUseCase.currentRoleOrNull()
                    while (role == null) {
                        delay(5_000)
                        role = currentRoleUseCase.currentRoleOrNull()
                    }
                    role >= Role.ADMIN
                }
                .onEach { lastIsAdmin = it }
                .onStart { emit(lastIsAdmin) }
            combine(history, isAdmin) { state, admin -> state.copy(canCreateWar = state.canCreateWar && admin) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State(kindFilter = initialKindFilter))

    /** Sélection de saison depuis l'UI : `number` null = tout l'historique. */
    fun onSeasonSelected(number: Int?) {
        seasonRepository.select(SeasonFilter.of(number))
    }

    /** Filtre Amicaux / Officiels. */
    fun onKindFilterChange(filter: WarKindFilter) {
        _kindFilter.value = filter
    }

}
