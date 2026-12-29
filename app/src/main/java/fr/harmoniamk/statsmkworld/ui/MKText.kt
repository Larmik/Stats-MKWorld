package fr.harmoniamk.statsmkworld.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType

@Composable
fun MKText(modifier: Modifier = Modifier, text: Any, font: Font = Fonts.NunitoRG, fontSize: Int = 14, textColor: Color = Colors.black, maxLines: Int = Integer.MAX_VALUE, textAlign: TextAlign = TextAlign.Center, resizable: Boolean = true) {
    val targetTextSizeHeight = TextUnit(fontSize.toFloat(), TextUnitType.Sp)
    val resolvedText = when (text) {
        is Int -> stringResource(id = text)
        else -> text.toString()
    }
    // La largeur de l'écran dans la clé : une police réduite repart de sa taille si la place change.
    val textSize = remember(resolvedText, fontSize, LocalConfiguration.current.screenWidthDp) { mutableStateOf(targetTextSizeHeight) }

    Text(
        text = resolvedText,
        fontFamily = FontFamily(font),
        modifier = modifier,
        textAlign = textAlign,
        fontSize = textSize.value,
        color = textColor,
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
        onTextLayout = {
            if (resizable) {
                val maxCurrentLineIndex = it.lineCount - 1
                if (it.isLineEllipsized(maxCurrentLineIndex))
                    textSize.value = textSize.value.times(0.9f)
            }

        }
    )
}

@Composable
fun MKText(modifier: Modifier = Modifier, text: Any, style: MKTextStyle, maxLines: Int = Integer.MAX_VALUE, textAlign: TextAlign = TextAlign.Center, resizable: Boolean = true) =
    MKText(modifier = modifier, text = text, font = style.font, fontSize = style.fontSize, textColor = style.textColor, maxLines = maxLines, textAlign = textAlign, resizable = resizable)
