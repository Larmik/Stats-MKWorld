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
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.screen.stats.ranking.RankingItem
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
 * Classement complet des adversaires. [isTeam] false → adversaires du joueur (score
 * joueur), true → adversaires d'équipe (écart). Réutilise le même `StatsFullViewModel`
 * et la grille `podiumRows`. Tri Occurrences / Winrate / Score moy.
 */
@Composable
fun PlayerOpponentsRankingScreen(
    viewModel: StatsFullViewModel,
    isTeam: Boolean,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortIndex by rememberSaveable { mutableIntStateOf(0) }

    // All-time (index 0) : destination autonome sans sélecteur de période.
    val podiums = (if (isTeam) state.teamOpponentsByWindow[0] else state.playerOpponentsByWindow[0])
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
                        stringResource(R.string.stats_sort_occurrences),
                        stringResource(R.string.stats_sort_winrate),
                        stringResource(R.string.stats_sort_score)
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
            R.string.form_winrate to ranking.winrateLabel,
            R.string.form_score to if (isTeam) ranking.stats.averagePointsLabel else ranking.stats.averagePoints.toString()
        )
    )
