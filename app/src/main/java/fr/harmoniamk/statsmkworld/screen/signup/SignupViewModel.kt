package fr.harmoniamk.statsmkworld.screen.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.datasource.network.DiscordDataSourceInterface
import fr.harmoniamk.statsmkworld.datasource.network.MKCentralDataSourceInterface
import fr.harmoniamk.statsmkworld.extension.emit
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.NotificationRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.LoginUseCaseInterface
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds


@HiltViewModel(assistedFactory = SignupViewModel.Factory::class)
class SignupViewModel @AssistedInject constructor(
    @Assisted val code: String,
    private val authDataSource: DiscordDataSourceInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val mkCentralDataSource: MKCentralDataSourceInterface,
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

    private val _state = MutableStateFlow(State())
    private val _showNotif = MutableSharedFlow<Boolean>()
    private val _onNext = MutableSharedFlow<Unit>()

    val showNotif = _showNotif.asSharedFlow()
    val onNext = _onNext.asSharedFlow()

    val state = _state.asStateFlow()

    init {
        viewModelScope.launch { login() }
    }

    private suspend fun login() {
        val token = when {
            // Un code OAuth ne sert qu'une fois : pas de second échange après recréation du VM
            code.isNotEmpty() -> {
                if (!consumedCodes.add(code)) {
                    _state.value = _state.value.copy(currentPage = 6)
                    return
                }
                authDataSource.getToken(code).successResponse?.accessToken?.takeIf { it.isNotEmpty() }
                    ?.also {
                        _state.value = _state.value.copy(currentPage = 4)
                        dataStoreRepository.setAccessToken(it)
                    }
            }
            //Récupération du token en local (user déjà connecté)
            else -> dataStoreRepository.accessToken.filterNot { it.isEmpty() }.firstOrNull() ?: return
        }
        val discordId = token?.let { authDataSource.getUser(it).successResponse?.id }
        //On recherche dans le registre avec l'ID Discord, puis on récupère le fullPlayer avec l'ID du résultat
        val playerId = discordId?.let { mkCentralDataSource.findPlayer(it).successResponse?.playerList?.firstOrNull()?.id }
        val player = playerId?.let { mkCentralDataSource.getPlayer(it.toString()).successResponse }
        if (player == null) {
            _state.value = _state.value.copy(currentPage = 6)
            return
        }
        loginUseCase.login(player, player.discord?.discordID.orEmpty())

        _state.value = _state.value.copy(currentPage = 5)
        delay(2000.milliseconds)
        _onNext.emit(Unit)
    }

    fun requestNotifications() {
        viewModelScope.launch { _showNotif.emit(notificationRepository.notifAlreadyRequested.firstOrNull() == true) }
    }

    fun onNotificationRequested() {
        viewModelScope.launch { notificationRepository.setNotifAlreadyRequested() }
    }

    // Résultat de la permission (accordée ou non) : on passe toujours à l'authentification
    fun onNotificationResult() {
        _state.value = _state.value.copy(currentPage = 3)
    }

    fun onRetry() {
        viewModelScope.launch {
            dataStoreRepository.setAccessToken("")
            _state.value = _state.value.copy(currentPage = 3)
        }
    }
}
