package fr.harmoniamk.statsmkworld.screen.stats.opponent

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.toPodiumEntry
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.stats.RankingListScreen
import fr.harmoniamk.statsmkworld.ui.stats.podiumRows

/**
 * Classement complet des pilotes contre un adversaire, par score perso moyen décroissant.
 * Réutilise le même [OpponentDetailViewModel] et la grille `podiumRows`.
 */
@Composable
fun OpponentPilotsRankingScreen(
    viewModel: OpponentDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RankingListScreen(
        title = stringResource(R.string.opponent_detail_pilots),
        onBack = onBack,
        loading = state.loading,
        isEmpty = state.pilots.isEmpty()
    ) {
        podiumRows(items = state.pilots.map { pilot -> pilot.toPodiumEntry() to pilot }, contentColor = Colors.white)
    }
}
