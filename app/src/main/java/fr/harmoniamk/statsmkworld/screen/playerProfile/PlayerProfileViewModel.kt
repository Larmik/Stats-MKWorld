package fr.harmoniamk.statsmkworld.screen.playerProfile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.repository.AllyRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DiscordRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.NotificationRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.RemoteConfigRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.screen.Routes
import fr.harmoniamk.statsmkworld.usecase.CurrentRoleUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.FetchUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.NEVER_FULLY_SYNCED
import fr.harmoniamk.statsmkworld.usecase.SyncProgressCallback
import fr.harmoniamk.statsmkworld.usecase.SyncStep
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

@HiltViewModel(assistedFactory = PlayerProfileViewModel.Factory::class)
class PlayerProfileViewModel @AssistedInject constructor(
    private val seasonRepository: SeasonRepositoryInterface,
    @Assisted val id: String,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val fetchUseCase: FetchUseCaseInterface,
    private val discordRepository: DiscordRepositoryInterface,
    private val mkCentralRepository: MKCentralRepositoryInterface,
    private val notificationRepository: NotificationRepositoryInterface,
    private val allyRepository: AllyRepositoryInterface,
    private val currentRoleUseCase: CurrentRoleUseCaseInterface,
    private val remoteConfigRepository: RemoteConfigRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: String): PlayerProfileViewModel
    }

    data class State(
        val currentPlayer: MKCPlayer? = null,
        val player: MKCPlayer? = null,
        val buttonVisible: Boolean = false,
        val isAlly: Boolean = false,
        val role: Role? = null,
        // Manager MKCentral non leader : libellé propre, mêmes droits que le rôle affiché.
        val isManager: Boolean = false,
        val lastUpdate: String? = null,
        val showMenu: Boolean = false,
        @StringRes val dialogTitle: Int? = null,
        @StringRes val confirmDialog: Int? = null,
        @StringRes val adminButtonLabel: Int? = null,
        val isMatrixMode: Boolean = false,
        val debugPlayerId: String = "",
        val notificationsEnabled: Boolean? = null,
        val hasMultiRoster: Boolean = false,
        val multiRosterEnabled: Boolean = false,
        // Fiche MKCentral illisible : message et nouvel essai à la place du loader.
        val loadError: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    private val _retry = MutableStateFlow(0)
    private var roleSwitches = 0
    private var isSwitchingRole = false
    // Conflaté : le retour n'est pas perdu si l'activité est recréée.
    private val _backToLogin = Channel<Unit>(Channel.CONFLATED)
    private val _toast = MutableSharedFlow<Int>()
    val toast = _toast.asSharedFlow()
    private val _showNotif = MutableSharedFlow<Boolean>()
    val backToLogin = _backToLogin.receiveAsFlow()
    val showNotif = _showNotif.asSharedFlow()
    private val _restartRequired = MutableSharedFlow<Unit>()
    val restartRequired = _restartRequired.asSharedFlow()

    private val displayedPlayer = combine(dataStoreRepository.mkcPlayer, _retry) { player, _ -> player }.mapNotNull {
        _state.value = _state.value.copy(currentPlayer = it)
        when (id) {
            Routes.ME_ID -> it
            else -> mkCentralRepository.getPlayer(id).successResponse
                .also { player -> if (player == null) _state.value = _state.value.copy(loadError = true) }
        }
    }

    // Équipe, joueurs et réglage observés : une synchro écran ouvert met à jour rôle et multi-roster.
    val state = combine(
        displayedPlayer,
        dataStoreRepository.mkcTeam,
        databaseRepository.getPlayers().distinctUntilChanged(),
        dataStoreRepository.multiRosterEnabled.distinctUntilChanged()
    ) { player, team, localPlayers, multiRosterEnabled -> Sources(player, team, localPlayers, multiRosterEnabled) }
        // Une rafale d'écritures de synchro ne doit pas empiler les lectures de rôle.
        .conflate()
        .transform { (it, team, localPlayers, multiRosterEnabled) ->
            val mkWorldRosters = team?.mkWorldRosters().orEmpty()

            val hasMultiRoster = mkWorldRosters.size > 1

            val players = mkWorldRosters.flatMap { it.players }

            val canAlly = !players.map { it.playerId }.contains(id) && id != Routes.ME_ID

            val isAlly = localPlayers.singleOrNull { it.id == id }?.isAlly == true

            val lastUpdate = dataStoreRepository.lastUpdate.firstOrNull()
                ?.takeIf { time -> id == Routes.ME_ID && time > NEVER_FULLY_SYNCED }
                ?.let { time -> lastUpdateLabel(time) }
            val matrixMode = dataStoreRepository.matrixMode.firstOrNull()
            val notificationsActivated = dataStoreRepository.notifEnabled.firstOrNull() == true
            // La fiche s'affiche sur les données locales, sans attendre le rôle (réseau lent ou muet).
            // Copie : dialogues et identifiant Debug survivent aux réémissions.
            emit(
                _state.value.copy(
                    loadError = false,
                    player = it,
                    isAlly = isAlly,
                    buttonVisible = _state.value.buttonVisible && !isAlly,
                    showMenu = id == Routes.ME_ID,
                    lastUpdate = lastUpdate,
                    isMatrixMode = matrixMode == true,
                    hasMultiRoster = hasMultiRoster,
                    multiRosterEnabled = multiRosterEnabled,
                    notificationsEnabled = notificationRepository.notificationsEnabled && notificationsActivated
                )
            )

            val switchesBeforeRead = roleSwitches
            val fbRole = team?.let { t ->
                firebaseRepository.getRole(t.id.toString(), it.id.toString())
                    // Lecture en échec : le rôle de Room reste.
                    ?: localPlayers.singleOrNull { p -> p.id == it.id.toString() }?.role
            }
            // Sa propre fiche n'a aucun bouton réservé à un rôle : pas de seconde lecture.
            val isMe = id == Routes.ME_ID || id == _state.value.currentPlayer?.id?.toString()
            val currentRole = if (isMe) Role.MEMBER else currentRoleUseCase.currentRole()
            val isLeader = currentRole == Role.LEADER

            val rolePlayer = players
                .singleOrNull { player -> player.playerId == it.id.toString() }

            val roleValue = when {
                fbRole == Role.LEADER.firebaseValue || rolePlayer?.leader == true || rolePlayer?.manager == true -> Role.LEADER
                else -> Role.fromFirebase(fbRole ?: Role.MEMBER.firebaseValue)
            }

            // Affichage seul : un manager MKCentral non leader garde les droits du rôle RTDB 2.
            val isManager = roleValue == Role.LEADER && rolePlayer?.leader != true && rolePlayer?.manager == true

            val inTeam = it.mkWorldRosters().any { roster -> roster.teamID.toString() == team?.id?.toString() }
            // Seuls les champs du rôle : un réglage changé pendant la lecture est conservé.
            val computed = _state.value.copy(
                buttonVisible = canAlly && !_state.value.isAlly && currentRole >= Role.ADMIN,
                role = roleValue.takeIf { inTeam },
                isManager = isManager && inTeam,
                adminButtonLabel = roleValue.takeIf { role -> role != Role.LEADER && isLeader && !isMe && inTeam }?.let {
                    when (it) {
                        Role.ADMIN -> R.string.switch_to_member
                        else -> R.string.switch_to_admin
                    }
                }
            )
            // Rôle basculé pendant la lecture : la valeur lue est périmée, l'écran garde la nouvelle.
            emit(
                if (roleSwitches == switchesBeforeRead) computed
                else computed.copy(role = _state.value.role, isManager = _state.value.isManager, adminButtonLabel = _state.value.adminButtonLabel)
            )
        }
        .mergedStateIn(viewModelScope, _state)

    private data class Sources(
        val player: MKCPlayer,
        val team: MKCTeam?,
        val localPlayers: List<PlayerEntity>,
        val multiRosterEnabled: Boolean
    )

    init {
        viewModelScope.launch {
            // Lu avant la copie de l'état : sinon un état périmé (sans joueur) serait réécrit.
            val debugPlayerId = remoteConfigRepository.debugPlayerId()
            _state.value = _state.value.copy(debugPlayerId = debugPlayerId)
        }
        dataStoreRepository.lastUpdate
            .filter { it > NEVER_FULLY_SYNCED }
            .onEach {
                _state.value = _state.value.copy(lastUpdate = lastUpdateLabel(it))
            }
            .launchIn(viewModelScope)
    }

    private fun lastUpdateLabel(time: Long): String = Date(time).displayedString("dd/MM/yyyy - HH:mm")

    fun onRetry() {
        _state.value = _state.value.copy(loadError = false)
        _retry.value++
    }

    fun onAddAlly() {
        viewModelScope.launch {
            val role = currentRoleUseCase.currentRoleOrNull()
            if (role == null || role < Role.ADMIN) {
                _toast.emit(if (role == null) R.string.team_add_ally_error else R.string.team_role_insufficient)
                return@launch
            }
            state.value.player?.let {
                when (allyRepository.addAlly(it)) {
                    true -> _state.value = _state.value.copy(buttonVisible = false, isAlly = true)
                    else -> _toast.emit(R.string.team_add_ally_error)
                }
            }
        }
    }

    fun onSwitchRole() {
        // Un second appui sur réseau lent annulerait la première bascule.
        if (isSwitchingRole) return
        isSwitchingRole = true
        // Rôle affiché au clic, avant toute lecture réseau.
        val shownRole = state.value.role
        _state.value = _state.value.copy(dialogTitle = R.string.role_loading)
        viewModelScope.launch {
            switchRole(shownRole)
        }.invokeOnCompletion {
            isSwitchingRole = false
            _state.value = _state.value.copy(dialogTitle = null)
        }
    }

    private suspend fun switchRole(shownRole: Role?) {
        val currentRole = currentRoleUseCase.currentRoleOrNull()
        // Rôle illisible (hors ligne) : erreur signalée, pas de sortie muette.
        if (currentRole == null) _toast.emit(R.string.team_role_error)
        if (currentRole != Role.LEADER) return
        val newRole = when (shownRole) {
            Role.MEMBER -> Role.ADMIN.firebaseValue
            else -> Role.MEMBER.firebaseValue
        }
        // Membre arrivé depuis la dernière synchro : absent de Room, identité tirée de la fiche.
        val local = databaseRepository.getPlayer(id).firstOrNull()
        val member = local?.let { User(it) } ?: state.value.player?.let { User(it) } ?: return
        val team = dataStoreRepository.mkcTeam.firstOrNull()
        // En échec, Room et l'écran restent inchangés.
        if (team == null || !firebaseRepository.updateUserRole(team.id.toString(), member.id, newRole, member)) {
            _toast.emit(R.string.team_role_error)
            return
        }
        local?.let { databaseRepository.updateUser(it.id, newRole) }
        roleSwitches++
        _state.value = _state.value.copy(
            adminButtonLabel = when (newRole) {
                Role.MEMBER.firebaseValue -> R.string.switch_to_admin
                else -> R.string.switch_to_member
            },
            role = Role.fromFirebase(newRole),
            isManager = false
        )
    }

    fun onRefresh() {
        viewModelScope.launch {
            try {
                dataStoreRepository.mkcPlayer.firstOrNull()?.id?.let { playerId ->
                    fetchUseCase.fetchData(playerId.toString(), object : SyncProgressCallback {
                        override fun onStep(step: SyncStep) {
                            _state.value = _state.value.copy(dialogTitle = when (step) {
                                SyncStep.FETCH_PLAYER -> R.string.fetch_player
                                SyncStep.FETCH_TEAM -> R.string.fetch_team
                                SyncStep.FETCH_ALLIES -> R.string.fetch_allies
                                SyncStep.FETCH_TEAMS -> R.string.fetch_opponents
                                SyncStep.FETCH_WARS -> R.string.fetch_wars
                                SyncStep.FETCH_SEASONS -> R.string.fetch_seasons
                                SyncStep.DONE -> R.string.fetch_done
                            })
                        }

                        override fun onError(step: SyncStep) {
                            viewModelScope.launch {
                                // Sans roster mkworld, la synchro s'arrête à l'équipe : ce n'est pas un échec.
                                val noRoster = step == SyncStep.FETCH_TEAM &&
                                        dataStoreRepository.mkcPlayer.firstOrNull()?.mkWorldRoster() == null
                                if (!noRoster) _toast.emit(R.string.sync_error)
                            }
                        }
                    })
                }
            } finally {
                // Loader retiré sur tous les chemins (succès, échec, joueur sans roster).
                _state.value = _state.value.copy(dialogTitle = null)
                // Recalcul après synchro : rôle, équipe et multi-roster ne réémettent pas forcément le joueur.
                _retry.value++
            }
        }
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            // La déconnexion efface Room et les marques : une war non envoyée serait perdue.
            val message = when (dataStoreRepository.pendingWars.firstOrNull().isNullOrEmpty()) {
                true -> R.string.logout_confirm
                else -> R.string.logout_pending_war
            }
            _state.value = _state.value.copy(confirmDialog = message)
        }
    }

    fun dismissPopup() {
        _state.value = _state.value.copy(confirmDialog = null)
    }

    fun onLogout() {
        viewModelScope.launch {
            _state.value = _state.value.copy(confirmDialog = null, dialogTitle = R.string.logout)
            val token = dataStoreRepository.accessToken.firstOrNull().orEmpty()
            // Hors de toute synchro (worker compris), qui réécrirait après l'effacement ; jusqu'au bout.
            withContext(NonCancellable) {
                fetchUseCase.closeSession {
                    databaseRepository.clearTeams()
                    databaseRepository.clearPlayers()
                    databaseRepository.clearWars()
                    databaseRepository.clearSeasons()
                    dataStoreRepository.clearAll()
                    seasonRepository.select(SeasonFilter.Default)
                }
            }
            // Effacé avant la révocation : app tuée pendant l'attente réseau = session bien fermée.
            if (token.isNotEmpty()) discordRepository.revokeToken(token)
            _backToLogin.send(Unit)
        }
    }

    fun onNotification() {
        viewModelScope.launch {
            when {
                !notificationRepository.notificationsEnabled -> {
                    // Intention retenue : l'interrupteur s'allume dès que le système autorise.
                    dataStoreRepository.setNotificationsEnabled(true)
                    _showNotif.emit(notificationRepository.notifAlreadyRequested.firstOrNull() == true)
                }
                dataStoreRepository.notifEnabled.firstOrNull() != true -> {
                    dataStoreRepository.setNotificationsEnabled(true)
                    _state.value = _state.value.copy(notificationsEnabled = true)
                }

                else -> {
                    dataStoreRepository.setNotificationsEnabled(false)
                    _state.value = _state.value.copy(notificationsEnabled = false)
                }
            }
        }
    }

    fun onNotificationRequested() {
        viewModelScope.launch { notificationRepository.setNotifAlreadyRequested() }
    }

    fun onMultiRoster() {
        viewModelScope.launch {
            when (dataStoreRepository.multiRosterEnabled.firstOrNull()) {
                true -> {
                    dataStoreRepository.setMultiRosterEnabled(false)
                    _state.value = _state.value.copy(multiRosterEnabled = false)
                }

                else -> {
                    dataStoreRepository.setMultiRosterEnabled(true)
                    _state.value = _state.value.copy(multiRosterEnabled = true)
                }

            }
            _restartRequired.emit(Unit)

        }
    }

    fun onResume() {
        viewModelScope.launch {
            val enabled = notificationRepository.notificationsEnabled && dataStoreRepository.notifEnabled.firstOrNull() == true
            _state.value = _state.value.copy(notificationsEnabled = enabled)
        }
    }
}
