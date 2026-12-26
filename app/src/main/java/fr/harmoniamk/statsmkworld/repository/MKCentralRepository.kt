package fr.harmoniamk.statsmkworld.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.datasource.network.MKCentralDataSourceInterface
import fr.harmoniamk.statsmkworld.model.network.NetworkResponse
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayerResponse
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import javax.inject.Inject
import javax.inject.Singleton

/** Point d'accès unique à MKCentral pour les ViewModels (borne les appels, throttle côté serveur). */
interface MKCentralRepositoryInterface {
    suspend fun findPlayer(discordId: String): NetworkResponse<MKCPlayerResponse>
    suspend fun getPlayer(playerId: String): NetworkResponse<MKCPlayer>
    suspend fun getTeam(teamId: String): NetworkResponse<MKCTeam>
    /** `null` si la première page échoue (réseau), pour distinguer erreur et « aucun résultat ». */
    suspend fun searchAllPlayers(term: String): List<MKCPlayer>?
    /** Chemin d'avatar MKCentral (relatif, `null` si absent ou échec) par id de joueur, appels en séquence. */
    suspend fun getAvatars(playerIds: List<String>): Map<String, String?>
}

@Module
@InstallIn(SingletonComponent::class)
interface MKCentralRepositoryModule {
    @Binds
    @Singleton
    fun bind(impl: MKCentralRepository): MKCentralRepositoryInterface
}

class MKCentralRepository @Inject constructor(
    private val mkCentralDataSource: MKCentralDataSourceInterface
) : MKCentralRepositoryInterface {

    override suspend fun findPlayer(discordId: String) = mkCentralDataSource.findPlayer(discordId)
    override suspend fun getPlayer(playerId: String) = mkCentralDataSource.getPlayer(playerId)
    override suspend fun getTeam(teamId: String) = mkCentralDataSource.getTeam(teamId)
    override suspend fun searchAllPlayers(term: String) = mkCentralDataSource.searchAllPlayers(term)

    // Séquentiel : une rafale parallèle se fait throttler par MKCentral (cf. data-network).
    override suspend fun getAvatars(playerIds: List<String>): Map<String, String?> =
        playerIds.distinct().associateWith { id ->
            mkCentralDataSource.getPlayer(id).successResponse?.userSettings?.avatar
        }
}
