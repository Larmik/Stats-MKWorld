package fr.harmoniamk.statsmkworld.ui.stats

import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.MKShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKText

/** Carte de progression des wizards : [label] + jauge ([fraction] de 0 à 1), [hint] optionnel dessous. */
@Composable
fun ProgressCard(label: String, fraction: Float, hint: String? = null, font: Font = Fonts.NunitoBD, trackColor: Color = Colors.white30) {
    StatCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
            MKText(text = label, font = font, fontSize = 14, textColor = Colors.white, resizable = false)
            Box(Modifier.weight(1f).height(6.dp).clip(MKShapes.pill).background(trackColor)) {
                Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(Colors.green))
            }
        }
        hint?.let {
            Spacer(Modifier.height(Spacing.s8))
            MKText(text = it, style = TextStyles.reg12White55, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
        }
    }
}
