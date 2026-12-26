package fr.harmoniamk.statsmkworld.screen.debug

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.datasource.network.MKCentralDataSourceInterface
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.MissingPlayer
import fr.harmoniamk.statsmkworld.model.local.OfficialWarCandidate
import fr.harmoniamk.statsmkworld.model.local.TestWarParams
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.local.UnknownOpponentDiagnostic
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DiagnosticRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.PDFRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.RemoteConfigRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorkerRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorldRecordsRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.FetchUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.LoginUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.SyncProgressCallback
import fr.harmoniamk.statsmkworld.usecase.SyncStep
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DebugViewModel @Inject constructor(
    private val fetchUseCase: FetchUseCaseInterface,
    private val loginUseCase: LoginUseCaseInterface,
    private val diagnosticRepository: DiagnosticRepositoryInterface,
    private val mkCentralDataSource: MKCentralDataSourceInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val worldRecordsRepository: WorldRecordsRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val pdfRepository: PDFRepositoryInterface,
    private val workerRepository: WorkerRepositoryInterface,
    private val remoteConfigRepository: RemoteConfigRepositoryInterface
) : ViewModel() {

    private val _sharedToast = MutableSharedFlow<DebugMessage>()
    private val _sharedLoading = MutableStateFlow<DebugMessage?>(null)

    private val _sendNotif = MutableSharedFlow<Unit>()
    private val _diagnostics = MutableStateFlow<List<UnknownOpponentDiagnostic>>(emptyList())
    private val _missingPlayers = MutableStateFlow<List<MissingPlayer>>(emptyList())
    private val _officialWars = MutableStateFlow(OfficialWarsState())
    private val _officialWarsMigrated = MutableSharedFlow<Map<Tournament, Int>>()

    val sendNotif = _sendNotif.asSharedFlow()
    val sharedToast = _sharedToast.asSharedFlow()
    val sharedLoading = _sharedLoading.asStateFlow()
    val diagnostics = _diagnostics.asStateFlow()
    val missingPlayers = _missingPlayers.asStateFlow()
    val officialWars = _officialWars.asStateFlow()
    val officialWarsMigrated = _officialWarsMigrated.asSharedFlow()

    val sharedMatrixMode = dataStoreRepository.matrixMode

    fun onUpdateTags() {
        viewModelScope.launch {
            fetchUseCase.fetchTags()
            _sharedToast.emit(DebugMessage(R.string.debug_toast_tags_updated))
        }
    }

    fun onMatrix(playerId: String) {
        viewModelScope.launch {
            if (playerId.isEmpty()) {
                _sharedToast.emit(DebugMessage(R.string.debug_toast_player_id_required))
                return@launch
            }

            _sharedLoading.emit(DebugMessage(R.string.debug_loading_fetch_player))
            val player = fetchUseCase.fetchPlayer(playerId)
            if (player == null) {
                _sharedLoading.emit(null)
                _sharedToast.emit(DebugMessage(R.string.debug_toast_sync_fail_player))
                return@launch
            }
            if (player.rosters?.any { it.game == "mkworld" } != true) {
                _sharedLoading.emit(null)
                _sharedToast.emit(DebugMessage(R.string.debug_toast_no_mkworld_roster))
                return@launch
            }

            val syncedTeamId = loginUseCase.login(player, player.discord?.discordID.orEmpty(), object : SyncProgressCallback {
                override fun onStep(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedLoading.emit(when (step) {
                            SyncStep.FETCH_PLAYER -> DebugMessage(R.string.debug_loading_fetch_player)
                            SyncStep.FETCH_TEAM -> DebugMessage(R.string.debug_loading_fetch_team)
                            SyncStep.FETCH_ALLIES -> DebugMessage(R.string.debug_loading_fetch_allies)
                            SyncStep.FETCH_TEAMS -> DebugMessage(R.string.debug_loading_fetch_teams)
                            SyncStep.FETCH_WARS -> DebugMessage(R.string.debug_loading_fetch_wars)
                            SyncStep.FETCH_SEASONS -> DebugMessage(R.string.debug_loading_fetch_seasons)
                            SyncStep.DONE -> DebugMessage(R.string.debug_loading_done)
                        })
                    }
                }
                override fun onError(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedToast.emit(DebugMessage(R.string.debug_toast_sync_fail_step, step.toString()))
                    }
                }
            })

            _sharedLoading.emit(null)
            // Synchro en échec : mode matrice non activé (le toast d'erreur vient du callback).
            syncedTeamId?.let {
                dataStoreRepository.setMatrixMode(true)
                _sharedToast.emit(DebugMessage(R.string.debug_toast_matrix_on))
            }
        }
    }

    fun onMatrixEnd() {
        viewModelScope.launch {
            val debugPlayerId = remoteConfigRepository.debugPlayerId()
            if (debugPlayerId.isEmpty()) return@launch
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_matrix_exit))
            val syncedTeamId = fetchUseCase.fetchData(debugPlayerId, object : SyncProgressCallback {
                override fun onStep(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedLoading.emit(when (step) {
                            SyncStep.FETCH_PLAYER -> DebugMessage(R.string.debug_loading_fetch_player)
                            SyncStep.FETCH_TEAM -> DebugMessage(R.string.debug_loading_fetch_team)
                            SyncStep.FETCH_ALLIES -> DebugMessage(R.string.debug_loading_fetch_allies)
                            SyncStep.FETCH_TEAMS -> DebugMessage(R.string.debug_loading_fetch_teams)
                            SyncStep.FETCH_WARS -> DebugMessage(R.string.debug_loading_fetch_wars)
                            SyncStep.FETCH_SEASONS -> DebugMessage(R.string.debug_loading_fetch_seasons)
                            SyncStep.DONE -> DebugMessage(R.string.debug_loading_done)
                        })
                    }
                }
                override fun onError(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedToast.emit(DebugMessage(R.string.debug_toast_sync_fail_step, step.toString()))
                    }
                }
            })
            // Synchro en échec : on reste en mode matrice (le toast d'erreur vient du callback).
            if (syncedTeamId != null) dataStoreRepository.setMatrixMode(false)
            _sharedLoading.emit(null)
        }
    }

    // Vide seulement l'équipe MKCentral (DataStore) ; joueur et token conservés.
    fun onClearDataStore() {
        viewModelScope.launch {
            dataStoreRepository.clearTeam()
            _sharedToast.emit(DebugMessage(R.string.debug_toast_team_cleared))
        }
    }

    // Armé ici, le vidage a lieu au clic sur « Démarrer la war » (assistant sans accès au menu Debug).
    fun onArmClearTeamOnWarStart() {
        viewModelScope.launch {
            dataStoreRepository.setClearTeamOnWarStart(true)
            _sharedToast.emit(DebugMessage(R.string.debug_toast_team_clear_armed))
        }
    }

    fun onDeleteRoomPlayer(playerId: String) {
        viewModelScope.launch {
            if (playerId.isEmpty()) {
                _sharedToast.emit(DebugMessage(R.string.debug_toast_player_id_required))
                return@launch
            }
            databaseRepository.deletePlayer(playerId)
            _sharedToast.emit(DebugMessage(R.string.debug_toast_room_player_deleted, playerId))
        }
    }

    fun onInvalidateToken() {
        viewModelScope.launch {
            dataStoreRepository.setAccessToken("invalid_token")
            _sharedToast.emit(DebugMessage(R.string.debug_toast_token_invalidated))
        }
    }

    fun onNotif() {
        viewModelScope.launch {
            if (dataStoreRepository.notifEnabled.firstOrNull() == true)
                _sendNotif.emit(Unit)
        }

    }

    fun onRunUpdateWorker() {
        workerRepository.launchUpdateDataNow()
        viewModelScope.launch { _sharedToast.emit(DebugMessage(R.string.debug_toast_worker_requested)) }
    }

    fun onManageTransferts() {
        flowOf(Unit)
            .onEach { _sharedLoading.emit(DebugMessage(R.string.debug_loading_transfers)) }
            .flatMapLatest { fetchUseCase.manageTransferts() }
            .onEach {
                _sharedLoading.emit(null)
            }.launchIn(viewModelScope)
    }

    fun onMigrateOpponents() {
        flowOf(Unit)
            .onEach { _sharedLoading.emit(DebugMessage(R.string.debug_loading_migrate_opponents)) }
            .flatMapLatest { fetchUseCase.migrateOpponentsToRoster() }
            .onEach {
                _sharedLoading.emit(null)
                _sharedToast.emit(DebugMessage(R.string.debug_toast_migrate_opponents_done))
            }.launchIn(viewModelScope)
    }

    fun onDiagnoseUnknownOpponents() {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_diag_opponents))
            _diagnostics.value = diagnosticRepository.diagnoseUnknownOpponents()
            _sharedLoading.emit(null)
            _sharedToast.emit(DebugMessage(R.string.debug_toast_unknown_opponents, _diagnostics.value.size))
        }
    }

    fun onReattributeOpponent(hostRosterId: String, warId: Long, rawId: String, newId: String) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_reattribute))
            diagnosticRepository.reattributeOpponent(hostRosterId, warId, rawId, newId)
            _diagnostics.value = diagnosticRepository.diagnoseUnknownOpponents()
            _sharedLoading.emit(null)
            _sharedToast.emit(DebugMessage(R.string.debug_toast_reattributed))
        }
    }

    fun onDeleteWar(hostRosterId: String, warId: Long) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_delete_war))
            diagnosticRepository.deleteWar(hostRosterId, warId)
            _diagnostics.value = diagnosticRepository.diagnoseUnknownOpponents()
            _sharedLoading.emit(null)
            _sharedToast.emit(DebugMessage(R.string.debug_toast_war_deleted))
        }
    }

    fun onDiagnoseMissingPlayers() {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_diag_players))
            _missingPlayers.value = diagnosticRepository.diagnoseMissingPlayers()
            _sharedLoading.emit(null)
            _sharedToast.emit(DebugMessage(R.string.debug_toast_missing_players, _missingPlayers.value.size))
        }
    }

    fun onAddMissingPlayerAsAlly(playerId: String) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_add_ally))
            diagnosticRepository.addMissingPlayerAsAlly(playerId)
            _missingPlayers.value = diagnosticRepository.diagnoseMissingPlayers()
            _sharedLoading.emit(null)
            _sharedToast.emit(DebugMessage(R.string.debug_toast_ally_added))
        }
    }

    fun onPreviewOfficialWars() {
        viewModelScope.launch {
            _officialWars.value = OfficialWarsState(loadingRes = R.string.debug_official_wars_loading_preview)
            _officialWars.value = OfficialWarsState(candidates = diagnosticRepository.findOfficialWarCandidates())
        }
    }

    fun onToggleOfficialWar(warId: Long) {
        _officialWars.value = _officialWars.value.let { state ->
            state.copy(
                excludedWarIds = when (warId in state.excludedWarIds) {
                    true -> state.excludedWarIds - warId
                    else -> state.excludedWarIds + warId
                }
            )
        }
    }

    fun onConfirmOfficialWars() {
        viewModelScope.launch {
            val selected = _officialWars.value.selectedCandidates
            _officialWars.value = _officialWars.value.copy(loadingRes = R.string.debug_official_wars_loading_migration)
            val summary = diagnosticRepository.migrateOfficialWars(selected)
            _officialWars.value = OfficialWarsState()
            _officialWarsMigrated.emit(summary)
            (selected.size - summary.values.sum()).takeIf { it > 0 }?.let {
                _sharedToast.emit(DebugMessage(R.string.debug_toast_wars_not_migrated, it))
            }
        }
    }

    fun onCancelOfficialWars() {
        _officialWars.value = OfficialWarsState()
    }

    fun onCreateTestWar(params: TestWarParams) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_create_test_war))
            val created = diagnosticRepository.createTestWar(params)
            _sharedLoading.emit(null)
            _sharedToast.emit(if (created) DebugMessage(R.string.debug_toast_test_war_created) else DebugMessage(R.string.debug_toast_test_war_failed))
        }
    }

    fun loadWRs() {
        viewModelScope.launch {
            worldRecordsRepository.getCurrentWRs()
        }
    }

    fun onUpdateBotData() {
        dataStoreRepository.mkcTeam
            .onEach {
                firebaseRepository.getUsers(it.id.toString()).forEach { user ->
                    mkCentralDataSource.getPlayer(user.id).successResponse?.let { player ->
                        val newUser = user.copy(
                            discordId = player.discord?.discordID.orEmpty(),
                            name = player.name
                        )
                        firebaseRepository.writeUser(it.id.toString(), newUser)
                    }
                }
            }.launchIn(viewModelScope)
    }

    // Libellé résolu par l'écran : id de ressource + arguments de format.
    class DebugMessage(@StringRes val res: Int, vararg val args: Any)

    data class OfficialWarsState(
        val candidates: List<OfficialWarCandidate>? = null,
        val excludedWarIds: Set<Long> = emptySet(),
        @StringRes val loadingRes: Int? = null,
    ) {
        val selectedCandidates: List<OfficialWarCandidate>
            get() = candidates.orEmpty().filterNot { it.war.id in excludedWarIds }
    }
}
