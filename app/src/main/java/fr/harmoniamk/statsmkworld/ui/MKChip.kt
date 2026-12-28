package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import fr.harmoniamk.statsmkworld.extension.mkPill

/**
 * Pilule interactive : actif = fond blanc/texte sombre, inactif = translucide.
 * Partagée entre les filtres de wars et le compteur de lignes Tab. `enabled = false`
 * grise le libellé et coupe le clic (butée min/max du compteur).
 */
@Composable
fun MKChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .mkPill(
                MKShapes.pill,
                fill = if (active) Colors.white else Colors.white30,
                stroke = if (active) Colors.white else Colors.whiteBorderSoft
            )
            .then(
                if (onClick != null) Modifier
                    .clip(MKShapes.pill)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                    // Pas d'état « non sélectionné » : la pilule sert aussi de simple bouton.
                    .semantics { if (active) selected = true }
                else Modifier
            )
            .padding(horizontal = Spacing.s12, vertical = Spacing.s6)
    ) {
        MKText(
            text = label,
            style = when {
                !enabled -> TextStyles.bold12WhiteAlphaed
                active -> TextStyles.bold12Black
                else -> TextStyles.bold12White
            }
        )
    }
}
