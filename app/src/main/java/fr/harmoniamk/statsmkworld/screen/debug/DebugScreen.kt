package fr.harmoniamk.statsmkworld.screen.debug

import fr.harmoniamk.statsmkworld.ui.TextStyles
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.sendDebugNotification
import fr.harmoniamk.statsmkworld.model.local.MissingPlayer
import fr.harmoniamk.statsmkworld.model.local.OfficialWarCandidate
import fr.harmoniamk.statsmkworld.model.local.OpponentResolution
import fr.harmoniamk.statsmkworld.model.local.TestWarParams
import fr.harmoniamk.statsmkworld.model.local.UnknownOpponentDiagnostic
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKBottomSheet
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKDialog
import fr.harmoniamk.statsmkworld.ui.MKLoaderDialog
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TournamentBadge
import fr.harmoniamk.statsmkworld.ui.cells.MKListRow
import fr.harmoniamk.statsmkworld.ui.cells.MKListRowCheck
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@Composable
fun DebugScreen(viewModel: DebugViewModel = hiltViewModel(), onBack: () -> Unit) {
    val context = LocalContext.current
    val playerId = rememberSaveable { mutableStateOf("") }
    val roomPlayerId = remember { mutableStateOf("") }
    val matrixMode = viewModel.sharedMatrixMode.collectAsStateWithLifecycle(false)
    val loading = viewModel.sharedLoading.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val missingPlayers by viewModel.missingPlayers.collectAsStateWithLifecycle()
    val officialWars by viewModel.officialWars.collectAsStateWithLifecycle()
    // Aperçu de migration groupé par date de match (Paris), recalculé seulement à un nouvel aperçu.
    val officialWarsByDate = remember(officialWars.candidates) {
        officialWars.candidates.orEmpty().groupBy { it.createdAt.toLocalDate() }
    }
    val selectedOfficialWars = officialWars.selectedCandidates

    // War en attente de confirmation de suppression (hostRosterId, warId) ; null = pas de dialog.
    var warToDelete by remember { mutableStateOf<Pair<String, Long>?>(null) }

    val sheetState = rememberModalBottomSheetState(initialValue = ModalBottomSheetValue.Hidden)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.sharedToast.collect {
            Toast.makeText(context, context.getString(it.res, *it.args), Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.officialWarsMigrated.collect { summary ->
            val detail = summary.entries.joinToString { (tournament, count) ->
                context.getString(R.string.debug_official_wars_tournament_total, context.getString(tournament.label), count)
            }
            Toast.makeText(
                context,
                context.getString(R.string.debug_official_wars_migrated, summary.values.sum(), detail),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.sendNotif.collect {
            context.sendDebugNotification(context.getString(R.string.debug_notification_text))
        }
    }

    loading.value?.let {
        MKLoaderDialog(stringResource(it.res, *it.args))
    }
    officialWars.loadingRes?.let {
        MKLoaderDialog(stringResource(it))
    }

    warToDelete?.let { (hostRosterId, warId) ->
        MKDialog(
            title = stringResource(R.string.debug_dialog_delete_war_title),
            message = stringResource(R.string.debug_dialog_delete_war_message, warId, hostRosterId),
            buttonText = stringResource(R.string.debug_delete),
            secondButtonText = stringResource(R.string.debug_cancel),
            onButtonClick = {
                viewModel.onDeleteWar(hostRosterId, warId)
                warToDelete = null
            },
            onSecondButtonClick = { warToDelete = null },
            onDismiss = { warToDelete = null }
        )
    }

    MKBottomSheet(
        sheetState = sheetState,
        onBack = onBack,
        sheetContent = {
            TestWarSheet(onGenerate = {
                viewModel.onCreateTestWar(it)
                scope.launch { sheetState.hide() }
            })
        }
    ) {
    BaseScreen(title = stringResource(R.string.debug_title), onBack = onBack) {
        LazyColumn {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { scope.launch { sheetState.show() } }) {
                    MKText(
                        text = stringResource(R.string.debug_create_test_war),
                        style = TextStyles.urbanist14Black,
                        modifier = Modifier.padding(vertical = Spacing.s20)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s1)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onUpdateTags() }) {
                    MKText(
                        text = stringResource(R.string.debug_update_tags),
                        style = TextStyles.urbanist14Black,
                        modifier = Modifier.padding(vertical = Spacing.s20)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s1)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onUpdateBotData() }) {
                    MKText(
                        text = stringResource(R.string.debug_update_bot_data),
                        style = TextStyles.urbanist14Black,
                        modifier = Modifier.padding(vertical = Spacing.s20)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s1)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onManageTransferts() }) {
                    MKText(
                        text = stringResource(R.string.debug_update_transfers),
                        style = TextStyles.urbanist14Black,
                        modifier = Modifier.padding(vertical = Spacing.s20)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s1)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onDiagnoseUnknownOpponents() }) {
                    MKText(
                        text = stringResource(R.string.debug_diag_opponents),
                        style = TextStyles.urbanist14Black,
                        modifier = Modifier.padding(vertical = Spacing.s20)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s1)
                        .background(Colors.blackAlphaed)
                )
            }
            items(diagnostics, key = { it.warId }) { diagnostic ->
                UnknownOpponentCell(
                    diagnostic = diagnostic,
                    onReattribute = { rawId, newId ->
                        viewModel.onReattributeOpponent(diagnostic.hostRosterId, diagnostic.warId, rawId, newId)
                    },
                    onDelete = { warToDelete = diagnostic.hostRosterId to diagnostic.warId }
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onDiagnoseMissingPlayers() }) {
                    MKText(
                        text = stringResource(R.string.debug_diag_players),
                        style = TextStyles.urbanist14Black,
                        modifier = Modifier.padding(vertical = Spacing.s20)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s1)
                        .background(Colors.blackAlphaed)
                )
            }
            items(missingPlayers, key = { it.playerId }) { missingPlayer ->
                MissingPlayerCell(
                    player = missingPlayer,
                    onAddAsAlly = { viewModel.onAddMissingPlayerAsAlly(missingPlayer.playerId) }
                )
            }
            // Migration rétroactive des wars officielles : aperçu d'abord, écriture à la confirmation.
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onPreviewOfficialWars() }) {
                    MKText(
                        text = stringResource(R.string.debug_official_wars_preview),
                        style = TextStyles.urbanist14Black,
                        modifier = Modifier.padding(vertical = Spacing.s20)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s1)
                        .background(Colors.blackAlphaed)
                )
            }
            officialWars.candidates?.let { candidates ->
                item {
                    OfficialWarsSummary(
                        candidates = candidates,
                        selected = selectedOfficialWars,
                        onConfirm = viewModel::onConfirmOfficialWars,
                        onCancel = viewModel::onCancelOfficialWars
                    )
                }
                officialWarsByDate.forEach { (date, dayCandidates) ->
                    item(key = "official-date-$date") {
                        MKText(
                            text = date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                            style = TextStyles.bold13Black,
                            modifier = Modifier.padding(top = Spacing.s12, bottom = Spacing.s6)
                        )
                    }
                    items(dayCandidates, key = { "official-${it.war.id}" }) { candidate ->
                        OfficialWarCell(
                            candidate = candidate,
                            checked = candidate.war.id !in officialWars.excludedWarIds,
                            onToggle = { viewModel.onToggleOfficialWar(candidate.war.id) }
                        )
                    }
                }
            }

            item {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.weight(1f).clickable {
                            viewModel.onNotif()
                        }) {
                            MKText(
                                text = stringResource(R.string.debug_test_notif),
                                style = TextStyles.urbanist14Black,
                                modifier = Modifier.padding(vertical = Spacing.s20)
                            )
                        }
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s1)
                            .background(Colors.blackAlphaed)
                    )
                }
            }
            item {
                Column {

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.weight(1f).clickable {
                            when (matrixMode.value) {
                                true -> viewModel.onMatrixEnd()
                                else -> viewModel.onMatrix(playerId.value)
                            }
                        }) {
                            MKText(
                                text = when (matrixMode.value) {
                                    true -> stringResource(R.string.debug_matrix_exit)
                                    else -> stringResource(R.string.debug_matrix_enter)
                                },
                                style = TextStyles.urbanist14Black,
                                modifier = Modifier.padding(vertical = Spacing.s20)
                            )
                        }
                        if (!matrixMode.value)
                            MKTextField(
                                modifier = Modifier.width(100.dp),
                                value = playerId.value,
                                backgroundColor = Colors.blackAlphaed,
                                onValueChange = {
                                    playerId.value = it
                                },
                                placeHolderRes = R.string.id_joueur
                            )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s1)
                            .background(Colors.blackAlphaed)
                    )
                }
            }

            // Outils de recette : build debug uniquement.
            if (BuildConfig.DEBUG) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onRunUpdateWorker() }) {
                        MKText(
                            text = stringResource(R.string.debug_run_worker),
                            style = TextStyles.urbanist14Black,
                            modifier = Modifier.padding(vertical = Spacing.s20)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s1)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onClearDataStore() }) {
                        MKText(
                            text = stringResource(R.string.debug_clear_team),
                            style = TextStyles.urbanist14Black,
                            modifier = Modifier.padding(vertical = Spacing.s20)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s1)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onArmClearTeamOnWarStart() }) {
                        MKText(
                            text = stringResource(R.string.debug_clear_team_next_war),
                            style = TextStyles.urbanist14Black,
                            modifier = Modifier.padding(vertical = Spacing.s20)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s1)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.weight(1f).clickable { viewModel.onDeleteRoomPlayer(roomPlayerId.value) }) {
                            MKText(
                                text = stringResource(R.string.debug_delete_room_player),
                                style = TextStyles.urbanist14Black,
                                modifier = Modifier.padding(vertical = Spacing.s20)
                            )
                        }
                        MKTextField(
                            modifier = Modifier.width(100.dp),
                            value = roomPlayerId.value,
                            backgroundColor = Colors.blackAlphaed,
                            onValueChange = { roomPlayerId.value = it },
                            placeHolderRes = R.string.id_joueur
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s1)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onInvalidateToken() }) {
                        MKText(
                            text = stringResource(R.string.debug_invalidate_token),
                            style = TextStyles.urbanist14Black,
                            modifier = Modifier.padding(vertical = Spacing.s20)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(Spacing.s1)
                            .background(Colors.blackAlphaed)
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun TestWarSheet(onGenerate: (TestWarParams) -> Unit) {
    var finished by remember { mutableIntStateOf(0) }
    var win by remember { mutableIntStateOf(0) }
    var shocks by remember { mutableStateOf("0") }
    var penaltyIndex by remember { mutableIntStateOf(0) }
    var penaltyOnHost by remember { mutableIntStateOf(0) }
    var withSub by remember { mutableIntStateOf(0) }
    val penaltyAmounts = listOf(0, 10, 15, 20)
    val none = stringResource(R.string.debug_sheet_none)

    BaseScreen(title = stringResource(R.string.debug_create_test_war)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s12)) {
            MKText(text = stringResource(R.string.debug_sheet_state), style = TextStyles.bold13Black)
            MKSegmentedSelector(items = listOf(stringResource(R.string.debug_sheet_ongoing), stringResource(R.string.debug_sheet_finished_unvalidated)), page = finished, onClick = { finished = it })
            MKText(text = stringResource(R.string.debug_sheet_result), style = TextStyles.bold13Black)
            MKSegmentedSelector(items = listOf(stringResource(R.string.debug_sheet_win), stringResource(R.string.debug_sheet_loss)), page = win, onClick = { win = it })
            MKText(text = stringResource(R.string.debug_sheet_shocks), style = TextStyles.bold13Black)
            MKTextField(
                backgroundColor = Colors.blackAlphaed,
                value = shocks,
                onValueChange = { shocks = it.filter(Char::isDigit).take(3) },
                keyboardType = KeyboardType.Number
            )
            MKText(text = stringResource(R.string.debug_sheet_penalty), style = TextStyles.bold13Black)
            MKSegmentedSelector(
                items = penaltyAmounts.map { if (it == 0) none else "-$it" },
                page = penaltyIndex,
                onClick = { penaltyIndex = it }
            )
            if (penaltyIndex > 0)
                MKSegmentedSelector(items = listOf(stringResource(R.string.debug_sheet_our_team), stringResource(R.string.debug_sheet_opponent)), page = penaltyOnHost, onClick = { penaltyOnHost = it })
            MKText(text = stringResource(R.string.debug_sheet_sub), style = TextStyles.bold13Black)
            MKSegmentedSelector(items = listOf(stringResource(R.string.debug_sheet_no_sub), stringResource(R.string.debug_sheet_random)), page = withSub, onClick = { withSub = it })
            MKButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.debug_sheet_generate),
                onClick = {
                    onGenerate(
                        TestWarParams(
                            finished = finished == 1,
                            win = win == 0,
                            shocks = shocks.toIntOrNull() ?: 0,
                            penaltyAmount = penaltyAmounts[penaltyIndex],
                            penaltyOnHost = penaltyOnHost == 0,
                            withSub = withSub == 1
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun UnknownOpponentCell(
    diagnostic: UnknownOpponentDiagnostic,
    onReattribute: (rawId: String, newId: String) -> Unit,
    onDelete: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.s12)) {
        MKText(
            text = stringResource(R.string.debug_war_line, diagnostic.warId, diagnostic.date, diagnostic.displayedScore),
            style = TextStyles.urbanist13Black)
        MKText(
            text = stringResource(R.string.debug_host_line, diagnostic.teamHost, diagnostic.hostRosterId),
            style = TextStyles.reg11BlackAlphaed)
        diagnostic.unresolvedOpponents.forEach { opponent ->
            Spacer(Modifier.height(Spacing.s6))
            when (val resolution = opponent.resolution) {
                is OpponentResolution.Found -> {
                    MKText(
                        text = stringResource(R.string.debug_opp_found, opponent.rawId, resolution.teamName, resolution.teamTag, resolution.teamId),
                        style = TextStyles.reg12Black)
                    when (resolution.mkworldCandidates.isEmpty()) {
                        true -> MKText(
                            text = stringResource(R.string.debug_no_candidate),
                            style = TextStyles.reg11BlackAlphaed)
                        else -> {
                            MKText(
                                text = stringResource(R.string.debug_candidates),
                                style = TextStyles.reg11BlackAlphaed)
                            resolution.mkworldCandidates.forEach { candidate ->
                                candidate.rosters.forEach { roster ->
                                    Spacer(Modifier.height(Spacing.s4))
                                    MKText(
                                        text = stringResource(R.string.debug_candidate_line, candidate.teamName, roster.name, roster.tag, roster.rosterId),
                                        style = TextStyles.reg12Black)
                                    MKButton(
                                        text = stringResource(R.string.debug_reattribute),
                                        onClick = { onReattribute(opponent.rawId, roster.rosterId) }
                                    )
                                }
                            }
                        }
                    }
                }
                OpponentResolution.NotFound -> MKText(
                    text = stringResource(R.string.debug_opp_not_found, opponent.rawId),
                    style = TextStyles.reg12Black)
                OpponentResolution.Error -> MKText(
                    text = stringResource(R.string.debug_opp_error, opponent.rawId),
                    style = TextStyles.reg12Black)
            }
        }
        Spacer(Modifier.height(Spacing.s6))
        MKButton(
            text = stringResource(R.string.debug_delete_war),
            onClick = onDelete
        )
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(Spacing.s1)
                .background(Colors.blackAlphaed)
        )
    }
}

@Composable
private fun MissingPlayerCell(
    player: MissingPlayer,
    onAddAsAlly: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.s12)) {
        MKText(
            text = "${player.name} [${player.country}]",
            style = TextStyles.urbanist13Black)
        MKText(
            text = stringResource(R.string.debug_player_line, player.playerId, player.warCount),
            style = TextStyles.reg11BlackAlphaed)
        Spacer(Modifier.height(Spacing.s6))
        MKButton(
            text = stringResource(R.string.debug_add_ally),
            onClick = onAddAsAlly
        )
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(Spacing.s1)
                .background(Colors.blackAlphaed)
        )
    }
}

