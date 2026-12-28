package fr.harmoniamk.statsmkworld.ui.cells

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.opponentTeam
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Date

@HiltViewModel(assistedFactory = WarCellViewModel.Factory::class)
class WarCellViewModel @AssistedInject constructor(
    @Assisted details: WarDetails,
    databaseRepository: DatabaseRepositoryInterface,
    dataStoreRepository: DataStoreRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(details: WarDetails): WarCellViewModel
    }

    data class State(
        val header: WarCellHeader = WarCellHeader(),
        val date: String? = null,
        val mapsWon: Int? = null,
        // Issue de la war côté hôte : +1 victoire / -1 défaite / 0 nul.
        val outcome: Int = 0,
        // Tournoi officiel ; null = amical (pas de badge).
        val tournament: Tournament? = null
    )

    // War observée : la cellule la met à jour en place (VM mis en cache sous la clé `war.id`).
    private val warDetails = MutableStateFlow(details)

    val details: WarDetails get() = warDetails.value

    val state = combine(warDetails, dataStoreRepository.mkcTeam, databaseRepository.observedTeams) { details, host, teams ->
            val opponents = details.war.teamOpponent.map { teams.opponentTeam(it, databaseRepository.unknownTeamName) }
            stateOf(details).copy(
                header = WarCellHeader.of(details, host, opponents, databaseRepository.unknownTeamName)
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), stateOf(details))

    // État sans les équipes : évite un premier rendu avec une issue « N » et un score vide.
    private fun stateOf(details: WarDetails) = State(
        header = WarCellHeader.pending(details),
        date = Date(details.war.id).displayedString("dd/MM/yyyy"),
        mapsWon = details.warTracks.count { it.trackOutcome() > 0 },
        outcome = details.outcome(),
        tournament = Tournament.fromId(details.war.tournamentId)
    )

    fun onWarChanged(details: WarDetails) {
        warDetails.value = details
    }
}