package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextFieldDefaults.indicatorLine
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MKTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier.fillMaxWidth(),
    placeHolderRes: Int? = null,
    placeHolder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Unspecified,
    backgroundColor: Color = Colors.transparent,
    borderColor: Color = Colors.white,
    textColor: Color = Colors.white
) {

    val interactionSource = remember { MutableInteractionSource() }
    val colors = TextFieldDefaults.colors(
        unfocusedTextColor = textColor,
        focusedTextColor = textColor,
        disabledTextColor = textColor,
        unfocusedContainerColor = backgroundColor,
        focusedContainerColor = backgroundColor,
        disabledContainerColor = backgroundColor,

    )
    Column(modifier = modifier) {
        BasicTextField(
            value = value,
            modifier = fieldModifier
                .padding(vertical = Spacing.s5)
                .border(2.dp, borderColor)
                .background(color = Colors.transparent, shape = MKShapes.cell)
                .indicatorLine(enabled = true, isError = false, interactionSource = interactionSource, colors = colors)
                .defaultMinSize(
                    minWidth = TextFieldDefaults.MinWidth,
                    minHeight = 50.dp
                ),
            onValueChange = onValueChange,
            enabled = true,
            readOnly = false,
            textStyle = TextStyle(
                color = textColor,
                fontFamily = FontFamily(Fonts.NunitoRG),
                fontSize = TextUnit(14f, TextUnitType.Sp)
            ),
            cursorBrush = SolidColor(textColor),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            interactionSource = interactionSource,
            singleLine = true,
            maxLines = 1,
            decorationBox = @Composable { innerTextField ->
                TextFieldDefaults.DecorationBox(
                    value = value,
                    visualTransformation = VisualTransformation.None,
                    innerTextField = innerTextField,
                    placeholder = {
                        MKText(
                            text = placeHolderRes?.let { stringResource(it) } ?: placeHolder.orEmpty(),
                            textColor = Colors.grey,
                            fontSize = 13
                        )
                    },
                    singleLine = true,
                    enabled = true,
                    interactionSource = interactionSource,
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s0)
                )
            }
        )
    }

}

@Preview
@Composable
@ExperimentalMaterial3Api
private fun MKTextFieldPreview() {
    MKTextField(value = "", placeHolderRes = R.string.app_name, onValueChange = {})
}
