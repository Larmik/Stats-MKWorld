package fr.harmoniamk.statsmkworld.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.extension.awaitResult
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.toSeason
import fr.harmoniamk.statsmkworld.extension.toUser
import fr.harmoniamk.statsmkworld.extension.toWar
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.Season
import fr.harmoniamk.statsmkworld.model.firebase.Tag
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

private const val FIREBASE_TIMEOUT_MS = 10_000L

interface FirebaseRepositoryInterface {
    //Auth
    suspend fun signInAnonymously(): Boolean
    fun isUserConnected(): Boolean
    /** UID anonyme de l'installation, vide sans session. */
    fun currentUid(): String

    //SplashScreen/Login
    /** Membres de l'équipe ; `null` si la lecture échoue, liste vide si le nœud est absent. */
    suspend fun getMembers(teamId: String): List<User>?
    /** Rôle brut d'un membre ; `null` si la lecture échoue, celui de Membre si le nœud est absent. */
    suspend fun getRole(teamId: String, id: String): Int?
    suspend fun writeUser(teamId: String, user: User): Boolean
    /** Crée le membre ou met à jour son identité ; `false` si lecture ou écriture en échec. */
    suspend fun upsertUser(teamId: String, user: User, isLeader: Boolean): Boolean
    /** Écrit `currentWar` du [player] sous `newAllies` (allié) ou `users` (membre) ; `""` = libéré. `false` si lecture ou écriture en échec, ou délai dépassé ; un engagement émis mais non confirmé est alors annulé, l'appelant n'a pas à libérer ce joueur. */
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
    suspend fun releaseCurrentWar(teamId: String, playerId: String, isAlly: Boolean)
    suspend fun deleteUser(teamId: String, id: String): Boolean

    /** Wars du roster ; `null` si la lecture échoue, liste vide si le nœud est absent. */
    suspend fun getWars(teamId: String): List<War>?
    suspend fun writeWar(war: War)
    suspend fun writeWar(teamId: String, war: War): Boolean
    /** Remplace des identifiants d'équipe d'une war archivée, champ par champ (rien d'autre n'est réécrit). */
    suspend fun replaceWarTeamIds(teamId: String, warId: String, replacements: Map<String, String>): Boolean
    /** Écrit le seul `tournamentId` d'une war archivée. */
    suspend fun writeWarTournament(teamId: String, warId: String, tournamentId: String): Boolean
    suspend fun deleteWar(teamId: String, warId: String): Boolean

    /** War en cours de l'équipe, en temps réel ; `null` = aucune war en cours (nœud absent). Lecture refusée → flux fermé en erreur. */
    fun listenToCurrentWar(teamId: String): Flow<War?>
    /** Lecture ponctuelle de la war en cours ; `null` si absente ou lecture en échec. */
    suspend fun getCurrentWar(teamId: String): War?
    /** `null` si la lecture échoue ; `false` si aucune war en cours. */
    suspend fun hasCurrentWar(teamId: String): Boolean?
    suspend fun writeCurrentWar(war: War)
    suspend fun deleteCurrentWar(teamId: String)
    /** Aligne la war locale sur [war], lue sous `currentWars/{teamId}` (`null` = nœud absent). */
    suspend fun syncLocalWar(teamId: String, war: War?)

    /**
     * `seasons/{teamId}` : tableau indexé d'objets Season, ordre chronologique. `null` si la lecture échoue ;
     * liste vide si le nœud est absent.
     *
     * @param strict `null` aussi si une saison est illisible (avant une réécriture du tableau, qui l'effacerait).
     */
    suspend fun getSeasons(teamId: String, strict: Boolean = false): List<Season>?
    /**
     * Écrit l'intégralité du tableau `seasons/{teamId}` (une saison close + une nouvelle en cours =
     * réécriture de tout l'index). `false` si l'écriture échoue ou n'est pas confirmée dans le délai.
     */
    suspend fun writeSeasons(teamId: String, seasons: List<Season>): Boolean

