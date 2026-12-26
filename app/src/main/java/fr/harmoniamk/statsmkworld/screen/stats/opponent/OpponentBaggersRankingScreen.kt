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
 * Classement complet des baggeurs contre un adversaire, par part de shocks décroissante.
 * Réutilise le même [OpponentDetailViewModel] et la grille `podiumRows`.
 */
@Composable
fun OpponentBaggersRankingScreen(
    viewModel: OpponentDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RankingListScreen(
        title = stringResource(R.string.opponent_detail_baggers),
        onBack = onBack,
        loading = state.loading,
        isEmpty = state.baggers.isEmpty()
    ) {
        podiumRows(items = state.baggers.map { bagger -> bagger.toPodiumEntry() to bagger }, contentColor = Colors.white)
    }
}
