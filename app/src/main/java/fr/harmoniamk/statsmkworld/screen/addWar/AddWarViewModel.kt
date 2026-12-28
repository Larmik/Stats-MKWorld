package fr.harmoniamk.statsmkworld.screen.addWar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.database.DatabaseException
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.isAlly
import fr.harmoniamk.statsmkworld.extension.isEngaged
import fr.harmoniamk.statsmkworld.extension.mergedStateIn
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.extension.normalized
import fr.harmoniamk.statsmkworld.extension.releaseIfOrphan
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.local.RosterInfo
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.selectors.PlayerSelector
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.CurrentRoleUseCaseInterface
import fr.harmoniamk.statsmkworld.usecase.WarPlayersUseCaseInterface
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Optional

@HiltViewModel(assistedFactory = AddWarViewModel.Factory::class)
class AddWarViewModel @AssistedInject constructor(
    @Assisted initialIs24p: Boolean,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val currentRoleUseCase: CurrentRoleUseCaseInterface,
    private val warPlayersUseCase: WarPlayersUseCaseInterface,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(is24p: Boolean): AddWarViewModel
    }

    // Mode 12/24 : état interne réactif (semé par la nav) ; [onModeChange] le bascule
    // sans re-navigation.
    private var is24p: Boolean = initialIs24p

    /** Preview d'un adversaire au récap : nom/tag du roster, avatar de l'équipe parente. */
    data class OpponentPreview(
        val name: String,
        val tag: String,
        val logo: String?,
        val color: Int?
    )

    data class State(
        // Étape courante (0 = Adversaire, 1 = Joueurs, 2 = Récap), pilotée dans le VM.
        val step: Int = 0,
        // Mode courant : pilote le nombre d'adversaires (1 en 12p, 3 en 24p).
        val is24p: Boolean = false,
        val teamList: List<TeamEntity> = listOf(),
        // Joueurs groupés par (rosterId, nom du roster).
        val playerList: Map<Pair<String, String>, List<PlayerSelector>> = mapOf(),
        // Saisie de la line-up, conservée même si la liste est momentanément vidée par une synchro.
        val selectedPlayerIds: Set<String> = emptySet(),
        val teamSelected: List<TeamEntity>? = null,
        // Rosters adverses retenus, alignés sur teamSelected (null = équipe sans roster
        // mkworld). Portent le nom/tag du roster ; l'avatar reste celui de l'équipe.
        val rostersSelected: List<RosterInfo?> = listOf(),
        val opponentPreviews: List<OpponentPreview> = listOf(),
        val buttonEnabled: Boolean = false,
        val nextButtonEnabled: Boolean = false,
        // id de l'équipe dont le sélecteur de roster multi-rosters est déplié inline (null = aucun).
        val expandedRosterTeamId: String? = null,
        val expandedRosters: List<RosterInfo> = listOf(),
        // Photos MKCentral des joueurs (playerId → chemin relatif MKCentral, depuis PlayerEntity.avatar) ;
        // initiales en fallback quand absentes.
        val playerAvatars: Map<String, String> = emptyMap(),
        // Tournoi choisi au Récap ; null = war amicale (défaut).
        val tournament: Tournament? = null,
        // Création en cours : bloque le bouton « Démarrer » (anti double-clic).
        val isCreating: Boolean = false,
        // L'état vide des équipes attend la première lecture.
        val isLoaded: Boolean = false,
        // Nombre de retraits d'un joueur sélectionné devenu engagé : chacun donne un toast.
        val brokenLineUps: Int = 0
    ) {
        /** Nombre d'adversaires attendus selon le mode (1 en 12p, 3 en 24p). */
        val opponentCount: Int get() = if (is24p) 3 else 1

        /** Nombre de joueurs actuellement sélectionnés (sur les 6 attendus). */
        val selectedPlayerCount: Int get() = playerList.values.flatten().count { it.isSelected }

        /** Joueurs actuellement sélectionnés (pour le récap de l'étape 3). */
        val selectedPlayers: List<PlayerEntity>
            get() = playerList.values.flatten().filter { it.isSelected }.map { it.player }
    }

    private val _state = MutableStateFlow(State(is24p = initialIs24p))
    private var teams = listOf<TeamEntity>()
    private var hostTeamId: String? = null
    private var hostRosterId: String? = null
    // Tous les rosters mkworld du compte : aucun n'est proposé comme adversaire.
    private var ownRosterIds = setOf<String>()
    // Terme de recherche conservé : la liste reste filtrée au retour sur l'étape Adversaire.
    private var searchQuery = ""
    private var players = listOf<PlayerEntity>()

    private val _goToCurrent = Channel<Unit>(Channel.CONFLATED)
    val goToCurrent = _goToCurrent.receiveAsFlow()

    private val _toast = MutableSharedFlow<Int>()
    val toast = merge(
        _toast,
        _state.map { it.brokenLineUps }.distinctUntilChanged().drop(1).map { R.string.addwar_error_player_engaged }
    )

    // Ids des wars en cours des rosters de l'équipe ; null tant que tous n'ont pas répondu (hors ligne).
    private val activeWarIds = MutableStateFlow<Set<String>?>(null)

    val state = combine(databaseRepository.getTeams(), databaseRepository.getPlayers(), activeWarIds) { teams, players, activeIds ->
            val team = dataStoreRepository.mkcTeam.firstOrNull()
            hostTeamId = team?.id?.toString()
            val ownRosters = dataStoreRepository.mkcPlayer.firstOrNull()
                ?.mkWorldRosters().orEmpty()
            hostRosterId = ownRosters.firstOrNull()?.rosterID?.toString()
            ownRosterIds = ownRosters.map { it.rosterID.toString() }.toSet()
            // Option off : seul le roster du compte est listé (relue à chaque ouverture) ; alliés conservés.
            val multiRoster = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
            val visiblePlayers = players.filter { multiRoster || it.isAlly || it.rosterId == hostRosterId }
                .map { it.releaseIfOrphan(activeIds) }
            // Équipe mono-roster : sa propre équipe n'est pas proposée comme adversaire.
            val hostIsMono = (team?.mkWorldRosters()?.size ?: 0) <= 1
            val teams = teams.filterNot { hostIsMono && it.id == hostTeamId }
            this.teams = teams
            this.players = visiblePlayers
            val engagedIds = visiblePlayers.filter { it.isEngaged }.map { it.id }.toSet()
            // La saisie survit aux réémissions (synchro, reprise de collecte) : on ne rafraîchit que les listes.
            _state.updateAndGet { current ->
                val selectedIds = current.selectedPlayerIds - engagedIds
                // Pendant la création, ces engagements sont les nôtres.
                val lineUpBroken = !current.isCreating && selectedIds.size < current.selectedPlayerIds.size
                current.copy(
                    // Un joueur retiré au Récap ramène aux Joueurs, les autres restent sélectionnés.
                    step = if (lineUpBroken && current.step == 2) 1 else current.step,
                    isLoaded = true,
                    brokenLineUps = current.brokenLineUps + if (lineUpBroken) 1 else 0,
                    teamList = visibleTeams(current.teamSelected.orEmpty()),
                    selectedPlayerIds = selectedIds,
                    playerList = visiblePlayers.map { PlayerSelector(it, it.id in selectedIds) }.groupBy { selector ->
                        val rosterId = selector.player.rosterId
                        rosterId to team?.rosters?.firstOrNull { it.id.toString() == rosterId }?.name.orEmpty()
                    },
                    buttonEnabled = visiblePlayers.count { it.id in selectedIds } == ScoringConstants.LINEUP_SIZE,
                    playerAvatars = visiblePlayers.mapNotNull { player ->
                        player.avatar?.let { player.id to it }
                    }.toMap()
                )
            }
        }
        .mergedStateIn(viewModelScope, _state)

    // Le currentWar en cache peut dater d'une war terminée sur un autre appareil : relu à l'ouverture.
    private val currentWarRefresh = viewModelScope.launch { warPlayersUseCase.refreshCurrentWars() }

    init {
        viewModelScope.launch {
            warPlayersUseCase.activeWarIds().collect { activeWarIds.value = it }
        }
    }

    /**
     * Bascule 12↔24 sans re-navigation : le nombre d'adversaires change (1 vs 3),
     * d'où la remise à zéro complète de la sélection (retour à l'étape 1).
     */
    fun onModeChange(is24p: Boolean) {
        if (is24p == this.is24p) return
        this.is24p = is24p
        resetOpponentSelection()
    }

    /**
     * Navigation entre étapes : un retour en arrière annule la sélection de l'étape
     * rejointe (Adversaire = reset complet, Joueurs = line-up) ; aller en avant ne réinitialise rien.
     */
    fun onStepChange(step: Int) {
        val current = _state.value.step
        when {
            step >= current -> _state.value = _state.value.copy(step = step)
            step == 0 -> resetOpponentSelection()
            else -> resetPlayerSelection()
        }
    }

    /**
     * Retour à l'étape Adversaire = remise à zéro complète (adversaires ET line-up). Mutualisé
     * entre [onModeChange] et [onStepChange] (≥ 2 appelants).
     */
    private fun resetOpponentSelection() {
        _state.value = _state.value.copy(
            step = 0,
            is24p = is24p,
            teamList = visibleTeams(listOf()),
            teamSelected = null,
            rostersSelected = listOf(),
            opponentPreviews = listOf(),
            nextButtonEnabled = false,
            expandedRosterTeamId = null,
            expandedRosters = listOf(),
            // Repart d'une line-up vierge (retour à la première étape = restart complet).
            selectedPlayerIds = emptySet(),
            playerList = _state.value.playerList.mapValues { (_, list) ->
                list.map { it.copy(isSelected = false) }
            },
            buttonEnabled = false,
            tournament = null
        )
    }

    /** Remet la line-up et le tournoi du Récap à zéro (retour arrière vers l'étape Joueurs). */
    private fun resetPlayerSelection() {
        _state.value = _state.value.copy(
            step = 1,
            selectedPlayerIds = emptySet(),
            playerList = _state.value.playerList.mapValues { (_, list) ->
                list.map { it.copy(isSelected = false) }
            },
            buttonEnabled = false,
            tournament = null
        )
    }

    /** Tournoi choisi au Récap (`null` = amical). */
    fun onTournamentSelected(tournament: Tournament?) {
        _state.value = _state.value.copy(tournament = tournament)
    }

    /** Replie le sélecteur de roster inline éventuellement déplié (étape 1). */
    fun collapseRosterPicker() {
        _state.value = _state.value.copy(expandedRosterTeamId = null, expandedRosters = listOf())
    }

    /** Équipes proposées : hors [selected] et filtrées par le terme de recherche courant. */
    private fun visibleTeams(selected: List<TeamEntity>): List<TeamEntity> {
        val query = searchQuery.normalized()
        val selectedIds = selected.map { it.id }.toSet()
        val available = teams.filterNot { it.id in selectedIds }
        if (query.isEmpty()) return available
        return available.filter { team ->
            team.tag.normalized().contains(query)
                    || team.name.normalized().contains(query)
                    || team.rosters.any {
                it.name.normalized().contains(query) || it.tag.normalized().contains(query)
            }
        }.sortedBy { it.name }
    }

    fun onSearchTeam(search: String) {
        searchQuery = search
        _state.value = _state.value.copy(teamList = visibleTeams(_state.value.teamSelected.orEmpty()))
    }

    fun onTeamSelected(team: TeamEntity) {
        // Rosters résolus localement (TeamEntity.rosters), sans appel réseau.
        when {
            // Plusieurs rosters mkworld : déplie le sélecteur inline (2ᵉ clic → replie).
            team.rosters.size > 1 -> _state.value = _state.value.copy(
                expandedRosterTeamId = team.id.takeIf { it != _state.value.expandedRosterTeamId },
                // Notre propre roster n'est pas sélectionnable comme adversaire.
                expandedRosters = team.rosters.filterNot { it.id in ownRosterIds }
            )
            // Un seul roster (ou aucun → fallback teamId) : retenu directement.
            else -> commitTeam(team, team.rosters.firstOrNull())
        }
    }

    /** Valide le roster [roster] choisi dans le sélecteur inline d'une équipe multi-rosters. */
    fun onRosterSelected(team: TeamEntity, roster: RosterInfo) {
        commitTeam(team, roster)
    }

    private fun commitTeam(team: TeamEntity, roster: RosterInfo?) {
        val current = _state.value
        // Garde d'unicité : pas d'ajout en double (double-clic). État courant =
        // source de vérité unique → teamSelected/rostersSelected restent alignés.
        if (current.teamSelected.orEmpty().any { it.id == team.id }) return
        val selectedTeams = current.teamSelected.orEmpty() + team
        val selectedRosterMetas = current.rostersSelected + roster
        // Preview de l'adversaire : nom/tag du roster, avatar de l'équipe.
        val previews = current.opponentPreviews + OpponentPreview(
            name = roster?.name ?: team.name,
            tag = roster?.tag ?: team.tag,
            logo = team.logo,
            color = team.color
        )
        val allOpponentsPicked = selectedTeams.size == current.opponentCount
        // Moins de 6 joueurs disponibles : la line-up sera impossible, on le dit.
        if (allOpponentsPicked) viewModelScope.launch { warnIfNotEnoughPlayers() }
        _state.value = current.copy(
            // À l'issue de la sélection complète, on bascule sur l'étape Joueurs.
            step = if (allOpponentsPicked) 1 else 0,
            teamList = when (allOpponentsPicked) {
                false -> visibleTeams(selectedTeams)
                else -> listOf()
            },
            teamSelected = selectedTeams,
            rostersSelected = selectedRosterMetas,
            opponentPreviews = previews,
            nextButtonEnabled = allOpponentsPicked,
            expandedRosterTeamId = null,
            expandedRosters = listOf()
        )
    }

    private suspend fun warnIfNotEnoughPlayers() {
        // Attend la relecture des currentWar et les wars en cours ; au-delà de 5 s (hors ligne), Room fait foi.
        withTimeoutOrNull(5_000L) {
            currentWarRefresh.join()
            activeWarIds.first { it != null }
        }
        val visibleIds = players.map { it.id }.toSet()
        val available = databaseRepository.getPlayers().firstOrNull().orEmpty()
            .count { it.id in visibleIds && !it.releaseIfOrphan(activeWarIds.value).isEngaged }
        if (available < ScoringConstants.LINEUP_SIZE) _toast.emit(R.string.addwar_error_not_enough_players)
    }

    fun onRemoveTeam() {
        val selectedTeams = _state.value.teamSelected.orEmpty().toMutableList().apply { if (isNotEmpty()) removeAt(lastIndex) }
        val selectedRosterMetas = _state.value.rostersSelected.toMutableList().apply { if (isNotEmpty()) removeAt(lastIndex) }
        val previews = _state.value.opponentPreviews.toMutableList().apply { if (isNotEmpty()) removeAt(lastIndex) }
        _state.value = _state.value.copy(
            teamList = visibleTeams(selectedTeams),
            teamSelected = selectedTeams,
            rostersSelected = selectedRosterMetas,
            opponentPreviews = previews,
            nextButtonEnabled = selectedTeams.size == _state.value.opponentCount
        )
    }

    fun onPlayerSelected(player: PlayerEntity) {
        val current = _state.value
        val selectedIds = when (player.id in current.selectedPlayerIds) {
            true -> current.selectedPlayerIds - player.id
            else -> current.selectedPlayerIds + player.id
        }
        val newValues = current.playerList.mapValues { (_, list) ->
            list.map { it.copy(isSelected = it.player.id in selectedIds) }
        }
        // 6 joueurs → bascule auto sur le Récap ; en retirer un ramène à l'étape Joueurs.
        val complete = newValues.values.flatten().count { it.isSelected } == ScoringConstants.LINEUP_SIZE
        _state.value = current.copy(
            step = if (complete) 2 else 1,
            selectedPlayerIds = selectedIds,
            playerList = newValues,
            buttonEnabled = complete
        )
    }

    fun createWar() {
        if (_state.value.isCreating) return
        // Saisie figée au clic : une réémission ou un retour pendant l'écriture ne la modifie pas.
        val form = _state.value
        _state.value = form.copy(isCreating = true)
        viewModelScope.launch {
            var ok = false
            try {
                ok = createWarInternal(form)
            } finally {
                // Couvre aussi l'annulation et les exceptions : le bouton ne reste jamais bloqué.
                if (!ok) _state.value = _state.value.copy(isCreating = false)
            }
        }
    }

    /** Retourne true si la war est créée ; false sur tout refus ou échec (toast dans les deux cas). */
    private suspend fun createWarInternal(form: State): Boolean {
        if (dataStoreRepository.mkcTeam.firstOrNull() == null) {
            _toast.emit(R.string.addwar_error_no_team)
            return false
        }
        // Garde de droits : Admin/Leader seulement, aucune écriture sinon.
        val role = currentRoleUseCase.currentRoleOrNull()
        if (role == null) {
            _toast.emit(R.string.addwar_error_offline)
            return false
        }
        if (role < Role.ADMIN) {
            _toast.emit(R.string.team_role_insufficient)
            return false
        }
        val roster = dataStoreRepository.mkcPlayer.firstOrNull()
            ?.mkWorldRoster()?.rosterID?.toString()
        if (roster == null) {
            _toast.emit(R.string.addwar_error_no_roster)
            return false
        }
        // Refus si une war existe déjà (locale ou RTDB) ; lecture RTDB sans réponse = hors-ligne.
        if (dataStoreRepository.war.firstOrNull() != null) {
            _toast.emit(R.string.addwar_error_war_exists)
            return false
        }
        // Timeout distinct de « nœud absent » (le flow émet null dans ce cas).
        val remote = try {
            withTimeoutOrNull(5_000L) {
                firebaseRepository.listenToCurrentWar(roster).map { Optional.ofNullable(it) }.first()
            }
        } catch (_: DatabaseException) {
            _toast.emit(R.string.addwar_error_read)
            return false
        }
        if (remote == null) {
            _toast.emit(R.string.addwar_error_offline)
            return false
        }
        if (remote.isPresent) {
            _toast.emit(R.string.addwar_error_war_exists)
            return false
        }
        // Ids d'opposant dérivés de l'état : rosterId mkworld retenu, sinon
        // fallback teamId, alignés index par index sur teamSelected.
        val selectedTeams = form.teamSelected.orEmpty()
        val opponents = form.rostersSelected.mapIndexed { index, rosterMeta ->
            rosterMeta?.id ?: selectedTeams.getOrNull(index)?.id.orEmpty()
        }
        val teams = listOf(roster) + opponents
        val war = War(
            id = System.currentTimeMillis(),
            teamHost = roster,
            teamOpponent = opponents,
            tracks = listOf(),
            penalties = listOf(),
            scores = teams.map { WarScore(teamId = it, score = 0) },
            tournamentId = form.tournament?.name
        )
        // Debug : vidage différé armé depuis le menu Debug.
        if (dataStoreRepository.consumeClearTeamOnWarStart()) dataStoreRepository.clearTeam()
        val team = dataStoreRepository.mkcTeam.firstOrNull()
        if (team == null) {
            _toast.emit(R.string.addwar_error_no_team)
            return false
        }
        // Première war d'une équipe sans saison : la saison 1 démarre à la date de la war.
        if (!seasonRepository.startFirstSeasonIfNone(team.id.toString(), war.id)) {
            _toast.emit(R.string.addwar_error_season)
            return false
        }
        // Écritures menées à terme même si l'écran est détruit.
        return withContext(NonCancellable) {
            // La relecture d'ouverture ne doit pas écraser les currentWar écrits ci-dessous.
            currentWarRefresh.cancelAndJoin()
            val teamId = team.id.toString()
            val lineUp = form.selectedPlayers
            lineUp.forEachIndexed { index, player ->
                if (!firebaseRepository.updatePlayerCurrentWar(teamId, player, war.id.toString())) {
                    // Pas de war : libère les joueurs déjà écrits.
                    lineUp.take(index).forEach { firebaseRepository.releaseCurrentWar(teamId, it.id, it.isAlly) }
                    _toast.emit(R.string.addwar_error_offline)
                    return@withContext false
                }
            }
            databaseRepository.writeLineUp(lineUp.associate { it.id to war.id.toString() })
            dataStoreRepository.setCurrentWar(war)
            firebaseRepository.writeCurrentWar(war)
            _goToCurrent.send(Unit)
            true
        }
    }

}
