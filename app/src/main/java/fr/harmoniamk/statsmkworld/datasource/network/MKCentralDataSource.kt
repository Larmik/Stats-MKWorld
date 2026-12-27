package fr.harmoniamk.statsmkworld.datasource.network

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.api.MKCentralApi
import fr.harmoniamk.statsmkworld.api.RetrofitUtils
import fr.harmoniamk.statsmkworld.model.network.NetworkResponse
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayerResponse
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamResponse
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTournament
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTournamentList
import javax.inject.Inject
import javax.inject.Singleton

interface MKCentralDataSourceInterface {
    suspend fun findPlayer(discordId: String): NetworkResponse<MKCPlayerResponse>
    suspend fun getPlayer(playerId: String): NetworkResponse<MKCPlayer>
    suspend fun getTeam(teamId: String): NetworkResponse<MKCTeam>
    suspend fun getTeams(page: Int): NetworkResponse<MKCTeamResponse>
    suspend fun searchPlayers(page: Int, term: String): NetworkResponse<MKCPlayerResponse>
    /** `null` si la première page échoue (réseau), pour distinguer erreur et « aucun résultat ». */
    suspend fun searchAllPlayers(term: String): List<MKCPlayer>?
    suspend fun getTournaments(seriesId: Int?, name: String?): NetworkResponse<MKCTournamentList>
    suspend fun getTournament(tournamentId: Int): NetworkResponse<MKCTournament>
}

@Module
@InstallIn(SingletonComponent::class)
interface MKCentralDataSourceModule {
    @Binds
    @Singleton
    fun bind(impl: MKCentralDataSource): MKCentralDataSourceInterface
}

class MKCentralDataSource @Inject constructor() : MKCentralDataSourceInterface {

    override suspend fun findPlayer(discordId: String): NetworkResponse<MKCPlayerResponse> =  RetrofitUtils.createRetrofit(
        MKCentralApi::class.java,
        MKCentralApi.BASE_URL,
        timeout = 5
    ).findPlayer(discordId)

    override suspend fun getPlayer(playerId: String): NetworkResponse<MKCPlayer>  = RetrofitUtils.createRetrofit(
        MKCentralApi::class.java,
        MKCentralApi.BASE_URL,
        timeout = 5
    ).getPlayer(playerId)

    override suspend fun getTeam(teamId: String): NetworkResponse<MKCTeam> = RetrofitUtils.createRetrofit(
        MKCentralApi::class.java,
        MKCentralApi.BASE_URL,
        timeout = 60
    ).getTeam(teamId)

    override suspend fun getTeams(page: Int): NetworkResponse<MKCTeamResponse>   = RetrofitUtils.createRetrofit(
        MKCentralApi::class.java,
        MKCentralApi.BASE_URL,
        timeout = 60
    ).getTeams(page)

    override suspend fun searchPlayers(page: Int, term: String): NetworkResponse<MKCPlayerResponse> = RetrofitUtils.createRetrofit(
        MKCentralApi::class.java,
        MKCentralApi.BASE_URL,
        timeout = 60
    ).searchPlayers(page, term)

    // Pages parcourues en séquence (pas de parallélisme vers MKCentral), plafonnées : la recherche
    // « detailed » est lente par page. shortcut: 2 pages max, affiner le terme au-delà.
    override suspend fun searchAllPlayers(term: String): List<MKCPlayer>? {
        val players = mutableListOf<MKCPlayer>()
        var page = 1
        do {
            val response = searchPlayers(page, term).successResponse
            if (response == null && page == 1) return null
            players.addAll(response?.playerList.orEmpty())
            val pageCount = response?.pageCount ?: 0
        } while (page++ < minOf(pageCount, 2)) // 2 pages max
        // Un joueur répété d'une page à l'autre ferait planter les clés de la grille.
        return players.distinctBy { it.id }
    }

    override suspend fun getTournaments(seriesId: Int?, name: String?): NetworkResponse<MKCTournamentList> = RetrofitUtils.createRetrofit(
        MKCentralApi::class.java,
        MKCentralApi.BASE_URL,
        timeout = 60
    ).getTournaments(seriesId, name)

    override suspend fun getTournament(tournamentId: Int): NetworkResponse<MKCTournament> = RetrofitUtils.createRetrofit(
        MKCentralApi::class.java,
        MKCentralApi.BASE_URL,
        timeout = 60
    ).getTournament(tournamentId)
}
