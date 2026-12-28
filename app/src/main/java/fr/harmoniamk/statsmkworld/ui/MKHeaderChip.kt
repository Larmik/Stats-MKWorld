package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import fr.harmoniamk.statsmkworld.extension.mkPill

/**
 * Pastille cliquable de header, composant **partagé unique** : fond blanc translucide,
 * coins 10 dp. Utilisée par le dropdown de saison ([MKSeasonDropdown]) et « Voir par période »
 * pour un rendu identique ; `trailing` optionnel (chevron) distingue le dropdown.
 */
@Composable
fun MKHeaderChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val shape = MKShapes.button
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .mkPill(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.s10, vertical = Spacing.s7),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s5)
    ) {
        MKText(
            text = label,
            style = TextStyles.bold12White,
            textAlign = TextAlign.Start,
            maxLines = 1
        )
        trailing?.invoke()
    }
}
