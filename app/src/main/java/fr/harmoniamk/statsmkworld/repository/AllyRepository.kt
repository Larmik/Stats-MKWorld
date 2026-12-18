package fr.harmoniamk.statsmkworld.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

/** Ajout d'un allié : RTDB `newAllies` puis Room (sinon la synchro des alliés effacerait l'allié local). */
interface AllyRepositoryInterface {
    /** `true` si l'allié est écrit en RTDB et en Room ; `false` sans équipe ou si l'écriture RTDB échoue (Room inchangé). */
    suspend fun addAlly(player: MKCPlayer): Boolean
}

@FlowPreview
@ExperimentalCoroutinesApi
@Module
@InstallIn(SingletonComponent::class)
interface AllyRepositoryModule {
    @Binds
    @Singleton
    fun bindRepository(impl: AllyRepository): AllyRepositoryInterface
}

@FlowPreview
@ExperimentalCoroutinesApi
class AllyRepository @Inject constructor(
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface
) : AllyRepositoryInterface {

    override suspend fun addAlly(player: MKCPlayer): Boolean =
        dataStoreRepository.mkcTeam.firstOrNull()?.let { team ->
            firebaseRepository.writeAlly(team.id.toString(), User(player)).also { written ->
                if (written) databaseRepository.addAlly(PlayerEntity(player = player, isAlly = true))
            }
        } ?: false
}
