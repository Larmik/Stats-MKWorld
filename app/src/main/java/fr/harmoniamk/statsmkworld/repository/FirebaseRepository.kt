package fr.harmoniamk.statsmkworld.repository

import fr.harmoniamk.statsmkworld.model.firebase.Role
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.parsePenalties
import fr.harmoniamk.statsmkworld.extension.parseScores
import fr.harmoniamk.statsmkworld.extension.parseTracks
import fr.harmoniamk.statsmkworld.extension.toMapList
import fr.harmoniamk.statsmkworld.model.firebase.Season
import fr.harmoniamk.statsmkworld.model.firebase.Tag
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.runCatching
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

private const val FIREBASE_TIMEOUT_MS = 10_000L

interface FirebaseRepositoryInterface {
    //Auth
    suspend fun signInAnonymously(): Boolean
    fun isUserConnected(): Boolean

    //SplashScreen/Login
    suspend fun getUsers(teamId: String): List<User>
    suspend fun getUser(teamId: String, id: String): User?
    suspend fun writeUser(teamId: String, user: User): Boolean
    suspend fun upsertUser(teamId: String, user: User, isLeader: Boolean)
    suspend fun updateUserCurrentWar(teamId: String, user: User)

    /** Met à jour le seul rôle d'un membre existant (`updateChildren`, les autres champs sont préservés). */
    suspend fun updateUserRole(teamId: String, id: String, role: Int): Boolean

    /** Libère un joueur (ou allié) sans lecture préalable : l'écriture est mise en file par le SDK hors ligne. */
    fun releaseCurrentWar(teamId: String, playerId: String, isAlly: Boolean)
    suspend fun deleteUser(teamId: String, id: String): Boolean

    /** Wars du roster ; `null` si la lecture échoue, liste vide si le nœud est absent. */
    suspend fun getWars(teamId: String): List<War>?
    suspend fun writeWar(war: War)
    suspend fun writeWar(teamId: String, war: War): Boolean
    suspend fun deleteWar(teamId: String, warId: String): Boolean

    /** War en cours de l'équipe, en temps réel ; `null` = aucune war en cours (nœud absent). */
    fun listenToCurrentWar(teamId: String): Flow<War?>
    /** Lecture ponctuelle de la war en cours ; `null` si absente ou lecture en échec. */
    suspend fun getCurrentWar(teamId: String): War?
    // `null` si la lecture échoue ; false si aucune war en cours.
    suspend fun hasCurrentWar(teamId: String): Boolean?
    suspend fun writeCurrentWar(war: War)
    suspend fun deleteCurrentWar(teamId: String)
    suspend fun restoreCurrentWarIfHost(war: War?)

    // seasons/{teamId} : tableau indexé (0,1,2…) d'objets Season, ordre chronologique.
    // `null` si la lecture échoue ; liste vide si le nœud est absent.
    suspend fun getSeasons(teamId: String): List<Season>?
    // Écrit l'intégralité du tableau seasons/{teamId} (une saison close + une nouvelle
    // en cours = réécriture de tout l'index). Attend la Task Firebase.
    suspend fun writeSeasons(teamId: String, seasons: List<Season>): Boolean

    /** Alliés de l'équipe ; `null` si la lecture échoue, liste vide si le nœud est absent. */
    suspend fun getAllies(teamId: String): List<User>?
    suspend fun writeAlly(teamId: String, user: User): Boolean
    suspend fun updateAllyCurrentWar(teamId: String, user: User)
    suspend fun deleteAlly(teamId: String, ally: String): Boolean

    suspend fun log(message: String, type: String)
    suspend fun writeTags(tags: List<Tag>)
}

@FlowPreview
@ExperimentalCoroutinesApi
@Module
@InstallIn(SingletonComponent::class)
interface FirebaseRepositoryModule {
    @Binds
    @Singleton
    fun bindRepository(impl: FirebaseRepository): FirebaseRepositoryInterface
}

