package fr.harmoniamk.statsmkworld.activity

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.RemoteConfigRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorkerRepositoryInterface
import fr.harmoniamk.statsmkworld.screen.Routes
import fr.harmoniamk.statsmkworld.worker.InitStatsWorker
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val dataStoreRepository: DataStoreRepositoryInterface,
    remoteConfigRepository: RemoteConfigRepositoryInterface,
    private val workerRepository: WorkerRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface
) : ViewModel() {

    data class State(
        val startDestination: String? = null,
        val needUpdate: Boolean = false
    )

    // Code OAuth validé (null s'il ne répond pas à une demande de cet appareil)
    private var oauthCode: Deferred<String?>? = null

    // Code de l'écran de connexion : survit à la recréation de l'activité, vidé à la déconnexion
    private val _signupCode = MutableStateFlow("")
    val signupCode = _signupCode.asStateFlow()

    val state = flowOf(Unit)
        .map {
            if (remoteConfigRepository.minimumVersion() > BuildConfig.VERSION_CODE)
                return@map State(needUpdate = true)
            val code = oauthCode?.await()
            code?.let { _signupCode.value = it }
            // Session ouverte après la synchro, échec partiel toléré (le joueur est écrit avant elle)
            val connected = dataStoreRepository.mkcPlayer.firstOrNull() != null
                    && dataStoreRepository.lastUpdate.firstOrNull() != 0L
            when {
                code != null -> State(startDestination = Routes.SIGNUP)
                connected -> State(startDestination = Routes.HOME)
                else -> State(startDestination = Routes.SIGNUP)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, State())

    init {
        // Re-auth anonyme Firebase (UID perdu après réinstallation) : le splash ne l'attend pas.
        viewModelScope.launch {
            if (!firebaseRepository.isUserConnected())
                firebaseRepository.signInAnonymously()
        }
    }

    /** Intent de lancement : à appeler avant la collecte de [state]. */
    fun processIntent(intent: Intent) {
        // Une seule validation : le state est à usage unique et l'activité peut être recréée
        if (oauthCode != null) return
        oauthCode = viewModelScope.async { consumeOAuthCode(intent) }
    }

    /** Lien reçu app déjà ouverte (retour du navigateur). */
    fun onNewIntent(intent: Intent) {
        viewModelScope.launch { consumeOAuthCode(intent)?.let { _signupCode.value = it } }
    }

    fun onDisconnected() {
        _signupCode.value = ""
    }

    /**
     * Retour OAuth Discord : lit les paramètres `code` et `state` du deep link (Discord en ajoute
     * d'autres, ex. `iss`) ; `null` s'il ne répond pas à une demande de cet appareil.
     */
    private suspend fun consumeOAuthCode(intent: Intent): String? {
        // Une URI non hiérarchique (`mailto:x`) ferait lever `getQueryParameter`.
        val uri = intent.data?.takeIf { it.isHierarchical }
        val code = uri?.getQueryParameter("code").orEmpty()
        val oauthState = uri?.getQueryParameter("state").orEmpty()
        return code.takeIf { it.isNotEmpty() && dataStoreRepository.consumeOAuthState(oauthState) }
    }

    fun initStats() {
        workerRepository.launchBackgroundTask(InitStatsWorker::class.java, "InitStats", null)
        workerRepository.enqueuePeriodicSync()
    }

}
