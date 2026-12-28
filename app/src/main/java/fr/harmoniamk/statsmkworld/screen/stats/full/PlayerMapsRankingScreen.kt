package fr.harmoniamk.statsmkworld.screen.stats.full

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.sortedByTrackScore
import fr.harmoniamk.statsmkworld.extension.toPodiumEntry
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.stats.RankingFrame
import fr.harmoniamk.statsmkworld.ui.stats.podiumRows

/**
 * Classement complet des circuits. [isTeam] false → circuits du joueur (position
 * moyenne), true → circuits d'équipe (écart). Réutilise le même `StatsFullViewModel`
 * et la grille `podiumRows`. Tri Occurrences / Winrate / Score moy.
 */
@Composable
fun PlayerMapsRankingScreen(
    viewModel: StatsFullViewModel,
    isTeam: Boolean,
    // Période et tri choisis dans Stats.
    window: Int,
    initialSort: Int,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortIndex by rememberSaveable { mutableIntStateOf(initialSort) }

    // Fenêtre héritée de Stats : pas de sélecteur de période ici.
    val stats = if (isTeam) state.teamStatsByWindow[window] else state.playerStatsByWindow[window]
    val userId = if (isTeam) null else state.targetUserId
    val played = remember(stats) { stats?.maps.orEmpty().filter { it.totalPlayed > 0 } }
    // Tri + conversion mémoïsés ; winrate / score exclus sous le seuil d'échantillon (comme les Top / Flop).
    val rows = remember(sortIndex, played, userId) {
        played
            .let { list ->
                when (sortIndex) {
                    1 -> list.filter { it.totalPlayed >= Stats.MIN_RANKING_SAMPLE }.sortedByDescending { it.winRate ?: 0.0 }
                    2 -> list.filter { it.totalPlayed >= Stats.MIN_RANKING_SAMPLE }.sortedByTrackScore(isIndiv = userId != null)
                    else -> list.sortedByDescending { it.totalPlayed }
                }
            }
            .map { track -> track.toPodiumEntry(isIndiv = userId != null) to track }
    }

    BaseScreen(title = stringResource(R.string.best_maps_section), onBack = onBack) {
        when {
            state.loading -> CircularProgressIndicator()
            played.isEmpty() -> MKText(text = stringResource(R.string.stats_no_data), style = TextStyles.mutedLabel)
            else -> {
                MKSegmentedSelector(
                    items = listOf(
                        stringResource(R.string.occurrences),
                        stringResource(R.string.winrate),
                        // Vue joueur : tri sur la position moyenne.
                        stringResource(if (isTeam) R.string.score else R.string.stats_sort_position)
                    ),
                    page = sortIndex,
                    onClick = { sortIndex = it }
                )
                Spacer(Modifier.height(Spacing.s11))
                if (rows.isEmpty()) MKText(text = stringResource(R.string.stats_no_data), style = TextStyles.mutedLabel)
                else RankingFrame {
                    podiumRows(
                        items = rows,
                        contentColor = Colors.white
                    )
                }
            }
        }
    }
}
