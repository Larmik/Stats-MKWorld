package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.SubcomposeAsyncImage
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.mkcentralUrl
import fr.harmoniamk.statsmkworld.extension.toTeamColor

/**
 * Image MKCentral (avatar, logo) : [placeholder] si [path] est absent, pendant le chargement et en
 * cas d'échec (hors ligne). Par défaut : `default_logo`.
 */
@Composable
fun MKAsyncImage(
    path: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    placeholder: @Composable () -> Unit = {
        Image(painter = painterResource(R.drawable.default_logo), contentDescription = null, modifier = modifier)
    }
) {
    if (path.isNullOrBlank()) placeholder()
    else SubcomposeAsyncImage(
        model = path.mkcentralUrl,
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier,
        loading = { placeholder() },
        error = { placeholder() }
    )
}

/** Cercle coloré avec texte (tag/initiales d'équipe), placeholder des logos d'équipe. */
@Composable
fun MKTeamCrestPlaceholder(
    size: Dp,
    color: Color,
    text: String,
    fontSize: Int = 14,
    bordered: Boolean = true
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .let { if (bordered) it.border(2.dp, Colors.white85, CircleShape) else it },
        contentAlignment = Alignment.Center
    ) {
        MKText(text = text, font = Fonts.NunitoBD, textColor = Colors.white, fontSize = fontSize, maxLines = 1)
    }
}

/** Logo d'équipe de taille [size] ; tag sur la couleur d'équipe si l'image manque ou échoue. */
@Composable
fun MKTeamLogo(team: TeamEntity?, size: Dp, modifier: Modifier = Modifier) {
    MKAsyncImage(
        path = team?.logo,
        modifier = modifier.size(size),
        placeholder = {
            MKTeamCrestPlaceholder(
                size = size,
                color = team?.color.toTeamColor(),
                text = team?.tag?.take(2)?.uppercase().orEmpty(),
                fontSize = if (size < 30.dp) 8 else if (size < 40.dp) 11 else 14,
                bordered = false
            )
        }
    )
}
