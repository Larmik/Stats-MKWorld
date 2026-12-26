package fr.harmoniamk.statsmkworld.screen.addWar

import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import fr.harmoniamk.statsmkworld.extension.isAlly
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.mergeWith
import fr.harmoniamk.statsmkworld.extension.mkWorldRosters
import fr.harmoniamk.statsmkworld.extension.mkcentralUrl
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.model.firebase.WarScore
import fr.harmoniamk.statsmkworld.model.local.RosterInfo
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.network.mkcentral.MKCTeam
import fr.harmoniamk.statsmkworld.model.selectors.PlayerSelector
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.FirebaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.CurrentRoleUseCaseInterface
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Optional


@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = AddWarViewModel.Factory::class)
class AddWarViewModel @AssistedInject constructor(
    @Assisted initialIs24p: Boolean,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val currentRoleUseCase: CurrentRoleUseCaseInterface,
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
        val playerList: Map<String, List<PlayerSelector>> = mapOf(),
        val teamSelected: List<TeamEntity>? = null,
        // Rosters adverses retenus, alignés sur teamSelected (null = équipe sans roster
        // mkworld). Portent le nom/tag du roster ; l'avatar reste celui de l'équipe.
        val rostersSelected: List<RosterInfo?> = listOf(),
        val opponentPreviews: List<OpponentPreview> = listOf(),
        val buttonEnabled: Boolean = false,
        val nextButtonEnabled: Boolean = false,
        val warName: String? = null,
        // id de l'équipe dont le sélecteur de roster multi-rosters est déplié inline (null = aucun).
        val expandedRosterTeamId: String? = null,
        val expandedRosters: List<RosterInfo> = listOf(),
        // Photos MKCentral des joueurs (playerId → url préfixée, depuis PlayerEntity.avatar) ;
        // initiales en fallback quand absentes.
        val playerAvatars: Map<String, String> = emptyMap(),
        // Tournoi choisi au Récap (#103) ; null = war amicale (défaut).
        val tournament: Tournament? = null,
        // Création en cours : bloque le bouton « Démarrer » (anti double-clic).
        val isCreating: Boolean = false
    ) {
        /** Nombre d'adversaires attendus selon le mode (1 en 12p, 3 en 24p). */
        val opponentCount: Int get() = if (is24p) 3 else 1

        /** Nombre de joueurs actuellement sélectionnés (sur les 6 attendus). */
        val selectedPlayerCount: Int get() = playerList.values.flatten().count { it.isSelected }

        /** Joueurs actuellement sélectionnés (pour le récap de l'étape 3). */
        val selectedPlayers: List<PlayerEntity>
            get() = playerList.values.flatten().filter { it.isSelected }.map { it.player }
    }

    private companion object {
        const val REMOTE_CHECK_TIMEOUT_MS = 5_000L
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
    private var currentTeam: MKCTeam? = null
    private var rosterId: String? = null

    private val _goToCurrent = MutableSharedFlow<Unit>()
    val goToCurrent = _goToCurrent.asSharedFlow()

    private val _toast = MutableSharedFlow<Int>()
    val toast = _toast.asSharedFlow()

    val state = databaseRepository.getTeams()
        .combine(databaseRepository.getPlayers()) { teams, players ->
            val team = dataStoreRepository.mkcTeam.firstOrNull()
            hostTeamId = team?.id?.toString()
            val ownRosters = dataStoreRepository.mkcPlayer.firstOrNull()
                ?.rosters?.filter { it.game == "mkworld" }.orEmpty()
            hostRosterId = ownRosters.firstOrNull()?.rosterID?.toString()
            ownRosterIds = ownRosters.map { it.rosterID.toString() }.toSet()
            // Option off : seul le roster du compte est listé (relue à chaque ouverture) ; alliés conservés.
            val multiRoster = dataStoreRepository.multiRosterEnabled.firstOrNull() == true
            val visiblePlayers = players.filter { multiRoster || it.isAlly || it.rosterId == hostRosterId }
            // Équipe mono-roster : sa propre équipe n'est pas proposée comme adversaire.
            val hostIsMono = (team?.mkWorldRosters()?.size ?: 0) <= 1
            val teams = teams.filterNot { hostIsMono && it.id == hostTeamId }
            this.teams = teams
            this.players = visiblePlayers
            this.currentTeam = team
            State(
                is24p = is24p,
                teamList = visibleTeams(listOf()),
                isCreating = _state.value.isCreating,
                playerList = visiblePlayers.map { PlayerSelector(it, false) }.groupBy { selector ->
                    val roster = team?.rosters?.firstOrNull { it.id.toString() == selector.player.rosterId }
                    roster?.name.orEmpty()
                },
                playerAvatars = visiblePlayers.mapNotNull { player ->
                    player.avatar?.let { player.id to it.mkcentralUrl }
                }.toMap()
            )
        }
        .mergeWith(_state)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), _state.value)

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
        val current = state.value.step
        when {
            step >= current -> _state.value = state.value.copy(step = step)
            step == 0 -> resetOpponentSelection()
            else -> resetPlayerSelection()
        }
    }

    /**
     * Retour à l'étape Adversaire = remise à zéro complète (adversaires ET line-up). Mutualisé
     * entre [onModeChange] et [onStepChange] (≥ 2 appelants).
     */
    private fun resetOpponentSelection() {
        searchQuery = ""
        _state.value = state.value.copy(
            step = 0,
            is24p = is24p,
            teamList = visibleTeams(listOf()),
            teamSelected = null,
            rostersSelected = listOf(),
            opponentPreviews = listOf(),
            nextButtonEnabled = false,
            warName = null,
            expandedRosterTeamId = null,
            expandedRosters = listOf(),
            // Repart d'une line-up vierge (retour à la première étape = restart complet).
            playerList = state.value.playerList.mapValues { (_, list) ->
                list.map { it.copy(isSelected = false) }
            },
            buttonEnabled = false,
            tournament = null
        )
    }

    /** Remet la line-up et le tournoi du Récap à zéro (retour arrière vers l'étape Joueurs). */
    private fun resetPlayerSelection() {
        _state.value = state.value.copy(
            step = 1,
            playerList = state.value.playerList.mapValues { (_, list) ->
                list.map { it.copy(isSelected = false) }
            },
            buttonEnabled = false,
            tournament = null
        )
    }

    /** Tournoi choisi au Récap (`null` = amical). */
    fun onTournamentSelected(tournament: Tournament?) {
        _state.value = state.value.copy(tournament = tournament)
    }

    /** Replie le sélecteur de roster inline éventuellement déplié (étape 1). */
    fun collapseRosterPicker() {
        _state.value = state.value.copy(expandedRosterTeamId = null, expandedRosters = listOf())
    }

    /** Équipes proposées : hors [selected] et filtrées par le terme de recherche courant. */
    private fun visibleTeams(selected: List<TeamEntity>): List<TeamEntity> {
        val query = searchQuery.lowercase()
        val available = teams.filterNot { selected.contains(it) }
        if (query.isEmpty()) return available
        return available.filter { team ->
            team.tag.lowercase().contains(query)
                    || team.name.lowercase().contains(query)
                    || team.rosters.any {
                it.name.lowercase().contains(query) || it.tag.lowercase().contains(query)
            }
        }.sortedBy { it.name }
    }

    fun onSearchTeam(search: String) {
        searchQuery = search
        _state.value = state.value.copy(teamList = visibleTeams(state.value.teamSelected.orEmpty()))
    }

    fun onTeamSelected(team: TeamEntity) {
        // Rosters résolus localement (TeamEntity.rosters), sans appel réseau.
        when {
            // Plusieurs rosters mkworld : déplie le sélecteur inline (2ᵉ clic → replie).
            team.rosters.size > 1 -> _state.value = state.value.copy(
                expandedRosterTeamId = team.id.takeIf { it != state.value.expandedRosterTeamId },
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

    /** Tag du roster hôte mkworld (à défaut, tag de l'équipe) pour le nom de war. */
    private fun hostTag(): String? =
        currentTeam?.rosters?.firstOrNull { it.game == "mkworld" }?.tag ?: currentTeam?.tag

    // Nom de war : tags des rosters (adversaires) — cf. principe « afficher le roster ».
    private fun warName(rosters: List<RosterInfo?>, fallbackTeams: List<TeamEntity>): String {
        val opponents = rosters.mapIndexed { index, roster ->
            roster?.tag ?: fallbackTeams.getOrNull(index)?.tag.orEmpty()
        }
        return "${hostTag()} - ${opponents.joinToString(" - ")}"
    }

    private fun commitTeam(team: TeamEntity, roster: RosterInfo?) {
        val current = state.value
        // Garde d'unicité (#91 pt.9) : pas d'ajout en double (double-clic). État courant =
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
        if (allOpponentsPicked && players.size < 6) viewModelScope.launch { _toast.emit(R.string.addwar_error_not_enough_players) }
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
            warName = warName(selectedRosterMetas, selectedTeams),
            expandedRosterTeamId = null,
            expandedRosters = listOf()
        )
    }

    fun onRemoveTeam() {
        val selectedTeams = state.value.teamSelected.orEmpty().toMutableList().apply { if (isNotEmpty()) removeAt(lastIndex) }
        val selectedRosterMetas = state.value.rostersSelected.toMutableList().apply { if (isNotEmpty()) removeAt(lastIndex) }
        val previews = state.value.opponentPreviews.toMutableList().apply { if (isNotEmpty()) removeAt(lastIndex) }
        _state.value = state.value.copy(
            teamList = visibleTeams(selectedTeams),
            teamSelected = selectedTeams,
            rostersSelected = selectedRosterMetas,
            opponentPreviews = previews,
            nextButtonEnabled = selectedTeams.size == state.value.opponentCount,
            warName = warName(selectedRosterMetas, selectedTeams)
        )
    }

    fun onPlayerSelected(player: PlayerEntity) {
        val newValues = mutableMapOf<String, List<PlayerSelector>>()
        state.value.playerList.forEach { pair ->
            val newList = mutableListOf<PlayerSelector>()
            pair.value.forEach {
                when (it.player.id == player.id) {
                    true -> newList.add(it.copy(isSelected = !it.isSelected))
                    else -> newList.add(it)
                }
            }
            newValues[pair.key] = newList
        }
        // 6 joueurs → bascule auto sur le Récap ; en retirer un ramène à l'étape Joueurs.
        val complete = newValues.flatMap { it.value }.count { it.isSelected } == 6
        _state.value = state.value.copy(
            step = if (complete) 2 else 1,
            playerList = newValues,
            buttonEnabled = complete
        )
    }

    fun createWar() {
        if (_state.value.isCreating) return
        _state.value = _state.value.copy(isCreating = true)
        viewModelScope.launch {
            var ok = false
            try {
                ok = createWarInternal()
            } finally {
                // Couvre aussi l'annulation et les exceptions : le bouton ne reste jamais bloqué.
                if (!ok) _state.value = _state.value.copy(isCreating = false)
            }
        }
    }

    /** Retourne true si la war est créée ; false sur tout refus ou échec (refus de droits silencieux, toast sur échec). */
    private suspend fun createWarInternal(): Boolean {
        // Garde de droits : Admin/Leader seulement, aucune écriture sinon.
        if (currentRoleUseCase.currentRole() < Role.ADMIN) return false
        val roster = dataStoreRepository.mkcPlayer.firstOrNull()
            ?.rosters?.firstOrNull { it.game == "mkworld" }?.rosterID?.toString()
        if (roster == null) {
            _toast.emit(R.string.addwar_error_no_roster)
            return false
        }
        rosterId = roster
        // Refus si une war existe déjà (locale ou RTDB) ; lecture RTDB sans réponse = hors-ligne.
        if (dataStoreRepository.war.firstOrNull() != null) {
            _toast.emit(R.string.addwar_error_war_exists)
            return false
        }
        // Timeout distinct de « nœud absent » (le flow émet null dans ce cas).
        val remote = withTimeoutOrNull(REMOTE_CHECK_TIMEOUT_MS) {
            firebaseRepository.listenToCurrentWar(roster).map { Optional.ofNullable(it) }.first()
        }
        if (remote == null) {
            _toast.emit(R.string.addwar_error_offline)
            return false
        }
        if (remote.isPresent) {
            _toast.emit(R.string.addwar_error_war_exists)
            return false
        }
        // Ids d'opposant dérivés de l'état (#91 pt.9) : rosterId mkworld retenu, sinon
        // fallback teamId, alignés index par index sur teamSelected.
        val currentState = state.value
        val selectedTeams = currentState.teamSelected.orEmpty()
        val opponents = currentState.rostersSelected.mapIndexed { index, rosterMeta ->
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
            tournamentId = currentState.tournament?.name
        )
        // Debug : vidage différé armé depuis le menu Debug (CT-8.3).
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
        _state.value.playerList.flatMap { it.value }.filter { it.isSelected }.forEach {
            when (it.player.rosterId) {
                ALLY_ROSTER_ID -> firebaseRepository.updateAllyCurrentWar(
                    teamId = team.id.toString(),
                    user = User(
                        id = it.player.id,
                        currentWar = war.id.toString(),
                        role = it.player.role,
                        name = it.player.name,
                        discordId = it.player.discordId
                    )
                )
                else -> firebaseRepository.updateUserCurrentWar(
                    teamId = team.id.toString(),
                    user = User(
                        id = it.player.id,
                        currentWar = war.id.toString(),
                        role = it.player.role,
                        name = it.player.name,
                        discordId = it.player.discordId
                    )
                )
            }
            databaseRepository.updateUser(it.player.id, war.id.toString())
        }
        dataStoreRepository.setCurrentWar(war)
        firebaseRepository.writeCurrentWar(war)
        _goToCurrent.emit(Unit)
        return true
    }

}