    /** Alliés de l'équipe ; `null` si la lecture échoue, liste vide si le nœud est absent. */
    suspend fun getAllies(teamId: String): List<User>?
    suspend fun writeAlly(teamId: String, user: User): Boolean
    suspend fun deleteAlly(teamId: String, ally: String): Boolean

    /** `false` si l'écriture est refusée, `null` sans réponse (hors ligne). */
    suspend fun writeTags(tags: List<Tag>): Boolean?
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

    private val authMutex = Mutex()

    // Une seule connexion à la fois ; délai borné, attente du verrou comprise (réseau connecté mais muet).
    override suspend fun signInAnonymously(): Boolean =
        withTimeoutOrNull(FIREBASE_TIMEOUT_MS) {
            authMutex.withLock {
                isUserConnected() || Firebase.auth.signInAnonymously().awaitResult().isSuccess
            }
        } ?: false

    override fun isUserConnected(): Boolean = Firebase.auth.currentUser != null

    override fun currentUid(): String = Firebase.auth.currentUser?.uid.orEmpty()

    /** `get()` après l'auth : les règles RTDB refusent une lecture anonyme non encore ouverte. */
    private suspend fun DatabaseReference.read(): DataSnapshot? {
        signInAnonymously()
        return get().awaitSnapshot()
    }

    /** Attend la complétion d'un `get()` Firebase ; renvoie `null` en cas d'échec ou de dépassement du délai (hors ligne). */
    private suspend fun Task<DataSnapshot>.awaitSnapshot(): DataSnapshot? =
        withTimeoutOrNull(FIREBASE_TIMEOUT_MS) { awaitResult().getOrNull() }

    /** Attend la complétion d'une écriture Firebase ; `false` en cas d'échec ou de dépassement du délai (hors ligne : l'écriture reste en file RTDB, d'où les lectures préalables qui conditionnent les écritures). */
    private suspend fun Task<Void>.awaitWrite(): Boolean =
        withTimeoutOrNull(FIREBASE_TIMEOUT_MS) { awaitResult().isSuccess } ?: false

    override suspend fun getRole(teamId: String, id: String): Int? = withContext(Dispatchers.IO) {
        database.child("users").child(teamId).child(id).read()
            ?.let { it.toUser()?.role ?: Role.MEMBER.firebaseValue }
    }

    override suspend fun upsertUser(teamId: String, user: User, isLeader: Boolean) = withContext(Dispatchers.IO) {
        val ref = database.child("users").child(teamId).child(user.id)
        val snapshot = ref.read() ?: return@withContext false  // échec lecture → abandon
        if (!snapshot.exists()) {
            // Premier login : créer avec rôle calculé
            val role = if (isLeader) Role.LEADER.firebaseValue else Role.MEMBER.firebaseValue
            ref.setValue(user.copy(role = role)).awaitWrite()
        } else {
            // Membre existant : updateChildren sur name, discordId, et role=2 seulement si leader
            val updates = mutableMapOf<String, Any>(
                "name" to user.name,
                "discordId" to user.discordId
            )
            if (isLeader) updates["role"] = Role.LEADER.firebaseValue
            // Nœud sans `id` (laissé par une libération), illisible : complété.
            if (snapshot.toUser() == null) {
                updates["id"] = user.id
                if (!isLeader) updates["role"] = Role.MEMBER.firebaseValue
            }
            ref.updateChildren(updates).awaitWrite()
        }
    }

    override suspend fun getMembers(teamId: String): List<User>? = withContext(Dispatchers.IO) {
        database.child("users").child(teamId).read()?.children
            ?.mapNotNull { it.toUser() }
    }

    override suspend fun getAllies(teamId: String): List<User>? = withContext(Dispatchers.IO) {
        database.child("newAllies").child(teamId).read()?.children
            ?.mapNotNull { it.toUser() }
    }

    override suspend fun getWars(teamId: String): List<War>? = withContext(Dispatchers.IO) {
        database.child("wars").child(teamId).read()?.children
            ?.mapNotNull { it.toWar() }
    }

