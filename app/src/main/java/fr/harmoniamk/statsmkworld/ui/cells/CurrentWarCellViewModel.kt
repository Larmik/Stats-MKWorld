package fr.harmoniamk.statsmkworld.ui.cells

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = CurrentWarCellViewModel.Factory::class)
class CurrentWarCellViewModel @AssistedInject constructor(
    @Assisted val currentWar: War?,
    databaseRepository: DatabaseRepositoryInterface,
    dataStoreRepository: DataStoreRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(currentWar: War?): CurrentWarCellViewModel
    }

    data class State(
        val header: WarCellHeader = WarCellHeader(),
        val remaining: Int? = null
    )

    // War observée : la cellule la met à jour en place (VM mis en cache sous la clé `war.id`).
    private val warFlow = MutableStateFlow(currentWar)

    val state = combine(warFlow.filterNotNull(), dataStoreRepository.mkcTeam) { war, teamHost ->
                val details = WarDetails(war)
                State(
                    header = WarCellHeader.of(details, teamHost, databaseRepository.opponentTeams(details.war)),
                    remaining = 12 - war.tracks.size
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State())

    fun onWarChanged(war: War) {
        warFlow.value = war
    }
}