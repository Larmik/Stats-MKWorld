package fr.harmoniamk.statsmkworld.screen.warDetails

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.WarScoreCard
import fr.harmoniamk.statsmkworld.ui.cells.WarTracksSection
import fr.harmoniamk.statsmkworld.ui.stats.Eyebrow
import fr.harmoniamk.statsmkworld.ui.stats.StatCard

/**
 * Détail d'une war terminée, écran-frère de `CurrentWarScreen` dont il réutilise les
 * composants ([WarScoreCard], [WarTracksSection]) : carte score, classement joueurs,
 * boutons « Tab (PDF) » (12p uniquement) / « Voir l'adversaire », courses jouées. Graphe racine
 * → pas de bottombar. Nom/tag = roster.
 */
@Composable
fun WarDetailsScreen(
    viewModel: WarDetailsViewModel,
    onBack: () -> Unit,
    onTrackClick: (WarTrackDetails, Int) -> Unit,
    onTab: (WarDetails) -> Unit,
    onOpponent: (String) -> Unit,
    onTournament: (Tournament) -> Unit
) {
    val state = viewModel.state.collectAsStateWithLifecycle()

    BaseScreen(title = stringResource(R.string.wardetails_title), onBack = onBack, modifier = Modifier.fillMaxSize()) {
        state.value.details?.let { details ->
            val is24p = state.value.teamOpponent.orEmpty().size > 1
            val opponentId = details.war.teamOpponent.firstOrNull()
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.s11)
            ) {
                // 1. Carte score : hôte VS adversaire(s), sans sous-titre (war terminée).
                item {
                    WarScoreCard(
                        teamHost = state.value.teamHost,
                        teamOpponent = state.value.teamOpponent,
                        details = details,
                        is24p = is24p,
                        onTournamentClick = onTournament
                    )
                }

                // 2. Classement joueurs (tuiles nom + points, triées par points décroissants).
                item {
                    WarPlayerRankingCard(
                        title = stringResource(R.string.wardetails_player_ranking),
                        players = state.value.players,
                        trackCount = details.warTracks.size
                    )
                }

                // 3. Boutons : « Tab (PDF) » (12 j / 1v1 uniquement) + « Voir l'adversaire ».
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
                        if (!is24p) {
                            MKButton(
                                icon = R.drawable.ic_share,
                                text = stringResource(R.string.wardetails_generate_tab),
                                modifier = Modifier.weight(1f),
                                onClick = { onTab(details) }
                            )
                        }
                        if (opponentId != null) {
                            MKButton(
                                icon = R.drawable.ic_cup,
                                text = stringResource(R.string.wardetails_see_opponent),
                                modifier = Modifier.weight(1f),
                                onClick = { onOpponent(opponentId) }
                            )
                        }
                    }
                }

                // 4. Courses jouées · N (grille, chacune → détail de la course).
                if (details.warTracks.isNotEmpty()) {
                    item {
                        WarTracksSection(
                            tracks = details.warTracks,
                            is24p = is24p,
                            onTrackDetails = onTrackClick
                        )
                    }
                }
            }
        }
    }
}

/**
 * Carte « Classement joueurs » (`wardetails`) : grille 2 colonnes nom → points, classés par points
 * décroissants, compteur de shocks à côté du nom si applicable.
 */
@Composable
private fun WarPlayerRankingCard(title: String, players: List<PlayerScore>, trackCount: Int) {
    val ranked = players.sortedByDescending { it.score }
    StatCard {
        Eyebrow(title)
        Spacer(Modifier.height(Spacing.s11))
        ranked.chunked(2).forEachIndexed { rowIndex, pair ->
            if (rowIndex > 0) Spacer(Modifier.height(Spacing.s9))
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
                pair.forEach { score ->
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Colors.white30, MKShapes.card)
                            .padding(Spacing.s11)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MKText(
                                text = ((score.player?.name?.displayName ?: stringResource(R.string.unknown_player)) +
                                        if (score.trackPlayed in 1 until trackCount) " (${score.trackPlayed})" else "").uppercase(),
                                style = TextStyles.bold10White66,
                                maxLines = 1,
                                textAlign = TextAlign.Start
                            )
                            score.shockCount.takeIf { it > 0 }?.let {
                                Spacer(Modifier.width(Spacing.s6))
                                Image(
                                    painter = painterResource(R.drawable.shock),
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                                if (it > 1) MKText(text = stringResource(R.string.shock_count_format, it), style = TextStyles.reg10White66)
                            }
                        }
                        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = Spacing.s5)) {
                            MKText(
                                text = score.score.toString(),
                                style = TextStyles.urbanist18White,
                                textAlign = TextAlign.Start
                            )
                            MKText(
                                text = stringResource(R.string.points_short),
                                style = TextStyles.reg10White66,
                                modifier = Modifier.padding(start = Spacing.s4, bottom = Spacing.s2)
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
