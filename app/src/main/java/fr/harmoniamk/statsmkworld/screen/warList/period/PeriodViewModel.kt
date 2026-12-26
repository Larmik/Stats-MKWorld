package fr.harmoniamk.statsmkworld.screen.warList.period

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.filterByKind
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.withPlayersList
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/**
 * ViewModel de « Voir par période » (#80). Filtre les wars de l'équipe (roster hôte, 12p) dont
 * le timestamp (`War.id`, epoch ms) tombe dans `[dateA, dateB]`, produit l'historique et le
 * classement des joueurs de la période. Logique mono-consommateur → dans le VM.
 * [initialKindFilter] : filtre Amicaux/Officiels hérité du pôle Wars (#103).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = PeriodViewModel.Factory::class)
class PeriodViewModel @AssistedInject constructor(
    @Assisted initialKindFilter: WarKindFilter,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(initialKindFilter: WarKindFilter): PeriodViewModel
    }

    /**
     * Agrégat par joueur sur la période : [warsPlayed] (wars jouées), [participationRate]
     * (`warsPlayed.percentOf(nb wars équipe)`, 0 % si dénominateur nul), [averageScore] (points /
     * warsPlayed, moyenne par war, #80), [shockCount] (cumul des shocks).
     */
    data class PlayerPeriodStats(
        val player: PlayerEntity,
        val warsPlayed: Int,
        val participationRate: Double,
        val averageScore: Int,
        val shockCount: Int
    )

    data class State(
        // Plage sélectionnée (epoch ms). Semée sur la saison en cours au chargement.
        val dateA: Long? = null,
        val dateB: Long? = null,
        // Wars de la plage (12p, roster hôte), triées récentes → anciennes.
        val wars: List<WarDetails> = listOf(),
        // Classement des joueurs de la période, trié par nb de wars jouées (décroissant).
        val players: List<PlayerPeriodStats> = listOf(),
        // Filtre Amicaux / Officiels (#103).
        val kindFilter: WarKindFilter = WarKindFilter()
    )

    // Sélection de plage : null tant que la saison n'est pas résolue (sème dateA/dateB une fois).
    private val _range = MutableStateFlow<Pair<Long, Long>?>(null)
    private val _kindFilter = MutableStateFlow(initialKindFilter)
    private val _state = MutableStateFlow(State(kindFilter = initialKindFilter))

    val state = combine(databaseRepository.getWars(), _range, _kindFilter, ::Triple).mapLatest { (warEntities, range, kindFilter) ->
        val multiRosterEnabled = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
        val rosterId = dataStoreRepository.mkcPlayer.firstOrNull()
            ?.rosters?.firstOrNull { it.game == "mkworld" }?.rosterID?.toString()

        // Bornes par défaut = saison en cours (borne haute plafonnée à aujourd'hui), puis
        // sélection utilisateur une fois la plage semée.
        val effectiveRange = range ?: run {
            val seasons = databaseRepository.getSeasons().firstOrNull().orEmpty()
            val currentSeason = seasons.lastOrNull { it.end == null } ?: seasons.maxByOrNull { it.number }
            val now = System.currentTimeMillis()
            // Sans saison : tout l'historique (jour de la 1ʳᵉ war).
            val start = currentSeason?.start ?: warEntities.mapNotNull { it.id.toLongOrNull() }.minOrNull() ?: now
            val end = currentSeason?.end?.coerceAtMost(now) ?: now
            (start to end).also { _range.value = it }
        }
        val (dateA, dateB) = effectiveRange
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
                .filter { it.teamOpponent.size == 1 }
                .filter { (!multiRosterEnabled && it.teamHost == rosterId) || multiRosterEnabled }
                .filter { it.id.toLongOrNull()?.let { id -> id >= start && id < end } == true }
                .map { War(it) }
                .sortedByDescending { it.id }

            // Agrégats par joueur via withPlayersList (score/shocks/présence). trackPlayed > 0 = « a
            // joué » la war. Dénominateur participation = nb wars équipe de la période.
            val teamWarsCount = periodWars.size
            val scoreSum = HashMap<String, Int>()
            val shockSum = HashMap<String, Int>()
            val warsPlayed = HashMap<String, Int>()
            val playersById = HashMap<String, PlayerEntity>()
            periodWars.forEach { war ->
                war.withPlayersList(databaseRepository, firebaseRepository, dataStoreRepository, localPlayers)
                    .filter { it.trackPlayed > 0 && it.player != null }
                    .forEach { playerScore ->
                        val player = playerScore.player!!
                        playersById[player.id] = player
                        scoreSum[player.id] = (scoreSum[player.id] ?: 0) + playerScore.score
                        shockSum[player.id] = (shockSum[player.id] ?: 0) + playerScore.shockCount
                        warsPlayed[player.id] = (warsPlayed[player.id] ?: 0) + 1
                    }
            }
            periodWars.map { WarDetails(it) } to playersById.values.map { player ->
                val played = warsPlayed[player.id] ?: 0
                PlayerPeriodStats(
                    player = player,
                    warsPlayed = played,
                    participationRate = played.percentOf(teamWarsCount),
                    averageScore = when (played) {
                        0 -> 0
                        else -> (scoreSum[player.id] ?: 0) / played
                    },
                    shockCount = shockSum[player.id] ?: 0
                )
            }.sortedByDescending { it.warsPlayed }
        }

        _state.value.copy(
            dateA = dateA,
            dateB = dateB,
            wars = warDetails,
            players = players,
            kindFilter = kindFilter
        )
    }
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _state.value)

    /** Sélection utilisateur d'une plage (dateA ≤ dateB garanti par l'appelant / borné ici). */
    fun onRangeSelected(dateA: Long, dateB: Long) {
        _range.value = minOf(dateA, dateB) to maxOf(dateA, dateB)
    }

    /** Filtre Amicaux / Officiels (#103). */
    fun onKindFilterChange(filter: WarKindFilter) {
        _kindFilter.value = filter
    }
}