@FlowPreview
@ExperimentalCoroutinesApi
class FirebaseRepository @Inject constructor(private val dataStoreRepository: DataStoreRepositoryInterface) :
    FirebaseRepositoryInterface {

    private val database = Firebase.database.reference

    override suspend fun signInAnonymously(): Boolean = suspendCancellableCoroutine { cont ->
        Firebase.auth.signInAnonymously()
            .addOnSuccessListener { cont.resume(true) }
            .addOnFailureListener { cont.resume(false) }
    }

    override fun isUserConnected(): Boolean = Firebase.auth.currentUser != null

    /** Attend la complétion d'un `get()` Firebase ; renvoie `null` en cas d'échec ou de dépassement du délai (hors ligne). */
    private suspend fun Task<DataSnapshot>.awaitSnapshot(): DataSnapshot? =
        withTimeoutOrNull(FIREBASE_TIMEOUT_MS) {
            suspendCancellableCoroutine<DataSnapshot?> { cont ->
                addOnSuccessListener { cont.resume(it) }
                addOnFailureListener { cont.resume(null) }
            }
        }

    /** Attend la complétion d'une écriture Firebase ; `false` en cas d'échec ou de dépassement du délai (hors ligne : l'écriture reste en file RTDB, d'où les lectures préalables qui conditionnent les écritures). */
    private suspend fun Task<Void>.awaitWrite(): Boolean =
        withTimeoutOrNull(FIREBASE_TIMEOUT_MS) {
            suspendCancellableCoroutine<Boolean> { cont ->
                addOnSuccessListener { cont.resume(true) }
                addOnFailureListener { cont.resume(false) }
            }
        } ?: false

    private suspend fun currentRosterId(): String? = dataStoreRepository.mkcPlayer
        .firstOrNull()
        ?.rosters?.firstOrNull { it.game == "mkworld" }?.rosterID?.toString()

    override suspend fun getUser(teamId: String, id: String): User? = withContext(Dispatchers.IO) {
        (database.child("users").child(teamId).child(id).get().awaitSnapshot()?.value as? Map<*, *>)?.toUser()
    }

    override suspend fun upsertUser(teamId: String, user: User, isLeader: Boolean) = withContext(Dispatchers.IO) {
        val ref = database.child("users").child(teamId).child(user.id)
        val snapshot = ref.get().awaitSnapshot()
        if (snapshot == null) return@withContext  // échec lecture → abandon
        if (!snapshot.exists()) {
            // Premier login : créer avec rôle calculé
            val role = if (isLeader) Role.LEADER.firebaseValue else Role.MEMBER.firebaseValue
            ref.setValue(user.copy(role = role))
        } else {
            // Membre existant : updateChildren sur name, discordId, et role=2 seulement si leader
            val updates = mutableMapOf<String, Any>(
                "name" to user.name,
                "discordId" to user.discordId
            )
            if (isLeader) updates["role"] = Role.LEADER.firebaseValue
            ref.updateChildren(updates)
        }
    }

    override suspend fun getUsers(teamId: String): List<User> = withContext(Dispatchers.IO) {
        database.child("users").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { (it.value as? Map<*, *>)?.toUser() }
            .orEmpty()
    }

    override suspend fun getAllies(teamId: String): List<User>? = withContext(Dispatchers.IO) {
        database.child("newAllies").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { (it.value as? Map<*, *>)?.toUser() }
    }

    override suspend fun getWars(teamId: String): List<War>? = withContext(Dispatchers.IO) {
        database.child("wars").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { (it.value as? Map<*, *>)?.toWar() }
    }

    override suspend fun getSeasons(teamId: String): List<Season>? = withContext(Dispatchers.IO) {
        database.child("seasons").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { (it.value as? Map<*, *>)?.toSeason() }
    }

    override suspend fun writeSeasons(teamId: String, seasons: List<Season>): Boolean =
        database.child("seasons").child(teamId).setValue(seasons).awaitWrite()

    override fun listenToCurrentWar(teamId: String): Flow<War?> = callbackFlow {
        val warRef = database.child("currentWars").child(teamId)
        val postListener = object : ValueEventListener {
            override fun onDataChange(dataSnapshot: DataSnapshot) {
                // Nœud absent (war terminée/annulée) : on émet null ; nœud malformé : loguée, rien émis.
                if (dataSnapshot.value == null) {
                    if (isActive) trySend(null)
                } else {
                    val war = kotlin.runCatching { (dataSnapshot.value as? Map<*, *>)?.toWar() }.getOrNull()
                    if (war != null && isActive) trySend(war)
                    if (war == null) {
                        FirebaseCrashlytics.getInstance().log("War malformée ignorée dans listenToCurrentWar (teamId=$teamId)")
                    }
                }
            }

            override fun onCancelled(databaseError: DatabaseError) {
            }
        }
        warRef.addValueEventListener(postListener)
        awaitClose { warRef.removeEventListener(postListener) }
    }.flowOn(Dispatchers.IO)

    override suspend fun writeUser(teamId: String, user: User): Boolean =
        database.child("users").child(teamId).child(user.id).setValue(user).awaitWrite()

    override suspend fun updateUserRole(teamId: String, id: String, role: Int): Boolean =
        database.child("users").child(teamId).child(id).updateChildren(mapOf("role" to role)).awaitWrite()

    override suspend fun updateUserCurrentWar(teamId: String, user: User) = withContext(Dispatchers.IO) {
        val ref = database.child("users").child(teamId).child(user.id)
        // Lecture en échec (hors ligne) : aucune écriture différée.
        val snapshot = ref.get().awaitSnapshot()
        if (snapshot?.value != null)
            ref.updateChildren(mapOf("currentWar" to user.currentWar))
        else if (snapshot != null) ref.setValue(user)
        Unit
    }

    override fun releaseCurrentWar(teamId: String, playerId: String, isAlly: Boolean) {
        // Compromis : sans relecture, un joueur absent de RTDB reçoit un nœud {currentWar:""}.
        database.child(if (isAlly) "newAllies" else "users").child(teamId).child(playerId)
            .updateChildren(mapOf("currentWar" to ""))
    }

    override suspend fun deleteUser(teamId: String, id: String): Boolean =
        database.child("users").child(teamId).child(id).removeValue().awaitWrite()

    override suspend fun writeWar(war: War) {
        currentRosterId()?.let { database.child("wars").child(it).child(war.id.toString()).setValue(war) }
    }

    // Écrit une war historique sous un nœud hôte explicite (wars/{teamId}/{warId}), pas le
    // roster courant. Pour la migration teamId→rosterId (Debug) : réécriture sous war.teamHost.
    override suspend fun writeWar(teamId: String, war: War): Boolean =
        database.child("wars").child(teamId).child(war.id.toString()).setValue(war).awaitWrite()

    // Suppression manuelle (Debug) d'une war historique irrécupérable (adversaire introuvable).
    override suspend fun deleteWar(teamId: String, warId: String): Boolean =
        database.child("wars").child(teamId).child(warId).removeValue().awaitWrite()

    override suspend fun getCurrentWar(teamId: String): War? = withContext(Dispatchers.IO) {
        (database.child("currentWars").child(teamId).get().awaitSnapshot()?.value as? Map<*, *>)?.toWar()
    }

    override suspend fun hasCurrentWar(teamId: String): Boolean? = withContext(Dispatchers.IO) {
        database.child("currentWars").child(teamId).get().awaitSnapshot()?.exists()
    }

    override suspend fun writeCurrentWar(war: War) {
        // Estampille le créateur (id MKCentral) au premier écrit ; on préserve
        // un playerHostId déjà présent (mises à jour de courses successives).
        val warToWrite = when (war.playerHostId) {
            0L -> war.copy(playerHostId = dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L)
            else -> war
        }
        currentRosterId()?.let { database.child("currentWars").child(it).setValue(warToWrite) }
    }

    override suspend fun deleteCurrentWar(teamId: String) {
        database.child("currentWars").child(teamId).removeValue()
    }

    /**
     * Réhydrate le DataStore war s'il est vide alors que la war Firebase a été créée par le
     * joueur courant (playerHostId == mkcPlayer.id) — restaure ses droits d'édition après un
     * DataStore nettoyé (logout, réinstallation). Sans effet sinon (war nulle, DataStore déjà
     * peuplé, joueur non créateur).
     */
    override suspend fun restoreCurrentWarIfHost(war: War?) {
        war?.let {
            val hasLocalWar = dataStoreRepository.war.firstOrNull() != null
            val playerId = dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L
            if (!hasLocalWar && playerId != 0L && it.playerHostId == playerId) {
                dataStoreRepository.setCurrentWar(it)
            }
        }
    }

    override suspend fun writeAlly(teamId: String, user: User): Boolean =
        database.child("newAllies").child(teamId).child(user.id).setValue(user).awaitWrite()

    override suspend fun updateAllyCurrentWar(teamId: String, user: User) = withContext(Dispatchers.IO) {
        val ref = database.child("newAllies").child(teamId).child(user.id)
        val snapshot = ref.get().awaitSnapshot()
        if (snapshot?.value != null)
            ref.updateChildren(mapOf("currentWar" to user.currentWar))
        else if (snapshot != null) ref.setValue(user)
        Unit
    }

    override suspend fun deleteAlly(teamId: String, ally: String): Boolean =
        database.child("newAllies").child(teamId).child(ally).removeValue().awaitWrite()

    override suspend fun log(message: String, type: String) {
        database.child("debug").child(Date().displayedString("dd-MM-yyyy")).child(type)
            .child(Date().time.toString()).setValue(message)
    }

    override suspend fun writeTags(tags: List<Tag>) {
        database.child("tags").setValue(tags)
    }

    private fun Map<*, *>.toUser(): User? = runCatching {
        val id = this["id"]?.toString() ?: return@runCatching null
        val currentWar = this["currentWar"]?.toString() // RTDB omet les null
        val name = this["name"]?.toString().orEmpty()
        val discordId = this["discordId"]?.toString().orEmpty()
        val role = this["role"]?.toString()?.toIntOrNull() ?: 0
        User(
            id = id,
            currentWar = currentWar,
            role = role,
            name = name,
            discordId = discordId
        )
    }.getOrNull()

    private fun Map<*, *>.toSeason(): Season? = runCatching {
        val number = this["number"]?.toString()?.toIntOrNull() ?: return@runCatching null
        val start = this["start"]?.toString()?.toLongOrNull() ?: return@runCatching null
        // end nullable : null (ou absent) = saison en cours.
        val end = this["end"]?.toString()?.toLongOrNull()
        Season(
            number = number,
            start = start,
            end = end
        )
    }.getOrNull()

    private fun Map<*, *>.toWar(): War? = runCatching {
        val id = this["id"]?.toString()?.toLongOrNull() ?: return@runCatching null
        val teamHost = this["teamHost"]?.toString() ?: return@runCatching null
        val teamOpponent = this["teamOpponent"] as? List<String> ?: return@runCatching null
        War(
            id = id,
            teamHost = teamHost,
            teamOpponent = teamOpponent,
            tracks = this["tracks"].toMapList().parseTracks().orEmpty(),
            penalties = this["penalties"].toMapList().parsePenalties().orEmpty(),
            scores = this["scores"].toMapList().parseScores().orEmpty(),
            // War legacy sans playerHostId → 0L (parsing null-safe, pas de crash).
            playerHostId = this["playerHostId"]?.toString()?.toLongOrNull() ?: 0L,
            // Absent (war amicale ou legacy) → null.
            tournamentId = this["tournamentId"]?.toString()
        )
    }.getOrNull()
}
