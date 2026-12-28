package fr.harmoniamk.statsmkworld.extension

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKShapes

/** Style de carte : fond sombre translucide + bordure blanche 1 dp. */
fun Modifier.mkCard(shape: Shape = MKShapes.card): Modifier =
    background(Colors.blackAlphaed, shape).border(1.dp, Colors.whiteBorder, shape)

/** Pastille translucide (fond + bordure) des chips et cases à cocher ; clip et clic restent à l'appelant. */
fun Modifier.mkPill(shape: Shape, fill: Color = Colors.white30, stroke: Color = Colors.whiteBorderSoft): Modifier =
    background(fill, shape).border(1.dp, stroke, shape)
