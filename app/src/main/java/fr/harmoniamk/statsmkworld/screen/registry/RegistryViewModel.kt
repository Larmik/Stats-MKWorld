@file:OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)

package fr.harmoniamk.statsmkworld.screen.registry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.normalized
import fr.harmoniamk.statsmkworld.model.local.SearchStatus
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class RegistryViewModel @Inject constructor(private val mkCentralRepository: MKCentralRepositoryInterface, databaseRepository: DatabaseRepositoryInterface) : ViewModel() {

    data class State(
        val playerList: List<MKCPlayer> = listOf(),
        val playerStatus: SearchStatus = SearchStatus.IDLE,
        val teamList: List<TeamEntity> = listOf()
    )

    private val _teamQuery = MutableStateFlow("")
    private val _playerTerm = MutableStateFlow("")

    // Une seule recherche active : debounce, annulation du terme précédent, < 3 caractères = vide.
    private val _playerResults = _playerTerm
        .debounce(300)
        .distinctUntilChanged()
        .flatMapLatest { term ->
            if (term.length >= 3) flow {
                emit(listOf<MKCPlayer>() to SearchStatus.LOADING)
                val players = mkCentralRepository.searchAllPlayers(term)
                emit((players ?: listOf()) to if (players == null) SearchStatus.ERROR else SearchStatus.DONE)
            } else flowOf(listOf<MKCPlayer>() to SearchStatus.IDLE)
        }

    // Flows directs pour les champs de saisie (pas de passage par combine/Room : curseur stable).
    val teamQuery = _teamQuery.asStateFlow()
    val playerQuery = _playerTerm.asStateFlow()

    val state = combine(databaseRepository.getTeams(), _teamQuery, _playerResults.onStart { emit(listOf<MKCPlayer>() to SearchStatus.IDLE) }) { teams, query, (players, status) ->
        State(
            playerList = players,
            playerStatus = status,
            teamList = when (query.isEmpty()) {
                true -> teams
                else -> {
                    val q = query.normalized()
                    teams.filter { team ->
                        team.name.normalized().contains(q) || team.tag.normalized().contains(q) ||
                                team.rosters.any { it.name.normalized().contains(q) || it.tag.normalized().contains(q) }
                    }
                }
            },
        )
    // Lazily : au retour d'un profil, la recherche n'est pas relancée.
    }.stateIn(viewModelScope, SharingStarted.Lazily, State())

    fun onSearchPlayers(term: String) {
        _playerTerm.value = term
    }

    fun onSearchTeams(term: String) {
        _teamQuery.value = term
    }
}
