package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.diffColor
import fr.harmoniamk.statsmkworld.extension.displayedMap
import fr.harmoniamk.statsmkworld.extension.displayedTag
import fr.harmoniamk.statsmkworld.model.local.Maps
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles

private const val TrackNameFontSize = 12
private const val TrackTagFontSize = 10
private const val MaxShockIcons = 3

/**
 * Hauteur uniforme des [MKTrackCell], dimensionnée pour le cas max (nom sur 2 lignes + tag) :
 * paddings 8 + 8, image 36, marge 4 (56 dp) + texte en sp pour suivre l'échelle de police.
 * Nunito (bd/it) : line-height = 1,364 × taille (hhea 1011/−353 pour 1000 unités) → (12×2 + 10)
 * × 1,364 ≈ 46,4 sp, +1 sp d'arrondi (≈ 103 dp à l'échelle 1). Partagée avec les cellules voisines.
 */
val TrackCellHeight: Dp
    @Composable get() = 56.dp + with(LocalDensity.current) {
        ((TrackNameFontSize * 2 + TrackTagFontSize) * 1.364f + 1f).sp.toDp()
    }

/**
 * Cellule de course/circuit partagée. Horizontal : bande colorée (accent) · image + nom ·
 * zone shocks réservée · score + diff. Deux modes :
 * - **course jouée** (`track != null`) : score + diff colorisée, accent selon la diff. → détail.
 * - **sélection** / aperçu (`maps`, sans `track`) : image + nom seuls, accent blanc. → sélection.
 *
 * Intermission : seul le dernier circuit (arrivée) est représenté, sans tag ; sinon le tag
 * (`Maps.name`) est affiché sous le nom. Hauteur uniforme ([TrackCellHeight]) calée sur
 * « nom sur 2 lignes + tag » ; le bloc image + nom + tag y est centré verticalement.
 */
@Composable
fun MKTrackCell(
    modifier: Modifier = Modifier,
    track: WarTrackDetails? = null,
    maps: List<Maps> = listOf(),
    is24p: Boolean = false,
    // null : pas d'état de sélection ; onClick null : aperçu non cliquable.
    selected: Boolean? = null,
    onClick: (() -> Unit)? = null
) {
    val trackMaps = track?.maps ?: maps
    val displayedMap = trackMaps.displayedMap()
    // Accent (liseré + diff) : vert manche gagnée, rouge perdue (blanc = nul / 24 j / sélection).
    val accent: Color = when {
        track == null -> if (selected == true) Colors.green else Colors.white
        is24p -> Colors.white
        else -> track.diffScore.diffColor()
    }
    val shockCount = track?.track?.shocks.orEmpty().sumOf { it.count }
    Row(
        modifier
            .height(TrackCellHeight)
            .clip(MKShapes.card)
            .background(Colors.white30, MKShapes.card)
            .let {
                when {
                    onClick == null -> it
                    selected == null -> it.clickable(role = Role.Button, onClick = onClick)
                    else -> it.selectable(selected = selected, role = Role.Button, onClick = onClick)
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Bande colorée verticale (bord gauche, pleine hauteur).
        Box(Modifier.width(3.dp).fillMaxHeight().background(accent))
        // 2. Colonne centrale : image du circuit + nom + tag, hauteur naturelle centrée (Row).
        Column(
            Modifier.weight(1f).padding(start = Spacing.s8, top = Spacing.s8, bottom = Spacing.s8),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            displayedMap?.let {
                Image(
                    painter = painterResource(it.picture),
                    contentDescription = null,
                    modifier = Modifier.size(width = 56.dp, height = 36.dp).clip(MKShapes.tag)
                )
            }
            MKText(
                modifier = Modifier.padding(top = Spacing.s4),
                text = displayedMap?.label?.let { stringResource(it) } ?: "-",
                font = Fonts.NunitoBD,
                textColor = Colors.white,
                fontSize = TrackNameFontSize,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
            trackMaps.displayedTag()?.let {
                MKText(text = it, font = Fonts.NunitoIT, textColor = Colors.white, fontSize = TrackTagFontSize, maxLines = 1)
            }
        }
        // 3. Zone shocks : largeur TOUJOURS réservée (placeholder invisible si aucun shock).
        val shocksDescription = pluralStringResource(R.plurals.currentwar_total_shocks, shockCount, shockCount)
        Column(
            Modifier.width(20.dp)
                // Éclairs annoncés en une fois : les icônes sont muettes.
                .clearAndSetSemantics { if (shockCount > 0) contentDescription = shocksDescription },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s2)
        ) {
            // Au-delà du seuil : une icône + compteur, pour tenir dans la hauteur fixe.
            repeat(if (shockCount > MaxShockIcons) 1 else shockCount) {
                Image(
                    painter = painterResource(R.drawable.shock),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (shockCount > MaxShockIcons)
                MKText(modifier = Modifier.wrapContentWidth(unbounded = true), text = stringResource(R.string.shock_count_format, shockCount), textColor = Colors.white, fontSize = TrackTagFontSize, maxLines = 1, resizable = false)
        }
        // 4. Score + diff (course jouée uniquement), à DROITE, centrés verticalement.
        track?.let {
            Column(
                Modifier.padding(start = Spacing.s6, end = Spacing.s8),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MKText(
                    text = if (is24p) it.teamScore.toString() else "${it.teamScore}-${it.opponentScore}",
                    style = TextStyles.urbanist15White,
                    maxLines = 1
                )
                if (!is24p) MKText(
                    text = it.displayedDiff,
                    font = Fonts.Urbanist,
                    textColor = accent,
                    fontSize = 12,
                    modifier = Modifier.padding(top = Spacing.s2)
                )
            }
        }
    }
}
