package fr.harmoniamk.statsmkworld.screen.addTrack

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.diffColor
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.positionColor
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.local.Maps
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
import fr.harmoniamk.statsmkworld.ui.cells.MKTrackCell
import fr.harmoniamk.statsmkworld.ui.cells.PlayerShockCell
import fr.harmoniamk.statsmkworld.ui.cells.TrackCellHeight
import fr.harmoniamk.statsmkworld.ui.cells.TrackHeaderCard
import fr.harmoniamk.statsmkworld.ui.stats.ProgressCard

/**
 * Ajout d'une course dans la war en cours — wizard `Circuit` → (`Intermission` 24p) →
 * `Positions` → `Résumé`, étape pilotée par le [AddTrackViewModel] (retour arrière réinitialise
 * l'étape rejointe ; aux Positions, le back annule d'abord la dernière position saisie).
 * Graphe racine par-dessus CurrentWar → pas de bottombar.
 */
@Composable
fun AddTrackScreen(viewModel: AddTrackViewModel = hiltViewModel(), onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Champ de recherche : pur état UI éphémère survivant à la rotation.
    var search by rememberSaveable { mutableStateOf("") }
    // Champ restauré après la mort du process : le VM refiltre.
    LaunchedEffect(Unit) { if (search.isNotEmpty()) viewModel.onSearch(search) }

    LaunchedEffect(Unit) {
        viewModel.backToWar.collect { onBack() }
    }

    // Retour étape-conscient, partagé back système + appbar.
    val handleBack: () -> Unit = {
        when {
            // Positions en cours de saisie → annule la dernière sélection, une par une.
            state.step == state.stepPositions && state.selectedPositions.isNotEmpty() ->
                viewModel.onUndoLastPosition()
            // Étape avancée → revenir à la précédente (réinitialise l'étape rejointe).
            state.step > 0 -> viewModel.onStepChange(state.step - 1)
            else -> onBack()
        }
    }
    BackHandler { handleBack() }

    BaseScreen(title = stringResource(R.string.addtrack_title), onBack = handleBack, modifier = Modifier.fillMaxSize()) {
        // Libellés d'étapes selon le mode : Intermission seulement en 24p (3 étapes en 12p, 4 en 24p).
        val steps = when (state.is24p) {
            true -> listOf(
                stringResource(R.string.track),
                stringResource(R.string.addtrack_step_intermission),
                stringResource(R.string.addtrack_step_positions),
                stringResource(R.string.addtrack_step_summary)
            )
            else -> listOf(
                stringResource(R.string.track),
                stringResource(R.string.addtrack_step_positions),
                stringResource(R.string.addtrack_step_summary)
            )
        }
        MKStepper(
            steps = steps,
            step = state.step,
            enabled = { index ->
                when (index) {
                    // Circuit : toujours ; Intermission/Positions : circuit choisi ;
                    // Résumé : line-up de positions complète.
                    state.stepCircuit -> true
                    state.stepSummary -> state.positionsComplete
                    else -> state.mapPicked
                }
            },
            onStepClick = viewModel::onStepChange
        )
        Spacer(Modifier.height(Spacing.s13))

        when (state.step) {
            state.stepCircuit -> CircuitStep(
                state = state,
                search = search,
                onSearch = {
                    search = it
                    viewModel.onSearch(it)
                },
                onMapSelected = {
                    search = ""
                    viewModel.onMapSelected(it)
                }
            )
            // Intermission : 24p uniquement (en 12p, stepIntermission == -1, jamais atteint).
            state.stepIntermission -> IntermissionStep(
                state = state,
                onIntermissionSelected = viewModel::onIntermissionSelected,
                onPrevious = { viewModel.onStepChange(state.stepCircuit) },
                onNext = { viewModel.onStepChange(state.stepPositions) }
            )
            state.stepPositions -> PositionsStep(
                state = state,
                onPositionClick = viewModel::onPositionClick,
                onPrevious = { viewModel.onStepChange(state.step - 1) }
            )
            else -> SummaryStep(
                state = state,
                onPrevious = { viewModel.onStepChange(state.stepPositions) },
                onAddShock = viewModel::onAddShock,
                onRemoveShock = viewModel::onRemoveShock,
                onValidate = viewModel::onValidate
            )
        }
    }
}

/**
 * Étape Circuit — recherche + grille de circuits (`MKTrackCell` en mode sélection). Choisir un
 * circuit avance à l'Intermission (24p) ou directement aux Positions (12p).
 */
