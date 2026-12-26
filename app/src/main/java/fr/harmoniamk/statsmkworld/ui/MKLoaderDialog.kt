package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun MKLoaderDialog(
    title: String,
) {
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier
                .background(
                    color = Colors.white,
                    shape = MKShapes.cell
                )
                .padding(Spacing.s10)
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 700.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s20)
        ) {
            Spacer(Modifier.height(Spacing.s1))
            MKText(
                text = title,
                style = TextStyles.reg16Black,)
           CircularProgressIndicator()

        }
    }
}