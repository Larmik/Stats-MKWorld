package fr.harmoniamk.statsmkworld.screen.editTrack

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.normalized
import fr.harmoniamk.statsmkworld.extension.withTracks
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.Shock
import fr.harmoniamk.statsmkworld.model.local.Maps
import fr.harmoniamk.statsmkworld.model.local.PlayerPosition
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel(assistedFactory = EditTrackViewModel.Factory::class)
class EditTrackViewModel @AssistedInject constructor(
    @Assisted val details: WarTrackDetails?,
    @Assisted val is24p: Boolean,
    @ApplicationContext private val context: Context,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(details: WarTrackDetails?, is24p: Boolean): EditTrackViewModel
    }

    data class State(
        val mapList: List<Maps> = Maps.entries,
        val mapSelected: List<Maps>? = null,
        val selectedPositions: List<PlayerPosition> = listOf(),
        val buttonEnabled: Boolean = false,
        val shocks: Map<String, Int> = mapOf(),
        val is24p: Boolean = false
    ) {
        val maxPosition: Int get() = if (is24p) ScoringConstants.PLAYERS_24P else ScoringConstants.PLAYERS_12P

        val positionsAllDistinct: Boolean
            get() = selectedPositions.map { it.position.position }.let { it.size == it.toSet().size }
    }

    private val _state = MutableStateFlow(State())
    // Vrai dès qu'une édition a eu lieu : « Confirmer » n'a de sens qu'après une modification.
    private var edited = false
    // Un seul envoi par écran.
    private var isValidating = false

    // Conflaté : le retour n'est pas perdu si l'activité est recréée pendant l'écriture.
    private val _backToCurrent = Channel<Unit>(Channel.CONFLATED)
    val backToCurrent = _backToCurrent.receiveAsFlow()

    private val _toast = MutableSharedFlow<Int>()
    val toast = _toast.asSharedFlow()

    val state = dataStoreRepository.war
        .filterNotNull()
        .map { war ->
            // Line-up construite depuis les positions de la course (track.positions) :
            // pour chaque WarPosition, résoudre le joueur par playerId dans TOUS les joueurs Room
            // (sans filtre currentWar) → conserve le joueur sorti et son historique.
            val allPlayers = databaseRepository.getPlayers().firstOrNull().orEmpty().sortedBy { it.name }

            val positions = details?.track?.positions.orEmpty().map { warPosition ->
                val player = allPlayers.firstOrNull { it.id == warPosition.playerId }
                PlayerPosition(player = player, position = warPosition)
            }.sortedBy { it.position.position }

            // Saisie commencée : une réémission de la war ne l'écrase pas.
            if (edited) return@map _state.value

            _state.value.copy(
                selectedPositions = positions,
                mapSelected = details?.maps.orEmpty(),
                shocks = details?.track?.shocks.orEmpty().associate { it.playerId to it.count },
                is24p = is24p
            )
        }
        .mergedStateIn(viewModelScope, _state)

    fun onSearch(searched: String) {
        val query = searched.normalized()
        _state.value = _state.value.copy(mapList = Maps.entries.filter {
            it.name.normalized().contains(query) || context.getString(it.label).normalized().contains(query)
        })
    }

    fun onMapSelected(map: Maps) {
        // Saisie ignorée tant que la source n'a pas rempli les positions.
        if (_state.value.selectedPositions.isEmpty()) return
        edited = true
        // L'intermission saisie est conservée si elle mène au nouveau circuit.
        val intermission = details?.maps?.dropLast(1)?.lastOrNull()
            ?.takeIf { it in Maps.intermissionsTo(map) }
        _state.value = _state.value.copy(mapSelected = listOfNotNull(intermission, map), mapList = Maps.entries, buttonEnabled = _state.value.positionsAllDistinct)
    }

    /** Édite la position d'un joueur par pas de [delta], bornée à 1..[State.maxPosition].
     * Match sur position.playerId (pas player?.id) → permet d'éditer le joueur sorti. */
    fun onPositionChange(playerId: String, delta: Int) {
        val updated = _state.value.selectedPositions.map { playerPosition ->
            when (playerPosition.position.playerId == playerId) {
                true -> {
                    val newPosition = (playerPosition.position.position + delta)
                        .coerceIn(1, _state.value.maxPosition)
                    playerPosition.copy(position = playerPosition.position.copy(position = newPosition))
                }
                else -> playerPosition
            }
        }
        edited = true
        val form = _state.value.copy(selectedPositions = updated)
        _state.value = form.copy(buttonEnabled = form.positionsAllDistinct)
    }

    fun onAddShock(id: String) {
        val shocks = _state.value.shocks.toMutableMap()
        shocks[id] = ((shocks[id] ?: 0) + 1).coerceAtMost(ScoringConstants.MAX_SHOCKS)
        edited = true
        _state.value = _state.value.copy(shocks = shocks, buttonEnabled = _state.value.positionsAllDistinct)
    }

    fun onRemoveShock(id: String) {
        val shocks = _state.value.shocks.toMutableMap()
        shocks[id]?.let { shocks[id] = (it - 1).coerceAtLeast(0) }
        edited = true
        _state.value = _state.value.copy(shocks = shocks, buttonEnabled = _state.value.positionsAllDistinct)
    }

    fun onValidate() {
        if (isValidating || !edited || !_state.value.positionsAllDistinct) return
        isValidating = true
        // Saisie figée au clic.
        val form = _state.value
        viewModelScope.launch {
            val war = dataStoreRepository.war.firstOrNull()
            val track = details?.track
            val index = war?.tracks?.indexOfFirst { it.id == track?.id } ?: -1
            if (war == null || track == null || index == -1) {
                isValidating = false
                _toast.emit(R.string.edit_track_missing)
                return@launch
            }
            val shocks = form.shocks.filterValues { it > 0 }.map { Shock(it.key, it.value) }
            val tracks = war.tracks.toMutableList()
            tracks[index] = track.copy(
                index = form.mapSelected?.map { it.ordinal.toString() } ?: track.index,
                positions = form.selectedPositions.map { it.position },
                shocks = shocks.takeIf { it.isNotEmpty() }
            )
            // Score hôte brut recalculé ([withTracks]).
            val warToUpdate = war.withTracks(tracks)
            // Local d'abord, et jusqu'au bout.
            withContext(NonCancellable) {
                dataStoreRepository.setCurrentWar(warToUpdate)
                firebaseRepository.writeCurrentWar(warToUpdate)
            }
            _backToCurrent.send(Unit)
        }
    }
}
