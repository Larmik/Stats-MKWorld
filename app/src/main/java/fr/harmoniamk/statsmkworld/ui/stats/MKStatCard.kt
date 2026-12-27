package fr.harmoniamk.statsmkworld.ui.stats

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKAsyncImage
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKTeamCrestPlaceholder
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextStyle
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles

/**
 * Carte translucide standard du pôle Stats (fond sombre, bordure blanche, radius 6). Titre en
 * eyebrow optionnel. Mutualisée avec les fiches Adversaire/Circuit.
 */
@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleTrailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .mkCard()
            .padding(Spacing.s13)
    ) {
        title?.let {
            when (titleTrailing) {
                null -> Eyebrow(it)
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow(it)
                    Spacer(Modifier.weight(1f))
                    titleTrailing()
                }
            }
            Spacer(Modifier.height(Spacing.s11))
        }
        content()
    }
}

/** Eyebrow (petit titre majuscule blanc) — libellé de section des cartes. */
@Composable
fun Eyebrow(text: String) {
    MKText(
        text = text.uppercase(),
        style = TextStyles.bold12White,
        textAlign = TextAlign.Start
    )
}

/** Libellé de section majuscule, pleine largeur ; [color] et [fontSize] pour s'adapter au fond. */
@Composable
fun SectionLabel(text: String, color: Color = Colors.white, fontSize: Int = 13) {
    MKText(
        text = text.uppercase(),
        font = Fonts.NunitoBD,
        textColor = color,
        fontSize = fontSize,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.s4, bottom = Spacing.s2)
    )
}

/**
 * En-tête de fiche : pastille + nom (Bungee) + sous-titre. [logo] = chemin MKCentral relatif, préfixé ici
 * (sinon pastille [color]) ; [pictureRes] (circuit) prioritaire sur [logo] ; [fallbackText] =
 * texte de la pastille sans logo/picture (initiales joueur / tag). [tag] (circuit) affiché
 * en italique sous le nom.
 */
@Composable
fun StatHeaderCard(
    name: String,
    subtitle: String,
    color: Color,
    logo: String? = null,
    pictureRes: Int? = null,
    fallbackText: String? = null,
    tag: String? = null
) {
    StatCard {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s13), verticalAlignment = Alignment.CenterVertically) {
            when {
                pictureRes != null -> Image(
                    painter = painterResource(pictureRes),
                    contentDescription = null,
                    modifier = Modifier.size(52.dp).clip(MKShapes.chip).border(2.dp, Colors.white85, MKShapes.chip)
                )
                else -> MKAsyncImage(
                    path = logo,
                    modifier = Modifier.size(52.dp).clip(CircleShape).border(2.dp, Colors.white85, CircleShape),
                    placeholder = {
                        when (fallbackText) {
                            null -> Image(
                                painter = painterResource(R.drawable.default_logo),
                                contentDescription = null,
                                modifier = Modifier.size(52.dp).clip(CircleShape)
                            )
                            else -> MKTeamCrestPlaceholder(size = 52.dp, color = color, text = fallbackText, fontSize = 16)
                        }
                    }
                )
            }
            Column(Modifier.weight(1f)) {
                MKText(text = name, style = TextStyles.bungee17White, textAlign = TextAlign.Start, maxLines = 2)
                tag?.let {
                    MKText(text = it, font = Fonts.NunitoIT, textColor = Colors.white, fontSize = 12, textAlign = TextAlign.Start, maxLines = 1)
                }
                MKText(text = subtitle, style = TextStyles.mutedCaption, textAlign = TextAlign.Start, modifier = Modifier.padding(top = Spacing.s4))
            }
        }
    }
}

/** Barre horizontale V/N/D proportionnelle (vert / blanc / rouge) — arrondie, hauteur 13. */
@Composable
fun WinTieLossBar(won: Int, tied: Int, loss: Int) {
    val total = (won + tied + loss).takeIf { it > 0 } ?: 1
    Row(
        Modifier.fillMaxWidth().height(13.dp).clip(MKShapes.pill).background(Color(0x38000000))
    ) {
        if (won > 0) Box(Modifier.weight(won.toFloat() / total).fillMaxHeight().background(Colors.green))
        if (tied > 0) Box(Modifier.weight(tied.toFloat() / total).fillMaxHeight().background(Colors.white))
        if (loss > 0) Box(Modifier.weight(loss.toFloat() / total).fillMaxHeight().background(Colors.red))
    }
}

/**
 * Carte « bilan » : gros winrate (vert) + résumé V/N/D + barre V/N/D.
 * Sans résultat (V+N+D = 0), « - » en blanc si [dashWhenEmpty]. [subtitle] libre (ex. « de winrate sur N wars/passages ») ;
 * sans lui, le résumé V/N/D prend sa place. [delta] de winrate et [titleTrailing] optionnels.
 * Utilisée par les fiches Adversaire et Circuit et par l'écran Stats.
 */
