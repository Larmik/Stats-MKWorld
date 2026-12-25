package fr.harmoniamk.statsmkworld.screen.currentWar

import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.isCreator
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.extension.opponentTeams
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CurrentWarActionsViewModel @Inject constructor(
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface
) : ViewModel() {

    private val _backToWelcome = MutableSharedFlow<Unit>()
    private val _onBack = MutableSharedFlow<Unit>()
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
    )

    private val _state = MutableStateFlow(State())

    // Évite le cumul de pénalités par appuis répétés pendant la transition de retour.
    private var penaltyInProgress = false

    val state = flowOf(Unit)
        .mapNotNull {
            val war = dataStoreRepository.war.firstOrNull()
            val players = databaseRepository.getPlayers().firstOrNull()
            val warId = war?.id?.toString()
            val mkcTeam = dataStoreRepository.mkcTeam.firstOrNull()
            val roster = mkcTeam?.rosters?.singleOrNull { it.id.toString() == war?.teamHost }
            // Avatar de l'équipe parente, nom/tag du roster hôte.
            val teamHost = mkcTeam?.let { TeamEntity(it).copy(name = roster?.name ?: it.name, tag = roster?.tag ?: it.tag) }
            val teamOpponents = war?.opponentTeams(databaseRepository).orEmpty()

            State(
                war = war,
                isCreator = war?.isCreator(dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L) == true,
                players = players,
                penalties = (listOfNotNull(roster?.id).map { it.toString() } + teamOpponents.map { it.id })
                    .flatMap { team -> listOf(
                        PenaltyType.Minus10(team),
                        PenaltyType.Minus15(team),
                        PenaltyType.Minus20(team)
                    ) }
                    .map { PenaltySelector(it, false) },
                teamHost = teamHost,
                teamOpponent = teamOpponents,
                currentPlayers = players?.filter { warId != null && it.currentWar == warId }?.map { PlayerSelector(it, false) },
                otherPlayers = players?.filterNot { warId != null && it.currentWar == warId }?.map { PlayerSelector(it, false) }
            )
        }
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _state.value)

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
                    _state.value = state.value.copy(war = war)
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
        viewModelScope.launch {
            val team = dataStoreRepository.mkcTeam.firstOrNull() ?: return@launch
            val war = state.value.war ?: return@launch
            val oldPlayer = state.value.currentPlayers?.singleOrNull { it.isSelected }
            val newPlayer = state.value.otherPlayers?.singleOrNull { it.isSelected }
            oldPlayer?.player?.let {
                databaseRepository.updateUser(it.id, "")
                when (it.rosterId) {
                    ALLY_ROSTER_ID -> firebaseRepository.updateAllyCurrentWar(
                        teamId = team.id.toString(),
                        user = User(
                            id = it.id,
                            currentWar = "",
                            role = it.role,
                            name = it.name,
                            discordId = it.discordId
                        )
                    )
                    else -> firebaseRepository.updateUserCurrentWar(
                        teamId = team.id.toString(),
                        user = User(
                            id = it.id,
                            currentWar = "",
                            role = it.role,
                            name = it.name,
                            discordId = it.discordId
                        )
                    )
                }
            }
            newPlayer?.player?.let {
                databaseRepository.updateUser(it.id, war.id.toString())
                when (it.rosterId) {
                    ALLY_ROSTER_ID -> firebaseRepository.updateAllyCurrentWar(
                        teamId = team.id.toString(),
                        user = User(
                            id = it.id,
                            currentWar = war.id.toString(),
                            role = it.role,
                            name = it.name,
                            discordId = it.discordId
                        )
                    )
                    else -> firebaseRepository.updateUserCurrentWar(
                        teamId = team.id.toString(),
                        user = User(
                            id = it.id,
                            currentWar = war.id.toString(),
                            role = it.role,
                            name = it.name,
                            discordId = it.discordId
                        )
                    )
                }
            }
            _onBack.emit(Unit)
        }
    }

    fun clearPenalties() {
        _state.value = state.value.copy(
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
        if (!state.value.isCreator) return
        viewModelScope.launch {
            val war = state.value.war ?: return@launch
            val team = dataStoreRepository.mkcTeam.firstOrNull()
            state.value.players?.filter { it.currentWar == war.id.toString() }?.forEach {
                databaseRepository.updateUser(it.id, "")
                if (team != null) when (it.rosterId) {
                    ALLY_ROSTER_ID -> firebaseRepository.updateAllyCurrentWar(
                        teamId = team.id.toString(),
                        user = User(
                            id = it.id,
                            currentWar = "",
                            role = it.role,
                            name = it.name,
                            discordId = it.discordId
                        )
                    )
                    else -> firebaseRepository.updateUserCurrentWar(
                        teamId = team.id.toString(),
                        user = User(
                            id = it.id,
                            currentWar = "",
                            role = it.role,
                            name = it.name,
                            discordId = it.discordId
                        )
                    )
                }
            }
            firebaseRepository.deleteCurrentWar(war.teamHost)
            dataStoreRepository.deleteCurrentWar()
            _backToWelcome.emit(Unit)
        }
    }

}