    override suspend fun getSeasons(teamId: String, strict: Boolean): List<Season>? = withContext(Dispatchers.IO) {
        database.child("seasons").child(teamId).read()?.children?.toList()?.let { children ->
            children.mapNotNull { it.toSeason() }.takeUnless { strict && it.size < children.size }
        }
    }

    override suspend fun writeSeasons(teamId: String, seasons: List<Season>): Boolean {
        signInAnonymously()
        return database.child("seasons").child(teamId).setValue(seasons).awaitWrite()
    }

    override fun listenToCurrentWar(teamId: String): Flow<War?> = callbackFlow {
        // Session ouverte sans utilisateur Firebase : un écouteur posé avant l'auth serait refusé.
        signInAnonymously()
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

    override suspend fun writeUser(teamId: String, user: User): Boolean {
        signInAnonymously()
        return database.child("users").child(teamId).child(user.id).setValue(user).awaitWrite()
    }

    override suspend fun updateUserRole(teamId: String, id: String, role: Int, absent: User?) = withContext(Dispatchers.IO) {
        val ref = database.child("users").child(teamId).child(id)
        // Jamais de nœud sans `id` : il serait illisible.
        val snapshot = ref.read()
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

    override suspend fun updateUserIdentity(teamId: String, id: String, name: String, discordId: String): Boolean {
        signInAnonymously()
        return database.child("users").child(teamId).child(id).updateChildren(mapOf("name" to name, "discordId" to discordId)).awaitWrite()
    }

    override suspend fun updatePlayerCurrentWar(teamId: String, player: PlayerEntity, currentWar: String) = withContext(Dispatchers.IO) {
        val ref = database.child(if (player.isAlly) "newAllies" else "users").child(teamId).child(player.id)
        val user = User(id = player.id, currentWar = currentWar, role = player.role, discordId = player.discordId, name = player.name)
        // Lecture en échec (hors ligne) : aucune écriture différée.
        val snapshot = ref.read() ?: return@withContext false
        when {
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
        }.also { written ->
            // Engagement émis mais non confirmé, peut-être en file RTDB : annulé à sa suite.
            if (!written && currentWar.isNotEmpty()) releaseCurrentWar(teamId, player.id, player.isAlly)
        }
    }

    override suspend fun releaseCurrentWar(teamId: String, playerId: String, isAlly: Boolean) {
        signInAnonymously()
        // Compromis : sans relecture, un joueur absent de RTDB reçoit un nœud {currentWar:""}.
        database.child(if (isAlly) "newAllies" else "users").child(teamId).child(playerId)
            .updateChildren(mapOf("currentWar" to ""))
    }

    override suspend fun deleteUser(teamId: String, id: String): Boolean {
        signInAnonymously()
        return database.child("users").child(teamId).child(id).removeValue().awaitWrite()
    }

    override suspend fun writeWar(war: War) {
        signInAnonymously()
        val warId = war.id.toString()
        // Sous le roster hôte de la war, pas celui du compte (il peut avoir changé).
        database.child("wars").child(war.teamHost).child(warId).setValue(war)
            // Reçue par le serveur, comme la fin de war émise avant (file ordonnée) : rien à rejouer.
            .addOnSuccessListener { CoroutineScope(Dispatchers.IO).launch { dataStoreRepository.removePendingWars(setOf(warId)) } }
    }

    // Écriture attendue sous un nœud hôte donné : rejeu d'une fin de war restée à envoyer.
    override suspend fun writeWar(teamId: String, war: War): Boolean {
        signInAnonymously()
        return database.child("wars").child(teamId).child(war.id.toString()).setValue(war).awaitWrite()
    }

    override suspend fun replaceWarTeamIds(teamId: String, warId: String, replacements: Map<String, String>): Boolean = withContext(Dispatchers.IO) {
        val ref = database.child("wars").child(teamId).child(warId)
        // Chemins tirés du nœud brut : les éléments illisibles sont laissés tels quels.
        val snapshot = ref.read()?.takeIf { it.exists() } ?: return@withContext false
        val teamIds = snapshot.child("teamOpponent").children.map { "teamOpponent/${it.key}" to it.value } +
                listOf("penalties", "scores").flatMap { list ->
                    snapshot.child(list).children.map { "$list/${it.key}/teamId" to it.child("teamId").value }
                }
        val updates = teamIds.mapNotNull { (path, id) -> replacements[id?.toString()]?.let { path to it } }.toMap()
        updates.isEmpty() || ref.updateChildren(updates).awaitWrite()
    }

    override suspend fun writeWarTournament(teamId: String, warId: String, tournamentId: String): Boolean {
        signInAnonymously()
        return database.child("wars").child(teamId).child(warId).child("tournamentId").setValue(tournamentId).awaitWrite()
    }

    // Suppression manuelle (Debug) d'une war historique irrécupérable (adversaire introuvable).
    override suspend fun deleteWar(teamId: String, warId: String): Boolean {
        signInAnonymously()
        return database.child("wars").child(teamId).child(warId).removeValue().awaitWrite()
    }

    override suspend fun getCurrentWar(teamId: String): War? = withContext(Dispatchers.IO) {
        database.child("currentWars").child(teamId).read()?.toWar()
    }

    override suspend fun hasCurrentWar(teamId: String): Boolean? = withContext(Dispatchers.IO) {
        database.child("currentWars").child(teamId).read()?.exists()
    }

    override suspend fun writeCurrentWar(war: War) {
        // Estampille le créateur (id MKCentral) au premier écrit ; on préserve
        // un playerHostId déjà présent (mises à jour de courses successives).
        val warToWrite = when (war.playerHostId) {
            0L -> war.copy(playerHostId = dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L)
            else -> war
        }
        signInAnonymously()
        database.child("currentWars").child(war.teamHost).setValue(warToWrite)
            .addOnSuccessListener { CoroutineScope(Dispatchers.IO).launch { dataStoreRepository.confirmCurrentWar(warToWrite) } }
    }

    override suspend fun deleteCurrentWar(teamId: String) {
        signInAnonymously()
        database.child("currentWars").child(teamId).removeValue()
    }

    /**
     * Sans copie locale, la restaure pour le seul créateur. Avec une copie, celle de RTDB la remplace
     * ou l'efface : la war a pu avancer ou finir sur un autre appareil. Une écriture locale non
     * confirmée (hors ligne) est gardée.
     */
    override suspend fun syncLocalWar(teamId: String, war: War?) {
        val local = dataStoreRepository.war.firstOrNull()
        if (local == null) {
            val playerId = dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: 0L
            if (war != null && playerId != 0L && war.playerHostId == playerId)
                dataStoreRepository.setCurrentWar(war, fromRemote = true)
            return
        }
        // War locale d'un autre roster que celui écouté : rien à en déduire.
        if (local.teamHost != teamId) return
        val unsent = dataStoreRepository.hasUnsentCurrentWar()
        when {
            war == null -> if (!unsent) dataStoreRepository.deleteCurrentWar()
            !unsent -> dataStoreRepository.setCurrentWar(war, fromRemote = true)
            // Une autre war sur le serveur : l'écriture en attente est périmée.
            war.id != local.id -> {
                dataStoreRepository.deleteCurrentWar()
                dataStoreRepository.setCurrentWar(war, fromRemote = true)
            }
        }
    }

    override suspend fun writeAlly(teamId: String, user: User): Boolean {
        signInAnonymously()
        return database.child("newAllies").child(teamId).child(user.id).setValue(user).awaitWrite()
    }

    override suspend fun deleteAlly(teamId: String, ally: String): Boolean {
        signInAnonymously()
        return database.child("newAllies").child(teamId).child(ally).removeValue().awaitWrite()
    }

    override suspend fun writeTags(tags: List<Tag>): Boolean? {
        signInAnonymously()
        return withTimeoutOrNull(FIREBASE_TIMEOUT_MS) { database.child("tags").setValue(tags).awaitResult().isSuccess }
    }
}
