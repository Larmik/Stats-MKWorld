package fr.harmoniamk.statsmkworld.repository

import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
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
import fr.harmoniamk.statsmkworld.extension.toSeason
import fr.harmoniamk.statsmkworld.extension.toUser
import fr.harmoniamk.statsmkworld.extension.toWar
import fr.harmoniamk.statsmkworld.model.firebase.Season
import fr.harmoniamk.statsmkworld.model.firebase.Tag
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War
import kotlinx.coroutines.Dispatchers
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
    /** Membres de l'équipe ; `null` si la lecture échoue, liste vide si le nœud est absent. */
    suspend fun getMembers(teamId: String): List<User>?
    suspend fun getUser(teamId: String, id: String): User?
    /** Rôle brut d'un membre ; `null` si la lecture échoue, celui de Membre si le nœud est absent. */
    suspend fun getRole(teamId: String, id: String): Int?
    suspend fun writeUser(teamId: String, user: User): Boolean
    suspend fun upsertUser(teamId: String, user: User, isLeader: Boolean)
    /** Écrit `currentWar` du [player] sous `newAllies` (allié) ou `users` (membre) ; `""` = libéré. `false` si lecture ou écriture en échec, ou délai dépassé. */
    suspend fun updatePlayerCurrentWar(teamId: String, player: PlayerEntity, currentWar: String): Boolean

    /**
     * Met à jour le seul rôle d'un membre (`updateChildren`, les autres champs sont préservés) ;
     * s'il n'a pas de nœud lisible, le complète avec l'identité de [absent] (`currentWar` préservé).
     * `false` si lecture ou écriture en échec, ou pas de nœud lisible sans [absent].
     */
    suspend fun updateUserRole(teamId: String, id: String, role: Int, absent: User? = null): Boolean

    /** Met à jour les seuls nom et id Discord d'un membre existant (rôle préservé). */
    suspend fun updateUserIdentity(teamId: String, id: String, name: String, discordId: String): Boolean

    /** Libère un joueur (ou allié) sans lecture préalable : l'écriture est mise en file par le SDK hors ligne. */
    fun releaseCurrentWar(teamId: String, playerId: String, isAlly: Boolean)
    suspend fun deleteUser(teamId: String, id: String): Boolean

    /** Wars du roster ; `null` si la lecture échoue, liste vide si le nœud est absent. */
    suspend fun getWars(teamId: String): List<War>?
    suspend fun writeWar(war: War)
    suspend fun writeWar(teamId: String, war: War): Boolean
    suspend fun deleteWar(teamId: String, warId: String): Boolean

    /** War en cours de l'équipe, en temps réel ; `null` = aucune war en cours (nœud absent). Lecture refusée → flux fermé en erreur. */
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
    suspend fun deleteAlly(teamId: String, ally: String): Boolean

    suspend fun writeTags(tags: List<Tag>): Boolean
}

@Module
@InstallIn(SingletonComponent::class)
interface FirebaseRepositoryModule {
    @Binds
    @Singleton
    fun bindRepository(impl: FirebaseRepository): FirebaseRepositoryInterface
}

