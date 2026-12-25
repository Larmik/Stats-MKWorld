package fr.harmoniamk.statsmkworld.usecase

import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.datasource.network.MKCentralDataSourceInterface
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.Tag
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamList
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.zip
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.CoroutineContext

/** Point d'entrée unique pour la chaîne de synchro complète (4 copies divergentes fusionnées). */
interface FetchUseCaseInterface {
    suspend fun fetchData(
        playerId: String,
        callback: SyncProgressCallback? = null
    ): String?
    suspend fun fetchPlayer(playerId: String): MKCPlayer?
    suspend fun fetchTeam(teamId: String): MKCTeam?
    suspend fun fetchAllies(teamId: String)
    suspend fun fetchTeams(): String
    suspend fun fetchWars(rosterIds: List<String>)
    suspend fun fetchTags()

    /**
     * Rétablit en Room l'engagement (`currentWar`) des joueurs de la [war] en cours d'après RTDB et
     * ajoute (comme alliés) les joueurs référencés par ses courses mais absents de Room.
     */
    suspend fun restoreCurrentWarPlayers(war: War)
    fun manageTransferts(): Flow<Unit>
    fun migrateOpponentsToRoster(): Flow<Unit>
}

@FlowPreview
@ExperimentalCoroutinesApi
@Module
@InstallIn(SingletonComponent::class)
interface FetchUseCaseModule {
    @Binds
    @Singleton
    fun bindRepository(impl: FetchUseCase): FetchUseCaseInterface
}

