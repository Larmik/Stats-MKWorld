package fr.harmoniamk.statsmkworld.screen.stats.opponent

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.toPodiumEntry
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.stats.RankingListScreen
import fr.harmoniamk.statsmkworld.ui.stats.podiumRows

/**
 * Classement complet des circuits joués contre un adversaire. Réutilise le même
 * [OpponentDetailViewModel] (mêmes données, mode et tri) et la grille `podiumRows`.
 * Sélecteur de tri Occurrences / Winrate / Score moy. en tête.
 */
@Composable
fun OpponentTracksRankingScreen(
    viewModel: OpponentDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RankingListScreen(
        title = stringResource(R.string.opponent_detail_best_tracks),
        onBack = onBack,
        loading = state.loading,
        isEmpty = state.stats?.maps.isNullOrEmpty(),
        header = {
            // Sélecteur de tri sur fond clair (onDark false).
            TracksSortSelector(state.tracksSort, isIndiv = state.isIndiv, onDark = false, onSelect = viewModel::onTracksSortSelected)
            Spacer(Modifier.height(Spacing.s11))
        }
    ) {
        // Tri sous le seuil : message, le sélecteur reste accessible.
        if (state.allTracks.isEmpty()) item {
            MKText(text = stringResource(R.string.stats_podium_not_enough), style = TextStyles.reg12White55)
        }
        podiumRows(
            items = state.allTracks.map { track -> track.toPodiumEntry(state.isIndiv) to track },
            contentColor = Colors.white
        )
    }
}
