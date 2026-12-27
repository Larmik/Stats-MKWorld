package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.toTeamColor
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKAsyncImage
import fr.harmoniamk.statsmkworld.ui.MKTeamCrestPlaceholder

/** Écusson d'équipe circulaire : logo MKCentral, sinon [text] sur [color] (par défaut tag et couleur de l'équipe). */
@Composable
fun TeamCrest(
    team: TeamEntity?,
    size: Dp,
    fontSize: Int = 14,
    color: Color = team?.color.toTeamColor(),
    text: String = team?.tag?.take(2)?.uppercase().orEmpty()
) {
    MKAsyncImage(
        path = team?.logo,
        modifier = Modifier.size(size).clip(CircleShape).border(2.dp, Colors.white85, CircleShape),
        placeholder = { MKTeamCrestPlaceholder(size, color, text, fontSize) }
    )
}
