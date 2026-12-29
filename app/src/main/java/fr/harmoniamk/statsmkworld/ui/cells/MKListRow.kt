package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.extension.toTeamColor
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles

/** Couleur stable de la pastille d'un joueur, dérivée de son id (palette équipe). */
fun playerAvatarColor(id: String): Color = ((id.hashCode() and 0x7fffffff) % 32 + 1).toTeamColor()

/**
 * Ligne de liste générique : carte sombre, pastille ronde (avatar [avatarUrl]
 * sinon [initials] sur [avatarColor]), titre + [titleTrailing], [subtitle], slot [trailing].
 * [leading] remplace la pastille (ex. logo de tournoi) ; initiales/couleur sont alors ignorées.
 *
 * Composant **partagé unique** des listes (Profil, AddWar, Debug, actions de war), généralisé
 * par paramètres.
 */
@Composable
fun MKListRow(
    name: String,
    modifier: Modifier = Modifier,
    initials: String = "",
    avatarColor: Color = Colors.transparent,
    avatarUrl: String? = null,
    subtitle: String? = null,
    avatarSize: Dp = 34.dp,
    onClick: (() -> Unit)? = null,
    selected: Boolean? = null,
    leading: (@Composable () -> Unit)? = null,
    titleTrailing: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier
            .clip(MKShapes.card)
            .mkCard()
            .let { base ->
                when {
                    onClick == null -> base
                    selected == null -> base.clickable(role = Role.Button, onClick = onClick)
                    else -> base.selectable(selected = selected, role = Role.Button, onClick = onClick)
                }
            }
            .padding(horizontal = Spacing.s12, vertical = Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s11)
    ) {
        // Médaillon joueur mutualisé : photo si dispo, initiales sinon.
        when (leading) {
            null -> PlayerMedallion(
                initials = initials,
                avatarColor = avatarColor,
                avatarPath = avatarUrl,
                size = avatarSize,
                borderWidth = 2.dp,
                borderColor = Colors.white.copy(alpha = 0.75f)
            )
            else -> leading()
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s6)) {
                // `weight` : le nom laisse sa place à la pastille.
                MKText(text = name, style = TextStyles.bold14White, textAlign = TextAlign.Start, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                titleTrailing?.invoke(this)
            }
            subtitle?.let {
                MKText(text = it, font = Fonts.Urbanist, fontSize = 11, textColor = Colors.white55, textAlign = TextAlign.Start, modifier = Modifier.padding(top = Spacing.s2), maxLines = 1)
            }
        }
        trailing?.invoke()
    }
}

/** Chevron de fin d'une [MKListRow] menant à un autre écran/étape. */
@Composable
fun MKListRowChevron() {
    Icon(
        painter = painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = Colors.white.copy(alpha = 0.45f),
        modifier = Modifier.size(18.dp)
    )
}

/**
 * Pastille de sélection d'une [MKListRow] : cercle vide (bordure atténuée)
 * quand non sélectionné, cercle vert plein avec ✓ sombre quand [selected].
 */
@Composable
fun MKListRowCheck(selected: Boolean) {
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) Colors.green else Colors.transparent)
            .border(2.dp, if (selected) Colors.green else Colors.whiteBorderSoft, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) MKText(text = "✓", style = TextStyles.bold12Black, resizable = false)
    }
}
