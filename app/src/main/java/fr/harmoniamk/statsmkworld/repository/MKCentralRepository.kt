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
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamResponse
import javax.inject.Inject
import javax.inject.Singleton

/** Point d'accès unique à MKCentral pour les ViewModels et la synchro (borne les appels, throttle côté serveur). */
interface MKCentralRepositoryInterface {
    suspend fun findPlayer(discordId: String): NetworkResponse<MKCPlayerResponse>
    suspend fun getPlayer(playerId: String): NetworkResponse<MKCPlayer>
    suspend fun getTeam(teamId: String): NetworkResponse<MKCTeam>
    suspend fun getTeams(page: Int): NetworkResponse<MKCTeamResponse>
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
    override suspend fun getTeams(page: Int) = mkCentralDataSource.getTeams(page)

    // Pages parcourues en séquence (pas de parallélisme vers MKCentral), plafonnées : la recherche
    // « detailed » est lente par page. shortcut: 2 pages max, affiner le terme au-delà.
    override suspend fun searchAllPlayers(term: String): List<MKCPlayer>? {
        val players = mutableListOf<MKCPlayer>()
        var page = 1
        do {
            val response = mkCentralDataSource.searchPlayers(page, term).successResponse
            if (response == null && page == 1) return null
            players.addAll(response?.playerList.orEmpty())
            val pageCount = response?.pageCount ?: 0
        } while (page++ < minOf(pageCount, 2)) // 2 pages max
        // Un joueur répété d'une page à l'autre ferait planter les clés de la grille.
        return players.distinctBy { it.id }
    }

    // Séquentiel : une rafale parallèle se fait throttler par MKCentral.
    override suspend fun getAvatars(playerIds: List<String>): Map<String, String?> =
        playerIds.distinct().associateWith { id ->
            mkCentralDataSource.getPlayer(id).successResponse?.userSettings?.avatar
        }
}