@Composable
private fun ColumnScope.CircuitStep(
    state: AddTrackViewModel.State,
    search: String,
    onSearch: (String) -> Unit,
    onMapSelected: (Maps) -> Unit
) {
    MKTextField(
        value = search,
        onValueChange = onSearch,
        placeHolderRes = R.string.search_track_hint,
        backgroundColor = Colors.blackAlphaed
    )
    Spacer(Modifier.height(Spacing.s9))
    if (state.mapList.isEmpty()) MKText(text = stringResource(R.string.search_no_result), style = TextStyles.mutedBody)
    // Grille englobée dans un conteneur sombre (blackAlphaed, coins arrondis) pour le contraste.
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        contentPadding = PaddingValues(Spacing.s11),
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .clip(MKShapes.card)
            .background(Colors.blackAlphaed, MKShapes.card)
    ) {
        // Cellule circuit MUTUALISÉE avec CurrentWar (MKTrackCell), en mode
        // sélection (image + nom, sans score).
        items(state.mapList, key = { it.name }) { map ->
            MKTrackCell(maps = listOf(map), onClick = { onMapSelected(map) })
        }
    }
}

/**
 * Étape 2 — intermission optionnelle (2ᵉ circuit enchaîné). « Aucune » = pas d'intermission ;
 * les autres cartes enchaînent un circuit. Boutons « Précédent » / « Suivant · Positions ».
 */
@Composable
private fun ColumnScope.IntermissionStep(
    state: AddTrackViewModel.State,
    onIntermissionSelected: (Maps?) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        modifier = Modifier.fillMaxWidth().weight(1f)
    ) {
        // « Aucune » : chip de tête pour n'enchaîner aucun 2ᵉ circuit (état actif par défaut).
        item {
            IntermissionNoneChip(
                selected = state.intermissionSelected == null,
                onClick = { onIntermissionSelected(null) }
            )
        }
        // Cellules circuit MUTUALISÉES (MKTrackCell), en mode sélection : la cellule active
        // (intermission retenue) est liserée en vert.
        items(state.intermissionList.orEmpty(), key = { it.name }) { intermission ->
            MKTrackCell(
                maps = listOf(intermission),
                selected = state.intermissionSelected == intermission,
                onClick = { onIntermissionSelected(intermission) }
            )
        }
    }
    Spacer(Modifier.height(Spacing.s9))
    WizNav(
        onPrevious = onPrevious,
        nextLabel = stringResource(R.string.addtrack_next_positions),
        onNext = onNext
    )
}

/** Chip « Aucune » de l'intermission : pastille arrondie active/inactive. */
@Composable
private fun IntermissionNoneChip(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(TrackCellHeight) // aligné sur la hauteur des MKTrackCell voisines
            .clip(MKShapes.card)
            .background(if (selected) Colors.green else Colors.white30)
            .border(2.dp, if (selected) Colors.green else Colors.white55, MKShapes.card)
            .selectable(selected = selected, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        MKText(
            text = stringResource(R.string.none),
            font = Fonts.NunitoBD,
            textColor = if (selected) Colors.black else Colors.white
        )
    }
}

/**
 * Étape 3 — saisie joueur par joueur : progression, positions cliquables (les prises sont
 * verrouillées). La dernière position bascule automatiquement sur le Résumé (VM). « Précédent »
 * revient à l'étape précédente et réinitialise la saisie ([AddTrackViewModel.onStepChange]) ;
 * le back (système / appbar) annule la dernière position ([AddTrackViewModel.onUndoLastPosition]).
 */
@Composable
private fun ColumnScope.PositionsStep(
    state: AddTrackViewModel.State,
    onPositionClick: (Int) -> Unit,
    onPrevious: () -> Unit
) {
    // Aperçu de la course en tête (MKTrackCell) : dernier circuit si intermission.
    if (state.trackMaps.isNotEmpty()) {
        MKTrackCell(maps = state.trackMaps, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(Spacing.s11))
    }
    // Line-up lue mais incomplète : saisie impossible, on le dit.
    if (state.teamHost != null && state.players.size != ScoringConstants.LINEUP_SIZE) {
        MKEmptyState(R.string.addtrack_lineup_incomplete)
        return
    }
    // Carte de progression : compteur + barre (style AddWar) + joueur courant.
    state.currentPlayer?.let {
        ProgressCard(
            label = stringResource(R.string.addtrack_progress, (state.selectedPositions.size + 1).coerceAtMost(state.players.size), state.players.size),
            fraction = (state.selectedPositions.size.toFloat() / state.players.size).coerceIn(0f, 1f)
        )
        Spacer(Modifier.height(Spacing.s11))
        MKText(text = it.name.displayName, fontSize = 22, font = Fonts.NunitoBD, textColor = Colors.black)
        Spacer(Modifier.height(Spacing.s6))
    }

    val takenPositions = state.selectedPositions.map { it.position.position }.toSet()
    state.totalPositions?.let { total ->
        val size = when (total) {
            12 -> 90.dp
            else -> 70.dp
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(size),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            items(total) {
                PositionCell(
                    position = it + 1,
                    is24p = total == 24,
                    modifier = Modifier.size(size).padding(Spacing.s5),
                    isVisible = !takenPositions.contains(it + 1),
                    // Police réduite (rendu plus harmonieux dans la grille AddTrack).
                    fontSize = if (total == 24) 34 else 48,
                    onClick = onPositionClick
                )
            }
        }
    }
    Spacer(Modifier.height(Spacing.s9))
    // Un seul bouton « Précédent » : le passage au Résumé est automatique à la dernière position.
    MKButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(R.string.addwar_previous),
        onClick = onPrevious
    )
}

