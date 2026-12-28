package fr.harmoniamk.statsmkworld.repository

import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.intPreferencesKey
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.proto.MKCPlayerProto
import fr.harmoniamk.statsmkworld.proto.MKCTeamProto
import fr.harmoniamk.statsmkworld.proto.WarProto
import fr.harmoniamk.statsmkworld.serializers.WarProtoMapper
import fr.harmoniamk.statsmkworld.serializers.mkcPlayerDataStore
import fr.harmoniamk.statsmkworld.serializers.mkcTeamDataStore
import fr.harmoniamk.statsmkworld.serializers.warDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "datastore",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

interface DataStoreRepositoryInterface {
    suspend fun setAccessToken(token: String)
    suspend fun setLastUpdate(lastUpdate: Long)
    suspend fun setMatrixMode(active: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setMultiRosterEnabled(enabled: Boolean)

    suspend fun setNotifAlreadyRequested()

    suspend fun setMKCPlayer(player: MKCPlayer)
    /** `code_verifier` PKCE de la dernière demande d'autorisation, vide sans demande. */
    val oauthVerifier: Flow<String>
    suspend fun setOAuthState(state: String, codeVerifier: String)
    /** Vrai si [state] est celui attendu ; il est alors effacé (usage unique). */
    suspend fun consumeOAuthState(state: String): Boolean
    suspend fun setMKCTeam(team: MKCTeam)
    /** [fromRemote] : copie reçue de RTDB ; sinon la war reste « non confirmée » jusqu'à [confirmCurrentWar]. */
    suspend fun setCurrentWar(war: War, fromRemote: Boolean = false)
    /** RTDB a reçu [war] ; sans effet si la copie locale a changé depuis. */
    suspend fun confirmCurrentWar(war: War)
    suspend fun hasUnsentCurrentWar(): Boolean
    suspend fun deleteCurrentWar()
    /** Wars validées dont RTDB n'a pas encore confirmé la réception : à envoyer. */
    val pendingWars: Flow<Set<String>>
    /** Wars validées dont la fin (joueurs libérés, war en cours supprimée) reste à confirmer. */
    val pendingWarEnds: Flow<Set<String>>
    /** Marque la war à envoyer et sa fin à confirmer. */
    suspend fun addPendingWar(warId: String)
    /** Reçues par RTDB : plus jamais renvoyées, fin encore à confirmer. */
    suspend fun markWarsSent(warIds: Set<String>)
    /** Retire les deux marques. */
    suspend fun removePendingWars(warIds: Set<String>)
    /** Déconnexion : efface toutes les préférences (token compris) et les protos joueur, équipe et war en cours. */
    suspend fun clearAll()
    /** Efface le seul proto joueur MKCentral. */
    suspend fun clearPlayer()
    /** Efface le seul proto équipe MKCentral. */
    suspend fun clearTeam()
    /** Debug : arme (ou désarme) le vidage de l'équipe au prochain démarrage de war. */
    suspend fun setClearTeamOnWarStart(armed: Boolean)
    /** Retourne le drapeau de vidage différé et le désarme. */
    suspend fun consumeClearTeamOnWarStart(): Boolean

    val accessToken: Flow<String>
    val matrixMode: Flow<Boolean>
    /** `null` si aucun joueur n'est enregistré. */
    val mkcPlayer: Flow<MKCPlayer?>
    /** `null` si aucune équipe n'est enregistrée. */
    val mkcTeam: Flow<MKCTeam?>
    /** Id de l'équipe portant le roster hôte d'une war (cache, puis Room, puis rosters du compte). */
    suspend fun hostTeamId(hostRosterId: String): String?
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

private object PrefKeys {
    val AccessToken = stringPreferencesKey("access_token")
    val OAuthState = stringPreferencesKey("oauth_state")
    val OAuthVerifier = stringPreferencesKey("oauth_verifier")
    val ClearTeamOnWarStart = booleanPreferencesKey("clearTeamOnWarStart")
    val LastUpdate = longPreferencesKey("lastUpdate")
    val MatrixMode = booleanPreferencesKey("matrixMode")
    val NotificationsEnabled = booleanPreferencesKey("notificationsEnabled")
    val MultiRosterEnabled = booleanPreferencesKey("multiRosterEnabled")
    val FirstTimeAskingNotifications = booleanPreferencesKey("firstTimeAskingNotifications")
    val Is24PEnabled = booleanPreferencesKey("is24PEnabled")
    val UnsentCurrentWar = intPreferencesKey("unsentCurrentWar")
    val PendingWars = stringSetPreferencesKey("pendingWars")
    val PendingWarEnds = stringSetPreferencesKey("pendingWarEnds")
}

class DataStoreRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val databaseRepository: DatabaseRepositoryInterface
) : DataStoreRepositoryInterface {

    override suspend fun setAccessToken(token: String) {
        context.dataStore.edit {
            it[PrefKeys.AccessToken] = token
        }
    }

    override val oauthVerifier: Flow<String>
        get() = context.dataStore.data.map { it[PrefKeys.OAuthVerifier].orEmpty() }

    override suspend fun setOAuthState(state: String, codeVerifier: String) {
        context.dataStore.edit {
            it[PrefKeys.OAuthState] = state
            it[PrefKeys.OAuthVerifier] = codeVerifier
        }
    }

    override suspend fun consumeOAuthState(state: String): Boolean {
        var matches = false
        context.dataStore.edit {
            matches = state.isNotEmpty() && it[PrefKeys.OAuthState] == state
            if (matches) it.remove(PrefKeys.OAuthState)
        }
        return matches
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

    // Le créateur n'est pas gardé dans le DataStore : hors de l'empreinte.
    private val War.stamp: Int get() = copy(playerHostId = 0L).hashCode()

    override suspend fun confirmCurrentWar(war: War) {
        context.dataStore.edit { if (it[PrefKeys.UnsentCurrentWar] == war.stamp) it.remove(PrefKeys.UnsentCurrentWar) }
    }

    override suspend fun hasUnsentCurrentWar(): Boolean =
        context.dataStore.data.first()[PrefKeys.UnsentCurrentWar] != null

    override suspend fun setCurrentWar(war: War, fromRemote: Boolean) {
        // Marque posée avant la copie : un réalignement ne doit pas l'écraser entre les deux.
        if (!fromRemote) context.dataStore.edit { it[PrefKeys.UnsentCurrentWar] = war.stamp }
        context.warDataStore.updateData {
            WarProtoMapper.toProto(war)
        }
    }

    override suspend fun deleteCurrentWar() {
        context.dataStore.edit { it.remove(PrefKeys.UnsentCurrentWar) }
        context.warDataStore.updateData {
            WarProto.newBuilder().build()
        }
    }

    override val pendingWars: Flow<Set<String>>
        get() = context.dataStore.data.map { it[PrefKeys.PendingWars].orEmpty() }

    override val pendingWarEnds: Flow<Set<String>>
        get() = context.dataStore.data.map { it[PrefKeys.PendingWarEnds].orEmpty() }

    override suspend fun addPendingWar(warId: String) {
        context.dataStore.edit {
            it[PrefKeys.PendingWars] = it[PrefKeys.PendingWars].orEmpty() + warId
            it[PrefKeys.PendingWarEnds] = it[PrefKeys.PendingWarEnds].orEmpty() + warId
        }
    }

    override suspend fun markWarsSent(warIds: Set<String>) {
        context.dataStore.edit { it[PrefKeys.PendingWars] = it[PrefKeys.PendingWars].orEmpty() - warIds }
    }

    override suspend fun removePendingWars(warIds: Set<String>) {
        context.dataStore.edit {
            it[PrefKeys.PendingWars] = it[PrefKeys.PendingWars].orEmpty() - warIds
            it[PrefKeys.PendingWarEnds] = it[PrefKeys.PendingWarEnds].orEmpty() - warIds
        }
    }

    override suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
        clearPlayer()
        clearTeam()
        deleteCurrentWar()
    }

    override suspend fun clearPlayer() {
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
        context.dataStore.edit { it[PrefKeys.ClearTeamOnWarStart] = armed }
    }

    override suspend fun consumeClearTeamOnWarStart(): Boolean {
        var armed = false
        context.dataStore.edit {
            armed = it[PrefKeys.ClearTeamOnWarStart] == true
            if (armed) it.remove(PrefKeys.ClearTeamOnWarStart)
        }
        return armed
    }

    override suspend fun setLastUpdate(lastUpdate: Long) {
        context.dataStore.edit {
            it[PrefKeys.LastUpdate] = lastUpdate
        }
    }

    override suspend fun setMatrixMode(active: Boolean) {
        context.dataStore.edit {
            it[PrefKeys.MatrixMode] = active
        }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[PrefKeys.NotificationsEnabled] = enabled
        }
    }

