package fr.harmoniamk.statsmkworld.ui.cells

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.opponentTeams
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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
        val details: WarDetails? = null,
        val teamHost: TeamEntity? = null,
        val teamOpponent: List<TeamEntity>? = null,
        val score: String? = null,
        val diff: String? = null,
        val date: String? = null,
        val mapsWon: Int? = null,
        val rosterName: String? = null,
        val rosterId: String? = null,
        // Tournoi officiel (#103) ; null = amical (pas de badge).
        val tournament: Tournament? = null
    )

    // War observée : la cellule la met à jour en place (VM mis en cache sous la clé `war.id`).
    private val warDetails = MutableStateFlow(details)

    val details: WarDetails get() = warDetails.value

    val state = combine(warDetails, dataStoreRepository.mkcTeam) { details, host -> details to host }
        .map { (details, host) ->
            val opponents = details.war.opponentTeams(databaseRepository)
            val mapsWon = details.warTracks.filter { it.displayedDiff.startsWith("+") }.size
            val hostRoster = host.rosters.singleOrNull { it.id.toString() == details.war.teamHost }
            val rosterName = hostRoster?.name ?: host.name
            val rosterId = hostRoster?.id ?: host.id

            State(
                details = details,
                // Avatar de l'équipe, nom/tag du roster hôte (principe « afficher le roster »).
                teamHost = TeamEntity(host).copy(name = rosterName, tag = hostRoster?.tag ?: host.tag),
                teamOpponent = opponents,
                score = details.displayedScore,
                diff = details.displayedDiff,
                date = Date(details.war.id).displayedString("dd/MM/yyyy"),
                mapsWon = mapsWon,
                rosterName = rosterName,
                rosterId = rosterId.toString(),
                tournament = Tournament.fromId(details.war.tournamentId)
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), State())

    fun onWarChanged(details: WarDetails) {
        warDetails.value = details
    }
}