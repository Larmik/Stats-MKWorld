@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.currentWar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.hostDisplayTeam
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.isCreator
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.FetchUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CurrentWarViewModel @Inject constructor(
    private val databaseRepository: DatabaseRepositoryInterface,
    private val warPlayersUseCase: WarPlayersUseCaseInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val fetchUseCase: FetchUseCaseInterface
) : ViewModel() {

    data class State(
        val details: WarDetails? = null,
        val teamHost: TeamEntity? = null,
        val teamOpponent: List<TeamEntity>? = null,
        val players: List<PlayerScore> = listOf(),
        val isOver: Boolean = false,
        val buttonsVisible: Boolean = false,
        val isCreator: Boolean = false,
        val opponentsScores: Map<String, Int> = mapOf(),
        val readError: Boolean = false

    )

    private val _state = MutableStateFlow(State())
    private val _retry = MutableStateFlow(0)
    private var isValidating = false
    // Gardé jusqu'au retour sur l'écran si la war prend fin pendant qu'un écran enfant est affiché.
    private val _backToHome = Channel<Unit>(Channel.CONFLATED)

    // Message : id de pluriel et écart en points.
    private val _onToast = MutableSharedFlow<Pair<Int, Int>>()

    val backToHome = _backToHome.receiveAsFlow()

    val onToast = _onToast.asSharedFlow()

    val state = _state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _state.value)

    init {
        dataStoreRepository.mkcPlayer
            .filterNotNull()
            // Sans roster mkworld : `null`, retour à l'accueil au lieu d'un chargement sans fin.
            .map { it.mkWorldRoster()?.rosterID?.toString() }
            .combine(_retry) { teamId, _ -> teamId }
            // Lecture refusée (tracée par le repository) : dernier état conservé, message si rien n'est affiché.
            .flatMapLatest { teamId ->
                if (teamId == null) {
                    _backToHome.send(Unit)
                    return@flatMapLatest emptyFlow()
                }
                firebaseRepository.listenToCurrentWar(teamId)
                    .map { war -> teamId to war }
                    .catch { _state.value = _state.value.copy(readError = true) }
            }
            .onEach { (teamId, war) ->
                // Réaligne la war locale, d'où partent les écritures du créateur.
                firebaseRepository.syncLocalWar(teamId, war)
                // War supprimée (fin ou annulation sur un autre appareil) : retour à l'accueil.
                if (war == null) _backToHome.send(Unit)
            }
            // Une émission suivante annule le complément réseau, jamais la synchro ci-dessus.
            .mapLatest { (_, war) ->
                if (war == null) return@mapLatest
                // Équipe absente du cache : la war s'affiche quand même, hôte inconnu.
                val team = dataStoreRepository.mkcTeam.firstOrNull()
                val teamOpponents = databaseRepository.opponentTeams(war)
                val isCreator = war.isCreator(dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L)
                val buttonsVisible = isCreator && dataStoreRepository.war.firstOrNull() != null
                // Room seul d'abord : l'affichage n'attend pas le réseau.
                // Avant la copie de l'état : un score adverse saisi pendant l'attente serait écrasé.
                val localPlayers = warPlayersUseCase.withPlayersList(war, databaseRepository.getPlayers().firstOrNull().orEmpty())

                _state.value = _state.value.copy(
                    details = WarDetails(war),
                    readError = false,
                    players = localPlayers,
                    // Avatar de l'équipe, nom/tag du roster hôte.
                    teamHost = team.hostDisplayTeam(war.teamHost, databaseRepository.unknownTeamName),
                    teamOpponent = teamOpponents,
                    buttonsVisible = buttonsVisible,
                    isCreator = isCreator,
                    isOver = war.tracks.size == ScoringConstants.TRACKS_PER_WAR
                )

                // Joueur de la war ou engagé absent de Room (sorti, reconnexion, allié ajouté ailleurs) : restauré.
                // Hors ligne : le repli MKCentral peut lever, l'affichage ne doit pas en pâtir.
                val engaged = runCatching { fetchUseCase.restoreCurrentWarPlayers(war) }
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()
                val players = warPlayersUseCase.withPlayersList(war, databaseRepository.getPlayers().firstOrNull().orEmpty(), engaged)
                _state.value = _state.value.copy(players = players)
            }
            .launchIn(viewModelScope)
    }

    /** Repose l'écoute fermée par une lecture refusée. */
    fun onRetry() {
        _state.value = _state.value.copy(readError = false)
        _retry.value++
    }

    fun onValueChange(key: String, value: String) {
        val scoreMap = mutableMapOf<String, Int>()
        if (!_state.value.opponentsScores.map { it.key }.contains(key))
            value.toIntOrNull()?.let {
                scoreMap[key] = it
            }
        _state.value.opponentsScores.forEach {
            if (it.key == key) {
              value.toIntOrNull()?.let {
                  scoreMap[key] = it
              }
            } else scoreMap[it.key] = it.value
        }

        _state.value = _state.value.copy(opponentsScores = scoreMap)
    }

    fun onValidateScore() {
        if (!_state.value.isCreator) return
        _state.value.details?.scoreHost?.let {
            viewModelScope.launch {
                val scores = _state.value.opponentsScores
                val totalOpponentScore = scores.mapNotNull { it.value }.sum()
                val total = it + totalOpponentScore
                val totalTracksPlayed = _state.value.details?.war?.tracks.orEmpty().size
                val totalPoints = totalTracksPlayed * ScoringConstants.MAX_POINTS_PER_TRACK_24P
                // Un score laissé vide n'est pas un zéro : chaque adversaire doit en avoir un.
                val missing = _state.value.details?.war?.teamOpponent.orEmpty().count { id -> id !in scores }
                if (total != totalPoints) {
                    val message = when (total < totalPoints) {
                        true -> R.plurals.currentwar_scores_missing to totalPoints - total
                        else -> R.plurals.currentwar_scores_too_many to total - totalPoints
                    }
                    _onToast.emit(message)
                } else if (missing > 0) {
                    _onToast.emit(R.plurals.currentwar_scores_empty to missing)
                } else {
                    val hostScore = it
                    _state.value.details?.war?.let { war ->
                        val warScores = scores.map { score ->
                            WarScore(teamId = score.key, score = score.value)
                        } + WarScore(teamId = war.teamHost, score = hostScore)
                        _state.value = _state.value.copy(details = WarDetails(war.copy(scores = warScores)))
                        onValidateWar()
                    }
                }
            }
        }
    }

    fun onValidateWar() {
        if (!_state.value.isCreator) return
        val war = _state.value.details?.war ?: return
        if (isValidating) return
        isValidating = true
        viewModelScope.launch {
            // La suppression de la war en cours fait quitter l'écran : la validation va à son terme.
            withContext(NonCancellable) {
                // Local d'abord : historique Room, war en cours purgée ; l'écriture RTDB
                // (clé = id de la war, donc sans doublon) est mise en file par le SDK hors ligne.
                // Marquée avant l'écriture Room : la synchro la conserve et la renvoie tant que RTDB ne l'a pas reçue.
                dataStoreRepository.addPendingWar(war.id.toString())
                databaseRepository.writeWar(WarEntity(war))
                val players = databaseRepository.getPlayers().firstOrNull()
                    ?.filter { it.currentWar == war.id.toString() }.orEmpty()
                dataStoreRepository.deleteCurrentWar()
                // Libération des joueurs côté RTDB sans lecture (file SDK si hors ligne), avant la
                // suppression de la war en cours qui déclenche le retour.
                dataStoreRepository.hostTeamId(war.teamHost)?.let { teamId ->
                    players.forEach { firebaseRepository.releaseCurrentWar(teamId, it.id, it.isAlly) }
                }
                // Room après la mise en file RTDB : une lecture qui suit voit la libération.
                databaseRepository.writeLineUp(players.associate { it.id to "" })
                firebaseRepository.deleteCurrentWar(war.teamHost)
                // En dernier : son accusé retire la marque, la fin de war est alors déjà reçue (file ordonnée).
                firebaseRepository.writeWar(war)
                _backToHome.send(Unit)
            }
        }
    }

}
