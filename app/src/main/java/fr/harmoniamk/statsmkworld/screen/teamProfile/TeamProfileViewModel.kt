package fr.harmoniamk.statsmkworld.screen.teamProfile

import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.model.firebase.Role
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.datasource.network.MKCentralDataSourceInterface
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayerList
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.repository.AllyRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = TeamProfileViewModel.Factory::class)
class TeamProfileViewModel @AssistedInject constructor(
    @Assisted val id: String,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val mkCentralDataSource: MKCentralDataSourceInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val allyRepository: AllyRepositoryInterface) : ViewModel() {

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
        val avatarUrl: String?
    )

    data class State(
        val team: MKCTeam? = null,
        val members: List<MemberInfo> = listOf(),
        val allyList: List<PlayerEntity> = listOf(),
        val playerList: List<MKCPlayer> = listOf(),
        val addAllyVisible: Boolean = false,
        // Leader strict (role == 2) de mon équipe : conditionne l'action « nouvelle saison » (#30).
        val newSeasonVisible: Boolean = false,
        // Affiche le dialog de confirmation « nouvelle saison » (irréversible).
        val newSeasonDialog: Boolean = false
    )

    private val _state = MutableSharedFlow<State>()
    private val _onDismiss = MutableSharedFlow<Unit>()
    private val _sharedToast = MutableSharedFlow<Int>()

    val onDismiss = _onDismiss.asSharedFlow()
    val sharedToast = _sharedToast.asSharedFlow()

    private suspend fun searchPlayers(page: Int, term: String): Pair<Int?, MKCPlayerList?> {
        val players = mkCentralDataSource.searchPlayers(page, term).successResponse
        return Pair(players?.pageCount, players?.playerList)
    }

    fun onSearchPlayers(term: String) {
        viewModelScope.launch {
            if (term.length >= 3) {
                var page = 1
                val playerList = mutableListOf<MKCPlayer>()
                _state.emit(state.value.copy(playerList = listOf()))
                var player: Pair<Int?, List<MKCPlayer>?>? = searchPlayers(page, term)

                playerList.addAll(player?.second.orEmpty())
                while (page < (player?.first ?: 0)) {
                    page++
                    player = searchPlayers(page, term)
                    playerList.addAll(player?.second?.filterNot { state.value.allyList.map { it.id }.contains(it.id.toString()) }.orEmpty())
                }
                _state.emit(state.value.copy(playerList = playerList))
            } else _state.emit(state.value.copy(playerList = listOf()))
        }

    }

    val state =  flowOf(Unit)
        .mapNotNull {
            when (id) {
                "me" -> dataStoreRepository.mkcTeam.firstOrNull()
                else -> mkCentralDataSource.getTeam(id).successResponse
            }
        }
        .map { team ->
            val allyList = when (id) {
                "me" -> databaseRepository.getPlayers().firstOrNull()?.filter { it.isAlly }.orEmpty()
                else -> listOf()
            }
            val role = dataStoreRepository.mkcPlayer.firstOrNull()?.id?.let { playerId ->
                firebaseRepository.getUser(team.id.toString(), playerId.toString())?.role
            } ?: Role.MEMBER.firebaseValue
            State(
                team = team,
                members = resolveMembers(team),
                addAllyVisible = role > Role.MEMBER.firebaseValue,
                // Action saison réservée au leader STRICT (role == 2) de MON équipe.
                newSeasonVisible = role == Role.LEADER.firebaseValue && id == "me",
                allyList = allyList
            )
        }
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State())

    /**
     * Membres des rosters mkworld : rôle réel (nœud Firebase `users` pour mon équipe, sinon
     * indicateurs MKCentral leader/manager) + avatar MKCentral résolu en parallèle.
     */
    private suspend fun resolveMembers(team: MKCTeam): List<MemberInfo> = coroutineScope {
        val rosters = team.rosters.filter { it.game == "mkworld" }
        val firebaseRoles = when (id) {
            "me" -> firebaseRepository.getUsers(team.id.toString()).associate { it.id to it.role }
            else -> emptyMap()
        }
        rosters.flatMap { roster -> roster.players.map { roster to it } }
            .map { (roster, player) ->
                async {
                    val role = firebaseRoles[player.playerId]
                        ?: when {
                            player.leader -> Role.LEADER.firebaseValue
                            player.manager -> Role.ADMIN.firebaseValue
                            else -> Role.MEMBER.firebaseValue
                        }
                    val avatar = mkCentralDataSource.getPlayer(player.playerId).successResponse
                        ?.userSettings?.avatar?.let { "https://mkcentral.com$it" }
                    MemberInfo(
                        playerId = player.playerId,
                        name = player.name,
                        rosterId = roster.id.toString(),
                        rosterName = roster.name,
                        rosterColor = roster.color,
                        role = role,
                        avatarUrl = avatar
                    )
                }
            }
            .awaitAll()
    }

    fun addAlly(player: MKCPlayer) {
        viewModelScope.launch {
            if (allyRepository.addAlly(player)) {
                val allyList = when (id) {
                    "me" -> databaseRepository.getPlayers().firstOrNull()?.filter { it.isAlly }.orEmpty()
                    else -> listOf()
                }
                _state.emit(state.value.copy(allyList = allyList))
                _onDismiss.emit(Unit)
            } else _sharedToast.emit(R.string.team_add_ally_error)
        }
    }

    fun onNewSeasonClick() {
        viewModelScope.launch { _state.emit(state.value.copy(newSeasonDialog = true)) }
    }

    fun dismissNewSeason() {
        viewModelScope.launch { _state.emit(state.value.copy(newSeasonDialog = false)) }
    }

    // Clôt la saison en cours et en démarre une nouvelle (RTDB + Room). Leader strict.
    fun onConfirmNewSeason() {
        viewModelScope.launch {
            val success = dataStoreRepository.mkcTeam.firstOrNull()?.id?.let {
                seasonRepository.startNewSeason(it.toString())
            } ?: false
            if (!success) {
                _sharedToast.emit(R.string.team_new_season_error)
            }
            _state.emit(state.value.copy(newSeasonDialog = false))
        }
    }
}
