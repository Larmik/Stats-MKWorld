package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Message d'état vide commun (liste ou écran sans donnée). */
@Composable
fun MKEmptyState(text: Int, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = Spacing.s20), contentAlignment = Alignment.Center) {
        MKText(text = text, style = TextStyles.mutedBody)
    }
}
