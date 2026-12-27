package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.ui.cells.MKListRowCheck

/**
 * Case à cocher libellée : pilule translucide (style [MKChip] inactif) + pastille
 * [MKListRowCheck] réutilisée. Stateless : [checked] piloté par l'appelant, clic remonté via [onClick].
 */
@Composable
fun MKCheckbox(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MKShapes.pill
    Row(
        modifier
            .clip(shape)
            .background(Colors.white30, shape)
            .border(1.dp, Colors.whiteBorderSoft, shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(start = Spacing.s6, end = Spacing.s12, top = Spacing.s4, bottom = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s7)
    ) {
        MKListRowCheck(selected = checked)
        MKText(text = label, style = TextStyles.bold12White, maxLines = 1)
    }
}
