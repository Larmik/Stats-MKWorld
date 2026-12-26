package fr.harmoniamk.statsmkworld.ui.stats

import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKText

/**
 * Contenu « Top / Bot » (deux colonnes Tops | Bottoms, une ligne par seuil), mutualisé
 * entre fiches Adversaire/Circuit et Stats équipe. [tops]/[bottoms] = listes (rang N → compte).
 * [usePositionFont] : police MKPosition pour les tables individuelles (positions).
 *
 * Tables équipe/adversaire (`usePositionFont` false) : la ligne N=6 (redondante avec
 * « Records & séries ») et les lignes à 0 sont masquées. Tables individuelles : toutes les lignes.
 */
@Composable
fun ColumnScope.TopBottomColumns(
    tops: List<Pair<Int, Int>>,
    bottoms: List<Pair<Int, Int>>,
    usePositionFont: Boolean = false
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s16)) {
        TopBottomColumn(title = stringResource(R.string.stats_tops), isTop = true, entries = tops, accent = Colors.green, usePositionFont = usePositionFont)
        TopBottomColumn(title = stringResource(R.string.stats_bottoms), isTop = false, entries = bottoms, accent = Colors.red, usePositionFont = usePositionFont)
    }
}

/**
 * Lignes affichées d'une table Top/Bot équipe/adversaire : sans la ligne N=6 ni les lignes
 * à 0. Source unique du rendu ET du masquage de section (`hasDisplayableTopBottom`).
 */
fun List<Pair<Int, Int>>.displayableTopBottomRows(): List<Pair<Int, Int>> = this
    .filterNot { (n, _) -> n == 6 }
    .filter { (_, count) -> count > 0 }

/** Vrai s'il reste au moins une ligne affichable (N=5→2, > 0) → aligne le masquage de section sur le rendu. */
fun hasDisplayableTopBottom(tops: List<Pair<Int, Int>>, bottoms: List<Pair<Int, Int>>): Boolean =
    tops.displayableTopBottomRows().isNotEmpty() || bottoms.displayableTopBottomRows().isNotEmpty()

@Composable
private fun androidx.compose.foundation.layout.RowScope.TopBottomColumn(
    title: String,
    isTop: Boolean,
    entries: List<Pair<Int, Int>>,
    accent: androidx.compose.ui.graphics.Color,
    usePositionFont: Boolean
) {
    // Individuelles : toutes les lignes ; équipe/adversaire : lignes affichables (N=6 + zéros masqués).
    val displayed = when (usePositionFont) {
        true -> entries
        else -> entries.displayableTopBottomRows()
    }
    Column(Modifier.weight(1f)) {
        MKText(
            text = title.uppercase(),
            font = Fonts.NunitoBD,
            textColor = accent,
            fontSize = 11,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s6)
        )
        displayed.forEach { (n, count) ->
            val label = stringResource(if (isTop) R.string.stats_top_n else R.string.stats_bot_n, n)
            Row(
                Modifier.fillMaxWidth().padding(vertical = Spacing.s3),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (usePositionFont) {
                    true -> MKText(text = label, font = Fonts.MKPosition, textColor = Colors.white, fontSize = 16)
                    else -> MKText(text = label, textColor = Colors.white70, fontSize = 12, textAlign = TextAlign.Start)
                }
                MKText(text = count.toString(), style = TextStyles.urbanist14White)
            }
        }
    }
}
