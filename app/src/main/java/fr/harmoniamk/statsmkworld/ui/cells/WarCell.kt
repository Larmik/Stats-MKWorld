package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKTeamLogo
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.TournamentBadge

/**
 * Cellule de résultat de war, partagée par l'Accueil, les Wars et les stats. Deux rendus :
 * - **12p** : ligne de résultat (pastille V/N/D, adversaire, « vs … » + date, score + écart + maps) ;
 * - **24p** : podium des 3 scores.
 */
@Composable
fun WarCell(
    details: WarDetails,
    modifier: Modifier = Modifier,
    viewModel: WarCellViewModel = hiltViewModel(
        key = details.war.id.toString(),
        creationCallback = { factory: WarCellViewModel.Factory -> factory.create(details) }
    ),
    onClick: (WarDetails) -> Unit
) {
    LaunchedEffect(details) { viewModel.onWarChanged(details) }
    val state = viewModel.state.collectAsStateWithLifecycle()
    when (details.war.is24p) {
        true -> WarCell24p(modifier, state.value, onClick = { onClick(viewModel.details) })
        else -> WarCell12p(modifier, state.value, onClick = { onClick(viewModel.details) })
    }
}

/** Rendu 12p : ligne de résultat stylée + nombre de maps gagnées. */
@Composable
private fun WarCell12p(modifier: Modifier, state: WarCellViewModel.State, onClick: () -> Unit) {
    val opponent = state.header.teamOpponent?.firstOrNull()
    val diff = state.header.diff.orEmpty()
    Row(
        modifier
            .mkCard()
            .clip(MKShapes.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.s12, vertical = Spacing.s10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s11)
    ) {
        OutcomeChip(state.outcome)
        TeamCrest(opponent, 32.dp, fontSize = 11, text = opponent?.tag.orEmpty())
        Column(Modifier.weight(1f)) {
            MKText(text = opponent?.let { stringResource(R.string.home_vs, it.name) }.orEmpty(), style = TextStyles.bold14White, textAlign = TextAlign.Start, maxLines = 1)
            Row(
                Modifier.padding(top = Spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s6)
            ) {
                MKText(text = state.date.orEmpty(), style = TextStyles.reg11White55, textAlign = TextAlign.Start)
                // Badge de tournoi, absent pour une war amicale.
                state.tournament?.let { TournamentBadge(tournament = it, height = 14.dp) }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            MKText(text = state.header.score.orEmpty(), style = TextStyles.bold14White, maxLines = 1)
            if (diff.isNotEmpty()) {
                MKText(text = diff, style = TextStyles.reg11White55, maxLines = 1)
            }
            state.mapsWon?.let {
                MKText(text = stringResource(R.string.maps_won, it.toString()), textColor = Colors.white55, fontSize = 10, maxLines = 1, modifier = Modifier.padding(top = Spacing.s1))
            }
        }
    }
}

/**
 * Rendu 24p (3 équipes) : podium des scores.
 * Bordure verte/rouge selon l'issue de la war, neutre sans score saisi.
 */
@Composable
private fun WarCell24p(modifier: Modifier, state: WarCellViewModel.State, onClick: () -> Unit) {
    val scores = state.header.details?.scores?.sortedByDescending { it.score }.orEmpty()
    val borderColor = when {
        state.outcome > 0 -> Colors.green
        state.outcome < 0 -> Colors.red
        else -> Colors.white30
    }
    Column(
        modifier
            .background(Colors.whiteAlphaed, MKShapes.cell)
            .border(2.dp, borderColor, MKShapes.cell)
            .clip(MKShapes.cell)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.padding(top = Spacing.s5),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s6)
        ) {
            MKText(text = state.date.orEmpty(), style = TextStyles.reg12Black, maxLines = 1)
            // Badge de tournoi, absent pour une war amicale.
            state.tournament?.let { TournamentBadge(tournament = it, height = 14.dp) }
        }
        Column(Modifier.padding(all = Spacing.s15)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s10),
                verticalAlignment = Alignment.CenterVertically
            ) {
                scores.forEach { score ->
                    val team = state.header.teamOpponent.orEmpty().firstOrNull { it.id == score.teamId } ?: state.header.teamHost
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        MKTeamLogo(team, 30.dp)
                        MKText(text = team?.tag.orEmpty(), maxLines = 1)
                        MKText(
                            text = score.score.toString(),
                            fontSize = 20,
                            maxLines = 1,
                            font = Fonts.NunitoBD
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                state.header.details?.diffs?.forEach {
                    MKText(
                        modifier = Modifier.weight(3f),
                        text = it,
                        textAlign = TextAlign.Center,
                        style = TextStyles.bold14Black)
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
