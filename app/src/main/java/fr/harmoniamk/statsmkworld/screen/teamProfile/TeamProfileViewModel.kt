@file:OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)

package fr.harmoniamk.statsmkworld.screen.teamProfile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.local.SearchStatus
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.repository.AllyRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.screen.Routes
import fr.harmoniamk.statsmkworld.usecase.CurrentRoleUseCaseInterface
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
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
     * [avatarUrl] (chemin de la photo MKCentral, ou `null` → initiales).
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
        // Fiche publique illisible : message et nouvel essai à la place du loader.
        val loadError: Boolean = false,
        val members: List<MemberInfo> = listOf(),
        val allyList: List<PlayerEntity> = listOf(),
        val playerList: List<MKCPlayer> = listOf(),
        val addAllyVisible: Boolean = false,
        val searchStatus: SearchStatus = SearchStatus.IDLE,
        // Leader strict (role == 2) de mon équipe : conditionne l'action « nouvelle saison ».
        val newSeasonVisible: Boolean = false,
        // Affiche le dialog de confirmation « nouvelle saison » (irréversible).
        val newSeasonDialog: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    private val _onDismiss = MutableSharedFlow<Unit>()
    private val _sharedToast = MutableSharedFlow<Int>()
    private val _retry = MutableStateFlow(0)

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
                .transformLatest { term ->
                    if (term.length >= 3) {
                        emit(listOf<MKCPlayer>() to SearchStatus.LOADING)
                        // Membres et alliés = joueurs Room, comparés par id (jamais par nom).
                        val knownIds = databaseRepository.getPlayers().firstOrNull().orEmpty().map { it.id }.toSet()
                        val players = mkCentralRepository.searchAllPlayers(term)
                        emit(
                            players.orEmpty().filterNot { knownIds.contains(it.id.toString()) } to
                                    if (players == null) SearchStatus.ERROR else SearchStatus.DONE
                        )
                    } else emit(listOf<MKCPlayer>() to SearchStatus.IDLE)
                }
                .collect { (players, status) -> _state.value = _state.value.copy(playerList = players, searchStatus = status) }
        }
    }

    val state = _retry
        .flatMapLatest {
            // Mon équipe : suivie (équipe en cache, membres, rôles et alliés en Room).
            if (id == Routes.ME_ID) combine(
                dataStoreRepository.mkcTeam,
                // Sans ordre : la requête n'en garantit aucun, et une réécriture REPLACE le change.
                databaseRepository.getPlayers()
                    .map { players -> players.map { Triple(it.id, it.role, it.rosterId) }.toSet() }
                    .distinctUntilChanged()
            ) { team, _ -> team }
            else flow { emit(mkCentralRepository.getTeam(id).successResponse) }
        }
        .transformLatest { team ->
            when {
                team != null && id == Routes.ME_ID -> emitMyTeam(team)
                team != null -> {
                    // Initiales d'abord : les avatars (un appel par membre) peuvent être longs.
                    // Déjà affichés (reprise de collecte) : conservés en attendant les avatars.
                    emit(_state.value.copy(team = team, loadError = false, members = _state.value.members.ifEmpty { buildMembers(team, emptyMap(), emptyMap()) }))
                    // Un appel en échec (null) ne remplace pas une photo affichée.
                    val avatars = shownAvatars() + mkCentralRepository.getAvatars(team.memberIds()).filterValues { it != null }
                    emit(_state.value.copy(team = team, members = buildMembers(team, emptyMap(), avatars)))
                }
                id == Routes.ME_ID -> emit(State(noTeam = true))
                // Fiche déjà chargée : un échec à la reprise la laisse affichée.
                else -> if (_state.value.team == null) _state.value = _state.value.copy(loadError = true)
            }
        }
        .mergedStateIn(viewModelScope, _state)

    fun onRetry() {
        _state.value = _state.value.copy(loadError = false)
        _retry.value++
    }

    init {
        observePlayerSearch()
    }

    /** Mon équipe : données locales d'abord, puis rôles RTDB, puis avatars absents de Room. */
    private suspend fun FlowCollector<State>.emitMyTeam(team: MKCTeam) {
        val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
        val localRoles = players.associate { it.id to it.role }
        // Photos déjà affichées reprises : pas de retour aux initiales à la reprise, même hors ligne.
        val localAvatars = shownAvatars() + players.mapNotNull { player -> player.avatar?.let { player.id to it } }
        emit(
            _state.value.copy(
                team = team,
                noTeam = false,
                // Membres déjà affichés (reprise de collecte) conservés jusqu'aux rôles RTDB.
                members = _state.value.members.ifEmpty { buildMembers(team, localRoles, localAvatars) },
                allyList = players.filter { it.isAlly }
            )
        )
        // Lecture RTDB vide (hors ligne) : les rôles de Room restent.
        val roles = localRoles + firebaseRepository.getMembers(team.id.toString()).orEmpty().associate { it.id to it.role }
        val role = currentRoleUseCase.currentRole()
        emit(
            _state.value.copy(
                members = buildMembers(team, roles, localAvatars),
                addAllyVisible = role >= Role.ADMIN,
                // Action saison réservée au leader STRICT (role == 2) de MON équipe.
                // Garde « war en cours » dans onConfirmNewSeason (lecture RTDB hors du chemin d'affichage).
                newSeasonVisible = role == Role.LEADER
            )
        )
        val missing = team.memberIds().filter { localAvatars[it] == null }
        if (missing.isEmpty()) return
        val avatars = localAvatars + mkCentralRepository.getAvatars(missing)
        // Repart de l'état courant : un dialogue ouvert ou un allié ajouté entre-temps est conservé.
        emit(_state.value.copy(members = buildMembers(team, roles, avatars)))
    }

    private fun shownAvatars(): Map<String, String> =
        _state.value.members.mapNotNull { member -> member.avatarUrl?.let { member.playerId to it } }.toMap()

    private fun MKCTeam.memberIds(): List<String> = mkWorldRosters().flatMap { roster -> roster.players.map { it.playerId } }

    /** Membres des rosters mkworld : rôle de [roles], à défaut indicateurs MKCentral leader/manager. */
    private fun buildMembers(team: MKCTeam, roles: Map<String, Int>, avatars: Map<String, String?>): List<MemberInfo> =
        team.mkWorldRosters()
            .flatMap { roster -> roster.players.map { roster to it } }
            .map { (roster, player) ->
                val role = roles[player.playerId]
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
                    avatarUrl = avatars[player.playerId]
                )
            }

    private var addAllyJob: Job? = null

    fun addAlly(player: MKCPlayer) {
        // Un second appui pendant l'ajout est ignoré.
        if (addAllyJob?.isActive == true) return
        addAllyJob = viewModelScope.launch {
            val role = currentRoleUseCase.currentRoleOrNull()
            if (role == null) {
                _sharedToast.emit(R.string.team_add_ally_error)
                _onDismiss.emit(Unit)
            }
            else if (role < Role.ADMIN) {
                _sharedToast.emit(R.string.team_role_insufficient)
                _onDismiss.emit(Unit)
            }
            if (role == null || role < Role.ADMIN) return@launch
            if (allyRepository.addAlly(player)) {
                val allyList = databaseRepository.getPlayers().firstOrNull()?.filter { it.isAlly }.orEmpty()
                _state.value = _state.value.copy(allyList = allyList)
                _onDismiss.emit(Unit)
            } else {
                // Échec : toast + bottomsheet fermé.
                _sharedToast.emit(R.string.team_add_ally_error)
                _onDismiss.emit(Unit)
            }
        }
    }

    fun onNewSeasonClick() {
        _state.value = _state.value.copy(newSeasonDialog = true)
    }

    fun dismissNewSeason() {
        _state.value = _state.value.copy(newSeasonDialog = false)
    }

    // Clôt la saison en cours et en démarre une nouvelle (RTDB + Room). Leader strict.
    fun onConfirmNewSeason() {
        if (!state.value.newSeasonVisible) return
        viewModelScope.launch {
            // Dialogue fermé d'emblée : les lectures/écritures RTDB (jusqu'à 10 s hors ligne) ne le laissent plus ouvert.
            _state.value = _state.value.copy(newSeasonDialog = false)
            val role = currentRoleUseCase.currentRoleOrNull()
            if (role == null) _sharedToast.emit(R.string.team_new_season_error)
            else if (role != Role.LEADER) _sharedToast.emit(R.string.team_role_insufficient)
            if (role != Role.LEADER) return@launch
            val team = dataStoreRepository.mkcTeam.firstOrNull()
            when {
                // Lecture échouée (null) traitée comme war en cours : refus.
                team != null && isWarInProgress(team) != false -> _sharedToast.emit(R.string.team_new_season_war_in_progress)
                databaseRepository.getSeasons().firstOrNull().orEmpty()
                    .any { it.end == null && it.start > System.currentTimeMillis() } ->
                    _sharedToast.emit(R.string.team_new_season_already_started)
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
