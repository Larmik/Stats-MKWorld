package fr.harmoniamk.statsmkworld.screen.addWar

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.ALLY_ROSTER_ID
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.isEngaged
import fr.harmoniamk.statsmkworld.extension.toTeamColor
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.local.RosterInfo
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKEmptyState
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKStepper
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.TournamentBadge
import fr.harmoniamk.statsmkworld.ui.cells.MKListRow
import fr.harmoniamk.statsmkworld.ui.cells.MKListRowCheck
import fr.harmoniamk.statsmkworld.ui.cells.MKListRowChevron
import fr.harmoniamk.statsmkworld.ui.cells.playerAvatarColor
import fr.harmoniamk.statsmkworld.ui.stats.Eyebrow
import fr.harmoniamk.statsmkworld.ui.stats.ProgressCard
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf

/**
 * Création de war — wizard `Adversaire` → `Joueurs` → `Récap`, étape pilotée par le
 * [AddWarViewModel] (aucune re-navigation).
 */
@Composable
fun AddWarScreen(
    viewModel: AddWarViewModel,
    onBack: () -> Unit,
    onCurrentWar: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Champ de recherche : pur état UI éphémère survivant à la rotation.
    var searchTeam by rememberSaveable { mutableStateOf("") }
    // Champ restauré après la mort du process : le VM refiltre.
    LaunchedEffect(Unit) { if (searchTeam.isNotEmpty()) viewModel.onSearchTeam(searchTeam) }

    LaunchedEffect(Unit) {
        viewModel.goToCurrent.collect { onCurrentWar() }
    }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.toast.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    // Retour étape-conscient, partagé back système + appbar.
    val handleBack: () -> Unit = {
        when {
            // Création en cours : quitter annulerait les écritures.
            state.isCreating -> Unit
            // Sélecteur de roster déplié → le replier.
            state.expandedRosterTeamId != null -> viewModel.collapseRosterPicker()
            // Étape avancée → revenir à la précédente.
            state.step > 0 -> viewModel.onStepChange(state.step - 1)
            // Étape 1 avec un adversaire déjà retenu → le retirer.
            state.teamSelected?.isNotEmpty() == true -> viewModel.onRemoveTeam()
            else -> onBack()
        }
    }
    BackHandler { handleBack() }

    BaseScreen(title = stringResource(R.string.addwar_title), onBack = handleBack, modifier = Modifier.fillMaxSize()) {
        // Segmenté 12/24 masqué temporairement : création en 12p seulement pour la
        // MEP. Ne PAS supprimer (à réactiver plus tard).
        // MKSegmentedSelector(
        //     items = listOf(
        //         stringResource(R.string.mode_12_players),
        //         stringResource(R.string.mode_24_players)
        //     ),
        //     page = if (state.is24p) 1 else 0,
        //     onClick = { selected -> viewModel.onModeChange(selected == 1) }
        // )
        // Spacer(Modifier.height(Spacing.s11))
        // Création en cours : contenu masqué (évite le retour visuel à l'étape 1 avant la navigation).
        if (state.isCreating) {
            CircularProgressIndicator()
            return@BaseScreen
        }
        // Stepper cliquable : Joueurs gaté par adversaire complet ; Récap par adversaire + 6 joueurs.
        MKStepper(
            steps = listOf(
                stringResource(R.string.addwar_step_opponent),
                stringResource(R.string.addwar_step_players),
                stringResource(R.string.addwar_step_recap)
            ),
            step = state.step,
            enabled = { index ->
                when (index) {
                    // Adversaire : toujours ; Joueurs : adversaire complet ; Récap :
                    // adversaire complet ET line-up complète (exactement 6 joueurs).
                    0 -> true
                    1 -> state.nextButtonEnabled
                    else -> state.nextButtonEnabled && state.buttonEnabled
                }
            },
            onStepClick = viewModel::onStepChange
        )
        Spacer(Modifier.height(Spacing.s13))

        when (state.step) {
            0 -> OpponentStep(
                state = state,
                search = searchTeam,
                onSearch = {
                    searchTeam = it
                    viewModel.onSearchTeam(it)
                },
                onTeamSelected = viewModel::onTeamSelected,
                onRosterSelected = viewModel::onRosterSelected
            )
            1 -> PlayersStep(
                state = state,
                onPlayerSelected = viewModel::onPlayerSelected
            )
            else -> RecapStep(
                state = state,
                onPrevious = { viewModel.onStepChange(1) },
                onTournamentSelected = viewModel::onTournamentSelected,
                onStart = viewModel::createWar
            )
        }
    }
}

