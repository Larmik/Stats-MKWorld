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
import fr.harmoniamk.statsmkworld.extension.toCompactString
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.screen.stats.ranking.RankingItem
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
import fr.harmoniamk.statsmkworld.ui.stats.RankingFrame
import fr.harmoniamk.statsmkworld.ui.stats.podiumRows

/**
 * Classement complet des adversaires. [isTeam] false → adversaires du joueur (score
 * joueur), true → adversaires d'équipe (écart). Réutilise le même `StatsFullViewModel`
 * et la grille `podiumRows`. Tri Occurrences / Winrate / Score moy.
 */
@Composable
fun PlayerOpponentsRankingScreen(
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
    val podiums = (if (isTeam) state.teamOpponentsByWindow[window] else state.playerOpponentsByWindow[window])
        ?: StatsFullViewModel.OpponentPodiums()
    // Tri + conversion mémoïsés ; winrate / score exclus sous le seuil d'échantillon (comme les Top / Flop).
    val rows = remember(sortIndex, podiums, isTeam) {
        podiums.all
            .let { list ->
                when (sortIndex) {
                    1 -> list.filter { it.stats.warStats.warsPlayed >= Stats.MIN_RANKING_SAMPLE }.sortedByDescending { it.winratePercent }
                    2 -> list.filter { it.stats.warStats.warsPlayed >= Stats.MIN_RANKING_SAMPLE }.sortedByDescending { it.stats.averagePoints }
                    else -> list.sortedByDescending { it.stats.warStats.warsPlayed }
                }
            }
            .map { opponent -> podiumEntryOf(opponent, isTeam) to opponent }
    }

    BaseScreen(title = stringResource(R.string.best_opponents_section), onBack = onBack) {
        when {
            state.loading -> CircularProgressIndicator()
            podiums.all.isEmpty() -> MKText(text = stringResource(R.string.stats_no_data), style = TextStyles.mutedLabel)
            else -> {
                MKSegmentedSelector(
                    items = listOf(
                        stringResource(R.string.occurrences),
                        stringResource(R.string.winrate),
                        stringResource(R.string.score)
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

/**
 * Adversaire → entrée de podium. [isTeam] true ⇒ écart d'équipe ; false ⇒ score du joueur.
 * Nom/tag du roster, logo de l'équipe parente.
 */
private fun podiumEntryOf(ranking: RankingItem.OpponentRanking, isTeam: Boolean): PodiumEntry =
    PodiumEntry(
        name = ranking.team.name,
        logo = ranking.team.logo,
        stats = listOf(
            R.string.times_played_short to ranking.warsPlayedLabel,
            R.string.winrate to ranking.winrateLabel,
            R.string.form_score to if (isTeam) ranking.stats.averagePointsLabel else ranking.stats.averagePoints.toCompactString()
        )
    )
