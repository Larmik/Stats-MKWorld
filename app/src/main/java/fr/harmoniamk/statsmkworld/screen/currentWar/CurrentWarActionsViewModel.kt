package fr.harmoniamk.statsmkworld.screen.currentWar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.hostDisplayTeam
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.isCreator
import fr.harmoniamk.statsmkworld.extension.isEngaged
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.releaseIfOrphan
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarPenalty
import fr.harmoniamk.statsmkworld.model.selectors.PenaltySelector
import fr.harmoniamk.statsmkworld.model.selectors.PenaltyType
import fr.harmoniamk.statsmkworld.model.selectors.PlayerSelector
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CurrentWarActionsViewModel @Inject constructor(
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val warPlayersUseCase: WarPlayersUseCaseInterface
) : ViewModel() {

    // Conflatés : le retour n'est pas perdu si l'activité est recréée pendant l'écriture.
    private val _backToWelcome = Channel<Unit>(Channel.CONFLATED)
    private val _onBack = Channel<Unit>(Channel.CONFLATED)
    private val _toast = MutableSharedFlow<Int>()
    val toast = _toast.asSharedFlow()
    val backToWelcome = _backToWelcome.receiveAsFlow()
    val onBack = _onBack.receiveAsFlow()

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

    // War observée : elle peut avancer sur un autre appareil pendant que l'écran est ouvert.
    val state = combine(databaseRepository.getPlayers(), activeWarIds, dataStoreRepository.war) { players, activeIds, war ->
            val warId = war?.id?.toString()
            val mkcTeam = dataStoreRepository.mkcTeam.firstOrNull()
            val teamHost = war?.let { mkcTeam.hostDisplayTeam(it.teamHost, databaseRepository.unknownTeamName) }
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
                penalties = (listOfNotNull(war?.teamHost) + teamOpponents.map { it.id })
                    .flatMap { team -> ScoringConstants.PENALTY_AMOUNTS.map { PenaltyType(team, it) } }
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
        _state.value.penalties?.forEach {
            when {
                it.penalty == penalty.penalty -> newList.add(penalty.copy(isSelected = true))
                it.isSelected -> newList.add(it.copy(isSelected = false))
                else -> newList.add(it)
            }
        }
        _state.value = _state.value.copy(penalties = newList)
    }

    fun onPenaltyValidated() {
        if (!_state.value.isCreator || penaltyInProgress) return
        _state.value.penalties?.singleOrNull { it.isSelected }?.penalty?.let { penaltyType ->
            val penalty = WarPenalty(teamId = penaltyType.teamId, penaltyType.amount)
            _state.value.war?.let {
                penaltyInProgress = true
                val penalties = mutableListOf<WarPenalty>()
                penalties.addAll(it.penalties)
                penalties.add(penalty)

                val war = it.copy(penalties = penalties)
                viewModelScope.launch {
                    writeWar(war)
                    clearPenalties()
                    _state.value = _state.value.copy(war = war)
                    _onBack.send(Unit)
                    penaltyInProgress = false
                }
            }
        }
    }

    /** Retire une seule occurrence : des pénalités identiques restent distinctes. */
    fun onPenaltyRemoved(penalty: WarPenalty) {
        if (!_state.value.isCreator || penaltyInProgress) return
        val war = _state.value.war?.let { it.copy(penalties = it.penalties - penalty) } ?: return
        penaltyInProgress = true
        viewModelScope.launch {
            writeWar(war)
            _state.value = _state.value.copy(war = war)
            penaltyInProgress = false
        }
    }

    private suspend fun writeWar(war: War) = withContext(NonCancellable) {
        dataStoreRepository.setCurrentWar(war)
        firebaseRepository.writeCurrentWar(war)
    }

    fun onOldPlayerSelected(player: PlayerEntity) {
        val newList = _state.value.currentPlayers.orEmpty().map { it.copy(isSelected = it.player.id == player.id) }
        _state.value = _state.value.copy(currentPlayers = newList)
    }

    fun onNewPlayerSelected(player: PlayerEntity) {
        val newList = _state.value.otherPlayers.orEmpty().map { it.copy(isSelected = it.player.id == player.id) }
        _state.value = _state.value.copy(otherPlayers = newList)
    }

    fun onSub() {
        if (!_state.value.isCreator) return
        // Remplacement sans effet après la dernière course.
        if ((_state.value.war?.tracks?.size ?: 0) >= ScoringConstants.TRACKS_PER_WAR) return
        if (actionInProgress) return
        val war = _state.value.war ?: return
        val oldPlayer = _state.value.currentPlayers?.singleOrNull { it.isSelected }?.player ?: return
        val newPlayer = _state.value.otherPlayers?.singleOrNull { it.isSelected }?.player ?: return
        actionInProgress = true
        _state.value = _state.value.copy(isSubstituting = true)
        viewModelScope.launch {
            withContext(NonCancellable) {
                // La relecture d'ouverture ne doit pas écraser les currentWar écrits ci-dessous.
                currentWarRefresh.cancelAndJoin()
                val teamId = dataStoreRepository.hostTeamId(war.teamHost)
                // Entrant d'abord : s'il n'est pas écrit (hors ligne), ni le sortant ni Room ne changent.
                val written = teamId != null &&
                        firebaseRepository.updatePlayerCurrentWar(teamId, newPlayer, war.id.toString())
                if (teamId != null && written) {
                    firebaseRepository.releaseCurrentWar(teamId, oldPlayer.id, oldPlayer.isAlly)
                    databaseRepository.writeLineUp(mapOf(oldPlayer.id to "", newPlayer.id to war.id.toString()))
                }
                _state.value = _state.value.copy(isSubstituting = false)
                if (written) _onBack.send(Unit)
                else {
                    actionInProgress = false
                    _toast.emit(R.string.sub_error)
                }
                // La relecture d'ouverture, coupée, est refaite : remplacements faits sur un autre téléphone.
                warPlayersUseCase.refreshCurrentWars()
            }
        }
    }

    fun clearPenalties() {
        _state.value = _state.value.copy(
            penalties = _state.value.penalties?.map { it.copy(isSelected = false) })
    }

    fun cancelWar() {
        if (!_state.value.isCreator || actionInProgress) return
        val war = _state.value.war ?: return
        actionInProgress = true
        viewModelScope.launch {
            // Quitter l'écran ne doit pas laisser une annulation à moitié faite.
            withContext(NonCancellable) {
                currentWarRefresh.cancelAndJoin()
                // War annulée : ne jamais la renvoyer, même validée auparavant sans réseau.
                dataStoreRepository.removePendingWars(setOf(war.id.toString()))
                val teamId = dataStoreRepository.hostTeamId(war.teamHost)
                val engaged = _state.value.players.orEmpty().filter { it.currentWar == war.id.toString() }
                // Sans lecture : mise en file par le SDK hors ligne, comme la suppression de la war.
                if (teamId != null) engaged.forEach { firebaseRepository.releaseCurrentWar(teamId, it.id, it.isAlly) }
                // Room après la mise en file RTDB : une lecture qui suit voit la libération.
                databaseRepository.writeLineUp(engaged.associate { it.id to "" })
                // Local d'abord : app tuée entre les deux, aucune war fantôme ne reste.
                dataStoreRepository.deleteCurrentWar()
                firebaseRepository.deleteCurrentWar(war.teamHost)
                _backToWelcome.send(Unit)
            }
        }
    }

}