@Composable
fun BalanceCard(
    title: String,
    winrate: Double,
    won: Int,
    tied: Int,
    loss: Int,
    subtitle: String? = null,
    delta: Double? = null,
    winrateTint: Color = winrateColor(winrate),
    titleTrailing: (@Composable () -> Unit)? = null,
    dashWhenEmpty: Boolean = true
) {
    val empty = dashWhenEmpty && won + tied + loss == 0
    val summary = stringResource(R.string.stats_balance_vnd, won, tied, loss)
    StatCard(title = title, titleTrailing = titleTrailing) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                MKText(text = if (empty) "-" else winrate.toPercentString(), font = Fonts.Urbanist, textColor = if (empty) Colors.white else winrateTint, fontSize = 30, textAlign = TextAlign.Start)
                delta?.takeIf { it != 0.0 }?.let {
                    MKText(
                        text = "${it.toPercentString(signed = true)} ${if (it > 0) "↗" else "↘"}",
                        font = Fonts.NunitoBD,
                        textColor = if (it > 0) Colors.green else Colors.red,
                        fontSize = 12,
                        modifier = Modifier.padding(bottom = Spacing.s4)
                    )
                }
            }
            when (subtitle) {
                null -> MKText(text = summary, style = TextStyles.mutedCaption)
                else -> MKText(text = subtitle, style = TextStyles.mutedCaption, textAlign = TextAlign.End, maxLines = 2)
            }
        }
        subtitle?.let {
            Spacer(Modifier.height(Spacing.s6))
            MKText(text = summary, style = TextStyles.mutedCaption, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(Spacing.s11))
        WinTieLossBar(won, tied, loss)
    }
}

/**
 * Grille régulière de « tuiles » valeur + libellé (fond translucide), [columns] colonnes à
 * poids égal, toutes de même largeur. Utilisée par les fiches (« Séries & scores »,
 * « Scores moyens », « Top 6 / Bot 6 »). [accent] optionnel colore la valeur.
 */
@Composable
fun ColumnScope.StatTiles(tiles: List<StatTile>, columns: Int = 2) {
    tiles.chunked(columns).forEach { rowTiles ->
        Row(
            Modifier.fillMaxWidth().padding(bottom = Spacing.s8).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8)
        ) {
            rowTiles.forEach { tile ->
                StatTileCell(
                    value = tile.value,
                    label = tile.label,
                    valueStyle = TextStyles.urbanist18White,
                    valueColor = tile.accent,
                    labelMaxLines = 2,
                    borderColor = tile.borderColor,
                    contentPadding = PaddingValues(Spacing.s10)
                )
            }
            repeat(columns - rowTiles.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * Tuile valeur + libellé (fond translucide) partagée par [StatTiles] et « Chiffres clés » :
 * [valueColor] remplace la couleur du style, [centered] centre le texte, [borderColor] ajoute un liseré.
 */
@Composable
fun RowScope.StatTileCell(
    value: String,
    label: String,
    valueStyle: MKTextStyle,
    contentPadding: PaddingValues,
    valueColor: Color? = null,
    labelMaxLines: Int = Int.MAX_VALUE,
    centered: Boolean = false,
    borderColor: Color? = null
) {
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Column(
        Modifier.weight(1f)
            .fillMaxHeight()
            .background(Colors.white30, MKShapes.card)
            .let { base -> borderColor?.let { base.border(1.dp, it.copy(alpha = 0.5f), MKShapes.card) } ?: base }
            .padding(contentPadding),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        // maxLines = 1 : MKText réduit la police au lieu de couper « 100,00 % » sur 2 lignes.
        MKText(text = value, font = valueStyle.font, fontSize = valueStyle.fontSize, textColor = valueColor ?: valueStyle.textColor, textAlign = textAlign, maxLines = 1)
        MKText(text = label, style = if (centered) TextStyles.reg11White70 else TextStyles.reg10White70, textAlign = textAlign, maxLines = labelMaxLines, modifier = Modifier.padding(top = Spacing.s6))
    }
}

/** Tuile valeur + libellé pour [StatTiles] : [accent]/[borderColor] optionnels (Top6/Bot6). */
class StatTile(
    val label: String,
    val value: String,
    val accent: Color? = null,
    val borderColor: Color? = null
)

/**
 * Couleur d'un pourcentage de winrate selon le seuil (mutualisé, fiches Adversaire &
 * Circuit) : **rouge** si < 50 %, **blanc** si = 50 %, **vert** si > 50 %.
 */
private fun winrateColor(winrate: Double): Color = when {
    winrate > 50 -> Colors.green
    winrate < 50 -> Colors.red
    else -> Colors.white
}
