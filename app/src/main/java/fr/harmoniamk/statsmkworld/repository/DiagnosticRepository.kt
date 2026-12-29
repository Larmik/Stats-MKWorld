package fr.harmoniamk.statsmkworld.repository

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.WarEntity
import fr.harmoniamk.statsmkworld.datasource.network.MKCentralDataSourceInterface
import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import fr.harmoniamk.statsmkworld.extension.findTeam
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.isEngaged
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.extension.opponentTeam
import fr.harmoniamk.statsmkworld.extension.releaseIfOrphan
import fr.harmoniamk.statsmkworld.extension.withTracks
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.Shock
import fr.harmoniamk.statsmkworld.model.firebase.Tag
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarPenalty
import fr.harmoniamk.statsmkworld.model.firebase.WarPosition
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.firebase.WarTrack
import fr.harmoniamk.statsmkworld.model.local.CandidateRoster
import fr.harmoniamk.statsmkworld.model.local.Maps
import fr.harmoniamk.statsmkworld.model.local.MissingPlayer
import fr.harmoniamk.statsmkworld.model.local.MkworldCandidate
import fr.harmoniamk.statsmkworld.model.local.OfficialWarCandidate
import fr.harmoniamk.statsmkworld.model.local.OpponentResolution
import fr.harmoniamk.statsmkworld.model.local.OrphanIdsReport
import fr.harmoniamk.statsmkworld.model.local.TestWarParams
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.local.UnknownOpponentDiagnostic
import fr.harmoniamk.statsmkworld.model.local.UnresolvedOpponent
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCPlayer
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Outils de diagnostic debug (`DebugViewModel`) : arbitrage des adversaires « Équipe
 * inconnue » et des joueurs manquants, migration rétroactive des wars officielles,
 * sur les wars historiques Firebase. Repository
 * dédié (agrège Firebase/MKCentral/Room/DataStore, un seul consommateur).
 */
interface DiagnosticRepositoryInterface {
    /** `null` si la lecture des wars échoue. */
    suspend fun diagnoseUnknownOpponents(): List<UnknownOpponentDiagnostic>?
    /** `false` si l'adversaire est irrésoluble, la war illisible ou l'écriture échouée. */
    suspend fun reattributeOpponent(hostRosterId: String, warId: Long, rawId: String, newId: String): Boolean
    suspend fun deleteWar(hostRosterId: String, warId: Long): Boolean
    /** Rattache à leur adversaire les `teamId` de pénalités et scores absents de la war ; `null` si la lecture échoue. */
    suspend fun repairOrphanTeamIds(): OrphanIdsReport?
    /** `null` si la lecture des wars échoue. */
    suspend fun diagnoseMissingPlayers(): List<MissingPlayer>?
    suspend fun addMissingPlayerAsAlly(playerId: String): Boolean
    /** Wars amicales de l'équipe jouées à une date du calendrier officiel, en soirée (lecture seule) ; `null` si la lecture échoue. */
    suspend fun findOfficialWarCandidates(): List<OfficialWarCandidate>?
    /** Écrit le `tournamentId` des [candidates] sur Firebase puis rafraîchit Room ; nb de wars migrées par tournoi. */
    suspend fun migrateOfficialWars(candidates: List<OfficialWarCandidate>): Map<Tournament, Int>
    /** Génère une war en cours aléatoire (roster courant uniquement) ; `false` si impossible (war en cours ou illisible, moins de 6 joueurs disponibles, aucun adversaire, score inatteignable, écriture d'un joueur échouée).
     * Les joueurs engagés sont écartés du tirage ([activeWarIds] `null` = wars en cours inconnues, Room fait foi). */
    suspend fun createTestWar(params: TestWarParams, activeWarIds: Set<String>?): Boolean
    /** Réécrit `tags/` (rosterId → tag) d'après les équipes locales ; `false` si refusée, `null` sans réponse ou cache vide. */
    suspend fun fetchTags(): Boolean?
    /** Aligne rôles / rosters / alliés (Room + RTDB) sur l'équipe MKCentral courante ;
     * `false` si une lecture ou une écriture a échoué (transferts à relancer). */
    suspend fun manageTransferts(): Boolean
    /** Recopie nom et id Discord MKCentral sur les membres RTDB ; `false` si une lecture ou une écriture échoue. */
    suspend fun updateBotData(): Boolean
}

