package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.clip
import fr.harmoniamk.statsmkworld.ui.MKShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.extension.positionColor
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKText

@Composable
fun PositionCell(
    position: Int,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    is24p: Boolean,
    // Défaut = grand rendu (EditTrack) ; AddTrack passe une taille réduite pour sa grille.
    fontSize: Int = if (is24p) 50 else 70,
    onClick: (Int) -> Unit
) {
    // Place prise : invisible, sans clic et absente de l'arbre d'accessibilité.
    val appearance = if (isVisible) Modifier
        .background(Colors.blackAlphaed, MKShapes.cell)
        .border(1.dp, Colors.white, MKShapes.cell)
        .clip(MKShapes.cell)
        .clickable(role = Role.Button) { onClick(position) }
    else Modifier
        .alpha(0f)
        .clearAndSetSemantics {}
    Column(
        modifier.then(appearance),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MKText(text = position.toString(), textColor = position.positionColor(is24p), fontSize = fontSize, font = Fonts.MKPosition)
    }
}