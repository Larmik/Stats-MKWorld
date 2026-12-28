package fr.harmoniamk.statsmkworld.screen.editTrack

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.model.local.Maps
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.MKTrackCell
import fr.harmoniamk.statsmkworld.ui.cells.PlayerShockCell
import kotlinx.coroutines.launch

/**
 * Édition d'une course saisie — 2 onglets (segmented partagé, état `rememberSaveable`) :
 * `Circuit` (grille de sélection) et `Positions` (positions & shocks fusionnés). « Confirmer »
 * n'est actif que si toutes les positions sont distinctes. Graphe racine → pas de bottombar.
 */
@Composable
fun EditTrackScreen(
    viewModel: EditTrackViewModel,
    onBack: () -> Unit,
    onBackToCurrent: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Onglet courant et recherche : purs états UI éphémères, survivant à la rotation.
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    // Champ restauré après la mort du process : le VM refiltre.
    LaunchedEffect(Unit) { if (search.isNotEmpty()) viewModel.onSearch(search) }

    BackHandler { onBack() }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        launch { viewModel.toast.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() } }
        viewModel.backToCurrent.collect { onBackToCurrent() }
    }

    BaseScreen(title = stringResource(R.string.edit_track), onBack = onBack, modifier = Modifier.fillMaxSize()) {
        MKSegmentedSelector(
            items = listOf(
                stringResource(R.string.track),
                stringResource(R.string.edittrack_tab_positions_shocks)
            ),
            page = tab,
            onClick = { tab = it }
        )
        Spacer(Modifier.height(Spacing.s13))

        when (tab) {
            0 -> CircuitTab(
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
            else -> PositionsTab(
                state = state,
                onDecreasePosition = { viewModel.onPositionChange(it, -1) },
                onIncreasePosition = { viewModel.onPositionChange(it, 1) },
                onAddShock = viewModel::onAddShock,
                onRemoveShock = viewModel::onRemoveShock
            )
        }

        Spacer(Modifier.height(Spacing.s9))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
            MKButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.cancel),
                onClick = onBack
            )
            MKButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.confirm),
                enabled = state.buttonEnabled,
                onClick = viewModel::onValidate
            )
        }
    }
}

/**
 * Onglet Circuit — recherche + grille ([MKTrackCell]). Circuit courant liseré ; choisir met à
 * jour la sélection (score recalculé à la validation).
 */
@Composable
private fun ColumnScope.CircuitTab(
    state: EditTrackViewModel.State,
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
    when (state.mapList.isEmpty()) {
        true -> MKText(
            text = stringResource(R.string.edittrack_no_track),
            style = TextStyles.mutedBody,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.s6)
        )
        else -> LazyVerticalGrid(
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
            items(state.mapList, key = { it.name }) { map ->
                MKTrackCell(
                    maps = listOf(map),
                    selected = state.mapSelected?.contains(map) == true,
                    onClick = { onMapSelected(map) }
                )
            }
        }
    }
}

/**
 * Onglet Positions (positions & shocks fusionnés) — une ligne par joueur ([PlayerShockCell])
 * portant deux contrôles ± (position bornée 1..12 / 1..24, et shocks). Score recalculé à la validation.
 */
@Composable
private fun ColumnScope.PositionsTab(
    state: EditTrackViewModel.State,
    onDecreasePosition: (String) -> Unit,
    onIncreasePosition: (String) -> Unit,
    onAddShock: (String) -> Unit,
    onRemoveShock: (String) -> Unit
) {
    when (state.selectedPositions.isEmpty()) {
        true -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        else -> Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.s9)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(MKShapes.card)
                    .background(Colors.blackAlphaed, MKShapes.card)
                    .padding(Spacing.s11),
                verticalArrangement = Arrangement.spacedBy(Spacing.s9)
            ) {
                state.selectedPositions.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
                        pair.forEach { playerPosition ->
                            val playerId = playerPosition.position.playerId
                            PlayerShockCell(
                                name = playerPosition.player?.name?.displayName ?: stringResource(R.string.unknown_player),
                                position = playerPosition.position.position,
                                is24p = state.is24p,
                                maxPosition = state.maxPosition,
                                shockCount = state.shocks[playerId] ?: 0,
                                onDecreasePosition = { onDecreasePosition(playerId) },
                                onIncreasePosition = { onIncreasePosition(playerId) },
                                onAddShock = { onAddShock(playerId) },
                                onRemoveShock = { onRemoveShock(playerId) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
