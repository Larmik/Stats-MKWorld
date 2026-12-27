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
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/** Point d'entrée unique pour la chaîne de synchro complète (4 copies divergentes fusionnées). */
interface FetchUseCaseInterface {
    /**
     * Id de l'équipe synchronisée, `null` si une lecture a échoué. Avec [allowPartial] (connexion, sortie de matrice), l'échec
     * des alliés, équipes, wars ou saisons est toléré. Tout échec partiel laisse la date de synchro inchangée.
     */
    suspend fun fetchData(
        playerId: String,
        callback: SyncProgressCallback? = null,
        allowPartial: Boolean = false
    ): String?
    suspend fun fetchTeam(teamId: String): MKCTeam?
    /**
     * `false` si une lecture échoue (données locales non purgées), de même pour les deux suivantes,
     * ou si le délai expire avant la lecture d'un allié absent de Room.
     */
    suspend fun fetchAllies(teamId: String): Boolean
    suspend fun fetchTeams(): Boolean
    suspend fun fetchWars(rosterIds: List<String>): Boolean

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
        callback: SyncProgressCallback?,
        allowPartial: Boolean
    ): String? {
        // Émis avant le verrou : le chargement s'affiche même si une autre synchro est en cours.
        callback?.onStep(SyncStep.FETCH_PLAYER)
        return syncMutex.withLock {
            var current = SyncStep.FETCH_PLAYER
            // Le délai ne court qu'une fois le verrou obtenu.
            try {
                withTimeout(25_000L) { syncAll(playerId, callback, allowPartial) { current = it } }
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
        allowPartial: Boolean,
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

        // Une étape en échec n'arrête pas les suivantes ; la première est remontée à la fin, sauf échec toléré.
        var failed: SyncStep? = null

        // 3. Alliés (purge des alliés seulement si la lecture a réussi)
        step(SyncStep.FETCH_ALLIES)
        if (!fetchAllies(team.id.toString())) failed = SyncStep.FETCH_ALLIES

        // 4. Équipes adverses (liste complète MKCentral)
        step(SyncStep.FETCH_TEAMS)
        if (!fetchTeams()) failed = failed ?: SyncStep.FETCH_TEAMS

        // 5. Wars de tous les rosters mkworld de l'équipe
        step(SyncStep.FETCH_WARS)
        if (!fetchWars(team.mkWorldRosters().map { it.id.toString() })) failed = failed ?: SyncStep.FETCH_WARS

        // 6. Saisons (RTDB seasons/{teamId} → Room, attaché à l'ÉQUIPE)
        step(SyncStep.FETCH_SEASONS)
        if (!seasonRepository.fetchSeasons(team.id.toString())) failed = failed ?: SyncStep.FETCH_SEASONS

        // 6 bis. Joueurs des wars en cours, une par roster (reconnexion)
        team.mkWorldRosters()
            .mapNotNull { firebaseRepository.getCurrentWar(it.id.toString()) }
            .forEach { restoreCurrentWarPlayers(it) }

        // 7. Fin
        failed?.takeUnless { allowPartial }?.let {
            callback?.onError(it)
            return null
        }
        if (failed == null) dataStoreRepository.setLastUpdate(Date().time)
        step(SyncStep.DONE)
        return team.id.toString()
    }

    private suspend fun fetchPlayer(playerId: String): MKCPlayer? {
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
            // Lecture en échec : Room intact (rôles, currentWar, id Discord) et synchro en échec.
            val users = firebaseRepository.getMembers(teamId)?.associateBy { user -> user.id } ?: return null
            // Avatar des membres : seul registry/players/{id} le porte (pas les endpoints
            // équipe) → résolu PAR membre, SÉQUENTIELLEMENT (une rafale parallèle se
            // fait throttler par MKCentral → successResponse=null sans exception). Délai global borné
            // pour ne pas épuiser celui de la synchro ; appel en échec ou non tenté : avatar en cache.
            val mkWorldRosters = it.mkWorldRosters()
            val avatars = databaseRepository.getPlayers().firstOrNull().orEmpty()
                .associate { player -> player.id to player.avatar }.toMutableMap()
            withTimeoutOrNull(8_000L) {
                mkWorldRosters.flatMap { roster -> roster.players }.map { player -> player.playerId }.distinct()
                    // Sans avatar en cache d'abord : un délai atteint ne les écarte pas à chaque synchro.
                    .sortedBy { id -> avatars[id] != null }
                    .forEach { id ->
                        runCatching { mkCentralDataSource.getPlayer(id).successResponse }
                            .onFailure { error -> if (error is CancellationException) throw error }
                            .getOrNull()
                            ?.let { player -> avatars[id] = player.userSettings?.avatar?.takeIf { avatar -> avatar.isNotEmpty() } }
                    }
            }
            // Rôle calculé par joueur : leader/manager dans un seul de ses rosters suffit.
            val leaderIds = mkWorldRosters.flatMap { roster -> roster.players }.filter { player -> player.leader || player.manager }.map { player -> player.playerId }.toSet()
            val entities = mkWorldRosters.flatMap { roster ->
                roster.players.map { player ->
                    val user = users[player.playerId]
                    // Leader/manager MKCentral = Leader RTDB ; leader déchu → Membre ; sinon RTDB fait foi (Admin).
                    val role = when {
                        player.playerId in leaderIds -> Role.LEADER.firebaseValue
                        user?.role == Role.LEADER.firebaseValue -> Role.MEMBER.firebaseValue
                        else -> user?.role ?: Role.MEMBER.firebaseValue
                    }
                    if (user != null && user.role != role) firebaseRepository.updateUserRole(teamId, user.id, role)
                    PlayerEntity(player = player, role = role, currentWar = user?.currentWar.orEmpty(), discordId = user?.discordId.orEmpty(), rosterId = roster.id.toString(), avatar = avatars[player.playerId])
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
                runCatching { mkCentralDataSource.getPlayer(id).successResponse }
                    .onFailure { error -> if (error is CancellationException) throw error }
                    .getOrNull()?.let {
                        databaseRepository.addAlly(PlayerEntity(player = it, isAlly = true))
                        if (id in engaged) databaseRepository.updateUser(id, warId)
                    }
            }
    }

    override suspend fun fetchAllies(teamId: String): Boolean {
        // Room lu avant RTDB : un allié ajouté entre les deux lectures n'est pas purgé.
        val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
        // Lecture en échec : le cache local reste intact.
        val allies = firebaseRepository.getAllies(teamId) ?: return false
        val memberIds = players.filter { !it.isAlly }.map { it.id }.toSet()

        // Purge locale des alliés obsolètes (plus présents dans Firebase)
        players.filter { it.isAlly }.forEach { ally ->
            if (ally.id !in allies.map { it.id }) {
                databaseRepository.deletePlayer(ally.id)
            }
        }

        val (migrated, external) = allies.partition { it.id in memberIds }
        // Déjà en base comme joueur principal → migrer vers roster
        migrated.forEach { ally ->
            databaseRepository.getPlayer(ally.id).firstOrNull()?.let { player ->
                firebaseRepository.deleteAlly(teamId, ally.id)
                databaseRepository.updateUserRoster(ally.id, player.rosterId)
            }
        }

        // Délai global borné pour ne pas épuiser celui de la synchro ; fiche MKCentral indisponible
        // ou non lue : ligne existante conservée.
        val localIds = players.map { it.id }.toSet()
        val unread = external.map { it.id }.filterNot { it in localIds }.toMutableSet()
        withTimeoutOrNull(5_000L) {
            // Absents de Room d'abord : un délai atteint ne les écarte pas à chaque synchro.
            external.sortedBy { it.id in localIds }.forEach { ally ->
                runCatching { mkCentralDataSource.getPlayer(ally.id).successResponse }
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()?.let {
                        databaseRepository.addAlly(PlayerEntity(player = it, isAlly = true).copy(currentWar = ally.currentWar.orEmpty()))
                    }
                // Fiche en erreur comprise : une fiche supprimée ne bloque pas la synchro.
                unread -= ally.id
            }
        }
        return unread.isEmpty()
    }

    override suspend fun fetchTeams(): Boolean {
        // Domaine exclusivement mkworld : on ne récupère/stocke QUE des équipes mkworld.
        val teams = mutableListOf<TeamEntity>()
        val firstResponse = getTeams(1)
        // TeamEntity(MKCTeam) porte aussi ses rosters {id, nom, tag} (déjà dans la réponse liste).
        teams.addAll(firstResponse.second?.map { TeamEntity(it) }.orEmpty())
        // Pages 2..N par lots bornés (anti-throttle MKCentral) ; une page en échec n'interrompt pas
        // les autres.
        val pages = (2..(firstResponse.first ?: 1)).chunked(3).flatMap { batch ->
            coroutineScope {
                batch.map { page -> async { runCatching { getTeams(page) }.onFailure { if (it is CancellationException) throw it }.getOrNull() } }.awaitAll()
            }
        }
        pages.forEach { page -> teams.addAll(page?.second?.map { TeamEntity(it) }.orEmpty()) }
        val complete = pages.all { it?.second != null }
        // Toutes les pages lues : purge + réécriture, le cache reflète EXACTEMENT la récupération
        // (flushe les reliquats périmés → doublons de registre). GARDE-FOU anti-wipe : une page en
        // échec → pas de purge, les équipes lues sont seulement ajoutées ou mises à jour ; page 1
        // en échec → rien.
        firstResponse.second?.let {
            withContext(NonCancellable) {
                if (complete) databaseRepository.clearTeams()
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
        return firstResponse.second != null && complete
    }

    override suspend fun fetchWars(rosterIds: List<String>): Boolean {
        if (rosterIds.isEmpty()) return true
        // Tous les rosters sont lus avant la purge : un échec laisse le cache intact.
        val wars = rosterIds.flatMap { firebaseRepository.getWars(it) ?: return false }
        withContext(NonCancellable) {
            databaseRepository.clearWars()
            databaseRepository.writeWars(wars.map { WarEntity(it) })
        }
        return true
    }

    private suspend fun getTeams(page: Int): Pair<Int?, MKCTeamList?> {
        val teams = mkCentralDataSource.getTeams(page).successResponse
        return Pair(teams?.pageCount, teams?.teamList)
    }
}