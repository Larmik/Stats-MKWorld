package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.SearchStatus

/** Retour d'une recherche : chargement, échec réseau ou aucun résultat. */
@Composable
fun MKSearchStatus(status: SearchStatus, isEmpty: Boolean) {
    when (status) {
        SearchStatus.LOADING -> CircularProgressIndicator(Modifier.padding(top = Spacing.s20))
        SearchStatus.ERROR -> MKText(text = stringResource(R.string.search_error), style = TextStyles.mutedBody, modifier = Modifier.padding(top = Spacing.s20))
        SearchStatus.DONE -> if (isEmpty) MKEmptyState(R.string.search_no_result)
        SearchStatus.IDLE -> Unit
    }
}
