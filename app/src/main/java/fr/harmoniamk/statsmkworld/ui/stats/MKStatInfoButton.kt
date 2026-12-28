package fr.harmoniamk.statsmkworld.ui.stats

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKDialog
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.Spacing

/**
 * Bouton rond d'information (ⓘ) à côté d'un indicateur : ouvre [MKDialog] (titre = libellé,
 * message = explication). État d'ouverture éphémère conservé en rotation ([rememberSaveable]).
 * Réutilisé par toutes les sections de stats (via `MetricTile.info`).
 */
@Composable
fun MKStatInfoButton(title: String, message: String, modifier: Modifier = Modifier) {
    var showDialog by rememberSaveable { mutableStateOf(false) }

    // Pastille ronde contrastée de 23 dp, calée en haut à droite d'une cible tactile de 48 dp.
    Box(
        contentAlignment = Alignment.TopEnd,
        modifier = modifier
            .size(48.dp)
            .clip(MKShapes.card)
            .clickable(role = Role.Button) { showDialog = true }
            .padding(Spacing.s6)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_info),
            contentDescription = title,
            colorFilter = ColorFilter.tint(Colors.white),
            modifier = Modifier
                .size(23.dp)
                .clip(CircleShape)
                .background(Colors.white30)
                .padding(Spacing.s3)
        )
    }

    if (showDialog) {
        MKDialog(
            title = title,
            message = message,
            buttonText = stringResource(R.string.close),
            onButtonClick = { showDialog = false },
            onDismiss = { showDialog = false }
        )
    }
}