@Module
@InstallIn(SingletonComponent::class)
interface DiagnosticRepositoryModule {
    @Binds
    @Singleton
    fun bindRepository(impl: DiagnosticRepository): DiagnosticRepositoryInterface
}

class DiagnosticRepository @Inject constructor(
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val mkCentralDataSource: MKCentralDataSourceInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val allyRepository: AllyRepositoryInterface,
    @ApplicationContext private val context: Context
) : DiagnosticRepositoryInterface {

    // Override manuel `rawId (War.teamOpponent) → teamId mkworld cible`, établi à la main
    // quand l'heuristique nom/tag ne suffit pas. Prioritaire sur l'heuristique (candidats
    // = tous les rosters de l'équipe cible). Aucune réattribution auto : l'humain confirme.
    private val opponentOverrides: Map<String, String> = mapOf(
        "3149" to "27",
        "3168" to "903",
        "1623" to "885",
        "2784" to "2606",
        "1000" to "3497", // Code Galaxy
        "1874" to "885",  // Race in the Space (même équipe cible que 1623 — normal)
        "3943" to "7",    // Rozando la Katastrofe (3943 = roster du quasi-doublon 3182 → vraie équipe teamId 7)
        "3996" to "1783", // Nakama Clan
    )

    // Diagnostic NON destructif (aucune écriture) : retient les wars dont un teamOpponent
    // ne résout AUCUNE TeamEntity locale, charge une seule fois les équipes mkworld,
    // puis résout chaque id distinct en mémoire (évite N appels réseau).
    override suspend fun diagnoseUnknownOpponents(): List<UnknownOpponentDiagnostic>? {
        val hostRosterIds = hostRosterIds() ?: return null

        // Collecte des wars à adversaire non résolu (équipes locales lues une seule fois).
        val localTeams = databaseRepository.getTeams().first()
        val warsWithUnknown = mutableListOf<Triple<String, War, List<String>>>()
        hostRosterIds.forEach { hostId ->
            val wars = firebaseRepository.getWars(hostId) ?: return null
            wars.forEach { war ->
                val unresolvedIds = war.teamOpponent.filter { localTeams.findTeam(it) == null }
                if (unresolvedIds.isNotEmpty())
                    warsWithUnknown.add(Triple(hostId, war, unresolvedIds))
            }
        }

        if (warsWithUnknown.isEmpty()) return emptyList()

        // Chargement unique des équipes mkworld actives 6+ joueurs (réutilisées en mémoire).
        val mkworldTeams = fetchAllMkworldTeams()

        // Résolution mutualisée : chaque id distinct n'est résolu qu'une fois.
        val distinctIds = warsWithUnknown.flatMap { it.third }.toHashSet()
        val resolutions = distinctIds.associateWith { rawId ->
            resolveOpponentId(rawId, mkworldTeams)
        }

        return warsWithUnknown.map { (hostId, war, unresolvedIds) ->
            val details = WarDetails(war)
            UnknownOpponentDiagnostic(
                hostRosterId = hostId,
                warId = war.id,
                teamHost = war.teamHost,
                date = details.date,
                displayedScore = when (war.is24p) {
                    // 24p : scores (WarScore triés desc.), informatif dans le diagnostic.
                    true -> details.scores.joinToString(" - ") { it.score.toString() }
                    else -> details.displayedScore
                },
                unresolvedOpponents = unresolvedIds.map { rawId ->
                    UnresolvedOpponent(rawId, resolutions[rawId] ?: OpponentResolution.Error)
                }
            )
        }
    }

    /** Rosters mkworld de l'équipe en cache ; `null` sans équipe (échec, pas « rien à traiter »). */
    private suspend fun hostRosterIds(): List<String>? = dataStoreRepository.mkcTeam.firstOrNull()
        ?.mkWorldRosters()?.map { it.id.toString() }?.ifEmpty { null }

    // Toutes les pages de getTeams (équipes mkworld, même filtre que la synchro registre).
    // Renvoie null si un appel échoue → l'appelant en déduit une résolution Error.
    private suspend fun fetchAllMkworldTeams(): List<MKCTeam>? {
        val first = mkCentralDataSource.getTeams(1).successResponse ?: return null
        val teams = first.teamList.toMutableList()
        var page = 1
        while (page < first.pageCount) {
            page++
            val next = mkCentralDataSource.getTeams(page).successResponse ?: return null
            teams.addAll(next.teamList)
        }
        return teams
    }

    // Résout rawId dans la liste mkworld chargée, puis propose des candidats mkworld :
    //  - override manuel prioritaire (teamId mappé → tous ses rosters ; retombe sur
    //    l'heuristique si le teamId cible est absent de la liste) ;
    //  - heuristique nom/tag : source (rawId == roster.id ou teamId), puis équipes dont
    //    le tag OU le nom matche (sous-chaîne insensible à la casse, deux sens).
    // Id absent tombe en NotFound sauf override. Le rosterId candidat est l'id à réécrire.
    private fun resolveOpponentId(
        rawId: String,
        mkworldTeams: List<MKCTeam>?
    ): OpponentResolution {
        val teams = mkworldTeams ?: return OpponentResolution.Error

        // Override manuel prioritaire : équipe cible = teamId mappé, tous ses rosters mkworld.
        opponentOverrides[rawId]?.let { targetTeamId ->
            teams.firstOrNull { it.id.toString() == targetTeamId }?.let { target ->
                return OpponentResolution.Found(
                    teamId = target.id.toString(),
                    teamName = target.name,
                    teamTag = target.tag,
                    mkworldCandidates = listOf(mkworldCandidate(target))
                )
            }
            // teamId cible absent de la liste (hors actives 6+) → on retombe sur l'heuristique.
        }

        val source = teams.firstOrNull { team ->
            team.id.toString() == rawId || team.rosters.any { it.id.toString() == rawId }
        } ?: return OpponentResolution.NotFound

        val nameQuery = source.name.lowercase()
        val tagQuery = source.tag.lowercase()
        val candidates = teams
            .filter { team -> team.mkWorldRosters().isNotEmpty() }
            .filter { team ->
                val teamTag = team.tag.lowercase()
                val teamName = team.name.lowercase()
                // Tag = signal le plus fiable ; nom en complément. Match bidirectionnel.
                teamTag.contains(tagQuery) || tagQuery.contains(teamTag) ||
                    teamName.contains(nameQuery) || nameQuery.contains(teamName)
            }
            .map { mkworldCandidate(it) }

        return OpponentResolution.Found(
            teamId = source.id.toString(),
            teamName = source.name,
            teamTag = source.tag,
            mkworldCandidates = candidates
        )
    }

    // Équipe candidate + ses rosters mkworld (rosterId = id à réécrire).
    private fun mkworldCandidate(team: MKCTeam) = MkworldCandidate(
        teamId = team.id.toString(),
        teamName = team.name,
        teamTag = team.tag,
        rosters = team.mkWorldRosters()
            .map { CandidateRoster(rosterId = it.id.toString(), name = it.name, tag = it.tag) }
    )

    // Réécrit rawId → newId (adversaires, pénalités, scores), UNIQUEMENT si newId se résout localement
    // (ne jamais écrire un id non résolvable).
    override suspend fun reattributeOpponent(hostRosterId: String, warId: Long, rawId: String, newId: String): Boolean {
        if (databaseRepository.getTeam(newId) == null) return false
        val war = firebaseRepository.getWars(hostRosterId)?.firstOrNull { it.id == warId } ?: return false
        val migrated = war.copy(
            teamOpponent = war.teamOpponent.map { if (it == rawId) newId else it },
            penalties = war.penalties.map { if (it.teamId == rawId) it.copy(teamId = newId) else it },
            scores = war.scores.map { if (it.teamId == rawId) it.copy(teamId = newId) else it }
        )
        return migrated == war || firebaseRepository.replaceWarTeamIds(hostRosterId, warId.toString(), mapOf(rawId to newId))
    }

    // Orphelin : teamId qui n'est ni l'hôte ni un adversaire. Tous les rosters sont lus avant la
    // première écriture.
    override suspend fun repairOrphanTeamIds(): OrphanIdsReport? {
        val team = dataStoreRepository.mkcTeam.firstOrNull() ?: return null
        val hostRosterIds = team.mkWorldRosters().map { it.id.toString() }.ifEmpty { return null }
        val warsByHost = hostRosterIds.associateWith { firebaseRepository.getWars(it) ?: return null }
        // Un id de notre équipe n'est jamais rattaché à l'adversaire.
        val hostIds = hostRosterIds + team.id.toString()

        val repaired = mutableListOf<War>()
        val ambiguous = mutableListOf<War>()
        var failed = 0
        val localTeams = databaseRepository.getTeams().first()
        // Écritures RTDB puis Room à mener au bout, même si l'écran est quitté.
        withContext(NonCancellable) {
            warsByHost.forEach { (hostId, wars) ->
                wars.forEach wars@{ war ->
                    val usedIds = (war.penalties.map { it.teamId } + war.scores.map { it.teamId }).toSet()
                    val orphans = usedIds - war.teamOpponent.toSet() - war.teamHost
                    if (orphans.isEmpty()) return@wars
                    // 12p : un seul adversaire possible. 24p : un seul orphelin et un seul adversaire sans entrée.
                    val target = when {
                        war.teamOpponent.size == 1 -> war.teamOpponent.single()
                        orphans.size == 1 -> war.teamOpponent.singleOrNull { it !in usedIds }
                        else -> null
                    }
                    if (target == null || orphans.any { it in hostIds } || localTeams.findTeam(target) == null) {
                        ambiguous.add(war)
                        return@wars
                    }
                    val migrated = war.copy(
                        penalties = war.penalties.map { if (it.teamId in orphans) it.copy(teamId = target) else it },
                        scores = war.scores.map { if (it.teamId in orphans) it.copy(teamId = target) else it }
                    )
                    if (firebaseRepository.replaceWarTeamIds(hostId, war.id.toString(), orphans.associateWith { target })) repaired.add(migrated) else failed++
                }
            }
            databaseRepository.writeWars(repaired.map { WarEntity(it) })
        }
        return OrphanIdsReport(repaired.size, failed, ambiguous)
    }

    // Retire une war irrécupérable du nœud hôte Firebase (stats réhydratées au prochain fetch).
    override suspend fun deleteWar(hostRosterId: String, warId: Long): Boolean {
        // Lue sur le serveur, donc plus à envoyer : démarquée avant, la suppression pouvant partir
        // après le délai d'attente. Sa fin reste à rejouer.
        dataStoreRepository.markWarsSent(setOf(warId.toString()))
        return firebaseRepository.deleteWar(hostRosterId, warId.toString())
    }

    // Diagnostic NON destructif des joueurs manquants : playerId des wars absents du cache
    // local (membres + alliés), comptés par joueur, résolus via MKCentral. Id non résolu
    // → dégradé (« Joueur inconnu ») sans faire disparaître l'entrée.
    override suspend fun diagnoseMissingPlayers(): List<MissingPlayer>? {
        val hostRosterIds = hostRosterIds() ?: return null

        // playerId → nombre de wars distinctes où il apparaît.
        val warCountByPlayerId = mutableMapOf<String, Int>()
        hostRosterIds.forEach { hostId ->
            val wars = firebaseRepository.getWars(hostId) ?: return null
            wars.forEach { war ->
                war.tracks.flatMap { it.positions }.map { it.playerId }.toHashSet()
                    .forEach { playerId ->
                        warCountByPlayerId[playerId] = (warCountByPlayerId[playerId] ?: 0) + 1
                    }
            }
        }

        // Ne garde que les ids absents du cache local (membres + alliés).
        val missingIds = warCountByPlayerId.keys
            .filter { databaseRepository.getPlayer(it).firstOrNull() == null }

        return missingIds.map { playerId ->
            val player = mkCentralDataSource.getPlayer(playerId).successResponse
            MissingPlayer(
                playerId = playerId,
                name = player?.name ?: context.getString(R.string.unknown_player),
                country = player?.countryCode.orEmpty(),
                warCount = warCountByPlayerId[playerId] ?: 0
            )
        }
    }

    // Une war est officielle si sa date de création (Paris) figure au calendrier ET qu'elle a été
    // lancée à partir de 19h30 (aucun match officiel avant 20h ; tolère une création juste avant).
    // Les wars déjà rattachées à un tournoi ne sont jamais candidates (idempotent).
    override suspend fun findOfficialWarCandidates(): List<OfficialWarCandidate>? {
        val parisZone = ZoneId.of("Europe/Paris")
        // Dates de match par saison (Atlas S1/S2/S3 partagent ATLAS_LEAGUE : la saison n'est pas stockée).
        val calendar: Map<LocalDate, Tournament> = listOf(
            // Atlas League S1
            Tournament.ATLAS_LEAGUE to listOf(
                "2025-10-12", "2025-10-19", "2025-10-26", "2025-11-02", "2025-11-09",
                "2025-11-16", "2025-11-23", "2025-11-30", "2025-12-07", "2025-12-14"
            ),
            // Atlas League S2
            Tournament.ATLAS_LEAGUE to listOf(
                "2026-03-15", "2026-03-22", "2026-03-29", "2026-04-12", "2026-04-19",
                "2026-04-26", "2026-05-03"
            ),
            // EuroLeague S1 (10 mai confirmé malgré le dimanche)
            Tournament.EUROLEAGUE to listOf(
                "2026-04-10", "2026-04-17", "2026-04-24", "2026-05-01", "2026-05-08",
                "2026-05-10", "2026-05-22"
            ),
            // MKCentral Frontier
            Tournament.MKC_FRONTIER to listOf("2026-06-06", "2026-06-07", "2026-06-13", "2026-06-14"),
            // Low Div Cup S18
            Tournament.LOW_DIV_CUP to listOf("2026-08-22", "2026-08-29", "2026-09-05", "2026-09-12", "2026-09-19"),
            // Atlas League S3
            Tournament.ATLAS_LEAGUE to listOf("2026-09-20", "2026-09-27"),
        ).flatMap { (tournament, dates) -> dates.map { LocalDate.parse(it) to tournament } }.toMap()

        val hostRosterIds = hostRosterIds() ?: return null

        val localTeams = databaseRepository.getTeams().first()
        return hostRosterIds.flatMap { hostId ->
            (firebaseRepository.getWars(hostId) ?: return null)
                .filter { it.tournamentId == null }
                .mapNotNull { war ->
                    val createdAt = Instant.ofEpochMilli(war.id).atZone(parisZone)
                    calendar[createdAt.toLocalDate()]
                        ?.takeIf { !createdAt.toLocalTime().isBefore(LocalTime.of(19, 30)) }
                        ?.let { tournament ->
                            OfficialWarCandidate(
                                hostRosterId = hostId,
                                war = war,
                                tournament = tournament,
                                createdAt = createdAt,
                                opponents = war.teamOpponent.map { localTeams.opponentTeam(it, databaseRepository.unknownTeamName) }
                            )
                        }
                }
        }.sortedBy { it.war.id }
    }

    // Relit les wars Firebase (le `copy` porte sur la version fraîche, jamais sur une conversion
    // Room) et ne réécrit que celles encore sans tournoi. Room est ensuite mis à jour sans purge,
    // sans relire Firebase après écriture.
    override suspend fun migrateOfficialWars(candidates: List<OfficialWarCandidate>): Map<Tournament, Int> {
        val tournamentByWarId = candidates.associate { it.war.id to it.tournament }
        // Lecture en échec (null) : roster ignoré, son cache local reste intact.
        val warsByHost = hostRosterIds().orEmpty().mapNotNull { hostId -> firebaseRepository.getWars(hostId)?.let { hostId to it } }.toMap()

        val candidatesToMigrate = warsByHost.flatMap { (hostId, wars) ->
            wars.mapNotNull { war ->
                tournamentByWarId[war.id]
                    ?.takeIf { war.tournamentId == null }
                    ?.let { hostId to war.copy(tournamentId = it.name) }
            }
        }
        // Écritures séquentielles (volume faible, pas de rafale), menées au bout même si l'écran est
        // quitté ; seules les réussies sont reportées dans Room et dans le bilan.
        return withContext(NonCancellable) {
            val migratedWars = candidatesToMigrate.filter { (hostId, war) ->
                firebaseRepository.writeWarTournament(hostId, war.id.toString(), tournamentByWarId.getValue(war.id).name)
            }

            val migratedById = migratedWars.associate { (_, war) -> war.id to war }
            val refreshedWars = warsByHost.values.flatten().map { migratedById[it.id] ?: it }
            // Upsert seul : une purge effacerait les wars d'un roster non lu.
            databaseRepository.writeWars(refreshedWars.map { WarEntity(it) })
            migratedWars.groupingBy { (_, war) -> tournamentByWarId.getValue(war.id) }.eachCount()
        }
    }

    // Ajoute un allié en local ET sur Firebase newAllies (cf. AllyRepository).
    override suspend fun addMissingPlayerAsAlly(playerId: String): Boolean =
        mkCentralDataSource.getPlayer(playerId).successResponse?.let { allyRepository.addAlly(it) } ?: false

    // War 12p aléatoire par tirage-rejet : positions tirées au hasard jusqu'à ce que le score
    // (pénalités comprises) donne le résultat demandé. Écrite comme une vraie war en cours.
    override suspend fun createTestWar(params: TestWarParams, activeWarIds: Set<String>?): Boolean {
        val player = dataStoreRepository.mkcPlayer.firstOrNull() ?: return false
        val teamId = dataStoreRepository.mkcTeam.firstOrNull()?.id?.toString() ?: return false
        val rosterId = player.mkWorldRoster()?.rosterID?.toString() ?: return false
        // Jamais d'écrasement d'une war en cours (locale ou RTDB) ; lecture en échec = refus.
        if (dataStoreRepository.war.firstOrNull() != null || firebaseRepository.hasCurrentWar(rosterId) != false) return false
        val roster = databaseRepository.getPlayers().firstOrNull().orEmpty()
            .filter { it.rosterId == rosterId && !it.releaseIfOrphan(activeWarIds).isEngaged }.shuffled()
        if (roster.size < if (params.withSub) ScoringConstants.LINEUP_SIZE + 1 else ScoringConstants.LINEUP_SIZE) return false
        val opponent = databaseRepository.getTeams().firstOrNull().orEmpty()
            .flatMap { it.rosters }.filter { it.id != rosterId }.randomOrNull()?.id ?: return false

        val lineup = roster.take(ScoringConstants.LINEUP_SIZE)
        val trackCount = if (params.finished) ScoringConstants.TRACKS_PER_WAR else (3..9).random()
        // Remplacement : un titulaire sort à la course [subAt], le 7e joueur entre.
        val subAt = (1 until trackCount).random()
        val outPlayer = lineup.random()
        val warId = System.currentTimeMillis()
        val penaltyTeam = if (params.penaltyOnHost) rosterId else opponent
        val penalties = if (params.penaltyAmount > 0) listOf(WarPenalty(penaltyTeam, params.penaltyAmount)) else emptyList()
        val hostPenalty = penalties.filter { it.teamId == rosterId }.sumOf { it.amount }
        val opponentPenalty = penalties.filter { it.teamId == opponent }.sumOf { it.amount }
        val maps = Maps.entries.shuffled()

        repeat(1000) {
            val tracks = (0 until trackCount).map { i ->
                val players = if (params.withSub && i >= subAt) lineup - outPlayer + roster[ScoringConstants.LINEUP_SIZE] else lineup
                val positions = (1..ScoringConstants.PLAYERS_12P).shuffled().take(ScoringConstants.LINEUP_SIZE)
                WarTrack(
                    id = warId + i,
                    index = listOf(maps[i].ordinal.toString()),
                    positions = players.zip(positions) { p, pos -> WarPosition(id = warId + i * 100 + pos, playerId = p.id, position = pos) }
                )
            }
            val war = War(
                id = warId, playerHostId = player.id, teamHost = rosterId, teamOpponent = listOf(opponent), tracks = emptyList(),
                penalties = penalties, scores = listOf(WarScore(rosterId, 0), WarScore(opponent, 0))
            ).withTracks(tracks)
            val hostScore = war.scores.first { it.teamId == rosterId }.score
            val diff = hostScore - hostPenalty - (trackCount * ScoringConstants.MAX_POINTS_PER_TRACK_12P - hostScore - opponentPenalty)
            if ((diff > 0) != params.win || diff == 0) return@repeat

            // Éclairs répartis au hasard sur les courses et les joueurs présents, dans la limite de la saisie réelle.
            val shocks = tracks.indices
                .flatMap { t -> tracks[t].positions.flatMap { p -> List(ScoringConstants.MAX_SHOCKS) { t to p.playerId } } }
                .shuffled().take(params.shocks)
                .groupingBy { it }.eachCount()
            val finalWar = war.copy(tracks = tracks.mapIndexed { i, t ->
                t.copy(shocks = shocks.filterKeys { it.first == i }.map { (k, v) -> Shock(k.second, v) }.takeIf { it.isNotEmpty() })
            })

            val active = if (params.withSub) lineup - outPlayer + roster[ScoringConstants.LINEUP_SIZE] else lineup
            // Écritures menées à terme même si l'écran est quitté.
            return withContext(NonCancellable) {
                // Seuls les joueurs de la war sont écrits : les autres peuvent être engagés ailleurs.
                active.forEachIndexed { index, p ->
                    if (!firebaseRepository.updatePlayerCurrentWar(teamId, p, warId.toString())) {
                        // Libère les joueurs déjà écrits.
                        active.take(index).forEach { firebaseRepository.releaseCurrentWar(teamId, it.id, it.isAlly) }
                        return@withContext false
                    }
                }
                databaseRepository.writeLineUp(active.associate { it.id to warId.toString() })
                dataStoreRepository.setCurrentWar(finalWar)
                firebaseRepository.writeCurrentWar(finalWar)
                true
            }
        }
        return false
    }

    // tags/ (lu par l'overlay WarOverlay) résout un rosterId de war vers le tag du roster :
    // une entrée par roster, jamais par équipe (ids distincts). Seule « 6v6 Squad », persistée
    // sans roster, garde son id d'équipe (c'est l'id porté par ses wars).
    override suspend fun fetchTags(): Boolean? {
        val tags = databaseRepository.getTeams().firstOrNull()?.flatMap { team ->
            when (team.rosters.isEmpty()) {
                true -> listOf(Tag(tag = team.tag, teamId = team.id))
                else -> team.rosters.map { roster -> Tag(tag = roster.tag, teamId = roster.id) }
            }
        }
        // Cache vide (jamais synchronisé) : ne pas effacer tags/.
        return tags?.takeIf { it.isNotEmpty() }?.let { firebaseRepository.writeTags(it) }
    }

    override suspend fun manageTransferts(): Boolean {
        val team = dataStoreRepository.mkcTeam.first()?.let { mkCentralDataSource.getTeam(it.id.toString()).successResponse }
            ?: return false
        val teamId = team.id.toString()
        val players = databaseRepository.getPlayers().first()
        // Un joueur de n'importe quel roster mkworld n'est jamais traité comme parti.
        val memberIds = team.mkWorldRosters().flatMap { it.players }.map { it.playerId }.toSet()
        if (memberIds.isEmpty()) return false
        // Lecture en échec : aucune écriture (un membre illisible serait pris pour absent).
        val users = firebaseRepository.getMembers(teamId)?.associateBy { it.id } ?: return false
        // Écritures RTDB puis Room à mener au bout, même si l'écran est quitté.
        return withContext(NonCancellable) {
            var success = true
            players.forEach { player ->
                if (player.id !in memberIds) {
                    users[player.id]?.let { fbUser ->
                        val mkcPlayer = mkCentralDataSource.getPlayer(player.id).successResponse
                        // Suppression seulement après confirmation de toutes les écritures.
                        if (mkcPlayer != null && writeDeparture(teamId, mkcPlayer, fbUser.copy(role = Role.MEMBER.firebaseValue))) {
                            databaseRepository.updateUser(fbUser.id, role = Role.MEMBER.firebaseValue)
                            databaseRepository.updateUserRoster(fbUser.id, rosterId = ALLY_ROSTER_ID)
                            if (!firebaseRepository.deleteUser(teamId, fbUser.id)) success = false
                        } else success = false
                    }
                } else {
                    // Rôle conservé : un membre présent dans users/ (même allié promu) n'est jamais réécrit,
                    // et sa fiche MKCentral n'est pas chargée (throttle).
                    val written = (player.id in users || mkCentralDataSource.getPlayer(player.id).successResponse
                        ?.let { firebaseRepository.writeUser(teamId, User(it, currentWar = player.currentWar)) } == true) &&
                        (!(player.isAlly || player.id !in users) || firebaseRepository.deleteAlly(teamId, player.id))
                    if (written) {
                        team.mkWorldRosters().firstOrNull { roster -> roster.players.any { it.playerId == player.id } }?.id?.toString()?.let { rosterId ->
                            databaseRepository.updateUserRoster(player.id, rosterId = rosterId)
                        }
                    } else success = false
                }
            }
            success
        }
    }

    override suspend fun updateBotData(): Boolean {
        val teamId = dataStoreRepository.mkcTeam.firstOrNull()?.id?.toString() ?: return false
        val users = firebaseRepository.getMembers(teamId) ?: return false
        return withContext(NonCancellable) {
            var success = true
            users.forEach { user ->
                val player = mkCentralDataSource.getPlayer(user.id).successResponse
                if (player == null || !firebaseRepository.updateUserIdentity(teamId, user.id, player.name, player.discord?.discordID.orEmpty()))
                    success = false
            }
            success
        }
    }

    /** Écrit le partant (rôle 0) dans la nouvelle équipe, sans écraser un membre existant, puis en allié. */
    private suspend fun writeDeparture(teamId: String, mkcPlayer: MKCPlayer, user: User): Boolean {
        val newTeamId = mkcPlayer.mkWorldRoster()?.teamID?.toString()?.takeIf { it != teamId }
        if (newTeamId != null) {
            val newMembers = firebaseRepository.getMembers(newTeamId) ?: return false
            if (newMembers.none { it.id == user.id } && !firebaseRepository.writeUser(newTeamId, user)) return false
        }
        return firebaseRepository.writeAlly(teamId, user)
    }
}
