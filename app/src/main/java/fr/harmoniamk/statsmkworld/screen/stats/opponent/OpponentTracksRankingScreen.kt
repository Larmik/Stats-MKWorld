package fr.harmoniamk.statsmkworld.screen.stats.opponent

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.extension.toPodiumEntry
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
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
    BackHandler { onBack() }
    val state by viewModel.state.collectAsStateWithLifecycle()

    BaseScreen(title = stringResource(R.string.opponent_detail_best_tracks), onBack = onBack) {
        when {
            state.loading -> CircularProgressIndicator()
            state.allTracks.isEmpty() -> MKText(text = stringResource(R.string.stats_no_data), style = TextStyles.mutedLabel)
            else -> {
                // Sélecteur de tri sur fond clair (onDark false).
                TracksSortSelector(state.tracksSort, isIndiv = state.isIndiv, onDark = false, onSelect = viewModel::onTracksSortSelected)
                Spacer(Modifier.height(Spacing.s11))
                LazyColumn(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(MKShapes.card)
                        .mkCard()
                        .padding(Spacing.s10),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s6)
                ) {
                    podiumRows(
                        // Cellules blanches sur cadre transparent-noir.
                        items = state.allTracks.map { track -> track.toPodiumEntry(state.isIndiv) to track },
                        contentColor = Colors.white
                    )
                }
            }
        }
    }
}