@Composable
private fun OfficialWarsSummary(
    candidates: List<OfficialWarCandidate>,
    selected: List<OfficialWarCandidate>,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.s12)) {
        when (candidates.isEmpty()) {
            true -> MKText(text = stringResource(R.string.debug_official_wars_empty), style = TextStyles.reg13Black)
            else -> selected.groupingBy { it.tournament }.eachCount().forEach { (tournament, count) ->
                MKText(
                    text = stringResource(R.string.debug_official_wars_tournament_total, stringResource(tournament.label), count),
                    style = TextStyles.reg13Black)
            }
        }
        Spacer(Modifier.height(Spacing.s6))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
            MKButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.cancel),
                onClick = onCancel
            )
            MKButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.debug_official_wars_confirm, selected.size),
                enabled = selected.isNotEmpty(),
                onClick = onConfirm
            )
        }
    }
}

// Ligne d'aperçu : heure de création (Paris), adversaire(s) nom/tag du roster, tournoi cible.
@Composable
private fun OfficialWarCell(
    candidate: OfficialWarCandidate,
    checked: Boolean,
    onToggle: () -> Unit
) {
    MKListRow(
        name = candidate.opponents.joinToString(" / ") { "${it.name} [${it.tag}]" },
        subtitle = "${candidate.createdAt.format(DateTimeFormatter.ofPattern("HH:mm"))} · ${stringResource(candidate.tournament.label)}",
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.s3),
        onClick = onToggle,
        leading = { TournamentBadge(candidate.tournament, height = 24.dp) },
        trailing = { MKListRowCheck(selected = checked) }
    )
}
