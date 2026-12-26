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
 * Classement complet des adversaires rencontrés sur un circuit, par score moyen d'équipe
 * décroissant. Réutilise le même [MapDetailViewModel] et la grille `podiumRows`.
 */
@Composable
fun MapOpponentsRankingScreen(
    viewModel: MapDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RankingListScreen(
        title = stringResource(R.string.map_detail_opponents),
        onBack = onBack,
        loading = state.loading,
        isEmpty = state.opponents.isEmpty()
    ) {
        podiumRows(items = state.opponents.map { opponent -> opponent.toPodiumEntry() to opponent }, contentColor = Colors.white)
    }
}
