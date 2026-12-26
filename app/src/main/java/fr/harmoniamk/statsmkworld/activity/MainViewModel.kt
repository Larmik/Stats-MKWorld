package fr.harmoniamk.statsmkworld.activity

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.RemoteConfigRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorkerRepositoryInterface
import fr.harmoniamk.statsmkworld.worker.InitStatsWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject


@OptIn(ExperimentalCoroutinesApi::class)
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

    private val _state = MutableStateFlow(State())

    val state = flowOf(Unit)
        .map {
            // Re-auth anonyme Firebase : l'UID est perdu après réinstallation. Échec réseau
            // toléré (ne conditionne pas le startDestination).
            if (!firebaseRepository.isUserConnected())
                firebaseRepository.signInAnonymously()
            val player = dataStoreRepository.mkcPlayer.firstOrNull()
            when {
                remoteConfigRepository.minimumVersion() > BuildConfig.VERSION_CODE -> _state.value.copy(needUpdate = true)
                player?.id != 0L  -> _state.value.copy(startDestination = "Home")
                else -> _state.value.copy(startDestination = "Signup")
            }
        }
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.Lazily, _state.value)

    /**
     * Retour OAuth Discord : lit le paramètre `code` du deep link (Discord ajoute d'autres
     * paramètres, ex. `iss`) et force `Signup` seulement s'il est présent.
     */
    fun processIntent(intent: Intent) {
        intent.data?.getQueryParameter("code")?.takeIf { it.isNotEmpty() }?.let { code ->
            _state.value = _state.value.copy(code = code, startDestination = "Signup")
        }
    }

    fun initStats() {
        workerRepository.launchBackgroundTask(InitStatsWorker::class.java, "InitStats", null)
        workerRepository.enqueuePeriodicSync()
    }


}