// Emplacement du logo des lignes de tournoi du Récap (logos larges, libellés alignés).
private val TournamentLogoWidth = 72.dp

/** Étape 1 — recherche + liste d'équipes (avec sélecteur de roster inline). */
@Composable
private fun ColumnScope.OpponentStep(
    state: AddWarViewModel.State,
    search: String,
    onSearch: (String) -> Unit,
    onTeamSelected: (TeamEntity) -> Unit,
    onRosterSelected: (TeamEntity, RosterInfo) -> Unit
) {
    val searchDescription = stringResource(R.string.addwar_search_team_desc)
    LazyColumn(
        Modifier.fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(Spacing.s11)
    ) {
        item {
            MKTextField(
                baseModifier = Modifier.semantics { contentDescription = searchDescription },
                value = search,
                onValueChange = onSearch,
                placeHolderRes = R.string.addwar_search_team,
                backgroundColor = Colors.blackAlphaed
            )
        }
        item {
            Eyebrow(stringResource(R.string.addwar_select_opponent))
        }
        if (state.teamList.isEmpty()) item {
            when {
                !state.isLoaded -> CircularProgressIndicator()
                search.isNotEmpty() -> MKEmptyState(R.string.search_no_result)
                else -> MKEmptyState(R.string.addwar_no_team_available)
            }
        }
        items(state.teamList, key = { it.id }) { team ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                val rosterCount = team.rosters.size
                MKListRow(
                    modifier = Modifier.fillMaxWidth(),
                    initials = team.tag.take(3),
                    avatarColor = team.color.toTeamColor(),
                    avatarUrl = team.logo,
                    name = team.name,
                    subtitle = when {
                        rosterCount > 1 -> stringResource(R.string.addwar_rosters_count, rosterCount)
                        else -> "${stringResource(R.string.roster).lowercase()} · ${team.tag}"
                    },
                    onClick = { onTeamSelected(team) },
                    trailing = { MKListRowChevron() }
                )
                // Sélecteur de roster inline (équipe multi-rosters).
                if (state.expandedRosterTeamId == team.id) {
                    RosterPicker(
                        rosters = state.expandedRosters,
                        color = team.color,
                        onRosterSelected = { onRosterSelected(team, it) }
                    )
                }
            }
        }
        item {
            MKText(
                text = stringResource(R.string.addwar_roster_hint),
                style = TextStyles.reg12White55,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.s2)
            )
        }
    }
}

/** Sélecteur de roster déplié : cadre translucide + lignes rosters. */
@Composable
private fun RosterPicker(rosters: List<RosterInfo>, color: Int?, onRosterSelected: (RosterInfo) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MKShapes.card)
            .background(Colors.white30, MKShapes.card)
            .padding(Spacing.s11),
        verticalArrangement = Arrangement.spacedBy(Spacing.s7)
    ) {
        Eyebrow(stringResource(R.string.addwar_pick_roster))
        rosters.forEach { roster ->
            MKListRow(
                modifier = Modifier.fillMaxWidth(),
                initials = roster.tag.take(3),
                avatarColor = color.toTeamColor(),
                name = "${roster.name} — ${roster.tag}",
                subtitle = "${stringResource(R.string.roster).lowercase()} · ${roster.tag}",
                avatarSize = 28.dp,
                onClick = { onRosterSelected(roster) },
                trailing = { MKListRowChevron() }
            )
        }
    }
}

/**
 * Étape 2 — sélection des joueurs de ton roster. Aucun CTA :
 * la 6ᵉ sélection bascule automatiquement sur le Récap.
 */
