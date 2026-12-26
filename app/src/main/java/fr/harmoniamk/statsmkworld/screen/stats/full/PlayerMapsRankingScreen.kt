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
import fr.harmoniamk.statsmkworld.model.local.TrackStats
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
import fr.harmoniamk.statsmkworld.ui.stats.podiumRows

/**
 * Classement complet des circuits (#67). [isTeam] false → circuits du joueur (position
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

    // All-time (index 0) : destination autonome sans sélecteur de période (#68).
    val stats = if (isTeam) state.teamStatsByWindow[0] else state.playerStatsByWindow[0]
    val userId = if (isTeam) null else state.targetUserId
    // Tri + conversion mémoïsés (#73).
    val rows = remember(sortIndex, stats, userId) {
        stats?.maps.orEmpty()
            .filter { it.totalPlayed > 0 }
            .let { list ->
                when (sortIndex) {
                    1 -> list.sortedByDescending { it.winRate ?: 0.0 }
                    2 -> list.sortedByTrackScore(isIndiv = userId != null)
                    else -> list.sortedByDescending { it.totalPlayed }
                }
            }
            .map { track -> track.toPodiumEntry(isIndiv = userId != null) to track }
    }

    BaseScreen(title = stringResource(R.string.best_maps_section), onBack = onBack) {
        when {
            state.loading -> CircularProgressIndicator()
            rows.isEmpty() -> MKText(text = stringResource(R.string.stats_no_data), textColor = Colors.white66, fontSize = 13)
            else -> {
                MKSegmentedSelector(
                    items = listOf(
                        stringResource(R.string.stats_sort_occurrences),
                        stringResource(R.string.stats_sort_winrate),
                        // Vue joueur : tri sur la position moyenne (#102).
                        stringResource(if (isTeam) R.string.stats_sort_score else R.string.stats_sort_position)
                    ),
                    page = sortIndex,
                    onClick = { sortIndex = it }
                )
                Spacer(Modifier.height(11.dp))
                LazyColumn(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(MKShapes.card)
                        .mkCard()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
