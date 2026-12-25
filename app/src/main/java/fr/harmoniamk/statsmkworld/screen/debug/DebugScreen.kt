package fr.harmoniamk.statsmkworld.screen.debug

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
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
import fr.harmoniamk.statsmkworld.ui.TournamentBadge
import fr.harmoniamk.statsmkworld.ui.cells.MKListRow
import fr.harmoniamk.statsmkworld.ui.cells.MKListRowCheck
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@Composable
fun DebugScreen(viewModel: DebugViewModel = hiltViewModel(), onBack: () -> Unit) {
    val context = LocalContext.current
    val playerId = remember { mutableStateOf("") }
    val roomPlayerId = remember { mutableStateOf("") }
    val matrixMode = viewModel.sharedMatrixMode.collectAsState(false)
    val loading = viewModel.sharedLoading.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val missingPlayers by viewModel.missingPlayers.collectAsState()
    val officialWars by viewModel.officialWars.collectAsState()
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
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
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
            context.sendDebugNotification("Test notification")
        }
    }

    loading.value?.let {
        MKLoaderDialog(it)
    }
    officialWars.loadingRes?.let {
        MKLoaderDialog(stringResource(it))
    }

    warToDelete?.let { (hostRosterId, warId) ->
        MKDialog(
            title = "Supprimer la war ?",
            message = "Suppression définitive de la war $warId (hôte $hostRosterId) sur Firebase. Action irréversible.",
            buttonText = "Supprimer",
            secondButtonText = "Annuler",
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
    BaseScreen(title = "Debug", onBack = onBack) {
        LazyColumn {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { scope.launch { sheetState.show() } }) {
                    MKText(
                        text = "Créer une war de test",
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onUpdateTags() }) {
                    MKText(
                        text = "Mettre à jour les tags",
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onUpdateBotData() }) {
                    MKText(
                        text = "Mettre à jour les données LariisBot",
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Colors.blackAlphaed)
                )
            }
                        item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onManageTransferts() }) {
                    MKText(
                        text = "Mettre à jour les transferts",
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onMigrateOpponents() }) {
                    MKText(
                        text = "Migrer les adversaires (teamId → roster)",
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Colors.blackAlphaed)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onDiagnoseUnknownOpponents() }) {
                    MKText(
                        text = "Diagnostiquer les adversaires inconnus",
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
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
                        text = "Diagnostiquer les joueurs manquants",
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Colors.blackAlphaed)
                )
            }
            items(missingPlayers, key = { it.playerId }) { missingPlayer ->
                MissingPlayerCell(
                    player = missingPlayer,
                    onAddAsAlly = { viewModel.onAddMissingPlayerAsAlly(missingPlayer.playerId) }
                )
            }
            // Migration rétroactive des wars officielles (#156) : aperçu d'abord, écriture à la confirmation.
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.onPreviewOfficialWars() }) {
                    MKText(
                        text = stringResource(R.string.debug_official_wars_preview),
                        font = Fonts.Urbanist,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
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
                            font = Fonts.NunitoBD,
                            fontSize = 13,
                            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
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
                           viewModel.loadWRs()
                        }) {
                            MKText(
                                text = "Test MKWR",
                                font = Fonts.Urbanist,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Colors.blackAlphaed)
                    )
                }
            }

            item {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.weight(1f).clickable {
                            viewModel.onNotif()
                        }) {
                            MKText(
                                text = "Test notif",
                                font = Fonts.Urbanist,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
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
                                    true -> "Sortir de la matrice"
                                    else -> "Entrer dans la matrice"
                                },
                                font = Fonts.Urbanist,
                                modifier = Modifier.padding(vertical = 20.dp)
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
                            .height(1.dp)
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
                            text = "Lancer la synchro (worker)",
                            font = Fonts.Urbanist,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onClearDataStore() }) {
                        MKText(
                            text = "Vider l'équipe (DataStore)",
                            font = Fonts.Urbanist,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onArmClearTeamOnWarStart() }) {
                        MKText(
                            text = "Vider l'équipe au prochain démarrage de war",
                            font = Fonts.Urbanist,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.weight(1f).clickable { viewModel.onDeleteRoomPlayer(roomPlayerId.value) }) {
                            MKText(
                                text = "Supprimer un joueur de Room",
                                font = Fonts.Urbanist,
                                modifier = Modifier.padding(vertical = 20.dp)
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
                            .height(1.dp)
                            .background(Colors.blackAlphaed)
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onInvalidateToken() }) {
                        MKText(
                            text = "Invalider le token Discord",
                            font = Fonts.Urbanist,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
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

    BaseScreen(title = "Créer une war de test") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MKText(text = "État", font = Fonts.NunitoBD, fontSize = 13)
            MKSegmentedSelector(items = listOf("En cours", "Terminée non validée"), page = finished, onClick = { finished = it })
            MKText(text = "Résultat", font = Fonts.NunitoBD, fontSize = 13)
            MKSegmentedSelector(items = listOf("Victoire", "Défaite"), page = win, onClick = { win = it })
            MKText(text = "Éclairs", font = Fonts.NunitoBD, fontSize = 13)
            MKTextField(
                backgroundColor = Colors.blackAlphaed,
                value = shocks,
                onValueChange = { shocks = it.filter(Char::isDigit).take(3) },
                keyboardType = KeyboardType.Number
            )
            MKText(text = "Pénalité", font = Fonts.NunitoBD, fontSize = 13)
            MKSegmentedSelector(
                items = penaltyAmounts.map { if (it == 0) "Aucune" else "-$it" },
                page = penaltyIndex,
                onClick = { penaltyIndex = it }
            )
            if (penaltyIndex > 0)
                MKSegmentedSelector(items = listOf("Notre équipe", "Adversaire"), page = penaltyOnHost, onClick = { penaltyOnHost = it })
            MKText(text = "Remplacement", font = Fonts.NunitoBD, fontSize = 13)
            MKSegmentedSelector(items = listOf("Aucun", "Aléatoire"), page = withSub, onClick = { withSub = it })
            MKButton(
                modifier = Modifier.fillMaxWidth(),
                text = "Générer",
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
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        MKText(
            text = "War ${diagnostic.warId} — ${diagnostic.date} — ${diagnostic.displayedScore}",
            font = Fonts.Urbanist,
            fontSize = 13
        )
        MKText(
            text = "hôte ${diagnostic.teamHost} (nœud ${diagnostic.hostRosterId})",
            fontSize = 11,
            textColor = Colors.blackAlphaed
        )
        diagnostic.unresolvedOpponents.forEach { opponent ->
            Spacer(Modifier.height(6.dp))
            when (val resolution = opponent.resolution) {
                is OpponentResolution.Found -> {
                    MKText(
                        text = "id ${opponent.rawId} → source : ${resolution.teamName} [${resolution.teamTag}] (id ${resolution.teamId})",
                        fontSize = 12
                    )
                    when (resolution.mkworldCandidates.isEmpty()) {
                        true -> MKText(
                            text = "aucun candidat mkworld par nom/tag (irrécupérable en l'état)",
                            fontSize = 11,
                            textColor = Colors.blackAlphaed
                        )
                        else -> {
                            MKText(
                                text = "candidats mkworld (nom/tag) :",
                                fontSize = 11,
                                textColor = Colors.blackAlphaed
                            )
                            resolution.mkworldCandidates.forEach { candidate ->
                                candidate.rosters.forEach { roster ->
                                    Spacer(Modifier.height(4.dp))
                                    MKText(
                                        text = "${candidate.teamName} • ${roster.name} [${roster.tag}] (roster ${roster.rosterId})",
                                        fontSize = 12
                                    )
                                    MKButton(
                                        text = "Réattribuer",
                                        onClick = { onReattribute(opponent.rawId, roster.rosterId) }
                                    )
                                }
                            }
                        }
                    }
                }
                OpponentResolution.NotFound -> MKText(
                    text = "id ${opponent.rawId} → introuvable sur MKCentral (irrécupérable)",
                    fontSize = 12
                )
                OpponentResolution.Error -> MKText(
                    text = "id ${opponent.rawId} → erreur de résolution (réseau, réessayer)",
                    fontSize = 12
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        MKButton(
            text = "Supprimer la war",
            onClick = onDelete
        )
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Colors.blackAlphaed)
        )
    }
}

@Composable
private fun MissingPlayerCell(
    player: MissingPlayer,
    onAddAsAlly: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        MKText(
            text = "${player.name} [${player.country}]",
            font = Fonts.Urbanist,
            fontSize = 13
        )
        MKText(
            text = "id ${player.playerId} — ${player.warCount} war(s)",
            fontSize = 11,
            textColor = Colors.blackAlphaed
        )
        Spacer(Modifier.height(6.dp))
        MKButton(
            text = "Ajouter en ally",
            onClick = onAddAsAlly
        )
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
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
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        when (candidates.isEmpty()) {
            true -> MKText(text = stringResource(R.string.debug_official_wars_empty), fontSize = 13)
            else -> selected.groupingBy { it.tournament }.eachCount().forEach { (tournament, count) ->
                MKText(
                    text = stringResource(R.string.debug_official_wars_tournament_total, stringResource(tournament.label), count),
                    fontSize = 13
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        onClick = onToggle,
        leading = { TournamentBadge(candidate.tournament, height = 24.dp) },
        trailing = { MKListRowCheck(selected = checked) }
    )
}
