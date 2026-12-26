package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKAsyncImage
import fr.harmoniamk.statsmkworld.ui.MKTeamCrestPlaceholder
import fr.harmoniamk.statsmkworld.ui.MKTeamLogo
import fr.harmoniamk.statsmkworld.ui.MKText

/**
 * Cellule « war en cours » calée sur les cellules de résultat ([WarCell12p]), avec le nombre de
 * courses restantes. Utilisée dans [CurrentWarBanner].
 * - **12p** : ligne de résultat façon `WarCell12p`.
 * - **24p** : podium des 3 logos + score de l'hôte.
 */
@Composable
fun CurrentWarCell(modifier: Modifier = Modifier, viewModel: CurrentWarCellViewModel, war: War, onClick: () -> Unit) {
    LaunchedEffect(war) { viewModel.onWarChanged(war) }
    val state = viewModel.state.collectAsStateWithLifecycle()
    when (state.value.header.teamOpponent.orEmpty().size > 1) {
        true -> CurrentWarCell24p(modifier, state.value, onClick)
        else -> CurrentWarCell12p(modifier, state.value, onClick)
    }
}

/** Rendu 12p : ligne de résultat stylée (cf. [WarCell12p]) + courses restantes. */
@Composable
private fun CurrentWarCell12p(modifier: Modifier, state: CurrentWarCellViewModel.State, onClick: () -> Unit) {
    val opponent = state.header.teamOpponent?.firstOrNull()
    Row(
        modifier
            .mkCard()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        TeamCrest(opponent, 32.dp, fontSize = 11, color = Colors.black, text = opponent?.tag.orEmpty())
        Column(Modifier.weight(1f)) {
            MKText(
                text = stringResource(R.string.home_vs, opponent?.name.orEmpty()),
                font = Fonts.NunitoBD,
                textColor = Colors.white,
                fontSize = 14,
                textAlign = TextAlign.Start,
                maxLines = 1
            )
            state.remaining?.let {
                MKText(
                    text = stringResource(R.string.remaining_courses, it.toString()),
                    textColor = Colors.white55,
                    fontSize = 11,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            MKText(text = state.header.score.orEmpty(), font = Fonts.NunitoBD, textColor = Colors.white, fontSize = 14, maxLines = 1)
            state.header.diff?.takeIf { it.isNotEmpty() }?.let {
                MKText(text = it, textColor = Colors.white55, fontSize = 11, maxLines = 1)
            }
        }
    }
}

/** Rendu 24p : podium des 3 logos + score de l'hôte, carte alignée sur le style résultat. */
@Composable
private fun CurrentWarCell24p(modifier: Modifier, state: CurrentWarCellViewModel.State, onClick: () -> Unit) {
    Column(
        modifier
            .mkCard()
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            (listOfNotNull(state.header.teamHost) + state.header.teamOpponent.orEmpty()).forEach { team ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    MKTeamLogo(team, 30.dp)
                    MKText(text = team.name, maxLines = 1, textColor = Colors.white, fontSize = 13)
                }
            }
        }
        state.header.details?.scores?.firstOrNull { it.teamId == state.header.rosterId }?.let { score ->
            Spacer(Modifier.height(8.dp))
            MKText(text = score.score.toString(), fontSize = 20, maxLines = 1, font = Fonts.NunitoBD, textColor = Colors.white)
        }
        state.remaining?.let {
            Spacer(Modifier.height(4.dp))
            MKText(text = stringResource(R.string.remaining_courses, it.toString()), textColor = Colors.white55, fontSize = 11)
        }
    }
}
