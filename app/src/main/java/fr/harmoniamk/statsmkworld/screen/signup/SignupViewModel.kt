package fr.harmoniamk.statsmkworld.screen.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DiscordRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.NotificationRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.LoginUseCaseInterface
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel(assistedFactory = SignupViewModel.Factory::class)
class SignupViewModel @AssistedInject constructor(
    @Assisted val code: String,
    private val discordRepository: DiscordRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val mkCentralRepository: MKCentralRepositoryInterface,
    private val loginUseCase: LoginUseCaseInterface,
    private val notificationRepository: NotificationRepositoryInterface
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(code: String): SignupViewModel
    }

    companion object {
        private val consumedCodes = ConcurrentHashMap.newKeySet<String>()
    }

    data class State(
        val currentPage: Int = 0
    )

    // Retour de Discord : directement sur la recherche, pas sur la première page pendant l'échange
    private val _state = MutableStateFlow(State(currentPage = if (code.isEmpty()) 0 else TutorialItem.FIND_PLAYER.ordinal))
    private val _showNotif = MutableSharedFlow<Boolean>()
    // Conflaté : la navigation n'est pas perdue si l'activité est recréée.
    private val _onNext = Channel<Unit>(Channel.CONFLATED)
    private val _onAuth = MutableSharedFlow<String>()

    val showNotif = _showNotif.asSharedFlow()
    val onNext = _onNext.receiveAsFlow()
    val onAuth = _onAuth.asSharedFlow()

    val state = _state.asStateFlow()

    init {
        viewModelScope.launch { login() }
    }

    private suspend fun login() {
        val token = when {
            // Un code OAuth ne sert qu'une fois : pas de second échange après recréation du VM
            code.isNotEmpty() -> {
                if (!consumedCodes.add(code)) {
                    _state.value = _state.value.copy(currentPage = TutorialItem.ERROR.ordinal)
                    return
                }
                discordRepository.getToken(code, dataStoreRepository.oauthVerifier.first()).successResponse?.accessToken?.takeIf { it.isNotEmpty() }
                    ?.also { dataStoreRepository.setAccessToken(it) }
            }
            //Récupération du token en local (user déjà connecté)
            else -> dataStoreRepository.accessToken.first().ifEmpty { return }
                .also { _state.value = _state.value.copy(currentPage = TutorialItem.FIND_PLAYER.ordinal) }
        }
        val discordId = token?.let { discordRepository.getUser(it).successResponse?.id }
        //On recherche dans le registre avec l'ID Discord, puis on récupère le fullPlayer avec l'ID du résultat
        val playerId = discordId?.let { mkCentralRepository.findPlayer(it).successResponse?.playerList?.firstOrNull()?.id }
        val player = playerId?.let { mkCentralRepository.getPlayer(it.toString()).successResponse }
        if (player == null) {
            _state.value = _state.value.copy(currentPage = TutorialItem.ERROR.ordinal)
            return
        }
        if (loginUseCase.login(player, player.discord?.discordID.orEmpty()) == null) {
            _state.value = _state.value.copy(currentPage = TutorialItem.ERROR.ordinal)
            return
        }

        _state.value = _state.value.copy(currentPage = TutorialItem.WELCOME.ordinal)
        delay(2000.milliseconds)
        _onNext.send(Unit)
    }

    fun requestAuth() {
        viewModelScope.launch {
            // Persisté avant d'ouvrir le navigateur : le process peut mourir entre-temps
            val oauthState = UUID.randomUUID().toString()
            // Deux UUID : 72 caractères permis par PKCE (43 à 128).
            val codeVerifier = "${UUID.randomUUID()}${UUID.randomUUID()}"
            dataStoreRepository.setOAuthState(oauthState, codeVerifier)
            _onAuth.emit(discordRepository.authorizeUrl(oauthState, codeVerifier))
        }
    }

    // Idempotent : un second appui sur la même page ne saute pas la suivante
    fun onPagePassed(item: TutorialItem) {
        if (_state.value.currentPage == item.ordinal)
            _state.value = _state.value.copy(currentPage = item.ordinal + 1)
    }

    fun requestNotifications() {
        viewModelScope.launch { _showNotif.emit(notificationRepository.notifAlreadyRequested.firstOrNull() == true) }
    }

    fun onNotificationRequested() {
        viewModelScope.launch { notificationRepository.setNotifAlreadyRequested() }
    }

    // Résultat de la permission (accordée ou non) : on passe toujours à l'authentification
    fun onNotificationResult() {
        _state.value = _state.value.copy(currentPage = TutorialItem.AUTH.ordinal)
    }

    fun onRetry() {
        viewModelScope.launch {
            val token = dataStoreRepository.accessToken.first()
            dataStoreRepository.setAccessToken("")
            _state.value = _state.value.copy(currentPage = TutorialItem.AUTH.ordinal)
            // Effacé avant la révocation, qui peut attendre le réseau.
            if (token.isNotEmpty()) discordRepository.revokeToken(token)
        }
    }
}
