package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MKLoaderDialog(
    title: String,
) {
    MKDialogContainer(onDismiss = {}, minHeight = 120.dp) {
        Spacer(Modifier.height(Spacing.s1))
        MKText(
            text = title,
            style = TextStyles.reg16Black,)
        CircularProgressIndicator()
    }
}
