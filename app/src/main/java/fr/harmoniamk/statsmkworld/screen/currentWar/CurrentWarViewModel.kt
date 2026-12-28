@file:OptIn(ExperimentalCoroutinesApi::class)

package fr.harmoniamk.statsmkworld.screen.currentWar

import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.hostDisplayTeam
import fr.harmoniamk.statsmkworld.extension.hostRoster
import fr.harmoniamk.statsmkworld.extension.isCreator
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamRoster
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.FetchUseCaseInterface
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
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
        val roster: MKCTeamRoster? = null,
        val opponentsScores: Map<String, Int> = mapOf(),
        val readError: Boolean = false

    )

    private val _state = MutableStateFlow(State())
    private var isValidating = false
    // Gardé jusqu'au retour sur l'écran si la war prend fin pendant qu'un écran enfant est affiché.
    private val _backToHome = Channel<Unit>(Channel.CONFLATED)

    private val _onToast = MutableSharedFlow<String>()

    val backToHome = _backToHome.receiveAsFlow()

    val onToast = _onToast.asSharedFlow()

    val state = _state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _state.value)

    init {
        dataStoreRepository.mkcPlayer
            .mapNotNull { it?.mkWorldRoster()?.rosterID?.toString() }
            // Lecture refusée (tracée par le repository) : dernier état conservé, message si rien n'est affiché.
            .flatMapLatest {
                firebaseRepository.listenToCurrentWar(it)
                    .catch { _state.value = _state.value.copy(readError = true) }
            }
            .onEach { war ->
                // War supprimée (fin ou annulation sur un autre appareil) : retour à l'accueil.
                if (war == null) {
                    _backToHome.send(Unit)
                    return@onEach
                }
                // Réhydrate le DataStore si le créateur l'a vidé (logout, autre
                // appareil) : ses droits d'édition sont ainsi restaurés.
                firebaseRepository.restoreCurrentWarIfHost(war)
                // Joueur de la war absent de Room (sorti, reconnexion) : restauré avant l'affichage.
                val localIds = databaseRepository.getPlayers().firstOrNull().orEmpty().map { it.id }.toSet()
                if (war.tracks.any { track -> track.positions.any { it.playerId !in localIds } })
                    // Hors ligne : le repli MKCentral peut lever, l'affichage ne doit pas en pâtir.
                    runCatching { fetchUseCase.restoreCurrentWarPlayers(war) }
                        .onFailure { if (it is CancellationException) throw it }
                // Équipe absente du cache : la war s'affiche quand même, hôte inconnu.
                val team = dataStoreRepository.mkcTeam.firstOrNull()
                val teamOpponents = databaseRepository.opponentTeams(war)
                val isCreator = war.isCreator(dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L)
                val buttonsVisible = isCreator && dataStoreRepository.war.firstOrNull() != null
                val roster = team.hostRoster(war.teamHost)

                _state.value = state.value.copy(
                    details = WarDetails(war),
                    players = warPlayersUseCase.withPlayersList(war),
                    // Avatar de l'équipe, nom/tag du roster hôte.
                    teamHost = team.hostDisplayTeam(war.teamHost, databaseRepository.unknownTeamName),
                    teamOpponent = teamOpponents,
                    buttonsVisible = buttonsVisible,
                    isCreator = isCreator,
                    isOver = war.tracks.size == ScoringConstants.TRACKS_PER_WAR,
                    roster = roster
                )
            }
            .launchIn(viewModelScope)
    }

    fun onValueChange(key: String, value: String) {
        val scoreMap = mutableMapOf<String, Int>()
        if (!state.value.opponentsScores.map { it.key }.contains(key))
            value.toIntOrNull()?.let {
                scoreMap[key] = it
            }
        state.value.opponentsScores.forEach {
            if (it.key == key) {
              value.toIntOrNull()?.let {
                  scoreMap[key] = it
              }
            } else scoreMap[it.key] = it.value
        }

        _state.value = state.value.copy(opponentsScores = scoreMap)
    }

    fun onValidateScore() {
        if (!state.value.isCreator) return
        state.value.details?.scoreHost?.let {
            viewModelScope.launch {
                val scores = state.value.opponentsScores
                val totalOpponentScore = scores.mapNotNull { it.value }.sum()
                val total = it + totalOpponentScore
                val totalTracksPlayed = state.value.details?.war?.tracks.orEmpty().size
                val totalPoints = totalTracksPlayed * ScoringConstants.MAX_POINTS_PER_TRACK_24P
                if (total != totalPoints) {
                    val diff = when (total < totalPoints) {
                        true -> "${totalPoints - total} points manquants"
                        else -> "${total - totalPoints} points en trop"
                    }
                    _onToast.emit("Scores incorrects : $diff")
                } else {
                    val hostScore = it
                    state.value.details?.war?.let { war ->
                        val warScores = scores.map { score ->
                            WarScore(teamId = score.key, score = score.value)
                        } + WarScore(teamId = war.teamHost, score = hostScore)
                        _state.value = state.value.copy(details = WarDetails(war.copy(scores = warScores)))
                        onValidateWar()
                    }
                }
            }
        }
    }


    fun onValidateWar() {
        if (!state.value.isCreator) return
        val war = _state.value.details?.war ?: return
        if (isValidating) return
        isValidating = true
        viewModelScope.launch {
            // La suppression de la war en cours fait quitter l'écran : la validation va à son terme.
            withContext(NonCancellable) {
                // Local d'abord : historique Room, joueurs libérés, war en cours purgée ; l'écriture RTDB
                // (clé = id de la war, donc sans doublon) est mise en file par le SDK hors ligne.
                // Marquée avant l'écriture Room : la synchro la conserve et la renvoie tant que RTDB ne l'a pas reçue.
                dataStoreRepository.addPendingWar(war.id.toString())
                databaseRepository.writeWar(WarEntity(war))
                val players = databaseRepository.getPlayers().firstOrNull()
                    ?.filter { it.currentWar == war.id.toString() }.orEmpty()
                players.forEach { databaseRepository.updateUser(it.id, "") }
                dataStoreRepository.deleteCurrentWar()
                // Libération des joueurs côté RTDB sans lecture (file SDK si hors ligne), avant la
                // suppression de la war en cours qui déclenche le retour.
                dataStoreRepository.hostTeamId(war.teamHost)?.let { teamId ->
                    players.forEach { firebaseRepository.releaseCurrentWar(teamId, it.id, it.rosterId == ALLY_ROSTER_ID) }
                }
                firebaseRepository.deleteCurrentWar(war.teamHost)
                // En dernier : son accusé retire la marque, la fin de war est alors déjà reçue (file ordonnée).
                firebaseRepository.writeWar(war)
                _backToHome.send(Unit)
            }
        }
    }

}
