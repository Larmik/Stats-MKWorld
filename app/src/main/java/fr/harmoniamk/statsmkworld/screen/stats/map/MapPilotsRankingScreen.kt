package fr.harmoniamk.statsmkworld.screen.stats.map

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
 * Classement complet des pilotes sur un circuit, par score perso moyen décroissant.
 * Réutilise le même [MapDetailViewModel] et la grille `podiumRows`.
 */
@Composable
fun MapPilotsRankingScreen(
    viewModel: MapDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RankingListScreen(
        title = stringResource(R.string.map_detail_pilots),
        onBack = onBack,
        loading = state.loading,
        isEmpty = state.pilots.isEmpty()
    ) {
        podiumRows(items = state.pilots.map { pilot -> pilot.toPodiumEntry() to pilot }, contentColor = Colors.white)
    }
}
