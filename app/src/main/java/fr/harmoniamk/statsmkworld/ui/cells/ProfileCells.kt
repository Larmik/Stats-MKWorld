package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.stats.StatCard
import androidx.compose.ui.semantics.Role as SemanticsRole

/**
 * Composants du **pôle Profil** mutualisés entre `ProfileScreen` et les fiches
 * autonomes (`PlayerProfileScreen`/`TeamProfileScreen`).
 */

/**
 * Pastille de rôle : fond/texte/bordure teintés selon le
 * rôle. [text] permet de surcharger le libellé (ex. « TAG HM » réutilise le style
 * « membre » gris dans la carte équipe).
 */
@Composable
fun RolePill(role: Role, text: String? = null) {
    val (bg, fg, border) = when (role) {
        // Leader : gold translucide + bordure gold.
        Role.LEADER -> Triple(Colors.gold.copy(alpha = 0.25f), Colors.gold, Colors.gold.copy(alpha = 0.55f))
        // Admin : blue translucide + bordure blue.
        Role.ADMIN -> Triple(Colors.blue.copy(alpha = 0.22f), Colors.blue, Colors.blue.copy(alpha = 0.5f))
        // Membre / allié : blanc translucide, texte blanc atténué, sans bordure.
        else -> Triple(Colors.white30, Colors.white85, Colors.transparent)
    }
    Box(
        Modifier
            .clip(MKShapes.tag)
            .background(bg)
            .border(1.dp, border, MKShapes.tag)
            .padding(horizontal = Spacing.s6, vertical = Spacing.s2)
    ) {
        MKText(
            text = (text ?: stringResource(role.labelRes)).uppercase(),
            font = Fonts.Urbanist,
            fontSize = 10,
            textColor = fg,
            resizable = false
        )
    }
}

/** Badge « Profil / Équipe MKCentral » : bleu translucide, bordure bleue. */
@Composable
private fun MkcBadge(labelRes: Int) {
    Box(
        Modifier
            .clip(MKShapes.cell)
            .background(Colors.blue.copy(alpha = 0.18f))
            .border(1.dp, Colors.blue.copy(alpha = 0.5f), MKShapes.cell)
            .padding(horizontal = Spacing.s7, vertical = Spacing.s2)
    ) {
        MKText(
            text = stringResource(labelRes).uppercase(),
            font = Fonts.Urbanist,
            fontSize = 10,
            textColor = Colors.blue,
            resizable = false
        )
    }
}

/**
 * Carte profil centrée : avatar, nom, ligne meta, bio, badge MKCentral.
 *
 * @param avatarUrl chemin MKCentral relatif (préfixé à l'affichage) → image ; `null` → pastille [avatarFallback].
 * @param metaContent ligne meta (pays + rôle joueur, ou tag + saison équipe).
 */
@Composable
fun ProfilePersonCard(
    name: String,
    avatarUrl: String?,
    avatarColor: Color,
    avatarFallback: String,
    badgeRes: Int,
    bio: String? = null,
    metaContent: @Composable () -> Unit
) {
    StatCard {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s3)
        ) {
            // Médaillon mutualisé : photo/logo si dispo, initiales/tag sinon.
            PlayerMedallion(
                initials = avatarFallback,
                avatarColor = avatarColor,
                avatarPath = avatarUrl,
                size = 76.dp,
                initialsFontSize = 23,
                borderWidth = 3.dp,
                borderColor = Colors.white85
            )
            MKText(text = name, font = Fonts.Bungee, fontSize = 20, textColor = Colors.white, modifier = Modifier.padding(top = Spacing.s8))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s7)) {
                metaContent()
            }
            bio?.takeIf { it.isNotBlank() }?.let {
                MKText(
                    text = stringResource(R.string.profile_bio, it),
                    font = Fonts.NunitoIT,
                    fontSize = 12,
                    textColor = Colors.white.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = Spacing.s8),
                    resizable = false
                )
            }
            Spacer(Modifier.height(Spacing.s8))
            MkcBadge(badgeRes)
        }
    }
}