/**
 * Étape 4 — Résumé : carte circuit + score de manche calculé, grille « Positions & shocks »
 * (compteur − / + par joueur) et CTA « Confirmer ». « Précédent » revient aux Positions.
 */
@Composable
private fun ColumnScope.SummaryStep(
    state: AddTrackViewModel.State,
    onPrevious: () -> Unit,
    onAddShock: (String) -> Unit,
    onRemoveShock: (String) -> Unit,
    onValidate: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.s9)
    ) {
        // Carte en-tête : circuit(s) + score de la manche calculé en direct.
        SummaryHeaderCard(state = state)

        // Grille des cellules joueurs, englobée dans le même conteneur sombre (blackAlphaed,
        // coins arrondis) que la grille de circuits, pour le contraste.
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MKShapes.card)
                .background(Colors.blackAlphaed, MKShapes.card)
                .padding(Spacing.s11),
            verticalArrangement = Arrangement.spacedBy(Spacing.s9)
        ) {
            // Cartes joueur en 2 colonnes.
            state.selectedPositions.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
                    pair.forEach { playerPosition ->
                        PlayerShockCell(
                            name = playerPosition.player?.name.orEmpty().displayName,
                            position = playerPosition.position.position,
                            is24p = state.is24p,
                            shockCount = state.shocks[playerPosition.player?.id] ?: 0,
                            onAddShock = { playerPosition.player?.id?.let(onAddShock) },
                            onRemoveShock = { playerPosition.player?.id?.let(onRemoveShock) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    Spacer(Modifier.height(Spacing.s9))
    WizNav(
        onPrevious = onPrevious,
        nextLabel = stringResource(R.string.confirm),
        onNext = onValidate
    )
}

/** Carte en-tête du Résumé : circuit + score de manche, diff colorisée (`Int.diffColor`). */
@Composable
private fun SummaryHeaderCard(state: AddTrackViewModel.State) {
    // Diff signé (hôte − adverse) = points de manche hôte − complément adverse. En 24p,
    // pas de diff par manche (l'adversaire est saisi ailleurs).
    val diff = (state.teamHostTrackScore ?: 0) - (state.teamOpponentScore ?: 0)
    TrackHeaderCard(maps = state.trackMaps) {
        MKText(text = "${stringResource(R.string.addtrack_summary_score)} · ", style = TextStyles.mutedCaption)
        MKText(text = summaryScoreLabel(state), style = TextStyles.bold12White)
        // Diff colorisée (12p uniquement : en 24p, pas d'adverse par manche).
        if (!state.is24p) {
            MKText(
                text = "  (${state.trackDiff.orEmpty()})",
                font = Fonts.NunitoBD,
                textColor = diff.diffColor(),
                fontSize = 12
            )
        }
    }
}

/**
 * Libellé du score de manche affiché dans le résumé, selon le mode :
 * - 12p : `score hôte - score adverse` (la diff est affichée à part, colorisée) ;
 * - 24p : `score war courant → score war + manche` (l'adversaire est saisi ailleurs).
 */
private fun summaryScoreLabel(state: AddTrackViewModel.State): String = when (state.totalPositions) {
    24 -> {
        val base = state.scores.orEmpty().firstOrNull { it.teamId == state.rosterId }?.score ?: 0
        "$base → ${base + (state.teamHostTrackScore ?: 0)}"
    }
    else -> state.trackScore.orEmpty()
}

/** Pied de wizard : bouton « Précédent » (secondaire) + CTA principal ([nextLabel]). */
@Composable
private fun WizNav(onPrevious: () -> Unit, nextLabel: String, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
        MKButton(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.addwar_previous),
            onClick = onPrevious
        )
        MKButton(
            modifier = Modifier.weight(1f),
            text = nextLabel,
            onClick = onNext
        )
    }
}

@Composable
private fun PositionCell(
    position: Int,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    is24p: Boolean,
    fontSize: Int,
    onClick: (Int) -> Unit
) {
    // Place prise : invisible, sans clic et absente de l'arbre d'accessibilité.
    val appearance = if (isVisible) Modifier
        .background(Colors.blackAlphaed, MKShapes.cell)
        .border(1.dp, Colors.white, MKShapes.cell)
        .clip(MKShapes.cell)
        .clickable(role = Role.Button) { onClick(position) }
    else Modifier
        .alpha(0f)
        .clearAndSetSemantics {}
    Column(
        modifier.then(appearance),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MKText(text = position.toString(), textColor = position.positionColor(is24p), fontSize = fontSize, font = Fonts.MKPosition)
    }
}
