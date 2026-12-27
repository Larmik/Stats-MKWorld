package fr.harmoniamk.statsmkworld.screen.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.LoginUseCaseInterface
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebugSessionViewModel @Inject constructor(
    private val mkCentralRepository: MKCentralRepositoryInterface,
    private val loginUseCase: LoginUseCaseInterface
) : ViewModel() {

    private val _sharedToast = MutableSharedFlow<String>()
    private val _sharedLoading = MutableStateFlow<String?>(null)
    private val _sessionStarted = MutableSharedFlow<Unit>()

    val sharedToast = _sharedToast.asSharedFlow()
    val sharedLoading = _sharedLoading.asStateFlow()
    val sessionStarted = _sessionStarted.asSharedFlow()

    // Session sans OAuth depuis l'écran de connexion : même chemin que le login réel.
    // unlinkedDiscord : discordId vide (C-DiscordNonLié).
    fun onSession(playerId: String, unlinkedDiscord: Boolean) {
        viewModelScope.launch {
            val player = playerId.takeIf { it.isNotEmpty() }?.let { mkCentralRepository.getPlayer(it).successResponse }
            if (player?.mkWorldRoster() == null) {
                _sharedToast.emit("Joueur introuvable ou sans roster mkworld")
                return@launch
            }
            _sharedLoading.emit("Connexion...")
            val discordId = if (unlinkedDiscord) "" else player.discord?.discordID.orEmpty()
            val teamId = loginUseCase.loginOrRestore(player, discordId)
            _sharedLoading.emit(null)
            if (teamId == null) _sharedToast.emit("Échec de la synchro") else _sessionStarted.emit(Unit)
        }
    }
}
