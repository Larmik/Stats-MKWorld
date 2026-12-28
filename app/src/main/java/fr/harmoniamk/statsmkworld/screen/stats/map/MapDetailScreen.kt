package fr.harmoniamk.statsmkworld.screen.stats.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayedMap
import fr.harmoniamk.statsmkworld.extension.displayedTag
import fr.harmoniamk.statsmkworld.extension.flopExcludingTop
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.toPodiumEntry
import fr.harmoniamk.statsmkworld.extension.trackScoreToDiff
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.stats.BalanceCard
import fr.harmoniamk.statsmkworld.ui.stats.PodiumSectionCard
import fr.harmoniamk.statsmkworld.ui.stats.StatCard
import fr.harmoniamk.statsmkworld.ui.stats.StatHeaderCard
import fr.harmoniamk.statsmkworld.ui.stats.StatTileCell
import fr.harmoniamk.statsmkworld.ui.stats.mapStatsDetailSections

/**
 * Fiche détail circuit. Sélecteur Indiv/Équipe (état réactif du VM). Sections :
 * en-tête, Performance (winrate de manche + V/N/D), Scores moyens (équipe + position joueur +
 * shocks), Répartition + Top/Bot 2→6 (mutualisées), et Pilotes/Baggeurs/Adversaires du circuit
 * (podiums, mode Équipe uniquement).
 */
@Composable
fun MapDetailScreen(
    viewModel: MapDetailViewModel,
    onBack: () -> Unit,
    onPilotsRanking: () -> Unit,
    onBaggersRanking: () -> Unit,
    onOpponentsRanking: () -> Unit
) {
    BackHandler { onBack() }
    val state by viewModel.state.collectAsStateWithLifecycle()

    BaseScreen(title = stringResource(R.string.track), onBack = onBack) {
        val mapStats = state.mapStats
        when {
            state.loading -> CircularProgressIndicator()
            mapStats == null -> MKText(
                text = stringResource(R.string.stats_no_data),
                textColor = Colors.white66,
                fontSize = 13
            )
            else -> {
                val map = state.maps.displayedMap()
                // Sélecteur Indiv/Équipe (composant partagé) — sur fond clair (onDark false).
                MKSegmentedSelector(
                    items = listOf(
                        stringResource(R.string.player),
                        stringResource(R.string.team)
                    ),
                    page = if (state.isIndiv) 0 else 1,
                    onClick = { index -> viewModel.onModeChange(index == 0) }
                )
                Spacer(Modifier.height(Spacing.s11))
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s11)
                ) {
                    // 1. En-tête (pastille illustration + nom + « joué N fois »).
                    item {
                        StatHeaderCard(
                            name = map?.label?.let { stringResource(it) } ?: "-",
                            subtitle = pluralStringResource(R.plurals.map_detail_header, mapStats.trackPlayed, mapStats.trackPlayed),
                            color = Colors.purple,
                            pictureRes = map?.picture,
                            tag = state.maps.displayedTag()
                        )
                    }
                    // 2. Performance (winrate de manche + V/N/D).
                    item {
                        BalanceCard(
                            title = stringResource(R.string.map_detail_performance),
                            winrate = mapStats.trackWon.percentOf(mapStats.trackPlayed),
                            won = mapStats.trackWon,
                            tied = mapStats.trackTie,
                            loss = mapStats.trackLoss,
                            subtitle = pluralStringResource(R.plurals.map_detail_winrate_sub, mapStats.trackPlayed, mapStats.trackPlayed)
                        )
                    }
                    // 3. Scores moyens : score équipe + position joueur (fixes) + shocks (suit le mode).
                    item {
                        StatCard(title = stringResource(R.string.map_detail_avg_scores)) {
                            StatTiles(
                                tiles = listOf(
                                    StatTile(
                                        label = stringResource(R.string.map_detail_team_score),
                                        // Score équipe affiché en ÉCART de points par manche.
                                        value = state.teamScore.trackScoreToDiff(false)
                                    ),
                                    StatTile(
                                        label = stringResource(R.string.average_position_short),
                                        value = state.playerPositionLabel
                                    ),
                                    StatTile(
                                        label = stringResource(R.string.stats_shocks_played),
                                        value = state.shockCount.toString()
                                    )
                                )
                            )
                        }
                    }
                    // 4. Sections détaillées mutualisées : répartition des positions, Top/Bot 2→6.
                    mapStatsDetailSections(mapStats)
                    // 5. Pilotes (membres) — mode Équipe uniquement.
                    if (!state.isIndiv && state.pilots.isNotEmpty()) item {
                        PodiumSectionCard(
                            title = stringResource(R.string.map_detail_pilots),
                            top = state.pilots.take(3).map { it.toPodiumEntry() },
                            flop = state.pilots.flopExcludingTop().map { it.toPodiumEntry() },
                            onSeeAll = onPilotsRanking
                        )
                    }
                    // 5bis. Baggeurs sur ce circuit — mode Équipe uniquement.
                    if (!state.isIndiv && state.baggers.isNotEmpty()) item {
                        PodiumSectionCard(
                            title = stringResource(R.string.map_detail_baggers),
                            top = state.baggers.take(3).map { it.toPodiumEntry() },
                            flop = state.baggers.flopExcludingTop().map { it.toPodiumEntry() },
                            onSeeAll = onBaggersRanking
                        )
                    }
                    // 6. Adversaires rencontrés sur ce circuit — mode Équipe uniquement.
                    if (!state.isIndiv && state.opponents.isNotEmpty()) item {
                        PodiumSectionCard(
                            title = stringResource(R.string.map_detail_opponents),
                            top = state.opponents.take(3).map { it.toPodiumEntry() },
                            flop = state.opponents.flopExcludingTop().map { it.toPodiumEntry() },
                            onSeeAll = onOpponentsRanking,
                            // Classement d'adversaires : règles top/flop (disjoints, podium complet).
                            completeRowsOnly = true
                        )
                    }
                }
            }
        }
    }
}

/**
 * Grille régulière de « tuiles » valeur + libellé (fond translucide), [columns] colonnes à
 * poids égal, toutes de même largeur. [accent] optionnel colore la valeur.
 */
@Composable
private fun ColumnScope.StatTiles(tiles: List<StatTile>, columns: Int = 2) {
    tiles.chunked(columns).forEach { rowTiles ->
        Row(
            Modifier.fillMaxWidth().padding(bottom = Spacing.s8).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8)
        ) {
            rowTiles.forEach { tile ->
                StatTileCell(
                    value = tile.value,
                    label = tile.label,
                    valueStyle = TextStyles.urbanist18White,
                    valueColor = tile.accent,
                    labelMaxLines = 2,
                    borderColor = tile.borderColor,
                    contentPadding = PaddingValues(Spacing.s10)
                )
            }
            repeat(columns - rowTiles.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Tuile valeur + libellé pour [StatTiles] : [accent]/[borderColor] optionnels (Top6/Bot6). */
private class StatTile(
    val label: String,
    val value: String,
    val accent: Color? = null,
    val borderColor: Color? = null
)
