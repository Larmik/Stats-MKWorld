package fr.harmoniamk.statsmkworld.screen.editTrack

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.application.MainApplication
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.extension.positionToPoints
import fr.harmoniamk.statsmkworld.model.firebase.Shock
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarPosition
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.firebase.WarTrack
import fr.harmoniamk.statsmkworld.model.local.Maps
import fr.harmoniamk.statsmkworld.model.local.PlayerPosition
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = EditTrackViewModel.Factory::class)
class EditTrackViewModel @AssistedInject constructor(
    @Assisted val details: WarTrackDetails?,
    @Assisted val is24p: Boolean,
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
        val shocks: Map<String, Int> = mutableMapOf(),
        val is24p: Boolean = false
    ) {
        val maxPosition: Int get() = if (is24p) 24 else 12

        val positionsAllDistinct: Boolean
            get() = selectedPositions.map { it.position.position }.let { it.size == it.toSet().size }
    }

    private val _state = MutableStateFlow(State())
    // Vrai dès qu'une édition a eu lieu : « Confirmer » n'a de sens qu'après une modification.
    private var edited = false

    private val _backToCurrent = MutableSharedFlow<Unit>()
    val backToCurrent = _backToCurrent.asSharedFlow()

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

            State(
                selectedPositions = positions,
                mapSelected = details?.maps.orEmpty(),
                shocks = details?.track?.shocks.orEmpty().associate { it.playerId to it.count },
                is24p = is24p
            )
        }
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _state.value)

    fun onSearch(searched: String) {
        _state.value = state.value.copy(mapList = Maps.entries.filter {
            it.name.lowercase().contains(searched.lowercase()) ||
                    MainApplication.instance?.applicationContext?.getString(it.label)
                        ?.lowercase()?.contains(searched.lowercase()) != false
        })
    }

    fun onMapSelected(map: List<Maps>) {
        edited = true
        _state.value = state.value.copy(mapSelected = map, buttonEnabled = state.value.positionsAllDistinct)
    }

    /** Édite la position d'un joueur par pas de [delta], bornée à 1..[State.maxPosition].
     * Match sur position.playerId (pas player?.id) → permet d'éditer le joueur sorti. */
    fun onPositionChange(playerId: String, delta: Int) {
        val updated = state.value.selectedPositions.map { playerPosition ->
            when (playerPosition.position.playerId == playerId) {
                true -> {
                    val newPosition = (playerPosition.position.position + delta)
                        .coerceIn(1, state.value.maxPosition)
                    playerPosition.copy(position = playerPosition.position.copy(position = newPosition))
                }
                else -> playerPosition
            }
        }
        edited = true
        _state.value = state.value.copy(
            selectedPositions = updated,
            buttonEnabled = updated.map { it.position.position }.let { it.size == it.toSet().size }
        )
    }

    fun onAddShock(id: String) {
        val shocks = state.value.shocks.toMutableMap()
        shocks[id]?.let { shocks[id] = it + 1 } ?: run { shocks[id] = 1 }
        edited = true
        _state.value = state.value.copy(shocks = shocks, buttonEnabled = state.value.positionsAllDistinct)
    }

    fun onRemoveShock(id: String) {
        val shocks = state.value.shocks.toMutableMap()
        shocks[id]?.let { shocks[id] = (it - 1).coerceAtLeast(0) }
        edited = true
        _state.value = state.value.copy(shocks = shocks, buttonEnabled = state.value.positionsAllDistinct)
    }

    fun onValidate() {
        if (!edited || !state.value.positionsAllDistinct) return
        viewModelScope.launch {
            dataStoreRepository.war.firstOrNull()?.let { war ->
                val tracks = war.tracks.toMutableList()
                details?.track?.let { track ->
                    war.tracks.map { it.id }.indexOf(track.id).takeIf { it != -1 }?.let { index ->
                        val shocks = state.value.shocks.filterValues { it > 0 }.map { Shock(it.key, it.value) }

                        val originalPositions = track.positions
                        val editedPositions = state.value.selectedPositions.map { it.position }
                        val mergedPositions = mergePositions(originalPositions, editedPositions)

                        val editedTrack = track.copy(
                            index = state.value.mapSelected?.map { it.ordinal.toString() } ?: track.index,
                            positions = mergedPositions,
                            shocks = shocks.takeIf { it.isNotEmpty() }
                        )
                        tracks[index] = editedTrack
                        updateWar(war, tracks)
                    }
                }
            }
        }
    }

    /** Fusionne positions éditées + positions d'origine non affichées (joueur absent de Room).
     * Ne réduit jamais la course : le joueur sorti garde sa position. */
    private fun mergePositions(
        original: List<WarPosition>,
        edited: List<WarPosition>
    ): List<WarPosition> {
        val editedByPlayerId = edited.associateBy { it.playerId }
        val preservedFromOriginal = original.filterNot { it.playerId in editedByPlayerId.keys }
        return (edited + preservedFromOriginal).sortedBy { it.position }
    }

    /** Réécrit la war et recalcule le score hôte = somme des points (positionToPoints)
     * de toutes les positions de toutes les courses. En 12p seul le score hôte est stocké
     * (adverse dérivé) ; en 24p les scores adverses saisis sont préservés. */
    private fun updateWar(war: War, tracks: List<WarTrack>) {
        val is24p = war.teamOpponent.size > 1
        val hostScore = WarScore(
            teamId = war.teamHost,
            score = tracks.flatMap { it.positions }.sumOf { it.position.positionToPoints(is24p) }
        )
        val scores = when (is24p) {
            true -> listOf(hostScore) + war.scores.filter { it.teamId != war.teamHost }
            else -> listOf(hostScore)
        }
        val warToUpdate = war.copy(tracks = tracks, scores = scores)
        _state.value = State()
        viewModelScope.launch {
            firebaseRepository.writeCurrentWar(warToUpdate)
            dataStoreRepository.setCurrentWar(warToUpdate)
            _backToCurrent.emit(Unit)
        }
    }
}
