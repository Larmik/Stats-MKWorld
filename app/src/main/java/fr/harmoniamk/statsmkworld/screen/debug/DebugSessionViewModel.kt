package fr.harmoniamk.statsmkworld.screen.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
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

    private val _sharedToast = MutableSharedFlow<Int>()
    private val _sharedLoading = MutableStateFlow<Int?>(null)
    private val _sessionStarted = MutableSharedFlow<Unit>()

    val sharedToast = _sharedToast.asSharedFlow()
    val sharedLoading = _sharedLoading.asStateFlow()
    val sessionStarted = _sessionStarted.asSharedFlow()

    // Session sans OAuth depuis l'écran de connexion : même chemin que le login réel.
    // unlinkedDiscord : discordId vide (C-DiscordNonLié).
    fun onSession(playerId: String, unlinkedDiscord: Boolean) {
        // Loader posé dès l'appui : il sert aussi de garde contre le double appui.
        if (_sharedLoading.value != null) return
        _sharedLoading.value = R.string.debug_session_logging_in
        viewModelScope.launch {
            val player = playerId.takeIf { it.isNotEmpty() }?.let { mkCentralRepository.getPlayer(it).successResponse }
            if (player?.mkWorldRoster() == null) {
                _sharedLoading.emit(null)
                _sharedToast.emit(R.string.debug_session_player_not_found)
                return@launch
            }
            val discordId = if (unlinkedDiscord) "" else player.discord?.discordID.orEmpty()
            val teamId = loginUseCase.loginOrRestore(player, discordId)
            _sharedLoading.emit(null)
            if (teamId == null) _sharedToast.emit(R.string.debug_session_sync_failed) else _sessionStarted.emit(Unit)
        }
    }
}
