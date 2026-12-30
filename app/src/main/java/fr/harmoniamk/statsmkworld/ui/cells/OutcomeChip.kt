package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.TextStyles

/** Côté d'une pastille, aussi sa largeur max quand l'appelant la laisse rétrécir. */
val OutcomeChipSize = 30.dp

/** Pastille de résultat carrée arrondie : V (vert), N (blanc), D (rouge). */
@Composable
fun OutcomeChip(outcome: Int, modifier: Modifier = Modifier) {
    val (label, color) = when {
        outcome > 0 -> stringResource(R.string.win_short) to Colors.green
        outcome < 0 -> stringResource(R.string.loss_short) to Colors.red
        else -> stringResource(R.string.tie_short) to Colors.white
    }
    Box(
        modifier = modifier.size(OutcomeChipSize).clip(MKShapes.chip).background(color),
        contentAlignment = Alignment.Center
    ) {
        MKText(text = label, style = TextStyles.bold13Black)
    }
}