@Composable
private fun ColumnScope.PlayersStep(
    state: AddWarViewModel.State,
    onPlayerSelected: (PlayerEntity) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(Spacing.s11)
    ) {
        // 1. Carte de progression (compteur + barre).
        item {
            ProgressCard(
                label = stringResource(R.string.addwar_progress, state.selectedPlayerCount, ScoringConstants.LINEUP_SIZE),
                fraction = (state.selectedPlayerCount.toFloat() / ScoringConstants.LINEUP_SIZE).coerceIn(0f, 1f),
                hint = stringResource(R.string.addwar_progress_hint),
                font = Fonts.Urbanist,
                trackColor = Colors.black24
            )
        }

        // 2. Ton roster : lignes sélectionnables (toggle pastille verte ✓).
        state.playerList.forEach { (roster, list) ->
            val (rosterId, rosterName) = roster
            item {
                Eyebrow(
                    when {
                        rosterId == ALLY_ROSTER_ID -> stringResource(R.string.allies)
                        rosterName.isEmpty() -> stringResource(R.string.roster)
                        else -> "${stringResource(R.string.addwar_your_roster)} · $rosterName"
                    }
                )
            }
            items(list, key = { it.player.id }) { selector ->
                // Engagé dans une autre war : visible mais grisé et non cliquable.
                val engaged = selector.player.isEngaged
                MKListRow(
                    modifier = when (engaged) {
                        true -> Modifier.fillMaxWidth().alpha(0.45f).semantics { disabled() }
                        else -> Modifier.fillMaxWidth()
                    },
                    initials = initialsOf(selector.player.name.displayName),
                    avatarColor = playerAvatarColor(selector.player.id),
                    avatarUrl = state.playerAvatars[selector.player.id],
                    name = selector.player.name.displayName,
                    onClick = if (engaged) null else ({ onPlayerSelected(selector.player) }),
                    selected = selector.isSelected,
                    trailing = { MKListRowCheck(selected = selector.isSelected) }
                )
            }
        }
    }
}

/**
 * Étape 3 — Récap : adversaire(s) (nom+tag roster, avatar équipe), tournoi optionnel
 * (« Aucun (amical) » par défaut) et 6 joueurs retenus, puis « Démarrer la war » ([onStart]).
 * « Précédent » revient aux Joueurs.
 */
@Composable
private fun ColumnScope.RecapStep(
    state: AddWarViewModel.State,
    onPrevious: () -> Unit,
    onTournamentSelected: (Tournament?) -> Unit,
    onStart: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxWidth().weight(1f),
        verticalArrangement = Arrangement.spacedBy(Spacing.s11)
    ) {
        // Adversaire(s) : nom/tag du roster, avatar de l'équipe.
        item { Eyebrow(stringResource(R.string.opponent)) }
        items(state.opponentPreviews, key = { "${it.tag}-${it.name}" }) { preview ->
            MKListRow(
                modifier = Modifier.fillMaxWidth(),
                initials = preview.tag.take(3),
                avatarColor = preview.color.toTeamColor(),
                avatarUrl = preview.logo,
                name = preview.name,
                subtitle = preview.tag
            )
        }

        // Tournoi : choix unique, fixé à la création (une war terminée n'est plus modifiable).
        item { Eyebrow(stringResource(R.string.addwar_recap_tournament)) }
        item(key = "tournament-none") {
            MKListRow(
                modifier = Modifier.fillMaxWidth(),
                name = stringResource(R.string.tournament_none),
                // Amical = pas de badge ; slot vide pour aligner les libellés sur les logos.
                leading = { Spacer(Modifier.width(TournamentLogoWidth)) },
                onClick = { onTournamentSelected(null) },
                selected = state.tournament == null,
                trailing = { MKListRowCheck(selected = state.tournament == null) }
            )
        }
        items(Tournament.entries, key = { it.name }) { tournament ->
            MKListRow(
                modifier = Modifier.fillMaxWidth(),
                name = stringResource(tournament.label),
                leading = {
                    Box(Modifier.width(TournamentLogoWidth), contentAlignment = Alignment.Center) {
                        TournamentBadge(tournament = tournament, height = 24.dp)
                    }
                },
                onClick = { onTournamentSelected(tournament) },
                selected = state.tournament == tournament,
                trailing = { MKListRowCheck(selected = state.tournament == tournament) }
            )
        }

        // Line-up : les 6 joueurs retenus.
        item { Eyebrow(stringResource(R.string.addwar_recap_players)) }
        items(state.selectedPlayers, key = { it.id }) { player ->
            MKListRow(
                modifier = Modifier.fillMaxWidth(),
                initials = initialsOf(player.name.displayName),
                avatarColor = playerAvatarColor(player.id),
                avatarUrl = state.playerAvatars[player.id],
                name = player.name.displayName,
                trailing = { MKListRowCheck(selected = true) }
            )
        }
    }
    // Pied : Précédent + CTA « Démarrer la war » (unique bouton de lancement du wizard).
    Spacer(Modifier.height(Spacing.s9))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
        MKButton(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.addwar_previous),
            onClick = onPrevious
        )
        MKButton(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.addwar_start_war),
            enabled = state.buttonEnabled && !state.isCreating,
            onClick = onStart
        )
    }
}
