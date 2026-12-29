package fr.harmoniamk.statsmkworld.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.MKEmptyState
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.Spacing

/** Cadre commun des classements : `LazyColumn` sur cadre transparent-noir, cellules blanches. */
@Composable
fun ColumnScope.RankingFrame(content: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .clip(MKShapes.card)
            .mkCard()
            .padding(Spacing.s10),
        verticalArrangement = Arrangement.spacedBy(Spacing.s6),
        content = content
    )
}

/** Écran « Voir en entier » : titre, chargement, état vide, [header] optionnel puis [RankingFrame]. */
@Composable
fun RankingListScreen(
    title: String,
    onBack: () -> Unit,
    loading: Boolean,
    isEmpty: Boolean,
    header: @Composable ColumnScope.() -> Unit = {},
    content: LazyListScope.() -> Unit
) {
    BaseScreen(title = title, onBack = onBack) {
        when {
            loading -> CircularProgressIndicator()
            isEmpty -> MKEmptyState(R.string.stats_no_data)
            else -> {
                header()
                RankingFrame(content)
            }
        }
    }
}
