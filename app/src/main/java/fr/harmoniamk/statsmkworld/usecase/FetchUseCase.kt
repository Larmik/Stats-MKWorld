package fr.harmoniamk.statsmkworld.usecase

import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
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
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamList
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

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

    /**
     * Rétablit en Room l'engagement (`currentWar`) des joueurs de la [war] en cours d'après RTDB et
     * ajoute (comme alliés) les joueurs référencés par ses courses mais absents de Room.
     */
    suspend fun restoreCurrentWarPlayers(war: War)
}

@Module
@InstallIn(SingletonComponent::class)
interface FetchUseCaseModule {
    @Binds
    @Singleton
    fun bindRepository(impl: FetchUseCase): FetchUseCaseInterface
}

class FetchUseCase @Inject constructor(
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val mkCentralDataSource: MKCentralDataSourceInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface
) : FetchUseCaseInterface {

    // Une seule synchro à la fois (worker, login, rafraîchissement).
    private val syncMutex = Mutex()

    override suspend fun fetchData(
        playerId: String,
        callback: SyncProgressCallback?
    ): String? {
        // Émis avant le verrou : le chargement s'affiche même si une autre synchro est en cours.
        callback?.onStep(SyncStep.FETCH_PLAYER)
        return syncMutex.withLock {
            var current = SyncStep.FETCH_PLAYER
            // Le délai ne court qu'une fois le verrou obtenu.
            try {
                withTimeout(25_000L) { syncAll(playerId, callback) { current = it } }
            } catch (e: TimeoutCancellationException) {
                // Données locales conservées : chaque purge + réécriture Room est non annulable, faite après lecture complète.
                callback?.onError(current)
                null
            }
        }
    }

    private suspend fun syncAll(
        playerId: String,
        callback: SyncProgressCallback?,
        onCurrent: (SyncStep) -> Unit
    ): String? {
        fun step(s: SyncStep) { onCurrent(s); callback?.onStep(s) }

        // 1. Joueur (étape déjà émise par fetchData)
        val player = fetchPlayer(playerId)
        if (player == null) {
            callback?.onError(SyncStep.FETCH_PLAYER)
            return null
        }

        // 2. Équipe (via le roster mkworld du joueur)
        step(SyncStep.FETCH_TEAM)
        val roster = player.mkWorldRoster()
        if (roster == null) {
            callback?.onError(SyncStep.FETCH_TEAM)
            return null
        }
        val team = fetchTeam(roster.teamID.toString())
        if (team == null) {
            callback?.onError(SyncStep.FETCH_TEAM)
            return null
        }

        // 3. Alliés (purge des alliés seulement si la lecture a réussi)
        step(SyncStep.FETCH_ALLIES)
        fetchAllies(team.id.toString())

        // 4. Équipes adverses (liste complète MKCentral)
        step(SyncStep.FETCH_TEAMS)
        fetchTeams()

        // 5. Wars de tous les rosters mkworld de l'équipe
        step(SyncStep.FETCH_WARS)
        fetchWars(team.mkWorldRosters().map { it.id.toString() })

        // 6. Saisons (RTDB seasons/{teamId} → Room, attaché à l'ÉQUIPE)
        step(SyncStep.FETCH_SEASONS)
        seasonRepository.fetchSeasons(team.id.toString())

        // 6 bis. Joueurs de la war en cours (reconnexion)
        team.mkWorldRosters()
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
            // Avatar des membres : seul registry/players/{id} le porte (pas les endpoints
            // équipe) → résolu PAR membre, SÉQUENTIELLEMENT (une rafale parallèle se
            // fait throttler par MKCentral → successResponse=null sans exception). Chaque appel
            // tolérant aux échecs (runCatching → avatar null = initiales), tous traités pareil.
            val mkWorldRosters = it.mkWorldRosters()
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
            // Les alliés sont conservés (gérés par fetchAllies). Non annulable : jamais de table partielle.
            withContext(NonCancellable) {
                val memberIds = entities.map { entity -> entity.id }.toSet()
                databaseRepository.getPlayers().firstOrNull().orEmpty()
                    .filter { player -> !player.isAlly && player.id !in memberIds }
                    .forEach { player -> databaseRepository.deletePlayer(player.id) }
                entities.forEach { entity -> databaseRepository.writePlayer(entity) }
            }
        }
        return team
    }

    override suspend fun restoreCurrentWarPlayers(war: War) {
        val teamId = dataStoreRepository.hostTeamId(war.teamHost) ?: return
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
        // Room lu avant RTDB : un allié ajouté entre les deux lectures n'est pas purgé.
        val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
        // Lecture en échec : le cache local reste intact.
        val allies = firebaseRepository.getAllies(teamId) ?: return
        val memberIds = players.filter { !it.isAlly }.map { it.id }.toSet()

        // Purge locale des alliés obsolètes (plus présents dans Firebase)
        players.filter { it.isAlly }.forEach { ally ->
            if (ally.id !in allies.map { it.id }) {
                databaseRepository.deletePlayer(ally.id)
            }
        }

        allies.forEach { ally ->
            if (ally.id in memberIds) {
                // Déjà en base comme joueur principal → migrer vers roster
                databaseRepository.getPlayer(ally.id).firstOrNull()?.let { player ->
                    firebaseRepository.deleteAlly(teamId, ally.id)
                    databaseRepository.updateUserRoster(ally.id, player.rosterId)
                }
            } else {
                // Allié nouveau ou à rafraîchir ; fiche MKCentral indisponible : ligne existante conservée.
                runCatching { mkCentralDataSource.getPlayer(ally.id).successResponse }
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()?.let {
                        databaseRepository.addAlly(PlayerEntity(player = it, isAlly = true).copy(currentWar = ally.currentWar.orEmpty()))
                    }
            }
        }
    }

    override suspend fun fetchTeams(): String {
        // Domaine exclusivement mkworld : on ne récupère/stocke QUE des équipes mkworld.
        val teams = mutableListOf<TeamEntity>()
        val firstResponse = getTeams(1)
        // TeamEntity(MKCTeam) porte aussi ses rosters {id, nom, tag} (déjà dans la réponse liste).
        teams.addAll(firstResponse.second?.map { TeamEntity(it) }.orEmpty())
        // Pages 2..N par lots bornés (anti-throttle MKCentral) ; une page en échec n'interrompt pas
        // les autres : ses équipes manquent (comme avant en séquentiel), sans bloquer la purge.
        (2..(firstResponse.first ?: 1)).chunked(3).forEach { batch ->
            coroutineScope {
                batch.map { page -> async { runCatching { getTeams(page) }.onFailure { if (it is CancellationException) throw it }.getOrNull() } }.awaitAll()
            }.forEach { page -> teams.addAll(page?.second?.map { TeamEntity(it) }.orEmpty()) }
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

    private suspend fun getTeams(page: Int): Pair<Int?, MKCTeamList?> {
        val teams = mkCentralDataSource.getTeams(page).successResponse
        return Pair(teams?.pageCount, teams?.teamList)
    }
}