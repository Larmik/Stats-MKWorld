package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.positionColor
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles

/**
 * Cellule joueur avec compteur de shocks et édition optionnelle de la position, partagée.
 *
 * Carte translucide, nom en haut puis grille 3 colonnes centrée : `−` | (position en haut, icône
 * shock + compteur en bas) | `+`, rangées à hauteur fixe pour aligner les steppers. Si
 * [onDecreasePosition]/[onIncreasePosition] sont fournis, la position porte des boutons ± bornés
 * (1..[maxPosition]) ; sinon lecture seule.
 *
 * Shocks **hors calcul du score** ; la position alimente le recalcul du score à la validation.
 */
@Composable
fun PlayerShockCell(
    name: String,
    position: Int,
    is24p: Boolean,
    shockCount: Int,
    onAddShock: () -> Unit,
    onRemoveShock: () -> Unit,
    modifier: Modifier = Modifier,
    // Édition de position : quand les deux callbacks sont fournis, boutons ± bornés à 1..[maxPosition].
    onDecreasePosition: (() -> Unit)? = null,
    onIncreasePosition: (() -> Unit)? = null,
    maxPosition: Int = if (is24p) ScoringConstants.PLAYERS_24P else ScoringConstants.PLAYERS_12P
) {
    Column(
        modifier
            .clip(MKShapes.card)
            .background(Colors.white30, MKShapes.card)
            .padding(horizontal = Spacing.s4, vertical = Spacing.s11),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s9)
    ) {
        MKText(
            text = name,
            style = TextStyles.bold13White,
            maxLines = 1
        )
        // Grille 3 colonnes à rangées de hauteur fixe (steppers alignés) ; position = numéro coloré seul.
        // Pas d'espacement : la marge des cibles tactiles de 48 dp en tient lieu.
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Colonne des « − » : position (haut, optionnel) + shock (bas).
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StepperSlot {
                    onDecreasePosition?.let { StepperButton(symbol = "−", description = stringResource(R.string.player_position_decrease, name), enabled = position > 1, onClick = it) }
                }
                StepperSlot {
                    StepperButton(symbol = "−", description = stringResource(R.string.player_shock_remove, name), enabled = shockCount > 0, onClick = onRemoveShock)
                }
            }
            // Colonne centrale : valeur de position (haut) + [icône shock + compteur] (bas).
            // Mesurée après les colonnes ± : elle cède la place, ses textes rétrécissent.
            Column(
                modifier = Modifier.weight(1f, fill = false),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StepperSlot {
                    MKText(
                        text = position.toString(),
                        font = Fonts.MKPosition,
                        textColor = position.positionColor(is24p),
                        fontSize = 34,
                        maxLines = 1
                    )
                }
                StepperSlot {
                    // Icône au-dessus du compteur (colonne étroite) ; elle cède la hauteur en grande police.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(R.drawable.shock),
                            contentDescription = null,
                            modifier = Modifier.weight(1f, fill = false).size(20.dp)
                        )
                        MKText(
                            text = stringResource(R.string.shock_count_format, shockCount),
                            font = Fonts.Urbanist,
                            textColor = Colors.white,
                            fontSize = 13,
                            maxLines = 1
                        )
                    }
                }
            }
            // Colonne des « + » : position (haut, optionnel) + shock (bas).
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StepperSlot {
                    onIncreasePosition?.let { StepperButton(symbol = "+", description = stringResource(R.string.player_position_increase, name), enabled = position < maxPosition, onClick = it) }
                }
                StepperSlot {
                    StepperButton(symbol = "+", description = stringResource(R.string.player_shock_add, name), enabled = shockCount < ScoringConstants.MAX_SHOCKS, onClick = onAddShock)
                }
            }
        }
    }
}

/** Hauteur de rangée et côté de la cible tactile des boutons ±. */
private val StepperRowHeight = 48.dp

/** Emplacement de grille à hauteur fixe : contenu centré, ou vide pour réserver la place. */
@Composable
private fun StepperSlot(content: @Composable () -> Unit) {
    Box(
        Modifier.height(StepperRowHeight),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** Bouton carré `−`/`+` (22 dp visibles, 48 dp tactiles) ; [enabled] false = grisé et non cliquable (butée). */
@Composable
private fun StepperButton(symbol: String, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier
            .size(StepperRowHeight)
            .clip(MKShapes.card)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(22.dp)
                .alpha(if (enabled) 1f else 0.4f)
                .clip(MKShapes.card)
                .background(Colors.white30, MKShapes.card)
                .border(1.dp, Colors.whiteBorderSoft, MKShapes.card),
            contentAlignment = Alignment.Center
        ) {
            MKText(text = symbol, style = TextStyles.urbanist15White, resizable = false)
        }
    }
}