@FlowPreview
@ExperimentalCoroutinesApi
class FetchUseCase @Inject constructor(
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val mkCentralDataSource: MKCentralDataSourceInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface
) : FetchUseCaseInterface, CoroutineScope {

    private companion object {
        const val SYNC_TIMEOUT_MS = 25_000L
    }

    override suspend fun fetchData(
        playerId: String,
        callback: SyncProgressCallback?
    ): String? {
        var current = SyncStep.FETCH_PLAYER
        return try {
            withTimeout(SYNC_TIMEOUT_MS) { syncAll(playerId, callback) { current = it } }
        } catch (e: TimeoutCancellationException) {
            // Données locales conservées : chaque purge + réécriture Room est non annulable, faite après lecture complète.
            callback?.onError(current)
            null
        }
    }

    private suspend fun syncAll(
        playerId: String,
        callback: SyncProgressCallback?,
        onCurrent: (SyncStep) -> Unit
    ): String? {
        fun step(s: SyncStep) { onCurrent(s); callback?.onStep(s) }

        // 1. Joueur
        step(SyncStep.FETCH_PLAYER)
        val player = fetchPlayer(playerId)
        if (player == null) {
            callback?.onError(SyncStep.FETCH_PLAYER)
            return null
        }

        // 2. Équipe (via le roster mkworld du joueur)
        step(SyncStep.FETCH_TEAM)
        val roster = player.rosters?.firstOrNull { it.game == "mkworld" }
        if (roster == null) {
            callback?.onError(SyncStep.FETCH_TEAM)
            return null
        }
        val team = fetchTeam(roster.teamID.toString())
        if (team == null) {
            callback?.onError(SyncStep.FETCH_TEAM)
            return null
        }

        // 3. Alliés (purge locale seulement si la lecture a réussi)
        step(SyncStep.FETCH_ALLIES)
        fetchAllies(team.id.toString())

        // 4. Équipes adverses (liste complète MKCentral)
        step(SyncStep.FETCH_TEAMS)
        fetchTeams()

        // 5. Wars de tous les rosters mkworld de l'équipe
        step(SyncStep.FETCH_WARS)
        fetchWars(team.rosters.filter { it.game == "mkworld" }.map { it.id.toString() })

        // 6. Saisons (RTDB seasons/{teamId} → Room, attaché à l'ÉQUIPE)
        step(SyncStep.FETCH_SEASONS)
        seasonRepository.fetchSeasons(team.id.toString())

        // 6 bis. Joueurs de la war en cours (reconnexion)
        team.rosters.filter { it.game == "mkworld" }
            .firstNotNullOfOrNull { firebaseRepository.getCurrentWar(it.id.toString()) }
            ?.let { restoreCurrentWarPlayers(it) }

        // 7. Fin
        dataStoreRepository.setLastUpdate(Date().time)
        step(SyncStep.DONE)
        return team.id.toString()
    }

    override suspend fun fetchPlayer(playerId: String): MKCPlayer? {
        val player = mkCentralDataSource.getPlayer(playerId).successResponse
        player?.let {
            dataStoreRepository.setMKCPlayer(it)
        }
        return player
    }

    override suspend fun fetchTeam(teamId: String): MKCTeam? {
        val team = mkCentralDataSource.getTeam(teamId).successResponse
        team?.let {
            dataStoreRepository.setMKCTeam(it)
            // Une seule lecture RTDB (délai borné) plutôt qu'une par joueur : rôle et currentWar.
            val users = runCatching { firebaseRepository.getUsers(teamId) }.getOrDefault(emptyList()).associateBy { user -> user.id }
            // Avatar des membres (#50) : seul registry/players/{id} le porte (pas les endpoints
            // équipe) → résolu PAR membre, SÉQUENTIELLEMENT (une rafale parallèle se
            // fait throttler par MKCentral → successResponse=null sans exception). Chaque appel
            // tolérant aux échecs (runCatching → avatar null = initiales), tous traités pareil.
            val mkWorldRosters = it.rosters.filter { roster -> roster.game == "mkworld" }
            // Rôle calculé par joueur : leader/manager dans un seul de ses rosters suffit.
            val leaderIds = mkWorldRosters.flatMap { roster -> roster.players }.filter { player -> player.leader || player.manager }.map { player -> player.playerId }.toSet()
            val entities = mkWorldRosters.flatMap { roster ->
                roster.players.map { player ->
                    val user = users[player.playerId]
                    val avatar = runCatching {
                        mkCentralDataSource.getPlayer(player.playerId).successResponse
                            ?.userSettings?.avatar?.takeIf { avatar -> avatar.isNotEmpty() }
                    }.onFailure { error -> if (error is CancellationException) throw error }.getOrNull()
                    // Leader/manager MKCentral = Leader RTDB ; leader déchu → Membre ; sinon RTDB fait foi (Admin).
                    val role = when {
                        player.playerId in leaderIds -> Role.LEADER.firebaseValue
                        user?.role == Role.LEADER.firebaseValue -> Role.MEMBER.firebaseValue
                        else -> user?.role ?: Role.MEMBER.firebaseValue
                    }
                    if (user != null && user.role != role) firebaseRepository.updateUserRole(teamId, user.id, role)
                    PlayerEntity(player = player, role = role, currentWar = user?.currentWar.orEmpty(), discordId = user?.discordId.orEmpty(), rosterId = roster.id.toString(), avatar = avatar)
                }
            }
            // Purge + écriture non annulables : un timeout ne laisse jamais la table vide ou partielle.
            withContext(NonCancellable) {
                databaseRepository.clearPlayers()
                entities.forEach { entity -> databaseRepository.writePlayer(entity) }
            }
        }
        return team
    }

    override suspend fun restoreCurrentWarPlayers(war: War) {
        val teamId = dataStoreRepository.mkcTeam.firstOrNull()?.id?.toString() ?: return
        val warId = war.id.toString()
        val engaged = (firebaseRepository.getUsers(teamId) + firebaseRepository.getAllies(teamId).orEmpty())
            .filter { it.currentWar == warId }
            .map { it.id }
        val localIds = databaseRepository.getPlayers().firstOrNull().orEmpty().map { it.id }.toSet()
        engaged.filter { it in localIds }.forEach { databaseRepository.updateUser(it, warId) }
        // Joueur d'une course ou engagé, absent de Room : repli MKCentral.
        (war.tracks.flatMap { track -> track.positions.map { it.playerId } } + engaged).distinct()
            .filter { it !in localIds }
            .forEach { id ->
                // Hors ligne : le repli MKCentral lève, on l'ignore.
                runCatching { mkCentralDataSource.getPlayer(id).successResponse }.getOrNull()?.let {
                    databaseRepository.addAlly(PlayerEntity(player = it, isAlly = true))
                    if (id in engaged) databaseRepository.updateUser(id, warId)
                }
            }
    }

    override suspend fun fetchAllies(teamId: String) {
        // Lecture en échec : le cache local reste intact.
        val allies = firebaseRepository.getAllies(teamId) ?: return
        val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
        val playerIds = players.map { it.id }.toSet()

        // Purge locale des alliés obsolètes (plus présents dans Firebase)
        databaseRepository.getPlayers().firstOrNull()?.filter { it.isAlly }?.forEach { ally ->
            if (ally.id !in allies.map { it.id }) {
                databaseRepository.deletePlayer(ally.id)
            }
        }

        allies.forEach { ally ->
            if (playerIds.contains(ally.id)) {
                // Déjà en base comme joueur principal → migrer vers roster
                databaseRepository.getPlayer(ally.id).firstOrNull()?.let { player ->
                    firebaseRepository.deleteAlly(teamId, ally.id)
                    databaseRepository.updateUserRoster(ally.id, player.rosterId)
                }
            } else {
                // Nouvel allié : récupérer depuis MKCentral et ajouter
                mkCentralDataSource.getPlayer(ally.id).successResponse?.let {
                    databaseRepository.addAlly(PlayerEntity(player = it, isAlly = true))
                }
            }
        }
    }

    override suspend fun fetchTeams(): String {
        // Domaine exclusivement mkworld : on ne récupère/stocke QUE des équipes mkworld.
        val teams = mutableListOf<TeamEntity>()
        var teamPage = 1
        val firstResponse = getTeams(teamPage)
        // TeamEntity(MKCTeam) porte aussi ses rosters {id, nom, tag} (déjà dans la réponse liste).
        teams.addAll(firstResponse.second?.map { TeamEntity(it) }.orEmpty())
        while (teamPage < (firstResponse.first ?: 1)) {
            teamPage++
            val teamsToAdd = getTeams(teamPage)
            teams.addAll(teamsToAdd.second?.map { TeamEntity(it) }.orEmpty())
        }
        // Purge + réécriture : le cache reflète EXACTEMENT la récupération courante (flushe les
        // reliquats périmés → doublons de registre). GARDE-FOU anti-wipe : on ne purge que si la
        // page 1 est revenue non nulle (sinon rien, pour ne pas effacer sur erreur réseau).
        firstResponse.second?.let {
            withContext(NonCancellable) {
                databaseRepository.clearTeams()
                // Pas d'équipe sans roster mkworld (non résoluble à la granularité roster).
                databaseRepository.writeTeams(teams.filter { it.rosters.isNotEmpty() })
                // « 6v6 Squad » (wars amicales sans adversaire MKCentral) conservée hors filtre roster.
                databaseRepository.writeTeams(listOf(
                    TeamEntity(
                        name = "6v6 Squad",
                        tag = "SQ",
                        // Id fixe de « 6v6 Squad » : porté par les wars amicales, un seul site : pas de constante.
                        id = "123456789",
                        color = null,
                        logo = null
                    )
                ))
            }
        }
        return dataStoreRepository.mkcTeam.firstOrNull()?.id?.toString().orEmpty()
    }

    override suspend fun fetchWars(rosterIds: List<String>) {
        if (rosterIds.isEmpty()) return
        // Tous les rosters sont lus avant la purge : un échec laisse le cache intact.
        val wars = rosterIds.flatMap { firebaseRepository.getWars(it) ?: return }
        withContext(NonCancellable) {
            databaseRepository.clearWars()
            databaseRepository.writeWars(wars.map { WarEntity(it) })
        }
    }

    // tags/ (lu par l'overlay WarOverlay, #164) résout un rosterId de war vers le tag du roster :
    // une entrée par roster, jamais par équipe (ids distincts). Seule « 6v6 Squad », persistée
    // sans roster, garde son id d'équipe (c'est l'id porté par ses wars).
    override suspend fun fetchTags() {
        val tags = databaseRepository.getTeams().firstOrNull()?.flatMap { team ->
            when (team.rosters.isEmpty()) {
                true -> listOf(Tag(tag = team.tag, teamId = team.id))
                else -> team.rosters.map { roster -> Tag(tag = roster.tag, teamId = roster.id) }
            }
        }
        // Cache vide (jamais synchronisé) : ne pas effacer tags/.
        tags?.takeIf { it.isNotEmpty() }?.let { firebaseRepository.writeTags(it) }
    }

    override fun manageTransferts() = dataStoreRepository.mkcTeam
        .map { mkCentralDataSource.getTeam(it.id.toString()).successResponse }
        .zip(databaseRepository.getPlayers()) { team, players ->
            // Un joueur de n'importe quel roster mkworld n'est jamais traité comme parti.
            val memberIds = team?.mkWorldRosters()?.flatMap { it.players }?.map { it.playerId }?.toSet()?.takeIf { it.isNotEmpty() }
            if (team != null && memberIds != null) players.forEach { player ->
                if (player.id !in memberIds) {
                    mkCentralDataSource.getPlayer(player.id).successResponse?.let { mkcPlayer ->
                        val fbUser = firebaseRepository.getUser(team.id.toString(), player.id)
                        fbUser?.let {
                            mkcPlayer.rosters?.firstOrNull { it.game == "mkworld" }?.teamID?.toString()?.let { newTeamId ->
                                firebaseRepository.writeUser(newTeamId, it)
                            }
                            firebaseRepository.writeAlly(team.id.toString(), it)
                            databaseRepository.updateUserRoster(it.id, rosterId = ALLY_ROSTER_ID)
                            firebaseRepository.deleteUser(team.id.toString(), it.id)
                        }
                    }
                } else {
                    mkCentralDataSource.getPlayer(player.id).successResponse?.let { mkcPlayer ->
                        // Rôle conservé : écriture `role = 0` seulement pour un allié promu ou absent de users/.
                        if (player.isAlly || firebaseRepository.getUser(team.id.toString(), player.id) == null) {
                            val fbUser = User(mkcPlayer)
                            firebaseRepository.writeUser(team.id.toString(), fbUser)
                            firebaseRepository.deleteAlly(team.id.toString(), fbUser.id)
                        }
                        team.mkWorldRosters().firstOrNull { roster -> roster.players.any { it.playerId == player.id } }?.id?.toString()?.let { rosterId ->
                            databaseRepository.updateUserRoster(mkcPlayer.id.toString(), rosterId = rosterId)
                        }
                    }
                }
            }
        }


    // Migration idempotente teamId → rosterId des adversaires des wars historiques
    // (wars/{host}/{warId} ; currentWars exclu). Pour chaque id de War.teamOpponent :
    //  - teamId d'une équipe MONO-roster mkworld → remplacé par ce rosterId ;
    //  - équipe multi-rosters (roster joué inconnu) ou rosterId déjà → laissé tel quel.
    // Garde-fou : remplacement seulement si le rosterId cible se résout (getTeam != null) —
    // sinon le nom/logo disparaîtrait à l'affichage. War réécrite uniquement si teamOpponent
    // change réellement (idempotent).
    override fun migrateOpponentsToRoster() = dataStoreRepository.mkcTeam
        .map { it.rosters.filter { roster -> roster.game == "mkworld" }.map { roster -> roster.id.toString() } }
        .zip(databaseRepository.getTeams()) { hostRosterIds, teams ->
            // teamId → rosterId pour les équipes mono-roster dont le rosterId cible se résout.
            val monoRosterMap = teams
                .filter { it.rosters.size == 1 }
                .mapNotNull { team ->
                    val rosterId = team.rosters.first().id
                    when (databaseRepository.getTeam(rosterId)) {
                        null -> null
                        else -> team.id to rosterId
                    }
                }
                .toMap()
            hostRosterIds.forEach { hostId ->
                firebaseRepository.getWars(hostId).orEmpty().forEach { war ->
                    val migrated = war.teamOpponent.map { opponentId ->
                        monoRosterMap[opponentId] ?: opponentId
                    }
                    if (migrated != war.teamOpponent)
                        firebaseRepository.writeWar(hostId, war.copy(teamOpponent = migrated))
                }
            }
        }


    private suspend fun getTeams(page: Int): Pair<Int?, MKCTeamList?> {
        val teams = mkCentralDataSource.getTeams(page).successResponse
        return Pair(teams?.pageCount, teams?.teamList)
    }

    override val coroutineContext: CoroutineContext
        get() = Dispatchers.IO

}