    override suspend fun setMultiRosterEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[PrefKeys.MultiRosterEnabled] = enabled
        }
    }

    override suspend fun setNotifAlreadyRequested() {
        context.dataStore.edit {
            it[PrefKeys.FirstTimeAskingNotifications] = true
        }
    }

    override val accessToken: Flow<String>
        get() {
            return context.dataStore.data.map { it[PrefKeys.AccessToken].orEmpty() }
        }

    override val matrixMode: Flow<Boolean>
        get() {
            return context.dataStore.data.map { it[PrefKeys.MatrixMode] == true }
        }

    override val mkcPlayer: Flow<MKCPlayer?>
        get() = context.mkcPlayerDataStore.data
            .map { MKCPlayer(it).takeIf { player -> player.id != 0L } }

    override val mkcTeam: Flow<MKCTeam?>
        get() = context.mkcTeamDataStore.data
            .map { MKCTeam(it).takeIf { team -> team.id != 0L } }

    override suspend fun hostTeamId(hostRosterId: String): String? =
        // L'équipe en cache n'est retenue que si elle porte le roster (le compte peut en avoir changé).
        mkcTeam.firstOrNull()?.takeIf { team -> team.rosters.any { it.id.toString() == hostRosterId } }?.id?.toString()
            ?: databaseRepository.getTeams().firstOrNull()
                ?.firstOrNull { team -> team.rosters.any { it.id == hostRosterId } }?.id
            ?: mkcPlayer.firstOrNull()?.mkWorldRosters()
                ?.firstOrNull { it.rosterID.toString() == hostRosterId }?.teamID?.toString()

    override val war: Flow<War?>
        get() = context.warDataStore.data
            .map { WarProtoMapper.fromProto(it).takeIf { it.id != 0L } }

    override val lastUpdate: Flow<Long>
        get() {
            return context.dataStore.data.map { it[PrefKeys.LastUpdate] ?: 0 }
        }
    override val notifEnabled: Flow<Boolean>
        get() {
            return context.dataStore.data.map { it[PrefKeys.NotificationsEnabled] == true || it[PrefKeys.NotificationsEnabled] == null }
        }
    override val multiRosterEnabled: Flow<Boolean>
        get() {
            return context.dataStore.data.map { it[PrefKeys.MultiRosterEnabled] == true || it[PrefKeys.MultiRosterEnabled] == null }
        }

    override val notifAlreadyRequested: Flow<Boolean>
        get() {
            return context.dataStore.data.map { it[PrefKeys.FirstTimeAskingNotifications] == true }
        }
    override val is24PEnabled: Flow<Boolean>
        get() {
            return context.dataStore.data.map { it[PrefKeys.Is24PEnabled] == true }
        }

}
