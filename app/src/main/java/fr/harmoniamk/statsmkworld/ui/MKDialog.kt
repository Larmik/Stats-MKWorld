package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun MKDialog(
    title: String,
    message: String,
    buttonText: String,
    secondButtonText: String? = null,
    onButtonClick: () -> Unit = {},
    onSecondButtonClick: () -> Unit = {},
    onDismiss: () -> Unit = {}

) {
    MKDialogContainer(onDismiss = onDismiss) {
        Spacer(Modifier.height(Spacing.s1))
        MKText(
            text = title,
            font = Fonts.Bungee,
            fontSize = 18,
        )
        MKText(text = message)
        // Deux boutons → largeurs égales (weight 1f) ; un seul → centré.
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (secondButtonText != null) Arrangement.spacedBy(Spacing.s9) else Arrangement.Center
        ) {
            // Surface claire du dialog → libellé Colors.black pour rester lisible.
            MKButton(
                modifier = if (secondButtonText != null) Modifier.weight(1f) else Modifier,
                text = buttonText,
                textColor = Colors.black,
                onClick = onButtonClick
            )
            secondButtonText?.let {
                MKButton(
                    modifier = Modifier.weight(1f),
                    text = it,
                    textColor = Colors.black,
                    onClick = onSecondButtonClick
                )
            }
        }
        Spacer(Modifier.height(Spacing.s1))

    }
}

/** Conteneur commun des dialogs : surface claire, colonne centrée, hauteur plafonnée. */
@Composable
internal fun MKDialogContainer(
    onDismiss: () -> Unit,
    minHeight: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .background(
                    color = Colors.white,
                    shape = MKShapes.cell
                )
                .padding(Spacing.s10)
                .fillMaxWidth()
                .heightIn(min = minHeight, max = 700.dp)
                // Très grande police : les boutons restent atteignables.
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s20),
            content = content
        )
    }
}
