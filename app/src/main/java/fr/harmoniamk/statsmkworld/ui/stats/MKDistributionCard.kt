package fr.harmoniamk.statsmkworld.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.percentShares
import fr.harmoniamk.statsmkworld.extension.positionColor
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles

/**
 * Histogramme de répartition des positions (P1→P12 en 12p), mutualisé entre Statistiques
 * et fiches Adversaire/Circuit. Barres ancrées sur une ligne de base commune, couleur par
 * position ([Int.positionColor]). [distribution] = liste (position → occurrences).
 */
@Composable
fun ColumnScope.DistributionChart(distribution: List<Pair<Int, Int>>) {
    val max = distribution.maxOf { it.second }.takeIf { it > 0 } ?: 1
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.s12),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.Bottom
    ) {
        distribution.forEach { (position, count) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().heightIn(min = 116.dp), contentAlignment = Alignment.BottomCenter) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        MKText(text = count.toString(), font = Fonts.Urbanist, textColor = Colors.white70, fontSize = 8)
                        Spacer(Modifier.height(Spacing.s2))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((6 + 100 * (count.toFloat() / max)).dp)
                                .clip(MKShapes.bar)
                                .background(position.positionColor())
                        )
                    }
                }
                MKText(text = position.toString(), font = Fonts.MKPosition, textColor = Colors.white55, fontSize = 8, modifier = Modifier.padding(top = Spacing.s4))
            }
        }
    }
}

/** Pied de la distribution : Top6 / Bot6 (compte + %), sur la distribution fournie. */
@Composable
fun ColumnScope.DistributionFooter(distribution: List<Pair<Int, Int>>) {
    val total = distribution.sumOf { it.second }
    val top6 = distribution.filter { it.first in 1..6 }.sumOf { it.second }
    val bot6 = distribution.filter { it.first in 7..12 }.sumOf { it.second }
    // Plus grand reste : Top 6 + Bot 6 = 100 % pile quand ils couvrent toutes les positions (12p).
    val (top6Percent, bot6Percent) = listOf(top6, bot6).percentShares(total)
    Row(Modifier.fillMaxWidth().padding(top = Spacing.s10), horizontalArrangement = Arrangement.SpaceBetween) {
        DistributionFooterStat(top6, stringResource(R.string.stats_top_n, 6), top6Percent, Colors.green)
        DistributionFooterStat(bot6, stringResource(R.string.stats_bot_n, 6), bot6Percent, Colors.red)
    }
}

@Composable
private fun DistributionFooterStat(count: Int, label: String, percent: Double, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s4)) {
        MKText(text = count.toString(), font = Fonts.Urbanist, textColor = color, fontSize = 13)
        MKText(text = "$label · ${percent.toPercentString()}", style = TextStyles.reg11White70)
    }
}
