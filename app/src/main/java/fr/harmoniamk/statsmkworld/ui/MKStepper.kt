package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role

/**
 * Stepper de wizard : rangée d'étapes de poids égal, étape active =
 * pastille blanche/texte sombre, autres = texte atténué. LE composant stepper du projet, ne pas
 * recréer. Utilisé par le wizard AddWar. Stateless : étape courante pilotée par
 * [step], index cliqué remonté via [onStepClick] ; cliquable seulement si [enabled] l'autorise.
 */
@Composable
fun MKStepper(
    steps: List<String>,
    step: Int = 0,
    enabled: (Int) -> Boolean = { true },
    onStepClick: (Int) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6)
    ) {
        steps.forEachIndexed { index, label ->
            val active = index == step
            val clickable = enabled(index)
            Box(
                Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(MKShapes.card)
                    .background(if (active) Colors.white else Colors.white30)
                    .selectable(selected = active, enabled = clickable, role = Role.Tab) { onStepClick(index) }
                    .padding(vertical = Spacing.s7, horizontal = Spacing.s3),
                contentAlignment = Alignment.Center
            ) {
                MKText(
                    text = label,
                    style = if (active) TextStyles.bold11Black else TextStyles.bold11White55,
                    maxLines = 1
                )
            }
        }
    }
}
