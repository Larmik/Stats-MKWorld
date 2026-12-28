package fr.harmoniamk.statsmkworld.usecase

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeamList
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.MKCentralRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/** Point d'entrée unique pour la chaîne de synchro complète. */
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

    /** Saisons de l'équipe en cache, hors de toute synchro ou déconnexion ; `null` sans équipe. */
    suspend fun fetchSeasons(): Boolean?

    /**
     * Rétablit en Room l'engagement (`currentWar`) des joueurs de la [war] en cours d'après RTDB et
     * ajoute (comme alliés) les joueurs engagés ou référencés par ses courses mais absents de Room.
     * Lecture complète : les sortants (engagés en Room, plus en RTDB) sont aussi libérés en Room.
     * Renvoie les ids engagés ; `null` si une lecture RTDB échoue ou reste périmée après 3 essais.
     */
    suspend fun restoreCurrentWarPlayers(war: War): Set<String>?

    /** Exécute [erase] (déconnexion) hors de toute synchro : celle en cours se termine, celles en attente sont abandonnées. */
    suspend fun closeSession(erase: suspend () -> Unit)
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
    private val mkCentralRepository: MKCentralRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface
) : FetchUseCaseInterface {

    // Une seule synchro à la fois (worker, login, rafraîchissement).
    private val syncMutex = Mutex()
    // Une synchro demandée avant la déconnexion ne doit rien réécrire après elle.
    @Volatile
    private var session = 0

    override suspend fun closeSession(erase: suspend () -> Unit) {
        syncMutex.withLock {
            erase()
            // Après l'effacement : une synchro demandée pendant celui-ci est aussi abandonnée.
            session++
        }
    }

    override suspend fun fetchSeasons(): Boolean? = syncMutex.withLock {
        dataStoreRepository.mkcTeam.firstOrNull()?.id?.let { seasonRepository.fetchSeasons(it.toString()) }
    }

    override suspend fun fetchData(
        playerId: String,
        callback: SyncProgressCallback?,
        allowPartial: Boolean
    ): String? {
        // Émis avant le verrou : le chargement s'affiche même si une autre synchro est en cours.
        callback?.onStep(SyncStep.FETCH_PLAYER)
        val requestedSession = session
        return syncMutex.withLock {
            // Sans joueur en DataStore, la session est fermée : tous les appelants l'écrivent avant.
            if (requestedSession != session || dataStoreRepository.mkcPlayer.firstOrNull() == null) return@withLock null
            var current = SyncStep.FETCH_PLAYER
            // Le délai ne court qu'une fois le verrou obtenu.
            try {
                withTimeout(25_000L) {
                    syncAll(playerId, callback, allowPartial) {
                        current = it
                        callback?.onStep(it)
                    }
                }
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
        onStep: (SyncStep) -> Unit
    ): String? {
        // 1. Joueur (étape déjà émise par fetchData)
        val player = fetchPlayer(playerId)
        if (player == null) {
            callback?.onError(SyncStep.FETCH_PLAYER)
            return null
        }

        // 2. Équipe (via le roster mkworld du joueur)
        onStep(SyncStep.FETCH_TEAM)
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
        onStep(SyncStep.FETCH_ALLIES)
        if (!fetchAllies(team.id.toString())) failed = SyncStep.FETCH_ALLIES

        // 4. Équipes adverses (liste complète MKCentral)
        onStep(SyncStep.FETCH_TEAMS)
        if (!fetchTeams()) failed = failed ?: SyncStep.FETCH_TEAMS

        // 5. Wars de tous les rosters mkworld de l'équipe
        onStep(SyncStep.FETCH_WARS)
        if (!fetchWars(team.mkWorldRosters().map { it.id.toString() })) failed = failed ?: SyncStep.FETCH_WARS

        // 6. Saisons (RTDB seasons/{teamId} → Room, attaché à l'ÉQUIPE)
        onStep(SyncStep.FETCH_SEASONS)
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
        onStep(SyncStep.DONE)
        return team.id.toString()
    }

    private suspend fun fetchPlayer(playerId: String): MKCPlayer? {
        val player = mkCentralRepository.getPlayer(playerId).successResponse
        player?.let {
            dataStoreRepository.setMKCPlayer(it)
        }
        return player
    }

    private suspend fun fetchTeam(teamId: String): MKCTeam? {
        // Équipe sans aucun joueur mkworld : lecture tenue pour un échec, rien n'est écrit ni purgé.
        val team = mkCentralRepository.getTeam(teamId).successResponse
            ?.takeIf { it.mkWorldRosters().any { roster -> roster.players.isNotEmpty() } }
        team?.let {
            dataStoreRepository.setMKCTeam(it)
            // Une seule lecture RTDB (délai borné) plutôt qu'une par joueur : rôle et currentWar.
            // Lecture en échec : Room intact (rôles, currentWar, id Discord) et synchro en échec.
            val lineUpVersion = databaseRepository.lineUpVersion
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
                        runCatching { mkCentralRepository.getPlayer(id).successResponse }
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
                databaseRepository.syncPlayers(lineUpVersion, entities)
            }
        }
        return team
    }

    override suspend fun restoreCurrentWarPlayers(war: War): Set<String>? {
        val teamId = dataStoreRepository.hostTeamId(war.teamHost) ?: return null
        val warId = war.id.toString()
        // Action de ce téléphone pendant la restauration : lecture périmée, on relit (essais bornés).
        repeat(3) {
            val lineUpVersion = databaseRepository.lineUpVersion
            val members = firebaseRepository.getMembers(teamId)
            val allies = firebaseRepository.getAllies(teamId)
            val complete = members != null && allies != null
            val engaged = (members.orEmpty() + allies.orEmpty())
                .filter { it.currentWar == warId }
                .map { it.id }
            val localPlayers = databaseRepository.getPlayers().firstOrNull().orEmpty()
            val localIds = localPlayers.map { it.id }.toSet()
            // Lecture complète : un sortant remplacé ailleurs est aussi libéré, Room reste juste hors ligne.
            val released = localPlayers.filter { complete && it.currentWar == warId && it.id !in engaged }.map { it.id }
            databaseRepository.syncLineUp(
                lineUpVersion,
                released.associateWith { "" } + engaged.filter { it in localIds }.associateWith { warId }
            )
            // Joueur d'une course ou engagé, absent de Room : repli MKCentral.
            (war.tracks.flatMap { track -> track.positions.map { it.playerId } } + engaged).distinct()
                .filter { it !in localIds }
                .forEach { id ->
                    // Hors ligne, l'appel renvoie une erreur sans lever : joueur ignoré.
                    runCatching { mkCentralRepository.getPlayer(id).successResponse }
                        .onFailure { error -> if (error is CancellationException) throw error }
                        .getOrNull()?.let {
                            // Une seule écriture : une annulation ne laisse pas l'allié sans son engagement.
                            databaseRepository.syncPlayers(lineUpVersion, listOf(PlayerEntity(player = it, isAlly = true).copy(currentWar = if (id in engaged) warId else "")))
                        }
                }
            if (lineUpVersion == databaseRepository.lineUpVersion) return engaged.toSet().takeIf { complete }
        }
        return null
    }

    /** `false` si une lecture échoue (données locales non purgées) ou si le délai expire avant la lecture d'un allié absent de Room. */
    private suspend fun fetchAllies(teamId: String): Boolean {
        // Room lu avant RTDB : un allié ajouté entre les deux lectures n'est pas purgé.
        val players = databaseRepository.getPlayers().firstOrNull().orEmpty()
        val lineUpVersion = databaseRepository.lineUpVersion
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
            // Son engagement est reporté avant la suppression du nœud allié (conservé si l'écriture échoue).
            val warId = ally.currentWar.orEmpty()
            val member = players.first { it.id == ally.id }
            // Room déjà sur cette war : `users/` peut ne pas l'avoir, réécriture sans effet sinon.
            if (warId.isNotEmpty() && (member.currentWar.isNullOrEmpty() || member.currentWar == warId)) {
                // Line-up modifiée depuis la lecture : rien n'est reporté, repris à la prochaine synchro.
                if (lineUpVersion != databaseRepository.lineUpVersion) return@forEach
                if (!firebaseRepository.updatePlayerCurrentWar(teamId, member, warId)) return@forEach
                databaseRepository.syncLineUp(lineUpVersion, mapOf(member.id to warId))
            }
            firebaseRepository.deleteAlly(teamId, ally.id)
        }

        // Délai global borné pour ne pas épuiser celui de la synchro ; fiche MKCentral indisponible
        // ou non lue : ligne existante conservée.
        val localIds = players.map { it.id }.toSet()
        val unread = external.map { it.id }.filterNot { it in localIds }.toMutableSet()
        withTimeoutOrNull(5_000L) {
            // Absents de Room d'abord : un délai atteint ne les écarte pas à chaque synchro.
            external.sortedBy { it.id in localIds }.forEach { ally ->
                runCatching { mkCentralRepository.getPlayer(ally.id).successResponse }
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()?.let {
                        databaseRepository.syncPlayers(lineUpVersion, listOf(PlayerEntity(player = it, isAlly = true).copy(currentWar = ally.currentWar.orEmpty())))
                    }
                // Fiche en erreur comprise : une fiche supprimée ne bloque pas la synchro.
                unread -= ally.id
            }
        }
        return unread.isEmpty()
    }

    /** `false` si une lecture échoue (données locales non purgées). */
    private suspend fun fetchTeams(): Boolean {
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
        // Une liste vide vaut lecture incomplète.
        val complete = (pages + firstResponse).all { !it?.second.isNullOrEmpty() }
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
        return complete
    }

    /** `false` si une lecture échoue (données locales non purgées). */
    private suspend fun fetchWars(rosterIds: List<String>): Boolean {
        if (rosterIds.isEmpty()) return true
        // Room puis marques lus avant RTDB : une war validée pendant la synchro n'est pas purgée.
        val localWars = databaseRepository.getWars().firstOrNull().orEmpty()
        val pending = dataStoreRepository.pendingWars.firstOrNull().orEmpty()
        val pendingEnds = dataStoreRepository.pendingWarEnds.firstOrNull().orEmpty()
        // Tous les rosters sont lus avant la purge : un échec laisse le cache intact.
        val wars = rosterIds.flatMap { firebaseRepository.getWars(it) ?: return false }
        val remoteIds = wars.map { it.id.toString() }.toSet()
        val unsent = pending - remoteIds
        withContext(NonCancellable) {
            // Purge des seules wars supprimées côté serveur : jamais celles encore à envoyer.
            databaseRepository.deleteWars(localWars.map { it.id }.filter { it !in remoteIds && it !in unsent })
            databaseRepository.writeWars(wars.map { WarEntity(it) })
            // Lue sur le serveur : supprimée ensuite, elle ne sera pas recréée.
            dataStoreRepository.markWarsSent(pending intersect remoteIds)
        }
        (wars + localWars.map { War(it) }).distinctBy { it.id }
            .filter { it.id.toString() in pendingEnds }
            .forEach { replayWarEnd(it, toSend = it.id.toString() in unsent) }
        return true
    }

    /** Envoie la war si elle est à envoyer et rejoue sa fin ; la marque reste tant qu'une étape échoue. */
    private suspend fun replayWarEnd(war: War, toSend: Boolean) {
        val warId = war.id.toString()
        if (toSend) {
            if (!firebaseRepository.writeWar(war.teamHost, war)) return
            dataStoreRepository.markWarsSent(setOf(warId))
        }
        if (dataStoreRepository.war.firstOrNull()?.id == war.id) dataStoreRepository.deleteCurrentWar()
        val teamId = dataStoreRepository.hostTeamId(war.teamHost) ?: return
        val members = firebaseRepository.getMembers(teamId) ?: return
        val allies = firebaseRepository.getAllies(teamId) ?: return
        // Seuls les joueurs encore engagés dans cette war : une war plus récente n'est pas touchée.
        val engaged = (members.map { it to false } + allies.map { it to true })
            .filter { it.first.currentWar == warId }
        engaged.forEach { (user, isAlly) -> firebaseRepository.releaseCurrentWar(teamId, user.id, isAlly) }
        databaseRepository.releaseLineUp(warId)
        var isCurrentWar = false
        val hasCurrentWar = firebaseRepository.hasCurrentWar(war.teamHost) ?: return
        if (hasCurrentWar) {
            val currentWar = firebaseRepository.getCurrentWar(war.teamHost) ?: return
            isCurrentWar = currentWar.id == war.id
            if (isCurrentWar) firebaseRepository.deleteCurrentWar(war.teamHost)
        }
        // Libérations et suppression partent sans attente : une lecture serveur postérieure (file
        // ordonnée, nœud sans écouteur) confirme leur réception. Rien émis, rien à confirmer.
        if ((engaged.isNotEmpty() || isCurrentWar) && firebaseRepository.getMembers(teamId) == null) return
        dataStoreRepository.removePendingWars(setOf(warId))
    }

    private suspend fun getTeams(page: Int): Pair<Int?, MKCTeamList?> {
        val teams = mkCentralRepository.getTeams(page).successResponse
        return Pair(teams?.pageCount, teams?.teamList)
    }
}