@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.warList.period

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.forRoster
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/**
 * ViewModel de « Voir par période ». Filtre les wars de l'équipe (roster hôte, 12p) dont
 * le timestamp (`War.id`, epoch ms) tombe dans `[dateA, dateB]`, produit l'historique et le
 * classement des joueurs de la période. Logique mono-consommateur → dans le VM.
 * [initialKindFilter] : filtre Amicaux/Officiels hérité du pôle Wars.
 */
@HiltViewModel(assistedFactory = PeriodViewModel.Factory::class)
class PeriodViewModel @AssistedInject constructor(
    @Assisted initialKindFilter: WarKindFilter,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val warPlayersUseCase: WarPlayersUseCaseInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(initialKindFilter: WarKindFilter): PeriodViewModel
    }

    /**
     * Agrégat par joueur sur la période : [warsPlayed] (wars jouées en entier), [participationRate]
     * (% de wars équipe avec au moins une course courue), [averageScore] (points / warsPlayed, moyenne par
     * war), [shockCount] (cumul des shocks, wars partielles comprises).
     */
    data class PlayerPeriodStats(
        val playerId: String,
        // null : joueur absent de Room.
        val player: PlayerEntity?,
        val warsPlayed: Int,
        val participationRate: Double,
        val averageScore: Double,
        val shockCount: Int
    )

    data class State(
        // Plage sélectionnée (epoch ms). Semée sur la dernière saison commencée.
        val dateA: Long? = null,
        val dateB: Long? = null,
        // Wars de la plage (12p, roster hôte), triées récentes → anciennes.
        val wars: List<WarDetails> = listOf(),
        // Classement des joueurs de la période, trié par nb de wars jouées (décroissant).
        val players: List<PlayerPeriodStats> = listOf(),
        // Filtre Amicaux / Officiels.
        val kindFilter: WarKindFilter = WarKindFilter(),
        // L'état vide attend le premier calcul.
        val isLoaded: Boolean = false
    )

    // Sélection de plage : null tant que la saison n'est pas résolue (sème dateA/dateB une fois).
    private val _range = MutableStateFlow<Pair<Long, Long>?>(null)
    private val _kindFilter = MutableStateFlow(initialKindFilter)

    val state = combine(databaseRepository.getWars(), _range.filterNotNull(), _kindFilter, ::Triple).mapLatest { (warEntities, range, kindFilter) ->
        val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
        val rosterId = dataStoreRepository.mkcPlayer.firstOrNull()
            ?.mkWorldRoster()?.rosterID?.toString()

        val (dateA, dateB) = range
        // Jours entiers en heure locale : de minuit du jour « Du » à minuit du lendemain du jour « Au » (exclu).
        val zone = ZoneId.systemDefault()
        val start = Instant.ofEpochMilli(dateA).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
        val end = Instant.ofEpochMilli(dateB).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        // Liste des joueurs lue une fois pour toutes les wars de la période.
        val localPlayers = databaseRepository.getPlayers().firstOrNull()

        // Calcul CPU (construction des `War`/`WarDetails`, agrégats joueurs) hors thread UI.
        val (warDetails, players) = withContext(Dispatchers.Default) {
            // Amicaux/Officiels + 12p only + roster hôte + plage de jours locaux (sur le `war.id` brut, epoch ms).
            val periodWars = warEntities
                .filterByKind(kindFilter)
                .filter { !it.is24p }
                .forRoster(rosterId, multiRosterEnabled)
                .filter { it.id.toLongOrNull()?.let { id -> id >= start && id < end } == true }
                .map { War(it) }
                .sortedByDescending { it.id }

            // Agrégats par joueur via withPlayersList. Comme les stats : points et wars jouées ne
            // comptent que les wars jouées en entier. Participation : au moins une course, sur les wars équipe.
            val teamWarsCount = periodWars.size
            val scoreSum = HashMap<String, Int>()
            val shockSum = HashMap<String, Int>()
            val warsPlayed = HashMap<String, Int>()
            val warsJoined = HashMap<String, Int>()
            val playersById = HashMap<String, PlayerEntity>()
            periodWars.forEach { war ->
                warPlayersUseCase.withPlayersList(war, localPlayers)
                    .filter { it.trackPlayed > 0 }
                    .forEach { playerScore ->
                        val id = playerScore.playerId
                        playerScore.player?.let { playersById[id] = it }
                        shockSum[id] = (shockSum[id] ?: 0) + playerScore.shockCount
                        warsJoined[id] = (warsJoined[id] ?: 0) + 1
                        if (war.playedWholeWar(id)) {
                            scoreSum[id] = (scoreSum[id] ?: 0) + playerScore.score
                            warsPlayed[id] = (warsPlayed[id] ?: 0) + 1
                        }
                    }
            }
            periodWars.map { WarDetails(it) } to warsPlayed.map { (id, played) ->
                PlayerPeriodStats(
                    playerId = id,
                    player = playersById[id],
                    warsPlayed = played,
                    participationRate = (warsJoined[id] ?: 0).percentOf(teamWarsCount),
                    // `played` ≥ 1 : seuls les joueurs avec une war entière sont listés.
                    averageScore = (scoreSum[id] ?: 0).toDouble() / played,
                    shockCount = shockSum[id] ?: 0
                )
            }.sortedByDescending { it.warsPlayed }
        }

        State(
            dateA = dateA,
            dateB = dateB,
            wars = warDetails,
            players = players,
            kindFilter = kindFilter,
            isLoaded = true
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State(kindFilter = initialKindFilter))

    // Bornes par défaut = dernière saison commencée (borne haute plafonnée à aujourd'hui), semées
    // une seule fois ; une sélection utilisateur antérieure est conservée.
    init {
        viewModelScope.launch {
            val warEntities = databaseRepository.getWars().first()
            val seasons = databaseRepository.getSeasons().firstOrNull().orEmpty()
            val now = System.currentTimeMillis()
            // Une saison ouverte le jour même ne débute que le lendemain : on garde la précédente.
            val currentSeason = seasons.filter { it.start <= now }.maxByOrNull { it.number }
            // Sans saison : tout l'historique (jour de la 1ʳᵉ war).
            val start = currentSeason?.start ?: warEntities.mapNotNull { it.id.toLongOrNull() }.minOrNull() ?: now
            val end = currentSeason?.end?.coerceAtMost(now) ?: now
            _range.compareAndSet(null, start to end)
        }
    }

    /** Sélection utilisateur d'une plage (dateA ≤ dateB garanti par l'appelant / borné ici). */
    fun onRangeSelected(dateA: Long, dateB: Long) {
        _range.value = minOf(dateA, dateB) to maxOf(dateA, dateB)
    }

    /** Filtre Amicaux / Officiels. */
    fun onKindFilterChange(filter: WarKindFilter) {
        _kindFilter.value = filter
    }
}
