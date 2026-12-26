package fr.harmoniamk.statsmkworld.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.R
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

interface RemoteConfigRepositoryInterface {
    suspend fun minimumVersion(): Int
    suspend fun debugPlayerId(): String
}

@Module
@InstallIn(SingletonComponent::class)
interface RemoteConfigRepositoryModule {
    @Singleton
    @Binds
    fun bind(impl: RemoteConfigRepository): RemoteConfigRepositoryInterface
}

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteConfigRepository @Inject constructor() : RemoteConfigRepositoryInterface {

    private val remoteConfig = FirebaseRemoteConfig.getInstance()

    @Volatile
    private var initialized = false

    private suspend fun <T> Task<T>.awaitCompletion() = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { continuation.resume(value = Unit) { } }
    }

    private suspend fun loadConfig() {
        if (!initialized) {
            initialized = true
            remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults)
            remoteConfig.setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(if (BuildConfig.DEBUG) 0 else 900)
                    .build()
            )
        }
        // Valeurs déjà fetchées au lancement précédent : utilisables hors-ligne
        remoteConfig.activate().awaitCompletion()
        // Fetch borné à 3 s pour ne pas bloquer le lancement hors-ligne ; en timeout ou échec, on garde la valeur active
        withTimeoutOrNull(3000L) { remoteConfig.fetchAndActivate().awaitCompletion() }
    }

    override suspend fun minimumVersion(): Int {
        loadConfig()
        return remoteConfig.getString("minimumVersion").toIntOrNull() ?: 0
    }

    // Vide = mode debug désactivé (id jamais versionné)
    override suspend fun debugPlayerId(): String {
        loadConfig()
        return remoteConfig.getString("debug_player_id")
    }

}