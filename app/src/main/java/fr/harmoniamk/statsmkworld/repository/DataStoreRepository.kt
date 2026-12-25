package fr.harmoniamk.statsmkworld.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.debug.MKCPlayerProto
import fr.harmoniamk.statsmkworld.debug.MKCTeamProto
import fr.harmoniamk.statsmkworld.debug.WarProto
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.local.DatastoreWar
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.serializers.mkcPlayerDataStore
import fr.harmoniamk.statsmkworld.serializers.mkcTeamDataStore
import fr.harmoniamk.statsmkworld.serializers.warDataStore
import fr.harmoniamk.statsmkworld.worker.InitStatsWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "datastore")


interface DataStoreRepositoryInterface {
    suspend fun setAccessToken(token: String)
    suspend fun setLastUpdate(lastUpdate: Long)
    suspend fun setMatrixMode(active: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setMultiRosterEnabled(enabled: Boolean)

    suspend fun setNotifAlreadyRequested()

    suspend fun setMKCPlayer(player: MKCPlayer)
    suspend fun setMKCTeam(team: MKCTeam)
    suspend fun setCurrentWar(war: War)
    suspend fun deleteCurrentWar()
    /** Déconnexion : efface toutes les préférences (token compris) et les protos joueur, équipe et war en cours. */
    suspend fun clearAll()
    /** Efface le seul proto équipe MKCentral. */
    suspend fun clearTeam()
    /** Debug : arme (ou désarme) le vidage de l'équipe au prochain démarrage de war. */
    suspend fun setClearTeamOnWarStart(armed: Boolean)
    /** Retourne le drapeau de vidage différé et le désarme. */
    suspend fun consumeClearTeamOnWarStart(): Boolean

    suspend fun set24PEnabled(enabled: Boolean)

    val accessToken: Flow<String>
    val matrixMode: Flow<Boolean>
    val mkcPlayer: Flow<MKCPlayer>
    val mkcTeam: Flow<MKCTeam>
    val war: Flow<War?>
    val lastUpdate: Flow<Long>
    val notifEnabled: Flow<Boolean>
    val multiRosterEnabled: Flow<Boolean>

    val notifAlreadyRequested: Flow<Boolean>

    val is24PEnabled: Flow<Boolean>
}

@Module
@InstallIn(SingletonComponent::class)
interface DataStoreRepositoryModule {
    @Singleton
    @Binds
    fun bind(impl: DataStoreRepository): DataStoreRepositoryInterface
}

class DataStoreRepository @Inject constructor(@ApplicationContext val context: Context, private val workerRepository: WorkerRepositoryInterface): DataStoreRepositoryInterface {

    override suspend fun setAccessToken(token: String) {
        val key = stringPreferencesKey("access_token")
        context.dataStore.edit {
            it[key] = token
        }
    }



    override suspend fun setMKCPlayer(player: MKCPlayer) {
        context.mkcPlayerDataStore.updateData {
           player.proto
        }
    }

    override suspend fun setMKCTeam(team: MKCTeam) {
        context.mkcTeamDataStore.updateData {
            team.proto
        }
    }

    override suspend fun setCurrentWar(war: War) {
        context.warDataStore.updateData {
            DatastoreWar(war).proto
        }
    }

    override suspend fun deleteCurrentWar() {
        context.warDataStore.updateData {
            WarProto.newBuilder().build()
        }
    }

    override suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
        clearPlayer()
        clearTeam()
        deleteCurrentWar()
    }

    private suspend fun clearPlayer() {
        context.mkcPlayerDataStore.updateData {
            MKCPlayerProto.newBuilder().build()
        }
    }

    override suspend fun clearTeam() {
        context.mkcTeamDataStore.updateData {
            MKCTeamProto.newBuilder().build()
        }
    }

    override suspend fun setClearTeamOnWarStart(armed: Boolean) {
        val key = booleanPreferencesKey("clearTeamOnWarStart")
        context.dataStore.edit { it[key] = armed }
    }

    override suspend fun consumeClearTeamOnWarStart(): Boolean {
        val key = booleanPreferencesKey("clearTeamOnWarStart")
        val armed = context.dataStore.data.first()[key] == true
        if (armed) setClearTeamOnWarStart(false)
        return armed
    }

    override suspend fun set24PEnabled(enabled: Boolean) {
        val keyMode = booleanPreferencesKey("is24PEnabled")
        context.dataStore.edit {
            it[keyMode] = enabled
        }
        workerRepository.launchBackgroundTask(InitStatsWorker::class.java, "InitStats", null)
    }

    override suspend fun setLastUpdate(lastUpdate: Long) {
        val key = longPreferencesKey("lastUpdate")
        context.dataStore.edit {
            it[key] = lastUpdate
        }
    }

    override suspend fun setMatrixMode(active: Boolean) {
        val keyMode = booleanPreferencesKey("matrixMode")
        context.dataStore.edit {
            it[keyMode] = active
        }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        val keyMode = booleanPreferencesKey("notificationsEnabled")
        context.dataStore.edit {
            it[keyMode] = enabled
        }
    }

    override suspend fun setMultiRosterEnabled(enabled: Boolean) {
        val keyMode = booleanPreferencesKey("multiRosterEnabled")
        context.dataStore.edit {
            it[keyMode] = enabled
        }
    }

    override suspend fun setNotifAlreadyRequested() {
        val keyMode = booleanPreferencesKey("firstTimeAskingNotifications")
        context.dataStore.edit {
            it[keyMode] = true
        }
    }

    override val accessToken: Flow<String>
        get() {
            val key = stringPreferencesKey("access_token")
            return context.dataStore.data.map { it[key].orEmpty() }
        }

    override val matrixMode: Flow<Boolean>
        get() {
            val key = booleanPreferencesKey("matrixMode")
            return context.dataStore.data.map { it[key] == true }
        }


    override val mkcPlayer: Flow<MKCPlayer>
        get() = context.mkcPlayerDataStore.data
            .map { MKCPlayer(it) }

    override val mkcTeam: Flow<MKCTeam>
        get() = context.mkcTeamDataStore.data
            .map { MKCTeam(it) }

    override val war: Flow<War?>
        get() = context.warDataStore.data
            .map { DatastoreWar(it) }
            .map { War(it).takeIf { it.id != 0L } }

    override val lastUpdate: Flow<Long>
        get() {
            val key = longPreferencesKey("lastUpdate")
            return context.dataStore.data.map { it[key] ?: 0 }
        }
    override val notifEnabled: Flow<Boolean>
        get() {
            val key = booleanPreferencesKey("notificationsEnabled")
            return context.dataStore.data.map { it[key] == true || it[key] == null }
        }
    override val multiRosterEnabled: Flow<Boolean>
        get() {
            val key = booleanPreferencesKey("multiRosterEnabled")
            return context.dataStore.data.map { it[key] == true || it[key] == null }
        }

    override val notifAlreadyRequested: Flow<Boolean>
        get() {
            val key = booleanPreferencesKey("firstTimeAskingNotifications")
            return context.dataStore.data.map { it[key] == true }
        }
    override val is24PEnabled: Flow<Boolean>
        get() {
            val key = booleanPreferencesKey("is24PEnabled")
            return context.dataStore.data.map { it[key] == true }
        }


}