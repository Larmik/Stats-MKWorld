package fr.harmoniamk.statsmkworld.screen.stats.full

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayedMap
import fr.harmoniamk.statsmkworld.extension.displayedTag
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.extension.sortedByTrackScore
import fr.harmoniamk.statsmkworld.extension.toCompactString
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.extension.toPodiumEntry
import fr.harmoniamk.statsmkworld.extension.trackScoreToDiff
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.TrackStats
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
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
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortIndex by rememberSaveable { mutableIntStateOf(0) }

    // All-time (index 0) : destination autonome sans sélecteur de période.
    val stats = if (isTeam) state.teamStatsByWindow[0] else state.playerStatsByWindow[0]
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
                        stringResource(R.string.stats_sort_occurrences),
                        stringResource(R.string.stats_sort_winrate),
                        // Vue joueur : tri sur la position moyenne.
                        stringResource(if (isTeam) R.string.stats_sort_score else R.string.stats_sort_position)
                    ),
                    page = sortIndex,
                    onClick = { sortIndex = it }
                )
                Spacer(Modifier.height(Spacing.s11))
                if (rows.isEmpty()) MKText(text = stringResource(R.string.stats_no_data), style = TextStyles.mutedLabel)
                else LazyColumn(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(MKShapes.card)
                        .mkCard()
                        .padding(Spacing.s10),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s6)
                ) {
                    podiumRows(
                        items = rows,
                        contentColor = Colors.white
                    )
                }
            }
        }
    }
}
