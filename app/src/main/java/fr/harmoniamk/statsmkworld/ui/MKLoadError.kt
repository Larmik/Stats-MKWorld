package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.harmoniamk.statsmkworld.R

/** Chargement réseau en échec : message et nouvel essai. */
@Composable
fun MKLoadError(onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        MKEmptyState(R.string.search_error)
        MKButton(text = stringResource(R.string.retry), onClick = onRetry)
    }
}
