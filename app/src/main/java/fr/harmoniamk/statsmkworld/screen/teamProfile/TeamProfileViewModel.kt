@file:OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)

package fr.harmoniamk.statsmkworld.screen.teamProfile

import fr.harmoniamk.statsmkworld.screen.Routes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mkcentralUrl
import fr.harmoniamk.statsmkworld.model.firebase.Role
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.repository.AllyRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.CurrentRoleUseCaseInterface
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = TeamProfileViewModel.Factory::class)
class TeamProfileViewModel @AssistedInject constructor(
    @Assisted val id: String,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val mkCentralRepository: MKCentralRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val allyRepository: AllyRepositoryInterface,
    private val currentRoleUseCase: CurrentRoleUseCaseInterface) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: String): TeamProfileViewModel
    }

    /**
     * Membre pour l'affichage : identité, rattachement roster ([rosterId]/[rosterName]),
     * couleur du roster, [role] réel (nœud Firebase `users` : 2=Leader, 1=Admin, 0=Membre),
     * [avatarUrl] (photo MKCentral préfixée, ou `null` → initiales).
     */
    data class MemberInfo(
        val playerId: String,
        val name: String,
        val rosterId: String,
        val rosterName: String,
        val rosterColor: Long,
        val role: Int,
        val isManager: Boolean,
        val avatarUrl: String?
    )

    data class State(
        val team: MKCTeam? = null,
        // Mon équipe absente du cache : message à la place du loader.
        val noTeam: Boolean = false,
        val members: List<MemberInfo> = listOf(),
        val allyList: List<PlayerEntity> = listOf(),
        val playerList: List<MKCPlayer> = listOf(),
        val addAllyVisible: Boolean = false,
        // Leader strict (role == 2) de mon équipe : conditionne l'action « nouvelle saison ».
        val newSeasonVisible: Boolean = false,
        // Affiche le dialog de confirmation « nouvelle saison » (irréversible).
        val newSeasonDialog: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    private val _onDismiss = MutableSharedFlow<Unit>()
    private val _sharedToast = MutableSharedFlow<Int>()

    val onDismiss = _onDismiss.asSharedFlow()
    val sharedToast = _sharedToast.asSharedFlow()

    private val _playerTerm = MutableStateFlow("")

    fun onSearchPlayers(term: String) {
        _playerTerm.value = term
    }

    // Une seule recherche active : debounce, annulation du terme précédent, < 3 caractères = vide.
    private fun observePlayerSearch() {
        viewModelScope.launch {
            _playerTerm
                .debounce(300)
                .distinctUntilChanged()
                .mapLatest { term ->
                    if (term.length >= 3) {
                        // Membres et alliés = joueurs Room, comparés par id (jamais par nom).
                        val knownIds = databaseRepository.getPlayers().firstOrNull().orEmpty().map { it.id }.toSet()
                        mkCentralRepository.searchAllPlayers(term).orEmpty().filterNot { knownIds.contains(it.id.toString()) }
                    } else listOf()
                }
                .collect { _state.value = state.value.copy(playerList = it) }
        }
    }

    val state =  flowOf(Unit)
        .map {
            when (id) {
                Routes.ME_ID -> dataStoreRepository.mkcTeam.firstOrNull()
                else -> mkCentralRepository.getTeam(id).successResponse
            }
        }
        .mapNotNull { team ->
            if (team == null) return@mapNotNull State(noTeam = true).takeIf { id == Routes.ME_ID }
            val allyList = when (id) {
                Routes.ME_ID -> databaseRepository.getPlayers().firstOrNull()?.filter { it.isAlly }.orEmpty()
                else -> listOf()
            }
            val role = currentRoleUseCase.currentRole()
            State(
                team = team,
                members = resolveMembers(team),
                addAllyVisible = role >= Role.ADMIN,
                // Action saison réservée au leader STRICT (role == 2) de MON équipe.
                // Garde « war en cours » dans onConfirmNewSeason (lecture RTDB hors du chemin d'affichage).
                newSeasonVisible = role == Role.LEADER && id == Routes.ME_ID,
                allyList = allyList
            )
        }
        .mergedStateIn(viewModelScope, _state)

    init {
        observePlayerSearch()
    }

    /**
     * Membres des rosters mkworld : rôle réel (nœud Firebase `users` pour mon équipe, sinon
     * indicateurs MKCentral leader/manager) + avatar MKCentral (résolu en séquence par le repository).
     */
    private suspend fun resolveMembers(team: MKCTeam): List<MemberInfo> {
        val rosters = team.mkWorldRosters()
        val firebaseRoles = when (id) {
            Routes.ME_ID -> firebaseRepository.getUsers(team.id.toString()).associate { it.id to it.role }
            else -> emptyMap()
        }
        val avatars = mkCentralRepository.getAvatars(rosters.flatMap { roster -> roster.players.map { it.playerId } })
        return rosters.flatMap { roster -> roster.players.map { roster to it } }
            .map { (roster, player) ->
                val role = firebaseRoles[player.playerId]
                    ?: when {
                        player.leader || player.manager -> Role.LEADER.firebaseValue
                        else -> Role.MEMBER.firebaseValue
                    }
                MemberInfo(
                    playerId = player.playerId,
                    name = player.name,
                    rosterId = roster.id.toString(),
                    rosterName = roster.name,
                    rosterColor = roster.color,
                    role = role,
                    isManager = role == Role.LEADER.firebaseValue && player.manager && !player.leader,
                    avatarUrl = avatars[player.playerId]?.mkcentralUrl
                )
            }
    }

    fun addAlly(player: MKCPlayer) {
        viewModelScope.launch {
            if (currentRoleUseCase.currentRole() < Role.ADMIN) return@launch
            if (allyRepository.addAlly(player)) {
                val allyList = when (id) {
                    Routes.ME_ID -> databaseRepository.getPlayers().firstOrNull()?.filter { it.isAlly }.orEmpty()
                    else -> listOf()
                }
                _state.value = state.value.copy(allyList = allyList)
                _onDismiss.emit(Unit)
            } else {
                // Échec : toast + bottomsheet fermé.
                _sharedToast.emit(R.string.team_add_ally_error)
                _onDismiss.emit(Unit)
            }
        }
    }

    fun onNewSeasonClick() {
        viewModelScope.launch { _state.value = state.value.copy(newSeasonDialog = true) }
    }

    fun dismissNewSeason() {
        viewModelScope.launch { _state.value = state.value.copy(newSeasonDialog = false) }
    }

    // Clôt la saison en cours et en démarre une nouvelle (RTDB + Room). Leader strict.
    fun onConfirmNewSeason() {
        if (!state.value.newSeasonVisible) return
        viewModelScope.launch {
            // Dialogue fermé d'emblée : les lectures/écritures RTDB (jusqu'à 10 s hors ligne) ne le laissent plus ouvert.
            _state.value = state.value.copy(newSeasonDialog = false)
            if (currentRoleUseCase.currentRole() != Role.LEADER) return@launch
            val team = dataStoreRepository.mkcTeam.firstOrNull()
            when {
                // Lecture échouée (null) traitée comme war en cours : refus.
                team != null && isWarInProgress(team) != false -> _sharedToast.emit(R.string.team_new_season_war_in_progress)
                team == null || !seasonRepository.startNewSeason(team.id.toString()) ->
                    _sharedToast.emit(R.string.team_new_season_error)
                // Les pôles repartent sur la nouvelle saison en cours.
                else -> seasonRepository.select(SeasonFilter.Default)
            }
        }
    }

    // War en cours sur l'un des rosters mkworld de l'équipe (lecture RTDB : visible de tous les membres).
    // `null` si une lecture échoue.
    private suspend fun isWarInProgress(team: MKCTeam): Boolean? {
        val results = team.mkWorldRosters().map { firebaseRepository.hasCurrentWar(it.id.toString()) }
        return if (true in results) true else if (null in results) null else false
    }
}
