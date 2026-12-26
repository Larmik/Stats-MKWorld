package fr.harmoniamk.statsmkworld.ui.stats

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

/**
 * Carte translucide standard du pôle Stats (fond sombre, bordure blanche, radius 6). Titre en
 * eyebrow optionnel. Mutualisée avec les fiches Adversaire/Circuit (#27).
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
            .padding(13.dp)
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
            Spacer(Modifier.height(11.dp))
        }
        content()
    }
}

/** Eyebrow (petit titre majuscule blanc) — libellé de section des cartes. */
@Composable
fun Eyebrow(text: String) {
    MKText(
        text = text.uppercase(),
        fontSize = 12,
        font = Fonts.NunitoBD,
        textColor = Colors.white,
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
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)
    )
}

/**
 * En-tête de fiche : pastille + nom (Bungee) + sous-titre. [logo] = URL MKCentral déjà préfixée
 * (sinon pastille [color]) ; [pictureRes] (circuit) prioritaire sur [logo] ; [fallbackText] =
 * texte de la pastille sans logo/picture (initiales joueur / tag). [tag] (circuit, #101) affiché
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
        Row(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                pictureRes != null -> Image(
                    painter = painterResource(pictureRes),
                    contentDescription = null,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).border(2.dp, Colors.white85, RoundedCornerShape(8.dp))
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
                MKText(text = name, font = Fonts.Bungee, textColor = Colors.white, fontSize = 17, textAlign = TextAlign.Start, maxLines = 2)
                tag?.let {
                    MKText(text = it, font = Fonts.NunitoIT, textColor = Colors.white, fontSize = 12, textAlign = TextAlign.Start, maxLines = 1)
                }
                MKText(text = subtitle, textColor = Colors.white66, fontSize = 12, textAlign = TextAlign.Start, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

/** Barre horizontale V/N/D proportionnelle (vert / blanc / rouge) — arrondie, hauteur 13. */
@Composable
fun WinTieLossBar(won: Int, tied: Int, loss: Int) {
    val total = (won + tied + loss).takeIf { it > 0 } ?: 1
    Row(
        Modifier.fillMaxWidth().height(13.dp).clip(RoundedCornerShape(20.dp)).background(Color(0x38000000))
    ) {
        if (won > 0) Box(Modifier.weight(won.toFloat() / total).fillMaxHeight().background(Colors.green))
        if (tied > 0) Box(Modifier.weight(tied.toFloat() / total).fillMaxHeight().background(Colors.white))
        if (loss > 0) Box(Modifier.weight(loss.toFloat() / total).fillMaxHeight().background(Colors.red))
    }
}

/**
 * Carte « bilan » : gros winrate (vert) + résumé V/N/D + barre V/N/D.
 * [subtitle] libre (ex. « de winrate sur N wars/passages »). Utilisée par les fiches
 * Adversaire (« Bilan face à eux ») et Circuit (« Performance »).
 */
@Composable
fun BalanceCard(title: String, winrate: Double, won: Int, tied: Int, loss: Int, subtitle: String) {
    StatCard(title = title) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            MKText(text = winrate.toPercentString(), font = Fonts.Urbanist, textColor = winrateColor(winrate), fontSize = 30, textAlign = TextAlign.Start)
            MKText(text = subtitle, textColor = Colors.white66, fontSize = 12, textAlign = TextAlign.End, maxLines = 2)
        }
        Spacer(Modifier.height(6.dp))
        MKText(text = stringResource(R.string.stats_balance_vnd, won, tied, loss), textColor = Colors.white66, fontSize = 12, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(11.dp))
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
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rowTiles.forEach { tile ->
                Column(
                    Modifier.weight(1f)
                        .background(Colors.white30, MKShapes.card)
                        .let { base -> tile.borderColor?.let { base.border(1.dp, it.copy(alpha = 0.5f), MKShapes.card) } ?: base }
                        .padding(10.dp)
                ) {
                    MKText(text = tile.value, font = Fonts.Urbanist, textColor = tile.accent ?: Colors.white, fontSize = 18, textAlign = TextAlign.Start, maxLines = 1)
                    MKText(text = tile.label, textColor = Colors.white70, fontSize = 10, textAlign = TextAlign.Start, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                }
            }
            repeat(columns - rowTiles.size) { Spacer(Modifier.weight(1f)) }
        }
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
fun winrateColor(winrate: Double): Color = when {
    winrate > 50 -> Colors.green
    winrate < 50 -> Colors.red
    else -> Colors.white
}
