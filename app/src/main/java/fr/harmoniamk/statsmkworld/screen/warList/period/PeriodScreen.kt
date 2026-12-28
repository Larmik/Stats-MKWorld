package fr.harmoniamk.statsmkworld.screen.warList.period

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.toCompactString
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKEmptyState
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKWarKindFilterRow
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.WarCell
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
import fr.harmoniamk.statsmkworld.ui.stats.PodiumRow
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

/**
 * Écran « Voir par période » — aide à la composition des line-ups. Plage `[dateA, dateB]`
 * (semée sur la dernière saison commencée) + deux onglets : historique (`WarCell`) et classement des
 * joueurs de la période (`PodiumRow`). 12p uniquement.
 */
@Composable
fun PeriodScreen(
    viewModel: PeriodViewModel,
    onWarDetailsClick: (WarDetails) -> Unit,
    onBack: () -> Unit
) {
    val state = viewModel.state.collectAsStateWithLifecycle()
    // Onglet courant : 0 = Wars, 1 = Joueurs. Pur état UI, survit à la rotation.
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }

    BaseScreen(
        title = stringResource(R.string.period_title),
        onBack = onBack
    ) {
        // Sélecteurs de dates (Du / Au) : bornes de la plage filtrée.
        DateRangeSelector(
            dateA = state.value.dateA,
            dateB = state.value.dateB,
            onRangeSelected = viewModel::onRangeSelected
        )
        Spacer(Modifier.height(Spacing.s11))

        // Filtre Amicaux / Officiels, hérité du pôle Wars.
        MKWarKindFilterRow(filter = state.value.kindFilter, onFilterChange = viewModel::onKindFilterChange)
        Spacer(Modifier.height(Spacing.s11))

        // Onglets Wars / Joueurs (segmented partagé). Fond clair du dégradé → onDark = false.
        MKSegmentedSelector(
            items = listOf(
                stringResource(R.string.wars),
                stringResource(R.string.players)
            ),
            page = tabIndex,
            onClick = { tabIndex = it }
        )
        Spacer(Modifier.height(Spacing.s11))

        val hasData = when (tabIndex) {
            1 -> state.value.players.isNotEmpty()
            else -> state.value.wars.isNotEmpty()
        }
        when {
            !state.value.isLoaded -> CircularProgressIndicator()

            !hasData -> MKEmptyState(R.string.period_empty, Modifier.fillMaxSize())

            tabIndex == 1 -> PlayersTab(state.value.players)
            else -> WarsTab(state.value.wars, onWarDetailsClick)
        }
    }
}

/** Onglet Wars : compteur + liste des wars de la période via `WarCell`. */
@Composable
private fun WarsTab(wars: List<WarDetails>, onWarDetailsClick: (WarDetails) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Spacing.s11)
    ) {
        item {
            MKText(
                text = pluralStringResource(R.plurals.period_wars_count, wars.size, wars.size),
                style = TextStyles.bold14White,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(wars, key = { it.war.id }) {
            WarCell(
                details = it,
                onClick = onWarDetailsClick
            )
        }
    }
}

/**
 * Onglet Joueurs : classement de la période (nb wars, taux de participation, score moyen,
 * shocks) via la cellule podium mutualisée (`PodiumRow`), 3 par ligne.
 */
@Composable
private fun PlayersTab(players: List<PeriodViewModel.PlayerPeriodStats>) {
    val unknownName = stringResource(R.string.unknown_player)
    LazyColumn(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Spacing.s6)
    ) {
        // Clé de ligne stable (String primitive) : concat des ids de la ligne.
        items(players.chunked(3), key = { row -> row.joinToString("-") { it.playerId } }) { row ->
            // PodiumRow est une extension de ColumnScope.
            Column {
                PodiumRow(
                    entries = row.map { podiumEntryOf(it, unknownName) },
                    columns = 3
                )
            }
        }
    }
}

/** Adapte un agrégat joueur en `PodiumEntry` (médaillon + stats), taux de participation en ligne dédiée. */
private fun podiumEntryOf(stats: PeriodViewModel.PlayerPeriodStats, unknownName: String): PodiumEntry = PodiumEntry(
    name = stats.player?.name?.displayName ?: unknownName,
    initials = initialsOf(stats.player?.name?.displayName ?: unknownName),
    avatar = stats.player?.avatar,
    stats = listOf(
        R.string.wars to stats.warsPlayed.toString(),
        R.string.participation_rate_short to stats.participationRate.toPercentString(),
        R.string.average_score_short to stats.averageScore.toCompactString(),
        R.string.shocks to stats.shockCount.toString()
    )
)

/**
 * Deux champs Du / Au ouvrant un `DatePickerDialog` Material3.
 * Chaque validation remonte la plage au VM (`dateA ≤ dateB` borné côté VM).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeSelector(
    dateA: Long?,
    dateB: Long?,
    onRangeSelected: (Long, Long) -> Unit
) {
    var editing by rememberSaveable { mutableStateOf<Int?>(null) } // null / 0 (Du) / 1 (Au)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s9)
    ) {
        DateField(
            modifier = Modifier.weight(1f),
            labelRes = R.string.period_from,
            value = dateA,
            onClick = { editing = 0 }
        )
        DateField(
            modifier = Modifier.weight(1f),
            labelRes = R.string.period_to,
            value = dateB,
            onClick = { editing = 1 }
        )
    }

    // Noms de mois et de jours dans la langue des textes affichés, pas celle d'un téléphone non traduit.
    val configuration = LocalConfiguration.current
    val language = stringResource(R.string.app_language)
    val pickerConfiguration = remember(configuration, language) {
        Configuration(configuration).apply { if (locales[0].language != language) setLocale(Locale(language)) }
    }

    editing?.let { which ->
        CompositionLocalProvider(LocalConfiguration provides pickerConfiguration) {
            val initial = if (which == 0) dateA else dateB
            // Le picker travaille en minuit UTC du jour choisi ; le reste de l'écran en instants locaux.
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = initial?.let {
                    Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                }
            )
            DatePickerDialog(
                onDismissRequest = { editing = null },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let { picked ->
                            val selected = Instant.ofEpochMilli(picked).atZone(ZoneOffset.UTC).toLocalDate()
                                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            val newA = if (which == 0) selected else (dateA ?: selected)
                            val newB = if (which == 1) selected else (dateB ?: selected)
                            onRangeSelected(newA, newB)
                        }
                        editing = null
                    }) {
                        MKText(text = stringResource(R.string.period_apply), style = TextStyles.bold14Black)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editing = null }) {
                        MKText(text = stringResource(R.string.cancel), style = TextStyles.bold14Black)
                    }
                }
            ) {
                // La fenêtre du dialogue redéfinit la configuration.
                CompositionLocalProvider(LocalConfiguration provides pickerConfiguration) {
                    DatePicker(state = pickerState)
                }
            }
        }
    }
}

/** Champ de date (libellé + valeur formatée), style tuile translucide. */
@Composable
private fun DateField(
    modifier: Modifier = Modifier,
    labelRes: Int,
    value: Long?,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(MKShapes.button)
            .background(Colors.blackAlphaed)
            .border(1.dp, Colors.whiteBorderSoft, MKShapes.button)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.s12, vertical = Spacing.s10)
    ) {
        MKText(
            text = stringResource(labelRes),
            style = TextStyles.reg11White66,
            textAlign = TextAlign.Start
        )
        MKText(
            text = value?.let { Date(it).displayedString("dd/MM/yyyy") } ?: "-",
            style = TextStyles.bold15White,
            maxLines = 1,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(top = Spacing.s2)
        )
    }
}
