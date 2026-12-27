package fr.harmoniamk.statsmkworld.screen.stats.opponent

import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.MKShapes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayedMap
import fr.harmoniamk.statsmkworld.extension.displayedTag
import fr.harmoniamk.statsmkworld.extension.flopExcludingTop
import fr.harmoniamk.statsmkworld.extension.mkcentralUrl
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.extension.toPodiumEntry
import fr.harmoniamk.statsmkworld.extension.toSignedString
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.cells.OutcomeChip
import fr.harmoniamk.statsmkworld.ui.cells.WarCell
import fr.harmoniamk.statsmkworld.ui.cells.WarCellViewModel
import fr.harmoniamk.statsmkworld.ui.cells.playerAvatarColor
import fr.harmoniamk.statsmkworld.ui.stats.SectionLabel
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf
import fr.harmoniamk.statsmkworld.ui.stats.BalanceCard
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
import fr.harmoniamk.statsmkworld.ui.stats.PodiumSectionCard
import fr.harmoniamk.statsmkworld.ui.stats.StatCard
import fr.harmoniamk.statsmkworld.ui.stats.StatHeaderCard
import fr.harmoniamk.statsmkworld.ui.stats.mapStatsDetailSections
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.toCompactString
import fr.harmoniamk.statsmkworld.extension.trackScoreToDiff
import fr.harmoniamk.statsmkworld.model.local.PilotRanking
import fr.harmoniamk.statsmkworld.model.local.TrackStats
import fr.harmoniamk.statsmkworld.screen.stats.ranking.SortType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import java.util.Locale

/**
 * Fiche détail adversaire. Sélecteur Indiv/Équipe (état réactif du VM). Sections :
 * en-tête, Bilan face à eux, 5 dernières, Séries & scores, Circuits/Pilotes/Baggeurs contre eux
 * (podiums), sections détaillées mutualisées et historique des wars → WarDetailsScreen.
 */
