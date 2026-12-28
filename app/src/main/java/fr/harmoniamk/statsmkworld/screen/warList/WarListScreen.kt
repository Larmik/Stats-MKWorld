package fr.harmoniamk.statsmkworld.screen.warList

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.BottomBarInset
import fr.harmoniamk.statsmkworld.ui.MKChip
import fr.harmoniamk.statsmkworld.ui.MKEmptyState
import fr.harmoniamk.statsmkworld.ui.MKHeaderChip
import fr.harmoniamk.statsmkworld.ui.MKSeasonDropdown
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKWarKindFilterRow
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.WarCell

/** Filtres de résultat de l'historique (chips). */
private enum class WarFilter(val labelRes: Int) {
    ALL(R.string.wars_filter_all),
    WINS(R.string.wars_filter_wins),
    TIES(R.string.wars_filter_ties),
    LOSSES(R.string.wars_filter_losses)
}

/** Résultat V/N/D d'une war (12j comme 24j). */
private fun matches(details: WarDetails, filter: WarFilter): Boolean = when (filter) {
    WarFilter.ALL -> true
    WarFilter.WINS -> details.outcome() > 0
    WarFilter.LOSSES -> details.outcome() < 0
    WarFilter.TIES -> details.outcome() == 0
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WarListScreen(
    viewModel: WarListViewModel,
    onWarDetailsClick: (WarDetails) -> Unit,
    onAddWar: (Boolean) -> Unit,
    onBack: (() -> Unit)? = null,
    // Ouvre « Voir par période » avec le filtre Amicaux/Officiels courant. Null = non
    // proposé (ex. historique filtré joueur).
    onPeriodView: ((WarKindFilter) -> Unit)? = null
) {
    val state = viewModel.state.collectAsStateWithLifecycle()
    // Filtre de résultat : pur état UI, survit à la rotation.
    var filter by rememberSaveable { mutableStateOf(WarFilter.ALL) }

    // Sous-titre : « wars de <joueur> » si filtré sur un joueur, sinon « N wars ».
    // Compteur calculé après le filtre de résultat.
    val wars = state.value.wars
    // Mois sans war retenue écartés.
    val filteredWars = remember(wars, filter) {
        wars.map { (month, list) -> month to list.filter { matches(it, filter) } }
            .filter { (_, list) -> list.isNotEmpty() }
    }
    val warCount = filteredWars.sumOf { (_, list) -> list.size }
    val subtitle = state.value.playerName
        ?.let { stringResource(R.string.wars_of_player, it, warCount) }
        ?: pluralStringResource(R.plurals.wars_count, warCount, warCount)
    BaseScreen(
        title = stringResource(R.string.wars),
        subtitle = subtitle,
        onBack = onBack,
        // « Créer une war », affichée seulement s'il n'y a pas de war en cours.
        onSearch = { onAddWar(false) }.takeIf { state.value.currentWar == null && state.value.canCreateWar },
        actionIcon = R.drawable.ic_add,
        actionContentDescription = stringResource(R.string.new_war),
        // Header trailing : « Voir par période » (si onPeriodView fourni) + dropdown
        // de saison, même style de pastille (MKHeaderChip).
        headerTrailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s7)
            ) {
                onPeriodView?.let { periodView ->
                    MKHeaderChip(
                        label = stringResource(R.string.period_view),
                        onClick = { periodView(state.value.kindFilter) }
                    )
                }
                MKSeasonDropdown(
                    seasons = state.value.seasons,
                    selectedSeasonNumber = state.value.selectedSeasonNumber,
                    onSeasonSelected = viewModel::onSeasonSelected
                )
            }
        }
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            // Seul le pôle (sans retour) a une barre du bas.
            contentPadding = PaddingValues(bottom = if (onBack == null) BottomBarInset else Spacing.s0),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s11)
        ) {
            // L'écran ne liste que les wars terminées (war en cours absente).

            // Filtre Amicaux / Officiels, sous le sélecteur de saison.
            item {
                MKWarKindFilterRow(filter = state.value.kindFilter, onFilterChange = viewModel::onKindFilterChange)
            }

            // 1. Chips filtre Tous / Victoires / Nuls / Défaites.
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s7)) {
                    WarFilter.entries.forEach { entry ->
                        MKChip(
                            label = stringResource(entry.labelRes),
                            active = entry == filter,
                            onClick = { filter = entry }
                        )
                    }
                }
            }

            if (state.value.isLoaded && filteredWars.isEmpty()) item {
                val emptyWars = if (state.value.selectedSeasonNumber == null) R.string.period_empty else R.string.empty_wars
                MKEmptyState(if (state.value.wars.isEmpty()) emptyWars else R.string.search_no_result)
            }

            // 2. Historique groupé par mois (sticky headers), filtré par résultat.
            filteredWars.forEach { (month, filtered) ->
                stickyHeader {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .mkCard()
                    ) {
                        MKText(
                            text = "$month (${filtered.size})",
                            style = TextStyles.bold14White,
                            modifier = Modifier.padding(vertical = Spacing.s8)
                        )
                    }
                }
                items(filtered, key = { it.war.id }) {
                    WarCell(
                        details = it,
                        onClick = onWarDetailsClick
                    )
                }
            }
        }
    }
}
