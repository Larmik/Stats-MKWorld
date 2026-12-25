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
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorldRecordsRepositoryInterface
import fr.harmoniamk.statsmkworld.model.ScoringConstants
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
    private val pdfRepository: PDFRepositoryInterface
) : ViewModel() {

    private val _sharedToast = MutableSharedFlow<String>()
    private val _sharedLoading = MutableStateFlow<String?>(null)

    private val _sendNotif = MutableSharedFlow<Unit>()
    private val _diagnostics = MutableStateFlow<List<UnknownOpponentDiagnostic>>(emptyList())
    private val _missingPlayers = MutableStateFlow<List<MissingPlayer>>(emptyList())
    private val _officialWars = MutableStateFlow(OfficialWarsState())
    private val _officialWarsMigrated = MutableSharedFlow<Map<Tournament, Int>>()

    private val _sessionStarted = MutableSharedFlow<Unit>()
    val sessionStarted = _sessionStarted.asSharedFlow()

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
            _sharedToast.emit("Tags mis à jour")
        }
    }

    fun onMatrix(playerId: String) {
        viewModelScope.launch {
            if (playerId.isEmpty()) {
                _sharedToast.emit("Il faut un ID de joueur pour cela")
                return@launch
            }

            _sharedLoading.emit("Récupération du joueur...")
            val player = fetchUseCase.fetchPlayer(playerId)
            if (player == null) {
                _sharedLoading.emit(null)
                _sharedToast.emit("Joueur introuvable")
                return@launch
            }
            if (player.rosters?.any { it.game == "mkworld" } != true) {
                _sharedLoading.emit(null)
                _sharedToast.emit("Pas de roster mkworld")
                return@launch
            }

            val syncedTeamId = loginUseCase.login(player, player.discord?.discordID.orEmpty(), object : SyncProgressCallback {
                override fun onStep(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedLoading.emit(when (step) {
                            SyncStep.FETCH_PLAYER -> "Récupération du joueur..."
                            SyncStep.FETCH_TEAM -> "Récupération de l'équipe..."
                            SyncStep.FETCH_ALLIES -> "Récupération des alliés..."
                            SyncStep.FETCH_TEAMS -> "Récupération des adversaires..."
                            SyncStep.FETCH_WARS -> "Récupération des wars..."
                            SyncStep.FETCH_SEASONS -> "Récupération des saisons..."
                            SyncStep.DONE -> "Terminé"
                        })
                    }
                }
                override fun onError(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedToast.emit("Échec de la synchro (étape $step)")
                    }
                }
            })

            _sharedLoading.emit(null)
            // Synchro en échec : mode matrice non activé (le toast d'erreur vient du callback).
            syncedTeamId?.let {
                dataStoreRepository.setMatrixMode(true)
                _sharedToast.emit("Matrice activée")
            }
        }
    }

    // Session sans OAuth depuis l'écran de connexion : même chemin que le login réel.
    // unlinkedDiscord : discordId vide (C-DiscordNonLié).
    fun onSession(playerId: String, unlinkedDiscord: Boolean) {
        viewModelScope.launch {
            val player = playerId.takeIf { it.isNotEmpty() }?.let { fetchUseCase.fetchPlayer(it) }
            if (player?.rosters?.any { it.game == "mkworld" } != true) {
                _sharedToast.emit("Joueur introuvable ou sans roster mkworld")
                return@launch
            }
            _sharedLoading.emit("Connexion...")
            val discordId = if (unlinkedDiscord) "" else player.discord?.discordID.orEmpty()
            val teamId = loginUseCase.login(player, discordId)
            _sharedLoading.emit(null)
            if (teamId == null) _sharedToast.emit("Échec de la synchro") else _sessionStarted.emit(Unit)
        }
    }

    fun onMatrixEnd() {
        viewModelScope.launch {
            _sharedLoading.emit("Sortie de la matrice...")
            val syncedTeamId = fetchUseCase.fetchData(ScoringConstants.DEBUG_PLAYER_ID, object : SyncProgressCallback {
                override fun onStep(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedLoading.emit(when (step) {
                            SyncStep.FETCH_PLAYER -> "Récupération du joueur..."
                            SyncStep.FETCH_TEAM -> "Récupération de l'équipe..."
                            SyncStep.FETCH_ALLIES -> "Récupération des alliés..."
                            SyncStep.FETCH_TEAMS -> "Récupération des adversaires..."
                            SyncStep.FETCH_WARS -> "Récupération des wars..."
                            SyncStep.FETCH_SEASONS -> "Récupération des saisons..."
                            SyncStep.DONE -> "Terminé"
                        })
                    }
                }
                override fun onError(step: SyncStep) {
                    viewModelScope.launch {
                        _sharedToast.emit("Échec de la synchro (étape $step)")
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
            _sharedToast.emit("Équipe vidée")
        }
    }

    fun onDeleteRoomPlayer(playerId: String) {
        viewModelScope.launch {
            if (playerId.isEmpty()) {
                _sharedToast.emit("Il faut un ID de joueur pour cela")
                return@launch
            }
            databaseRepository.deletePlayer(playerId)
            _sharedToast.emit("Joueur $playerId supprimé de Room")
        }
    }

    fun onInvalidateToken() {
        viewModelScope.launch {
            dataStoreRepository.setAccessToken("invalid_token")
            _sharedToast.emit("Token Discord invalidé")
        }
    }

    fun onNotif() {
        viewModelScope.launch {
            if (dataStoreRepository.notifEnabled.firstOrNull() == true)
                _sendNotif.emit(Unit)
        }

    }

    fun onManageTransferts() {
        flowOf(Unit)
            .onEach { _sharedLoading.emit("Transferts en cours...") }
            .flatMapLatest { fetchUseCase.manageTransferts() }
            .onEach {
                _sharedLoading.emit(null)
            }.launchIn(viewModelScope)
    }

    fun onMigrateOpponents() {
        flowOf(Unit)
            .onEach { _sharedLoading.emit("Migration des adversaires en cours...") }
            .flatMapLatest { fetchUseCase.migrateOpponentsToRoster() }
            .onEach {
                _sharedLoading.emit(null)
                _sharedToast.emit("Migration des adversaires terminée")
            }.launchIn(viewModelScope)
    }

    fun onDiagnoseUnknownOpponents() {
        viewModelScope.launch {
            _sharedLoading.emit("Diagnostic des adversaires inconnus...")
            _diagnostics.value = diagnosticRepository.diagnoseUnknownOpponents()
            _sharedLoading.emit(null)
            _sharedToast.emit("${_diagnostics.value.size} war(s) à adversaire inconnu")
        }
    }

    fun onReattributeOpponent(hostRosterId: String, warId: Long, rawId: String, newId: String) {
        viewModelScope.launch {
            _sharedLoading.emit("Réattribution en cours...")
            diagnosticRepository.reattributeOpponent(hostRosterId, warId, rawId, newId)
            _diagnostics.value = diagnosticRepository.diagnoseUnknownOpponents()
            _sharedLoading.emit(null)
            _sharedToast.emit("Réattribution effectuée")
        }
    }

    fun onDeleteWar(hostRosterId: String, warId: Long) {
        viewModelScope.launch {
            _sharedLoading.emit("Suppression de la war...")
            diagnosticRepository.deleteWar(hostRosterId, warId)
            _diagnostics.value = diagnosticRepository.diagnoseUnknownOpponents()
            _sharedLoading.emit(null)
            _sharedToast.emit("War supprimée")
        }
    }

    fun onDiagnoseMissingPlayers() {
        viewModelScope.launch {
            _sharedLoading.emit("Diagnostic des joueurs manquants...")
            _missingPlayers.value = diagnosticRepository.diagnoseMissingPlayers()
            _sharedLoading.emit(null)
            _sharedToast.emit("${_missingPlayers.value.size} joueur(s) manquant(s)")
        }
    }

    fun onAddMissingPlayerAsAlly(playerId: String) {
        viewModelScope.launch {
            _sharedLoading.emit("Ajout de l'allié...")
            diagnosticRepository.addMissingPlayerAsAlly(playerId)
            _missingPlayers.value = diagnosticRepository.diagnoseMissingPlayers()
            _sharedLoading.emit(null)
            _sharedToast.emit("Allié ajouté")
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
                _sharedToast.emit("$it war(s) non migrée(s) : écriture Firebase échouée")
            }
        }
    }

    fun onCancelOfficialWars() {
        _officialWars.value = OfficialWarsState()
    }

    fun onCreateTestWar(params: TestWarParams) {
        viewModelScope.launch {
            _sharedLoading.emit("Création de la war de test...")
            val created = diagnosticRepository.createTestWar(params)
            _sharedLoading.emit(null)
            _sharedToast.emit(if (created) "War de test créée" else "Création impossible (roster < 6 joueurs, aucun adversaire ou score inatteignable)")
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

    data class OfficialWarsState(
        val candidates: List<OfficialWarCandidate>? = null,
        val excludedWarIds: Set<Long> = emptySet(),
        @StringRes val loadingRes: Int? = null,
    ) {
        val selectedCandidates: List<OfficialWarCandidate>
            get() = candidates.orEmpty().filterNot { it.war.id in excludedWarIds }
    }
}