@Composable
fun OpponentDetailScreen(
    viewModel: OpponentDetailViewModel,
    onBack: () -> Unit,
    onWarDetailsClick: (WarDetails) -> Unit,
    onTracksRanking: () -> Unit,
    onPilotsRanking: () -> Unit,
    onBaggersRanking: () -> Unit
) {
    BackHandler { onBack() }
    val state by viewModel.state.collectAsStateWithLifecycle()

    BaseScreen(title = stringResource(R.string.opponent_detail_title), onBack = onBack) {
        when {
            state.loading -> CircularProgressIndicator()
            else -> {
                val team = state.team
                val stats = state.stats
                // Sélecteur Indiv/Équipe (composant partagé).
                MKSegmentedSelector(
                    items = listOf(
                        stringResource(R.string.opponent_detail_scope_indiv),
                        stringResource(R.string.opponent_detail_scope_team)
                    ),
                    page = if (state.isIndiv) 0 else 1,
                    onClick = { index -> viewModel.onModeChange(index == 0) }
                )
                Spacer(Modifier.height(Spacing.s11))
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s11)
                ) {
                    // 1. En-tête.
                    item {
                        StatHeaderCard(
                            name = team?.name.orEmpty(),
                            subtitle = stringResource(
                                R.string.opponent_detail_header,
                                stats?.warStats?.warsPlayed ?: 0,
                                state.lastMeeting ?: "-"
                            ),
                            color = Colors.red,
                            logo = team?.logo?.mkcentralUrl,
                            fallbackText = team?.tag
                        )
                    }
                    // 2. Bilan face à eux.
                    stats?.let { s ->
                        item {
                            BalanceCard(
                                title = stringResource(R.string.opponent_detail_balance),
                                winrate = s.warStats.warsWon.percentOf(s.warStats.warsPlayed),
                                won = s.warStats.warsWon,
                                tied = s.warStats.warsTied,
                                loss = s.warStats.warsLoss,
                                subtitle = stringResource(R.string.opponent_detail_winrate_sub, s.warStats.warsPlayed)
                            )
                        }
                    }
                    // 3. 5 dernières face à eux.
                    if (state.recentOutcomes.isNotEmpty()) item {
                        StatCard(title = stringResource(R.string.opponent_detail_recent)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s6)) {
                                // Plus récente à droite (chronologique).
                                state.recentOutcomes.forEach { OutcomeChip(it) }
                            }
                        }
                    }
                    // 4. Séries & scores — grille 3 lignes × 2 cellules.
                    stats?.let { s -> item { StreaksScoresCard(state, s) } }
                    // 5. Circuits contre eux (podium Top3/Flop3 trié) + sélecteur + voir en entier.
                    // Carte gardée dès qu'un circuit existe : un tri sous le seuil dégrade en message.
                    if (state.stats?.maps.orEmpty().isNotEmpty()) item {
                        // Occurrences : « Plus / Moins joués », pas un classement de performance.
                        val byCount = state.tracksSort == SortType.COUNT
                        PodiumSectionCard(
                            title = stringResource(R.string.opponent_detail_best_tracks),
                            top = state.topTracks.map { it.toPodiumEntry(state.isIndiv) },
                            flop = state.flopTracks.map { it.toPodiumEntry(state.isIndiv) },
                            onSeeAll = onTracksRanking,
                            topLabel = stringResource(if (byCount) R.string.stats_podium_most_played else R.string.stats_podium_top),
                            flopLabel = stringResource(if (byCount) R.string.stats_podium_least_played else R.string.stats_podium_flop),
                            completeRowsOnly = true,
                            selector = {
                                TracksSortSelector(state.tracksSort, isIndiv = state.isIndiv, onDark = true, onSelect = viewModel::onTracksSortSelected)
                            }
                        )
                    }
                    // 5bis. Pilotes contre eux — mode Équipe uniquement.
                    if (!state.isIndiv && state.pilots.isNotEmpty()) item {
                        PodiumSectionCard(
                            title = stringResource(R.string.opponent_detail_pilots),
                            top = state.pilots.take(3).map { it.toPodiumEntry() },
                            flop = state.pilots.flopExcludingTop().map { it.toPodiumEntry() },
                            onSeeAll = onPilotsRanking
                        )
                    }
                    // 5ter. Baggeurs contre eux (part de shocks) — mode Équipe uniquement.
                    if (!state.isIndiv && state.baggers.isNotEmpty()) item {
                        PodiumSectionCard(
                            title = stringResource(R.string.opponent_detail_baggers),
                            top = state.baggers.take(3).map { it.toPodiumEntry() },
                            flop = state.baggers.flopExcludingTop().map { it.toPodiumEntry() },
                            onSeeAll = onBaggersRanking
                        )
                    }
                    // 6. Sections détaillées mutualisées, scopées à cet adversaire (répartition, Top/Bot 2→6).
                    state.mapStats?.let { mapStatsDetailSections(it) }
                    // 7. Historique des wars → WarDetailsScreen.
                    if (state.history.isNotEmpty()) {
                        item { SectionLabel(stringResource(R.string.opponent_detail_history), Colors.white66, 11) }
                        items(state.history, key = { it.war.id }) { war ->
                            WarCell(
                                viewModel = hiltViewModel(
                                    key = war.war.id.toString(),
                                    creationCallback = { factory: WarCellViewModel.Factory -> factory.create(war) }
                                ),
                                details = war,
                                onClick = onWarDetailsClick
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun streakLabel(streak: Int): String = when {
    streak > 0 -> "$streak ${stringResource(R.string.v)}"
    streak < 0 -> "${-streak} ${stringResource(R.string.d)}"
    else -> stringResource(R.string.no_streak)
}

private fun streakColor(streak: Int) = when {
    streak > 0 -> Colors.green
    streak < 0 -> Colors.red
    else -> Colors.white
}

/**
 * Section « Séries & scores » — grille 3×2 : L1 score/diff (mode-aware) · série en cours ;
 * L2 records de séries V/D ; L3 shocks obtenus · shocks/war (illustration shock à gauche).
 */
@Composable
private fun StreaksScoresCard(state: OpponentDetailViewModel.State, stats: Stats) {
    // Cellule score : Indiv = score moyen joueur ; Équipe = différence moyenne signée.
    val scoreValue: String
    val scoreColor: Color
    val scoreLabel: String
    when (state.isIndiv) {
        true -> {
            scoreValue = state.playerAverageScore?.toCompactString() ?: "-"
            scoreColor = Colors.white
            scoreLabel = stringResource(R.string.opponent_detail_player_score)
        }
        else -> {
            scoreValue = state.averageScoreDiff.toSignedString()
            scoreColor = when {
                scoreValue == "0" -> Colors.white
                state.averageScoreDiff > 0 -> Colors.green
                else -> Colors.red
            }
            scoreLabel = stringResource(R.string.opponent_detail_avg_diff)
        }
    }
    val ratioValue = state.shocksPerWar?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "-"

    StatCard(title = stringResource(R.string.opponent_detail_streaks_scores)) {
        // L1
        StreakRow {
            StreakCell(scoreLabel, scoreValue, scoreColor)
            StreakCell(stringResource(R.string.opponent_detail_current_streak), streakLabel(stats.currentStreak), streakColor(stats.currentStreak))
        }
        Spacer(Modifier.height(Spacing.s8))
        // L2
        StreakRow {
            StreakCell(stringResource(R.string.opponent_detail_record_wins), "${stats.bestWinStreak} ${stringResource(R.string.v)}", Colors.green)
            StreakCell(stringResource(R.string.opponent_detail_record_losses), "${stats.worstLossStreak} ${stringResource(R.string.d)}", Colors.red)
        }
        Spacer(Modifier.height(Spacing.s8))
        // L3 — cellules avec illustration shock à gauche.
        StreakRow {
            ShockCell(stringResource(R.string.stats_shocks_played), state.shockCount.toString())
            ShockCell(stringResource(R.string.stats_shocks_per_war), ratioValue)
        }
    }
}

@Composable
private fun ColumnScope.StreakRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s8), content = content)
}

/** Cellule valeur + libellé (fond translucide), même style que StatTiles. */
@Composable
private fun RowScope.StreakCell(label: String, value: String, valueColor: Color) {
    Column(Modifier.weight(1f).background(Colors.white30, MKShapes.card).padding(Spacing.s10)) {
        MKText(text = value, font = Fonts.Urbanist, textColor = valueColor, fontSize = 18, textAlign = TextAlign.Start, maxLines = 1)
        MKText(text = label, style = TextStyles.reg10White70, textAlign = TextAlign.Start, maxLines = 2, modifier = Modifier.padding(top = Spacing.s6))
    }
}

/** Cellule « shock » : illustration éclair à gauche (centrée verticalement) + valeur/libellé. */
@Composable
private fun RowScope.ShockCell(label: String, value: String) {
    Row(
        Modifier.weight(1f).background(Colors.white30, MKShapes.card).padding(Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8)
    ) {
        Image(painter = painterResource(R.drawable.shock), contentDescription = null, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            MKText(text = value, style = TextStyles.urbanist18White, textAlign = TextAlign.Start, maxLines = 1)
            MKText(text = label, style = TextStyles.reg10White70, textAlign = TextAlign.Start, maxLines = 2, modifier = Modifier.padding(top = Spacing.s6))
        }
    }
}

/**
 * Sélecteur de tri des circuits (Occurrences / Winrate / Score moy.). [onDark] =
 * carte sombre (fiche) ; false = fond clair (écran complet). [isIndiv] : le tri score classe sur
 * la position moyenne → libellé « Position ».
 */
@Composable
internal fun TracksSortSelector(sort: SortType, isIndiv: Boolean, onDark: Boolean, onSelect: (Int) -> Unit) {
    MKSegmentedSelector(
        items = listOf(
            stringResource(R.string.rankings_sort_occurrences),
            stringResource(R.string.rankings_sort_winrate),
            stringResource(if (isIndiv) R.string.stats_sort_position else R.string.rankings_sort_score)
        ),
        page = sort.ordinal,
        onDark = onDark,
        onClick = onSelect
    )
}

