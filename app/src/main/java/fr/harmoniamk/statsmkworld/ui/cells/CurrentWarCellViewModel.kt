package fr.harmoniamk.statsmkworld.ui.cells

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.extension.opponentTeam
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel(assistedFactory = CurrentWarCellViewModel.Factory::class)
class CurrentWarCellViewModel @AssistedInject constructor(
    @Assisted currentWar: War,
    databaseRepository: DatabaseRepositoryInterface,
    dataStoreRepository: DataStoreRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(currentWar: War): CurrentWarCellViewModel
    }

    data class State(
        val header: WarCellHeader = WarCellHeader(),
        val remaining: Int? = null
    )

    // War observée : la cellule la met à jour en place (VM mis en cache sous la clé `war.id`).
    private val warFlow = MutableStateFlow(currentWar)

    val state = combine(warFlow, dataStoreRepository.mkcTeam, databaseRepository.observedTeams) { war, teamHost, teams ->
                val details = WarDetails(war)
                val opponents = war.teamOpponent.map { teams.opponentTeam(it, databaseRepository.unknownTeamName) }
                stateOf(details).copy(
                    header = WarCellHeader.of(details, teamHost, opponents, databaseRepository.unknownTeamName)
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), stateOf(WarDetails(currentWar)))

    private fun stateOf(details: WarDetails) = State(
        header = WarCellHeader.pending(details),
        remaining = ScoringConstants.TRACKS_PER_WAR - details.war.tracks.size
    )

    fun onWarChanged(war: War) {
        warFlow.value = war
    }
}