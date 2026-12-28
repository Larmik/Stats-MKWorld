package fr.harmoniamk.statsmkworld.screen.currentWar

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.isEngaged
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.selectors.PlayerSelector
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKEmptyState
import fr.harmoniamk.statsmkworld.ui.MKLoaderDialog
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.MKListRow
import fr.harmoniamk.statsmkworld.ui.cells.MKListRowCheck
import fr.harmoniamk.statsmkworld.ui.cells.TeamCrest
import fr.harmoniamk.statsmkworld.ui.cells.playerAvatarColor
import fr.harmoniamk.statsmkworld.ui.stats.Eyebrow
import fr.harmoniamk.statsmkworld.ui.stats.StatCard
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf
import kotlinx.coroutines.launch

/**
 * Écran « ACTIONS » de la war en cours. Trois onglets (segmenté partagé, état local
 * `rememberSaveable`) : Pénalités (grille équipe/montant, sélection unique,
 * liste des pénalités saisies avec retrait),
 * Remplacement (sortant/entrant), Annuler (confirmation + suppression de la war).
 */
@Composable
fun CurrentWarActionsScreen(
    viewModel: CurrentWarActionsViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onBackToWelcome: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        launch { viewModel.toast.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() } }
        launch { viewModel.backToWelcome.collect { onBackToWelcome() } }
        launch { viewModel.onBack.collect { onBack() } }
    }

    if (state.isSubstituting) MKLoaderDialog(stringResource(R.string.sub_loading))

    BaseScreen(title = stringResource(R.string.actions), onBack = onBack, modifier = Modifier.fillMaxSize()) {
        MKSegmentedSelector(
            items = listOf(
                stringResource(R.string.penalties),
                stringResource(R.string.substitution),
                stringResource(R.string.cancel_war)
            ),
            page = tab,
            onClick = { tab = it }
        )
        Spacer(Modifier.height(Spacing.s16))
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.s11)
        ) {
            when (tab) {
                0 -> PenaltiesPanel(state, viewModel, onBack)
                1 -> SubPanel(state, viewModel, onBack)
                else -> CancelPanel(viewModel, onBack)
            }
        }
    }
}

/** Onglet Pénalités : hint + grille par équipe/montant + CTA Valider / Annuler + pénalités saisies. */
@Composable
private fun ColumnScope.PenaltiesPanel(
    state: CurrentWarActionsViewModel.State,
    viewModel: CurrentWarActionsViewModel,
    onBack: () -> Unit
) {
    val teams = listOfNotNull(state.teamHost) + state.teamOpponent.orEmpty()
    MKText(
        text = stringResource(R.string.penalties_hint),
        style = TextStyles.reg12White55,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth()
    )
    // Une colonne par équipe (hôte + adverse(s)) empilant ses montants −10/−15/−20. Sélection
    // unique toutes équipes confondues ; `groupBy` conserve l'ordre de première apparition.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        state.penalties.orEmpty().groupBy { it.penalty.teamId }.forEach { (teamId, teamPenalties) ->
            val teamName = teams.singleOrNull { it.id == teamId }?.name.orEmpty()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                MKText(
                    text = teamName,
                    style = TextStyles.bold12White,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                teamPenalties.forEach { selector ->
                    PenaltyTile(
                        modifier = Modifier.fillMaxWidth(),
                        label = "-${selector.penalty.amount}",
                        selected = selector.isSelected,
                        onClick = { viewModel.onPenaltySelected(selector) }
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(Spacing.s5))
    ActionButtons(
        primaryLabel = stringResource(R.string.validate),
        primaryEnabled = state.penalties?.any { it.isSelected } == true,
        onPrimary = {
            viewModel.onPenaltyValidated()
        },
        onCancel = {
            viewModel.clearPenalties()
            onBack()
        }
    )
    state.war?.penalties?.takeIf { it.isNotEmpty() }?.let { penalties ->
        Spacer(Modifier.height(Spacing.s9))
        Eyebrow(stringResource(R.string.penalties_entered))
        penalties.forEach { penalty ->
            val team = teams.singleOrNull { it.id == penalty.teamId }
            MKListRow(
                modifier = Modifier.fillMaxWidth(),
                name = team?.name.orEmpty(),
                subtitle = "-${penalty.amount}",
                leading = { TeamCrest(team, 34.dp) },
                trailing = {
                    if (state.isCreator) MKButton(
                        text = stringResource(R.string.remove),
                        onClick = { viewModel.onPenaltyRemoved(penalty) }
                    )
                }
            )
        }
    }
}

/** Tuile de pénalité : fond translucide clair, `blackAlphaed` quand sélectionnée (texte blanc). */
@Composable
private fun PenaltyTile(
    modifier: Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val background = if (selected) Colors.blackAlphaed else Colors.white30
    val border = if (selected) Colors.white else Colors.whiteBorderSoft
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(MKShapes.chip)
            .background(background, MKShapes.chip)
            .border(1.dp, border, MKShapes.chip)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s12, horizontal = Spacing.s8),
        contentAlignment = Alignment.Center
    ) {
        MKText(text = label, style = TextStyles.urbanist14White, maxLines = 1)
    }
}

