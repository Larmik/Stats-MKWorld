package fr.harmoniamk.statsmkworld.screen.currentWar

import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.isEngaged
import fr.harmoniamk.statsmkworld.extension.releaseIfOrphan
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.isCreator
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarPenalty
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.selectors.PenaltySelector
import fr.harmoniamk.statsmkworld.model.selectors.PenaltyType
import fr.harmoniamk.statsmkworld.model.selectors.PlayerSelector
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CurrentWarActionsViewModel @Inject constructor(
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val warPlayersUseCase: WarPlayersUseCaseInterface
) : ViewModel() {

    private val _backToWelcome = MutableSharedFlow<Unit>()
    private val _onBack = MutableSharedFlow<Unit>()
    private val _toast = MutableSharedFlow<Int>()
    val toast = _toast.asSharedFlow()
    val backToWelcome = _backToWelcome.asSharedFlow()
    val onBack = _onBack.asSharedFlow()

    data class State(
        val war: War? = null,
        val isCreator: Boolean = false,
        val players: List<PlayerEntity>? = null,
        val penalties: List<PenaltySelector>? = null,
        val teamHost: TeamEntity? = null,
        val teamOpponent: List<TeamEntity>? = null,
        val currentPlayers: List<PlayerSelector>? = null,
        val otherPlayers: List<PlayerSelector>? = null,
        val isSubstituting: Boolean = false,
    )

    private val _state = MutableStateFlow(State())

    // Évite le cumul de pénalités par appuis répétés pendant la transition de retour.
    private var penaltyInProgress = false
    // Remplacement ou annulation : un seul à la fois, verrou conservé après succès.
    private var actionInProgress = false

    // Null tant que les wars en cours sont inconnues (hors ligne) : Room fait foi.
    private val activeWarIds = MutableStateFlow<Set<String>?>(null)

    val state = combine(databaseRepository.getPlayers(), activeWarIds) { players, activeIds ->
            val war = dataStoreRepository.war.firstOrNull()
            val warId = war?.id?.toString()
            val mkcTeam = dataStoreRepository.mkcTeam.firstOrNull()
            val roster = mkcTeam?.rosters?.singleOrNull { it.id.toString() == war?.teamHost }
            // Avatar de l'équipe parente, nom/tag du roster hôte.
            val teamHost = mkcTeam?.let { TeamEntity(it).copy(name = roster?.name ?: it.name, tag = roster?.tag ?: it.tag) }
            val teamOpponents = war?.let { databaseRepository.opponentTeams(it) }.orEmpty()

            // Lu avant `_state.value` : une sélection faite pendant cette lecture serait écrasée.
            val isCreator = war?.isCreator(dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L) == true

            // Option off : mêmes joueurs qu'à la création de war (roster hôte et alliés).
            val multiRoster = dataStoreRepository.multiRosterEnabled.firstOrNull() == true

            // La source réémet à la reprise de collecte : les sélections sont conservées.
            val current = _state.value
            val selectedPenalty = current.penalties?.singleOrNull { it.isSelected }?.penalty
            val oldIds = current.currentPlayers.orEmpty().filter { it.isSelected }.map { it.player.id }
            val newIds = current.otherPlayers.orEmpty().filter { it.isSelected }.map { it.player.id }

            State(
                war = war,
                isCreator = isCreator,
                players = players,
                penalties = (listOfNotNull(roster?.id).map { it.toString() } + teamOpponents.map { it.id })
                    .flatMap { team -> listOf(
                        PenaltyType.Minus10(team),
                        PenaltyType.Minus15(team),
                        PenaltyType.Minus20(team)
                    ) }
                    .map { PenaltySelector(it, it == selectedPenalty) },
                teamHost = teamHost,
                teamOpponent = teamOpponents,
                currentPlayers = players?.filter { warId != null && it.currentWar == warId }?.map { PlayerSelector(it, it.id in oldIds) },
                otherPlayers = players
                    ?.filterNot { warId != null && it.currentWar == warId }
                    ?.filter { multiRoster || it.isAlly || it.rosterId == war?.teamHost }
                    // Engagé dans une autre war : listé mais non sélectionnable.
                    ?.map { it.releaseIfOrphan(activeIds) }
                    ?.map { PlayerSelector(it, it.id in newIds && !it.isEngaged) },
                isSubstituting = current.isSubstituting
            )
        }
        .mergedStateIn(viewModelScope, _state)

    private val currentWarRefresh = viewModelScope.launch { warPlayersUseCase.refreshCurrentWars() }

    init {
        viewModelScope.launch {
            warPlayersUseCase.activeWarIds().collect { activeWarIds.value = it }
        }
    }

    fun onPenaltySelected(penalty: PenaltySelector) {
        val newList = mutableListOf<PenaltySelector>()
        state.value.penalties?.forEach {
            when {
                it.penalty == penalty.penalty -> newList.add(penalty.copy(isSelected = true))
                it.isSelected -> newList.add(it.copy(isSelected = false))
                else -> newList.add(it)
            }
        }
        _state.value = state.value.copy(penalties = newList)
    }

    fun onPenaltyValidated() {
        if (!state.value.isCreator || penaltyInProgress) return
        state.value.penalties?.singleOrNull { it.isSelected }?.penalty?.let { penaltyType ->
            val penalty = when (penaltyType) {
                is PenaltyType.Minus10 -> WarPenalty(teamId = penaltyType.teamId, 10)
                is PenaltyType.Minus15 -> WarPenalty(teamId = penaltyType.teamId, 15)
                is PenaltyType.Minus20 -> WarPenalty(teamId = penaltyType.teamId, 20)
             }
            state.value.war?.let {
                penaltyInProgress = true
                val penalties = mutableListOf<WarPenalty>()
                penalties.addAll(it.penalties)
                penalties.add(penalty)

                val war = it.copy(penalties = penalties)
                viewModelScope.launch {
                    firebaseRepository.writeCurrentWar(war)
                    dataStoreRepository.setCurrentWar(war)
                    clearPenalties()
                    _state.value = _state.value.copy(war = war)
                    _onBack.emit(Unit)
                    penaltyInProgress = false
                }
            }
        }
    }

    fun onOldPlayerSelected(player: PlayerEntity) {
        val newList = state.value.currentPlayers.orEmpty().map { it.copy(isSelected = it.player.id == player.id) }
        _state.value = state.value.copy(currentPlayers = newList)
    }

    fun onNewPlayerSelected(player: PlayerEntity) {
        val newList = state.value.otherPlayers.orEmpty().map { it.copy(isSelected = it.player.id == player.id) }
        _state.value = state.value.copy(otherPlayers = newList)
    }

    fun onSub() {
        if (!state.value.isCreator) return
        // Remplacement sans effet après la dernière course.
        if ((state.value.war?.tracks?.size ?: 0) >= ScoringConstants.TRACKS_PER_WAR) return
        if (actionInProgress) return
        val war = state.value.war ?: return
        val oldPlayer = state.value.currentPlayers?.singleOrNull { it.isSelected }?.player ?: return
        val newPlayer = state.value.otherPlayers?.singleOrNull { it.isSelected }?.player ?: return
        actionInProgress = true
        _state.value = state.value.copy(isSubstituting = true)
        viewModelScope.launch {
            withContext(NonCancellable) {
                // La relecture d'ouverture ne doit pas écraser les currentWar écrits ci-dessous.
                currentWarRefresh.cancelAndJoin()
                val teamId = dataStoreRepository.hostTeamId(war.teamHost)
                // Entrant d'abord : si sa lecture préalable échoue (hors ligne), ni RTDB ni Room ne changent.
                val written = teamId != null &&
                        firebaseRepository.updatePlayerCurrentWar(teamId, newPlayer, war.id.toString())
                if (teamId != null && written) {
                    firebaseRepository.releaseCurrentWar(teamId, oldPlayer.id, oldPlayer.isAlly)
                    databaseRepository.updateUser(oldPlayer.id, "")
                    databaseRepository.updateUser(newPlayer.id, war.id.toString())
                }
                _state.value = _state.value.copy(isSubstituting = false)
                if (written) _onBack.emit(Unit)
                else {
                    actionInProgress = false
                    _toast.emit(R.string.sub_error)
                }
            }
        }
    }

    fun clearPenalties() {
        _state.value = _state.value.copy(
            penalties = (listOf(state.value.teamHost) + state.value.teamOpponent.orEmpty())
            .filterNotNull()
            .flatMap { team -> listOf(
                PenaltyType.Minus10(team.id),
                PenaltyType.Minus15(team.id),
                PenaltyType.Minus20(team.id)
            ) }
            .map { PenaltySelector(it, false) })
    }

    fun cancelWar() {
        if (!state.value.isCreator || actionInProgress) return
        val war = state.value.war ?: return
        actionInProgress = true
        viewModelScope.launch {
            // Quitter l'écran ne doit pas laisser une annulation à moitié faite.
            withContext(NonCancellable) {
                currentWarRefresh.cancelAndJoin()
                val teamId = dataStoreRepository.hostTeamId(war.teamHost)
                state.value.players?.filter { it.currentWar == war.id.toString() }?.forEach {
                    databaseRepository.updateUser(it.id, "")
                    // Sans lecture : mise en file par le SDK hors ligne, comme la suppression de la war.
                    if (teamId != null) firebaseRepository.releaseCurrentWar(teamId, it.id, it.isAlly)
                }
                firebaseRepository.deleteCurrentWar(war.teamHost)
                dataStoreRepository.deleteCurrentWar()
                _backToWelcome.emit(Unit)
            }
        }
    }

}
