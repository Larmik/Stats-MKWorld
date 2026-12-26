package fr.harmoniamk.statsmkworld.ui.cells

import fr.harmoniamk.statsmkworld.ui.TextStyles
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
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText

/** Pastille de résultat carrée arrondie : V (vert), N (blanc), D (rouge). */
@Composable
fun OutcomeChip(outcome: Int) {
    val (label, color) = when {
        outcome > 0 -> stringResource(R.string.v) to Colors.green
        outcome < 0 -> stringResource(R.string.d) to Colors.red
        else -> stringResource(R.string.n) to Colors.white
    }
    Box(
        modifier = Modifier.size(30.dp).clip(MKShapes.chip).background(color),
        contentAlignment = Alignment.Center
    ) {
        MKText(text = label, style = TextStyles.bold13Black)
    }
}
