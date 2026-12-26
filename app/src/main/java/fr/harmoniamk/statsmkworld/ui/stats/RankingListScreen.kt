package fr.harmoniamk.statsmkworld.ui.stats

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.res.stringResource
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles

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
    BackHandler { onBack() }
    BaseScreen(title = title, onBack = onBack) {
        when {
            loading -> CircularProgressIndicator()
            isEmpty -> MKText(text = stringResource(R.string.stats_no_data), style = TextStyles.mutedLabel)
            else -> {
                header()
                RankingFrame(content)
            }
        }
    }
}
