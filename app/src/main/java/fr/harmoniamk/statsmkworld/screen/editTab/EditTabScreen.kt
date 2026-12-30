package fr.harmoniamk.statsmkworld.screen.editTab

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.startActivitySafely
import fr.harmoniamk.statsmkworld.model.network.lorenzi.LorenziStylePreset
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKChip
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import kotlinx.coroutines.launch

/** 9 emplacements de saisie (max de lignes), conservés à la rotation et à la mort du process. */
@Composable
private fun rememberRowValues(): SnapshotStateList<String> = rememberSaveable(
    saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })
) { List(MAX_TAB_ROWS) { "" }.toMutableStateList() }

@Composable
fun EditTabScreen(viewModel: EditTabViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val state = viewModel.state.collectAsStateWithLifecycle()
    val rows = state.value.rows
    // 9 emplacements (max) ; seules les `rows` premières lignes sont affichées (réduire le
    // compteur ne détruit pas la saisie).
    val valuesListName = rememberRowValues()
    val valuesListScore = rememberRowValues()
    // Paires nom ↔ score par ligne (les lignes entièrement vides sont ignorées).
    val tabRows = (0 until rows)
        .map { valuesListName[it] to valuesListScore[it] }
        .filter { (name, score) -> name.isNotEmpty() || score.isNotEmpty() }

    LaunchedEffect(viewModel) {
        launch {
            viewModel.toast.collect { message ->
                val text = message.count?.let { resources.getQuantityString(message.text, it, it) } ?: resources.getString(message.text)
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
            }
        }
        launch {
            viewModel.share.collect {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = it.mimeType
                    putExtra(Intent.EXTRA_STREAM, it.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivitySafely(Intent.createChooser(shareIntent, resources.getString(R.string.tab_share_chooser)))
            }
        }
    }

    BaseScreen(title = stringResource(R.string.tab_pdf_title), onBack = onBack) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.s9)
        ) {
            // 1. Chips compteur de lignes : − ligne / N lignes / + ligne (min 6, max 9).
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s7), verticalAlignment = Alignment.CenterVertically) {
                    MKChip(
                        label = stringResource(R.string.tab_row_remove),
                        active = false,
                        enabled = rows > MIN_TAB_ROWS,
                        onClick = { viewModel.onManageRows(false) }
                    )
                    MKChip(
                        label = pluralStringResource(R.plurals.tab_rows_count, rows, rows),
                        active = true
                    )
                    MKChip(
                        label = stringResource(R.string.tab_row_add),
                        active = false,
                        enabled = rows < MAX_TAB_ROWS,
                        onClick = { viewModel.onManageRows(true) }
                    )
                }
            }

            // 2. Lignes de saisie (Adversaire N + Score) générées dynamiquement.
            items(rows, key = { it }) { index ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
                    Box(Modifier.weight(2f)) {
                        MKTextField(
                            value = valuesListName[index],
                            backgroundColor = Colors.blackAlphaed,
                            onValueChange = {
                                valuesListName[index] = it
                                viewModel.onRowsChanged()
                            },
                            placeHolder = stringResource(R.string.tab_opponent_n, index + 1),
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        MKTextField(
                            value = valuesListScore[index],
                            backgroundColor = Colors.blackAlphaed,
                            onValueChange = {
                                valuesListScore[index] = it.filter { c -> c in '0'..'9' }
                                viewModel.onRowsChanged()
                            },
                            placeHolder = stringResource(R.string.score),
                            keyboardType = KeyboardType.Number,
                            imeAction = when (index == rows - 1) {
                                true -> ImeAction.Done
                                else -> ImeAction.Next
                            }
                        )
                    }
                }
            }

            // 3. Style HLorenzi (segmented partagé) + CTA HLorenzi.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s6)) {
                    MKText(
                        text = stringResource(R.string.tab_lorenzi_style),
                        style = TextStyles.bold12White)
                    MKSegmentedSelector(
                        items = LorenziStylePreset.entries.map { it.style.name },
                        page = state.value.preset.ordinal,
                        onClick = { viewModel.onPresetChange(LorenziStylePreset.entries[it]) }
                    )
                }
            }
            item {
                MKButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(
                        when (state.value.isGenerating) {
                            true -> R.string.tab_lorenzi_generating
                            else -> R.string.tab_lorenzi_cta
                        }
                    ),
                    enabled = !state.value.isGenerating,
                    onClick = {
                        viewModel.generateLorenziTab(tabRows)
                    }
                )
            }
            // 4. Tab classique (génération locale PDF → JPEG + partage), en alternative et en repli :
            // même rendu que le CTA HLorenzi (même niveau d'action).
            item {
                MKButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.tab_classic_cta),
                    onClick = {
                        viewModel.generateClassicPdf(tabRows)
                    }
                )
            }
            // 5. Aperçu du tab HLorenzi + partage.
            state.value.lorenziTab?.let { png ->
                item {
                    AsyncImage(
                        model = png,
                        contentDescription = stringResource(R.string.tab_lorenzi_preview),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().clip(MKShapes.button)
                    )
                }
                item {
                    MKButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.tab_lorenzi_share),
                        icon = R.drawable.ic_share,
                        onClick = viewModel::shareLorenziTab
                    )
                }
            }
        }
    }
}