/** Onglet Remplacement : joueur sortant / entrant + CTA Remplacer / Annuler. */
@Composable
private fun ColumnScope.SubPanel(
    state: CurrentWarActionsViewModel.State,
    viewModel: CurrentWarActionsViewModel,
    onBack: () -> Unit
) {
    Eyebrow(stringResource(R.string.outgoing_player))
    if (state.currentPlayers?.isEmpty() == true) MKEmptyState(R.string.sub_no_outgoing)
    state.currentPlayers.orEmpty().forEach { selector ->
        PlayerSelectRow(selector) { viewModel.onOldPlayerSelected(selector.player) }
    }
    Spacer(Modifier.height(Spacing.s9))
    Eyebrow(stringResource(R.string.incoming_player))
    if (state.otherPlayers?.isEmpty() == true) MKEmptyState(R.string.sub_no_incoming)
    state.otherPlayers.orEmpty().forEach { selector ->
        // Engagé dans une autre war : visible mais grisé et non cliquable.
        PlayerSelectRow(selector, enabled = !selector.player.isEngaged) { viewModel.onNewPlayerSelected(selector.player) }
    }
    Spacer(Modifier.height(Spacing.s5))
    ActionButtons(
        primaryLabel = stringResource(R.string.substitute),
        primaryEnabled = (state.war?.tracks?.size ?: 0) < ScoringConstants.TRACKS_PER_WAR &&
                state.currentPlayers.orEmpty().any { it.isSelected } &&
                state.otherPlayers.orEmpty().any { it.isSelected },
        onPrimary = viewModel::onSub,
        onCancel = onBack
    )
}

/** Ligne joueur sélectionnable ([MKListRow] partagée) : pastille ✓ verte si choisi. */
@Composable
private fun PlayerSelectRow(selector: PlayerSelector, enabled: Boolean = true, onClick: () -> Unit) {
    MKListRow(
        modifier = if (enabled) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().alpha(0.45f).semantics { disabled() },
        initials = initialsOf(selector.player.name.displayName),
        avatarColor = playerAvatarColor(selector.player.id),
        name = selector.player.name.displayName,
        // Photo de profil MKCentral si dispo, sinon initiales.
        avatarUrl = selector.player.avatar,
        onClick = onClick.takeIf { enabled },
        selected = selector.isSelected,
        trailing = { MKListRowCheck(selected = selector.isSelected) }
    )
}

/** Onglet Annuler : carte de confirmation + bouton danger (supprime la war). */
@Composable
private fun ColumnScope.CancelPanel(
    viewModel: CurrentWarActionsViewModel,
    onBack: () -> Unit
) {
    StatCard {
        Eyebrow(stringResource(R.string.cancel_war))
        Spacer(Modifier.height(Spacing.s8))
        MKText(
            text = stringResource(R.string.cancel_war_hint),
            style = TextStyles.reg12White55,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
    }
    Spacer(Modifier.height(Spacing.s2))
    // Deux actions sur une ligne, largeurs égales (weight 1f). Le bouton danger suit
    // le style unique de MKButton.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
        MKButton(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.delete_war),
            onClick = viewModel::cancelWar
        )
        MKButton(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.cancel),
            onClick = onBack
        )
    }
}

/** Pied d'onglet : CTA principal + bouton Annuler secondaire. */
@Composable
private fun ActionButtons(
    primaryLabel: String,
    primaryEnabled: Boolean,
    onPrimary: () -> Unit,
    onCancel: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
        MKButton(
            modifier = Modifier.weight(1f),
            text = primaryLabel,
            enabled = primaryEnabled,
            onClick = onPrimary
        )
        MKButton(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.cancel),
            onClick = onCancel
        )
    }
}