/** Une entrée « clé → valeur » d'une carte Informations. [valueSmall] = suffixe gris (tag). */
class ProfileInfo(val key: String, val value: String, val valueSmall: String? = null)

/**
 * Carte « Informations » : grille 2 colonnes de tuiles
 * translucides libellé/valeur.
 */
@Composable
fun ProfileInfoCard(infos: List<ProfileInfo>) {
    StatCard(title = stringResource(R.string.profile_information)) {
        infos.chunked(2).forEach { rowInfos ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = Spacing.s9).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s9)
            ) {
                rowInfos.forEach { info ->
                    Column(
                        Modifier.weight(1f)
                            .fillMaxHeight()
                            .background(Colors.white30, MKShapes.card)
                            .padding(Spacing.s11)
                    ) {
                        MKText(text = info.key.uppercase(), style = TextStyles.bold10White66, textAlign = TextAlign.Start)
                        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = Spacing.s5)) {
                            MKText(text = info.value, style = TextStyles.urbanist15White, textAlign = TextAlign.Start, maxLines = 1)
                            info.valueSmall?.let {
                                Spacer(Modifier.width(Spacing.s5))
                                MKText(text = it, font = Fonts.NunitoBD, fontSize = 11, textColor = Colors.white.copy(alpha = 0.6f), textAlign = TextAlign.Start, maxLines = 1)
                            }
                        }
                    }
                }
                repeat(2 - rowInfos.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Ligne membre/allié : avatar, nom + rôle, sous-texte, chevron. Délègue à [MKListRow]. */
@Composable
fun ProfileMemberRow(
    initials: String,
    color: Color,
    name: String,
    role: Role? = null,
    roleText: String? = null,
    avatarUrl: String? = null,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    MKListRow(
        modifier = Modifier.fillMaxWidth(),
        initials = initials,
        avatarColor = color,
        name = name,
        avatarUrl = avatarUrl,
        subtitle = subtitle,
        onClick = onClick,
        titleTrailing = { role?.let { RolePill(it, roleText) } },
        trailing = { MKListRowChevron() }
    )
}

/**
 * Ligne de réglage : icône de tête + titre + sous-titre, contenu de fin (toggle/chevron).
 * [danger] colore icône et titre en rouge (Déconnexion) ; [divider] = séparateur inférieur optionnel.
 */
@Composable
fun ProfileSettingRow(
    title: String,
    leadingIcon: Int,
    subtitle: String? = null,
    danger: Boolean = false,
    divider: Boolean = true,
    onClick: () -> Unit,
    // Ligne interrupteur : la ligne entière est la commande, le `Switch` de [trailing] reste passif.
    checked: Boolean? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Column {
        val action = when (checked) {
            null -> Modifier.clickable(role = SemanticsRole.Button, onClick = onClick)
            else -> Modifier.toggleable(value = checked, role = SemanticsRole.Switch, onValueChange = { onClick() })
        }
        Row(
            Modifier.fillMaxWidth().then(action).padding(vertical = Spacing.s11),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s11)
        ) {
            Box(
                Modifier.size(32.dp).clip(MKShapes.tile).background(Colors.white30),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    tint = if (danger) Colors.red else Colors.white,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                MKText(
                    text = title,
                    font = Fonts.NunitoBD,
                    fontSize = 14,
                    textColor = if (danger) Colors.red else Colors.white,
                    textAlign = TextAlign.Start
                )
                subtitle?.let {
                    MKText(text = it, style = TextStyles.reg11White55, textAlign = TextAlign.Start, modifier = Modifier.padding(top = Spacing.s2))
                }
            }
            trailing?.invoke() ?: Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = Colors.white.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp)
            )
        }
        if (divider) Spacer(Modifier.fillMaxWidth().height(Spacing.s1).background(Colors.white.copy(alpha = 0.14f)))
    }
}
