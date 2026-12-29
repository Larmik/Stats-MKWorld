package fr.harmoniamk.statsmkworld.screen.debug

import androidx.annotation.AnyRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.model.local.MissingPlayer
import fr.harmoniamk.statsmkworld.model.local.OfficialWarCandidate
import fr.harmoniamk.statsmkworld.model.local.TestWarParams
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.local.UnknownOpponentDiagnostic
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DiagnosticRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.RemoteConfigRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorkerRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.FetchUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.LoginUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.SyncProgressCallback
import fr.harmoniamk.statsmkworld.usecase.SyncStep
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class DebugViewModel @Inject constructor(
    private val fetchUseCase: FetchUseCaseInterface,
    private val loginUseCase: LoginUseCaseInterface,
    private val diagnosticRepository: DiagnosticRepositoryInterface,
    private val mkCentralRepository: MKCentralRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val workerRepository: WorkerRepositoryInterface,
    private val remoteConfigRepository: RemoteConfigRepositoryInterface,
    private val warPlayersUseCase: WarPlayersUseCaseInterface
) : ViewModel() {

    private val _sharedToast = MutableSharedFlow<DebugMessage>()
    private val _sharedLoading = MutableStateFlow<DebugMessage?>(null)

    private val _sendNotif = MutableSharedFlow<Unit>()
    private val _diagnostics = MutableStateFlow<List<UnknownOpponentDiagnostic>>(emptyList())
    private val _missingPlayers = MutableStateFlow<List<MissingPlayer>>(emptyList())
    private val _ambiguousWars = MutableStateFlow<List<WarDetails>>(emptyList())
    private val _officialWars = MutableStateFlow(OfficialWarsState())
    private val _officialWarsMigrated = MutableSharedFlow<Map<Tournament, Int>>()

    val sendNotif = _sendNotif.asSharedFlow()
    val sharedToast = _sharedToast.asSharedFlow()
    val sharedLoading = _sharedLoading.asStateFlow()
    val diagnostics = _diagnostics.asStateFlow()
    val missingPlayers = _missingPlayers.asStateFlow()
    val ambiguousWars = _ambiguousWars.asStateFlow()
    val officialWars = _officialWars.asStateFlow()
    val officialWarsMigrated = _officialWarsMigrated.asSharedFlow()

    val sharedMatrixMode = dataStoreRepository.matrixMode

    fun onUpdateTags() {
        viewModelScope.launch {
            val updated = diagnosticRepository.fetchTags()
            val uid = firebaseRepository.currentUid()
            _sharedToast.emit(
                when {
                    updated == true -> DebugMessage(R.string.debug_toast_tags_updated)
                    // Écriture réservée aux UID listés en base : le refus donne celui à y ajouter.
                    updated == false && uid.isNotEmpty() -> DebugMessage(R.string.debug_toast_tags_failed, uid)
                    else -> DebugMessage(R.string.debug_toast_tags_error)
                }
            )
        }
    }

    fun onMatrix(playerId: String) {
        viewModelScope.launch {
            if (playerId.isEmpty()) {
                _sharedToast.emit(DebugMessage(R.string.debug_toast_player_id_required))
                return@launch
            }

            _sharedLoading.emit(DebugMessage(R.string.fetch_player))
            val player = mkCentralRepository.getPlayer(playerId).successResponse
            if (player == null) {
                _sharedLoading.emit(null)
                _sharedToast.emit(DebugMessage(R.string.debug_toast_sync_fail_player))
                return@launch
            }
            if (player.mkWorldRoster() == null) {
                _sharedLoading.emit(null)
                _sharedToast.emit(DebugMessage(R.string.debug_toast_no_mkworld_roster))
                return@launch
            }

            val syncedTeamId = loginUseCase.loginOrRestore(player, player.discord?.discordID.orEmpty(), syncProgressCallback())

            _sharedLoading.emit(null)
            // Synchro en échec : mode matrice non activé (le toast d'erreur vient du callback).
            syncedTeamId?.let {
                dataStoreRepository.setMatrixMode(true)
                _sharedToast.emit(DebugMessage(R.string.debug_toast_matrix_on))
            }
        }
    }

    /** Suivi d'une synchro : loader par étape, toast à l'échec. */
    private fun syncProgressCallback() = object : SyncProgressCallback {
        override fun onStep(step: SyncStep) {
            viewModelScope.launch {
                _sharedLoading.emit(when (step) {
                    SyncStep.FETCH_PLAYER -> DebugMessage(R.string.fetch_player)
                    SyncStep.FETCH_TEAM -> DebugMessage(R.string.fetch_team)
                    SyncStep.FETCH_ALLIES -> DebugMessage(R.string.fetch_allies)
                    SyncStep.FETCH_TEAMS -> DebugMessage(R.string.fetch_opponents)
                    SyncStep.FETCH_WARS -> DebugMessage(R.string.fetch_wars)
                    SyncStep.FETCH_SEASONS -> DebugMessage(R.string.fetch_seasons)
                    SyncStep.DONE -> DebugMessage(R.string.debug_loading_done)
                })
            }
        }
        override fun onError(step: SyncStep) {
            viewModelScope.launch {
                _sharedToast.emit(DebugMessage(R.string.debug_toast_sync_fail_step, step.toString()))
            }
        }
    }

    fun onMatrixEnd() {
        viewModelScope.launch {
            val debugPlayerId = remoteConfigRepository.debugPlayerId()
            if (debugPlayerId.isEmpty()) {
                _sharedToast.emit(DebugMessage(R.string.debug_toast_no_debug_player))
                return@launch
            }
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_matrix_exit))
            val syncedTeamId = loginUseCase.restoreOnFailure {
                fetchUseCase.fetchData(debugPlayerId, syncProgressCallback(), allowPartial = true)
            }
            // Synchro en échec (hors échec partiel, toléré) : on reste en mode matrice (le toast d'erreur vient du callback).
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
            else _sharedToast.emit(DebugMessage(R.string.debug_toast_notif_disabled))
        }
    }

    fun onRunUpdateWorker() {
        workerRepository.launchUpdateDataNow()
        viewModelScope.launch { _sharedToast.emit(DebugMessage(R.string.debug_toast_worker_requested)) }
    }

    fun onManageTransferts() {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_transfers))
            val success = diagnosticRepository.manageTransferts()
            _sharedLoading.emit(null)
            _sharedToast.emit(outcome(success, R.string.debug_toast_transfers_done))
        }
    }

    fun onDiagnoseUnknownOpponents() {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_diag_opponents))
            val diagnostics = diagnosticRepository.diagnoseUnknownOpponents()
            diagnostics?.let { _diagnostics.value = it }
            _sharedLoading.emit(null)
            _sharedToast.emit(diagnostics?.let { DebugMessage(R.plurals.debug_toast_unknown_opponents, it.size, count = it.size) }
                ?: DebugMessage(R.string.debug_toast_operation_failed))
        }
    }

    fun onReattributeOpponent(hostRosterId: String, warId: Long, rawId: String, newId: String) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_reattribute))
            val done = diagnosticRepository.reattributeOpponent(hostRosterId, warId, rawId, newId)
            diagnosticRepository.diagnoseUnknownOpponents()?.let { _diagnostics.value = it }
            _sharedLoading.emit(null)
            _sharedToast.emit(outcome(done, R.string.debug_toast_reattributed))
        }
    }

    fun onDeleteWar(hostRosterId: String, warId: Long) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_delete_war))
            val deleted = diagnosticRepository.deleteWar(hostRosterId, warId)
            diagnosticRepository.diagnoseUnknownOpponents()?.let { _diagnostics.value = it }
            _sharedLoading.emit(null)
            _sharedToast.emit(outcome(deleted, R.string.debug_toast_war_deleted))
        }
    }

    fun onRepairOrphanIds() {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_orphan_ids))
            val report = diagnosticRepository.repairOrphanTeamIds()
            report?.let { _ambiguousWars.value = it.ambiguous.map { war -> WarDetails(war) } }
            _sharedLoading.emit(null)
            _sharedToast.emit(when {
                report == null -> DebugMessage(R.string.debug_toast_operation_failed)
                report.failed > 0 -> DebugMessage(R.plurals.debug_toast_orphan_ids_failed, report.failed, report.repaired, report.ambiguous.size, count = report.failed)
                else -> DebugMessage(R.plurals.debug_toast_orphan_ids, report.repaired, report.ambiguous.size, count = report.repaired)
            })
        }
    }

    fun onDiagnoseMissingPlayers() {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_diag_players))
            val missingPlayers = diagnosticRepository.diagnoseMissingPlayers()
            missingPlayers?.let { _missingPlayers.value = it }
            _sharedLoading.emit(null)
            _sharedToast.emit(missingPlayers?.let { DebugMessage(R.plurals.debug_toast_missing_players, it.size, count = it.size) }
                ?: DebugMessage(R.string.debug_toast_operation_failed))
        }
    }

    fun onAddMissingPlayerAsAlly(playerId: String) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_add_ally))
            val added = diagnosticRepository.addMissingPlayerAsAlly(playerId)
            diagnosticRepository.diagnoseMissingPlayers()?.let { _missingPlayers.value = it }
            _sharedLoading.emit(null)
            _sharedToast.emit(outcome(added, R.string.debug_toast_ally_added))
        }
    }

    fun onPreviewOfficialWars() {
        viewModelScope.launch {
            _officialWars.value = OfficialWarsState(loadingRes = R.string.debug_official_wars_loading_preview)
            val candidates = diagnosticRepository.findOfficialWarCandidates()
            _officialWars.value = OfficialWarsState(candidates = candidates)
            if (candidates == null) _sharedToast.emit(DebugMessage(R.string.debug_toast_operation_failed))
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
                _sharedToast.emit(DebugMessage(R.plurals.debug_toast_wars_not_migrated, it, count = it))
            }
        }
    }

    fun onCancelOfficialWars() {
        _officialWars.value = OfficialWarsState()
    }

    fun onCreateTestWar(params: TestWarParams) {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_create_test_war))
            // Comme à la création d'une war : currentWar relus et wars en cours ; au-delà de 5 s, Room fait foi.
            val activeWarIds = withTimeoutOrNull(5_000L) {
                warPlayersUseCase.refreshCurrentWars()
                warPlayersUseCase.activeWarIds().firstOrNull()
            }
            val created = diagnosticRepository.createTestWar(params, activeWarIds)
            _sharedLoading.emit(null)
            _sharedToast.emit(if (created) DebugMessage(R.string.debug_toast_test_war_created) else DebugMessage(R.string.debug_toast_test_war_failed))
        }
    }

    fun onUpdateBotData() {
        viewModelScope.launch {
            _sharedLoading.emit(DebugMessage(R.string.debug_loading_bot_data))
            val success = diagnosticRepository.updateBotData()
            _sharedLoading.emit(null)
            _sharedToast.emit(outcome(success, R.string.debug_toast_bot_data_updated))
        }
    }

    private fun outcome(success: Boolean, @StringRes successRes: Int) =
        DebugMessage(if (success) successRes else R.string.debug_toast_operation_failed)

    // Libellé résolu par l'écran : id de ressource + arguments de format ; count = quantité d'un pluriel.
    class DebugMessage(@AnyRes val res: Int, vararg val args: Any, val count: Int? = null)

    data class OfficialWarsState(
        val candidates: List<OfficialWarCandidate>? = null,
        val excludedWarIds: Set<Long> = emptySet(),
        @StringRes val loadingRes: Int? = null,
    ) {
        val selectedCandidates: List<OfficialWarCandidate>
            get() = candidates.orEmpty().filterNot { it.war.id in excludedWarIds }
    }
}
