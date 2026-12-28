package fr.harmoniamk.statsmkworld.screen.editTab

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.PlayerScoreForTab
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.network.lorenzi.LorenziStylePreset
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
import fr.harmoniamk.statsmkworld.repository.LorenziRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.PDFRepositoryInterface
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

/** Bornes du nombre de lignes du tab. */
const val MIN_TAB_ROWS = 6
const val MAX_TAB_ROWS = 9

@HiltViewModel(assistedFactory = EditTabViewModel.Factory::class)
class EditTabViewModel @AssistedInject constructor(
    @Assisted val details: WarDetails?,
    @ApplicationContext private val context: Context,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val warPlayersUseCase: WarPlayersUseCaseInterface,
    private val pdfRepository: PDFRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val lorenziRepository: LorenziRepositoryInterface
): ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted details: WarDetails?): EditTabViewModel
    }

    @Suppress("ArrayInDataClass")
    data class State(
        val rows: Int = MIN_TAB_ROWS,
        val preset: LorenziStylePreset = LorenziStylePreset.DARK,
        val isGenerating: Boolean = false,
        /** PNG HLorenzi affiché en aperçu, écrit pour le partage seulement à la demande. */
        val lorenziTab: ByteArray? = null,
    )

    data class SharedTab(val uri: Uri, val mimeType: String)

    /** [text] : id `R.plurals` si [count] est fourni, `R.string` sinon. */
    data class TabMessage(val text: Int, val count: Int? = null)

    private val _state = MutableStateFlow(State())
    private val _share = MutableSharedFlow<SharedTab>()
    private val _toast = MutableSharedFlow<TabMessage>()
    private var lorenziJob: Job? = null
    private var classicJob: Job? = null

    val state = _state.asStateFlow()
    val share = _share.asSharedFlow()
    val toast = _toast.asSharedFlow()

    fun onManageRows(isAdding: Boolean) {
        _state.update { it.copy(rows = (if (isAdding) it.rows + 1 else it.rows - 1).coerceIn(MIN_TAB_ROWS, MAX_TAB_ROWS)) }
        onRowsChanged()
    }

    /** Lignes modifiées : l'aperçu HLorenzi ne les reflète plus. */
    fun onRowsChanged() = onPresetChange(_state.value.preset)

    fun onPresetChange(preset: LorenziStylePreset) {
        lorenziJob?.cancel()
        _state.update { it.copy(preset = preset, isGenerating = false, lorenziTab = null) }
    }

    /** Tab via gb2.hlorenzi.com ; repli sur le tab classique si le service échoue. */
    fun generateLorenziTab(rows: List<Pair<String, String>>) {
        details?.let { warDetails ->
            lorenziJob?.cancel()
            lorenziJob = viewModelScope.launch {
                opponentScores(warDetails, rows)?.let { opponentScores ->
                    _state.update { it.copy(isGenerating = true, lorenziTab = null) }
                    val hostTeam = hostTeam(warDetails.war)
                    val opponentTeam = databaseRepository.opponentTeams(warDetails.war).firstOrNull()
                    val tab = when (hostTeam != null && opponentTeam != null) {
                        true -> lorenziRepository.generateTab(
                            details = warDetails,
                            hostTeam = hostTeam,
                            opponentTeam = opponentTeam,
                            hostScores = hostScores(warDetails.war),
                            opponentScores = opponentScores,
                            preset = _state.value.preset
                        )
                        else -> null
                    }
                    _state.update { it.copy(isGenerating = false, lorenziTab = tab) }
                    if (tab == null) {
                        _toast.emit(TabMessage(R.string.tab_lorenzi_error))
                        generateClassicPdf(rows)
                    }
                }
            }
        }
    }

    fun shareLorenziTab() {
        _state.value.lorenziTab?.let { png ->
            viewModelScope.launch {
                pdfRepository.writeImage(png, tabFileName(), PDFRepositoryInterface.MIME_PNG)
                    ?.let { _share.emit(SharedTab(it, PDFRepositoryInterface.MIME_PNG)) }
                    ?: _toast.emit(TabMessage(R.string.tab_write_error))
            }
        }
    }

    fun generateClassicPdf(rows: List<Pair<String, String>>) {
        // Un second appui pendant la génération n'ouvre pas un second partage.
        if (classicJob?.isActive == true) return
        val filename = tabFileName()
        classicJob = viewModelScope.launch {
            val warDetails = details ?: return@launch
            val pdf = opponentScores(warDetails, rows)?.let { opponentScores ->
                val war = warDetails.war
                val teamHost = hostTeam(war)
                // opponentTeams garde le rosterId comme id (appariement des scores du PDF) et dégrade en « Équipe inconnue ».
                val teamOpponent = databaseRepository.opponentTeams(war).firstOrNull()
                val (teamWin, teamLose) = when (warDetails.scoreHostWithPenalties >= warDetails.scoreOpponentWithPenalties) {
                    true -> teamHost to teamOpponent
                    else -> teamOpponent to teamHost
                }
                pdfRepository.generatePdf(warDetails, teamWin, teamLose, hostScores(war), opponentScores)
            } ?: return@launch
            pdfRepository.write(pdf, filename)
                ?.let { _share.emit(SharedTab(it, PDFRepositoryInterface.MIME_JPEG)) }
                ?: _toast.emit(TabMessage(R.string.tab_write_error))
        }
    }

    /**
     * Scores adverses saisis (paires nom ↔ score par ligne) si leur somme vaut le score adverse de la war ;
     * sinon toast (ligne incomplète ou écart) et `null`.
     */
    private suspend fun opponentScores(details: WarDetails, rows: List<Pair<String, String>>): List<PlayerScoreForTab>? {
        if (rows.any { (name, score) -> name.isBlank() || score.isBlank() }) {
            _toast.emit(TabMessage(R.string.tab_row_incomplete))
            return null
        }
        val values = rows.map { (_, score) -> score.toIntOrNull() ?: 0 }
        val diff = values.sum() - details.scoreOpponent
        return when {
            diff == 0 -> rows.mapIndexed { index, (name, _) ->
                PlayerScoreForTab(name.displayName, values[index])
            }
            diff > 0 -> {
                _toast.emit(TabMessage(R.plurals.tab_scores_too_many, diff))
                null
            }
            else -> {
                _toast.emit(TabMessage(R.plurals.tab_scores_missing, -diff))
                null
            }
        }
    }

    private suspend fun hostScores(war: War): List<PlayerScoreForTab> =
        warPlayersUseCase.withPlayersList(war)
            .map { PlayerScoreForTab(it, war.tracks.size) }
            // Joueur non résolu : libellé générique plutôt qu'une ligne sans nom.
            .map { it.copy(player = it.player.ifEmpty { context.getString(R.string.unknown_player) }) }

    /** Équipe hôte au nom/tag du roster de la war ; id = rosterId pour l'appariement des pénalités. */
    private suspend fun hostTeam(war: War): TeamEntity? =
        dataStoreRepository.mkcTeam.firstOrNull()?.let { team ->
            val roster = team.rosters.singleOrNull { it.id.toString() == war.teamHost }
            TeamEntity(team).copy(id = war.teamHost, name = roster?.name ?: team.name, tag = roster?.tag ?: team.tag)
        }

    private fun tabFileName() = "war_" + Date().time
}