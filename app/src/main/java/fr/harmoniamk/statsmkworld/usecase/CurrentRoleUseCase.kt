package fr.harmoniamk.statsmkworld.usecase

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

/** Lecture unique du rôle Firebase de l'utilisateur courant dans son équipe. */
interface CurrentRoleUseCaseInterface {
    /** Rôle courant ; [Role.MEMBER] si joueur ou équipe absent. */
    suspend fun currentRole(): Role

    /** Comme [currentRole], mais `null` si le rôle est illisible (lecture RTDB en échec). */
    suspend fun currentRoleOrNull(): Role?
}

@Module
@InstallIn(SingletonComponent::class)
interface CurrentRoleUseCaseModule {
    @Binds
    @Singleton
    fun bindCurrentRoleUseCase(impl: CurrentRoleUseCase): CurrentRoleUseCaseInterface
}

class CurrentRoleUseCase @Inject constructor(
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface
) : CurrentRoleUseCaseInterface {

    override suspend fun currentRole(): Role = currentRoleOrNull() ?: Role.MEMBER

    override suspend fun currentRoleOrNull(): Role? {
        val teamId = dataStoreRepository.mkcTeam.firstOrNull()?.id ?: return Role.MEMBER
        val playerId = dataStoreRepository.mkcPlayer.firstOrNull()?.id ?: return Role.MEMBER
        return firebaseRepository.getRole(teamId.toString(), playerId.toString())?.let { Role.fromFirebase(it) }
    }
}
