package fr.harmoniamk.statsmkworld.usecase

import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.flow.firstOrNull
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters

/** Ouverture de session (rôle + écriture sous `users/`), partagée par le login réel et Debug. */
interface LoginUseCaseInterface {
    /**
     * Ouvre la session de [player] avec [discordId] ; renvoie l'id d'équipe synchronisé, `null` si la synchro échoue.
     */
    suspend fun login(player: MKCPlayer, discordId: String, callback: SyncProgressCallback? = null): String?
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
    private val databaseRepository: DatabaseRepositoryInterface,
    private val fetchUseCase: FetchUseCaseInterface
) : LoginUseCaseInterface {

    override suspend fun login(player: MKCPlayer, discordId: String, callback: SyncProgressCallback?): String? {
        // Connexion anonyme Firebase (accès RTDB) à chaque login (UID non stable après
        // réinstallation). Échec réseau toléré : log Crashlytics, on poursuit.
        if (!firebaseRepository.signInAnonymously())
            FirebaseCrashlytics.getInstance().log("signInAnonymously failed")

        //Set player dans datastore puis écriture sur Firebase (si non existant)
        dataStoreRepository.setMKCPlayer(player)
        val user = User(player.id.toString(), discordId = discordId, name = player.name)

        // Fetch unifié (chaîne complète : joueur, équipe, alliés, adversaires, wars multi-roster)
        val syncedTeamId = fetchUseCase.fetchData(player.id.toString(), callback)

        val team = dataStoreRepository.mkcTeam.firstOrNull()
        val rosters = team?.mkWorldRosters()
        val rosterPlayer = rosters?.flatMap { it.players }?.singleOrNull { it.playerId == user.id }

        // Joueur sans roster mkworld : rien n'est écrit sous users/.
        if (team != null && rosterPlayer != null) {
            firebaseRepository.upsertUser(team.id.toString(), user, rosterPlayer.leader || rosterPlayer.manager)
            databaseRepository.writePlayer(PlayerEntity(
                player = rosterPlayer,
                rosterId = rosters.orEmpty().singleOrNull { it.players.map { it.playerId }.contains(rosterPlayer.playerId) }?.id?.toString().orEmpty()
            ))
        }

        dataStoreRepository.setLastUpdate(Date().time)
        return syncedTeamId
    }
}
