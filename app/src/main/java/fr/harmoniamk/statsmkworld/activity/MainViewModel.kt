package fr.harmoniamk.statsmkworld.activity

import fr.harmoniamk.statsmkworld.screen.Routes
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.RemoteConfigRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorkerRepositoryInterface
import fr.harmoniamk.statsmkworld.worker.InitStatsWorker
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
        val code: String = "",
        val needUpdate: Boolean = false
    )

    // Code OAuth validé (null s'il ne répond pas à une demande de cet appareil)
    private var oauthCode: Deferred<String?>? = null

    val state = flowOf(Unit)
        .map {
            // Re-auth anonyme Firebase : l'UID est perdu après réinstallation. Échec réseau
            // toléré (ne conditionne pas le startDestination).
            if (!firebaseRepository.isUserConnected())
                firebaseRepository.signInAnonymously()
            if (remoteConfigRepository.minimumVersion() > BuildConfig.VERSION_CODE)
                return@map State(needUpdate = true)
            val code = oauthCode?.await()
            // Session ouverte après la synchro, échec partiel toléré (le joueur est écrit avant elle)
            val connected = dataStoreRepository.mkcPlayer.firstOrNull()?.id != 0L
                    && dataStoreRepository.lastUpdate.firstOrNull() != 0L
            when {
                code != null -> State(code = code, startDestination = Routes.SIGNUP)
                connected -> State(startDestination = Routes.HOME)
                else -> State(startDestination = Routes.SIGNUP)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, State())

    /**
     * Retour OAuth Discord : lit les paramètres `code` et `state` du deep link (Discord en ajoute
     * d'autres, ex. `iss`). À appeler avant la collecte de [state].
     */
    fun processIntent(intent: Intent) {
        // Une seule validation : le state est à usage unique et l'activité peut être recréée
        if (oauthCode != null) return
        val code = intent.data?.getQueryParameter("code").orEmpty()
        val oauthState = intent.data?.getQueryParameter("state").orEmpty()
        oauthCode = viewModelScope.async {
            code.takeIf { it.isNotEmpty() && dataStoreRepository.consumeOAuthState(oauthState) }
        }
    }

    fun initStats() {
        workerRepository.launchBackgroundTask(InitStatsWorker::class.java, "InitStats", null)
        workerRepository.enqueuePeriodicSync()
    }


}