class FirebaseRepository @Inject constructor(private val dataStoreRepository: DataStoreRepositoryInterface) :
    FirebaseRepositoryInterface {

    private val database = Firebase.database.reference

    // Délai borné : sur un réseau connecté mais muet, le splash ne reste pas suspendu.
    override suspend fun signInAnonymously(): Boolean =
        withTimeoutOrNull(FIREBASE_TIMEOUT_MS) {
            suspendCancellableCoroutine<Boolean> { cont ->
                Firebase.auth.signInAnonymously()
                    .addOnSuccessListener { cont.resume(true) }
                    .addOnFailureListener { cont.resume(false) }
            }
        } ?: false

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
        ?.mkWorldRoster()?.rosterID?.toString()

    override suspend fun getUser(teamId: String, id: String): User? = withContext(Dispatchers.IO) {
        database.child("users").child(teamId).child(id).get().awaitSnapshot()?.toUser()
    }

    override suspend fun getRole(teamId: String, id: String): Int? = withContext(Dispatchers.IO) {
        database.child("users").child(teamId).child(id).get().awaitSnapshot()
            ?.let { it.toUser()?.role ?: Role.MEMBER.firebaseValue }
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

    override suspend fun getUsers(teamId: String): List<User> = getMembers(teamId).orEmpty()

    override suspend fun getMembers(teamId: String): List<User>? = withContext(Dispatchers.IO) {
        database.child("users").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { it.toUser() }
    }

    override suspend fun getAllies(teamId: String): List<User>? = withContext(Dispatchers.IO) {
        database.child("newAllies").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { it.toUser() }
    }

    override suspend fun getWars(teamId: String): List<War>? = withContext(Dispatchers.IO) {
        database.child("wars").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { it.toWar() }
    }

    override suspend fun getSeasons(teamId: String): List<Season>? = withContext(Dispatchers.IO) {
        database.child("seasons").child(teamId).get().awaitSnapshot()?.children
            ?.mapNotNull { it.toSeason() }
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
                    val war = dataSnapshot.toWar()
                    if (war != null && isActive) trySend(war)
                    if (war == null) {
                        FirebaseCrashlytics.getInstance().log("War malformée ignorée dans listenToCurrentWar (teamId=$teamId)")
                    }
                }
            }

            // Lecture refusée (règles RTDB) : le flux se ferme en erreur, à intercepter par le collecteur.
            override fun onCancelled(databaseError: DatabaseError) {
                val error = databaseError.toException()
                FirebaseCrashlytics.getInstance().recordException(error)
                close(error)
            }
        }
        warRef.addValueEventListener(postListener)
        awaitClose { warRef.removeEventListener(postListener) }
    }.flowOn(Dispatchers.IO)

    override suspend fun writeUser(teamId: String, user: User): Boolean =
        database.child("users").child(teamId).child(user.id).setValue(user).awaitWrite()

    override suspend fun updateUserRole(teamId: String, id: String, role: Int, absent: User?) = withContext(Dispatchers.IO) {
        val ref = database.child("users").child(teamId).child(id)
        // Jamais de nœud sans `id` : il serait illisible.
        val snapshot = ref.get().awaitSnapshot()
        when {
            snapshot == null -> false
            snapshot.toUser() != null -> ref.updateChildren(mapOf("role" to role)).awaitWrite()
            // `discordId` vide : celui déjà en base est conservé.
            else -> absent != null && ref.updateChildren(
                listOfNotNull(
                    "id" to id,
                    "name" to absent.name,
                    "role" to role,
                    ("discordId" to absent.discordId).takeIf { absent.discordId.isNotEmpty() }
                ).toMap()
            ).awaitWrite()
        }
    }

    override suspend fun updateUserIdentity(teamId: String, id: String, name: String, discordId: String): Boolean =
        database.child("users").child(teamId).child(id).updateChildren(mapOf("name" to name, "discordId" to discordId)).awaitWrite()

    override suspend fun updatePlayerCurrentWar(teamId: String, player: PlayerEntity, currentWar: String) = withContext(Dispatchers.IO) {
        val ref = database.child(if (player.isAlly) "newAllies" else "users").child(teamId).child(player.id)
        val user = User(id = player.id, currentWar = currentWar, role = player.role, discordId = player.discordId, name = player.name)
        // Lecture en échec (hors ligne) : aucune écriture différée.
        val snapshot = ref.get().awaitSnapshot()
        when {
            snapshot == null -> false
            snapshot.value == null -> ref.setValue(user).awaitWrite()
            snapshot.toUser() != null -> ref.updateChildren(mapOf("currentWar" to user.currentWar)).awaitWrite()
            // Nœud sans `id` (libéré sans avoir existé), illisible : complété ; `discordId` vide non écrit.
            else -> ref.updateChildren(
                listOfNotNull(
                    "id" to user.id,
                    "name" to user.name,
                    "role" to user.role,
                    "currentWar" to user.currentWar,
                    ("discordId" to user.discordId).takeIf { user.discordId.isNotEmpty() }
                ).toMap()
            ).awaitWrite()
        }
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
    // roster courant. Utilisé par le diagnostic Debug (réattribution adversaire, tournoi).
    override suspend fun writeWar(teamId: String, war: War): Boolean =
        database.child("wars").child(teamId).child(war.id.toString()).setValue(war).awaitWrite()

    // Suppression manuelle (Debug) d'une war historique irrécupérable (adversaire introuvable).
    override suspend fun deleteWar(teamId: String, warId: String): Boolean =
        database.child("wars").child(teamId).child(warId).removeValue().awaitWrite()

    override suspend fun getCurrentWar(teamId: String): War? = withContext(Dispatchers.IO) {
        database.child("currentWars").child(teamId).get().awaitSnapshot()?.toWar()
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

    override suspend fun deleteAlly(teamId: String, ally: String): Boolean =
        database.child("newAllies").child(teamId).child(ally).removeValue().awaitWrite()

    override suspend fun writeTags(tags: List<Tag>): Boolean =
        database.child("tags").setValue(tags).awaitWrite()
}
