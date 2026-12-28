package fr.harmoniamk.statsmkworld.usecase

import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.WorkerRepositoryInterface
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import java.util.Date

/** Date de synchro d'une session ouverte sans synchro complète : non nulle (session valide), jamais affichée. */
const val NEVER_FULLY_SYNCED = 1L

/** Ouverture de session (rôle + écriture sous `users/`), partagée par le login réel et Debug. */
interface LoginUseCaseInterface {
    /**
     * Ouvre la session de [player] avec [discordId] ; renvoie l'id d'équipe synchronisé, `null` si la synchro (échec partiel
     * toléré) ou l'écriture du membre échoue, vide si le joueur n'a pas de roster mkworld (rien à synchroniser, session ouverte).
     */
    suspend fun login(player: MKCPlayer, discordId: String, callback: SyncProgressCallback? = null): String?

    /** Debug : [login] d'un autre joueur sous [restoreOnFailure]. */
    suspend fun loginOrRestore(player: MKCPlayer, discordId: String, callback: SyncProgressCallback? = null): String?

    /** Debug : si [sync] renvoie `null`, rétablit joueur et équipe précédents puis relance leur synchro. */
    suspend fun restoreOnFailure(sync: suspend () -> String?): String?
}

@Module
@InstallIn(SingletonComponent::class)
interface LoginUseCaseModule {
    @Binds
    @Singleton
    fun bindLoginUseCase(impl: LoginUseCase): LoginUseCaseInterface
}

class LoginUseCase @Inject constructor(
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val fetchUseCase: FetchUseCaseInterface,
    private val workerRepository: WorkerRepositoryInterface
) : LoginUseCaseInterface {

    override suspend fun loginOrRestore(player: MKCPlayer, discordId: String, callback: SyncProgressCallback?): String? =
        restoreOnFailure { login(player, discordId, callback) }

    override suspend fun restoreOnFailure(sync: suspend () -> String?): String? {
        val previousPlayer = dataStoreRepository.mkcPlayer.firstOrNull()
        val previousTeam = dataStoreRepository.mkcTeam.firstOrNull()
        val teamId = sync()
        if (teamId == null) {
            previousPlayer?.let { dataStoreRepository.setMKCPlayer(it) } ?: dataStoreRepository.clearPlayer()
            previousTeam?.let { dataStoreRepository.setMKCTeam(it) } ?: dataStoreRepository.clearTeam()
            // Room peut déjà contenir les données de l'autre identité.
            workerRepository.launchUpdateDataNow()
        }
        return teamId
    }

    override suspend fun login(player: MKCPlayer, discordId: String, callback: SyncProgressCallback?): String? {
        // Connexion anonyme Firebase (accès RTDB) à chaque login (UID non stable après
        // réinstallation). Échec réseau toléré : log Crashlytics, on poursuit.
        if (!firebaseRepository.signInAnonymously())
            FirebaseCrashlytics.getInstance().log("signInAnonymously failed")

        //Set player dans datastore puis écriture sur Firebase (si non existant)
        dataStoreRepository.setMKCPlayer(player)
        // Sans roster mkworld : pas d'équipe à synchroniser, la session est complète en l'état
        if (player.mkWorldRoster() == null) {
            dataStoreRepository.setLastUpdate(Date().time)
            return ""
        }
        val user = User(player.id.toString(), discordId = discordId, name = player.name)

        val previousUpdate = dataStoreRepository.lastUpdate.firstOrNull() ?: 0L

        // Fetch unifié (chaîne complète : joueur, équipe, alliés, adversaires, wars multi-roster)
        val syncedTeamId = fetchUseCase.fetchData(player.id.toString(), callback, allowPartial = true)

        val team = dataStoreRepository.mkcTeam.firstOrNull()
        val rosterPlayer = team?.mkWorldRosters()?.flatMap { it.players }?.singleOrNull { it.playerId == user.id }

        // La ligne Room vient de la synchro.
        if (team != null && rosterPlayer != null &&
            !firebaseRepository.upsertUser(team.id.toString(), user, rosterPlayer.leader || rosterPlayer.manager)
        ) {
            // La synchro a pu dater la session : sans membre écrit, elle ne doit pas passer pour ouverte.
            dataStoreRepository.setLastUpdate(previousUpdate)
            return null
        }

        if (syncedTeamId != null && dataStoreRepository.lastUpdate.firstOrNull() == 0L)
            dataStoreRepository.setLastUpdate(NEVER_FULLY_SYNCED)

        return syncedTeamId
    }
}
