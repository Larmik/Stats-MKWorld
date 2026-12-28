package fr.harmoniamk.statsmkworld.screen.currentWar

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.local.PlayerScore
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.TeamCrest
import fr.harmoniamk.statsmkworld.ui.cells.WarScoreCard
import fr.harmoniamk.statsmkworld.ui.cells.WarTracksSection
import fr.harmoniamk.statsmkworld.ui.stats.Eyebrow
import fr.harmoniamk.statsmkworld.ui.stats.StatCard

@Composable
fun CurrentWarScreen(
    viewModel: CurrentWarViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onAddTrack: () -> Unit,
    onActions: () -> Unit,
    onTrackDetails: (WarTrackDetails, Int) -> Unit,
    onWarValidated: () -> Unit,
    onTournament: (Tournament) -> Unit,
) {
    val state = viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.backToHome.collect { onWarValidated() }
    }
    LaunchedEffect(viewModel) {
        viewModel.onToast.collect { (plural, points) ->
            val message = context.resources.getQuantityString(plural, points, points)
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler { onBack() }

    BaseScreen(
        title = stringResource(R.string.currentwar_title),
        onBack = onBack
    ) {
        when (val details = state.value.details) {
            null -> when (state.value.readError) {
                true -> MKText(text = stringResource(R.string.addwar_error_read), style = TextStyles.mutedBody)
                else -> CircularProgressIndicator()
            }
            else -> {
                val is24p = state.value.teamOpponent.orEmpty().size > 1
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s11)
                ) {
                    // Écoute refusée : la war affichée n'est plus à jour.
                    if (state.value.readError) item {
                        MKText(text = stringResource(R.string.addwar_error_read), style = TextStyles.mutedBody)
                    }

                    // 1. Carte score : hôte VS adversaire(s), diff + courses restantes.
                    item {
                        WarScoreCard(
                            teamHost = state.value.teamHost,
                            teamOpponent = state.value.teamOpponent,
                            details = details,
                            is24p = is24p,
                            subtitle = pluralStringResource(
                                R.plurals.currentwar_tracks_remaining,
                                ScoringConstants.TRACKS_PER_WAR - details.warTracks.size,
                                ScoringConstants.TRACKS_PER_WAR - details.warTracks.size
                            ),
                            onTournamentClick = onTournament
                        )
                    }

                    // 2. Carte joueurs : nom + points.
                    item {
                        PlayersCard(
                            players = state.value.players,
                            trackCount = details.warTracks.size
                        )
                    }

                    // 3. Actions : CTA « Course suivante », puis « Valider la war » en 12p terminée
                    //    (en 24p terminée, validation via la saisie des scores adverses ci-dessous).
                    if (state.value.buttonsVisible) {
                        item {
                            ActionsBlock(
                                isOver = state.value.isOver,
                                is24p = is24p,
                                onAddTrack = onAddTrack,
                                onActions = onActions,
                                onValidateWar = viewModel::onValidateWar
                            )
                        }
                        if (is24p && state.value.isOver) {
                            item {
                                OpponentScoresBlock(
                                    teamOpponent = state.value.teamOpponent,
                                    opponentsScores = state.value.opponentsScores,
                                    trackCount = details.warTracks.size,
                                    onValueChange = viewModel::onValueChange,
                                    onValidateScore = viewModel::onValidateScore
                                )
                            }
                        }
                    }

                    // 5. Section « Courses jouées » (carte englobante + grille, chacune → détail).
                    val tracks = details.warTracks
                    if (tracks.isNotEmpty()) {
                        item {
                            WarTracksSection(
                                tracks = tracks,
                                is24p = is24p,
                                onTrackDetails = onTrackDetails
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Carte « Scores des joueurs » : lignes compactes (nom / score) sur deux colonnes, + pastille shock. */
@Composable
private fun PlayersCard(players: List<PlayerScore>, trackCount: Int) {
    StatCard {
        Eyebrow(stringResource(R.string.players))
        Spacer(Modifier.height(Spacing.s11))
        players.chunked(2).forEachIndexed { rowIndex, pair ->
            if (rowIndex > 0) Spacer(Modifier.height(Spacing.s6))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
                pair.forEach { score ->
                    PlayerRow(score = score, trackCount = trackCount, modifier = Modifier.weight(1f))
                }
                // Comble la 2ᵉ colonne si nombre impair de joueurs.
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Ligne joueur compacte : nom (+ nb de courses jouées + shocks) à gauche, « N pts » à droite. */
@Composable
private fun PlayerRow(score: PlayerScore, trackCount: Int, modifier: Modifier = Modifier) {
    val playerName = score.player?.name?.displayName ?: stringResource(R.string.unknown_player)
    val name = when (score.trackPlayed in 1 until trackCount) {
        true -> "$playerName (${score.trackPlayed})"
        else -> playerName
    }
    Row(
        modifier
            .background(Colors.white30, MKShapes.card)
            .padding(horizontal = Spacing.s11, vertical = Spacing.s9),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
            MKText(
                text = name,
                style = TextStyles.bold13White,
                maxLines = 1,
                textAlign = TextAlign.Start
            )
            score.shockCount.takeIf { it > 0 }?.let {
                Spacer(Modifier.width(Spacing.s6))
                Image(
                    painter = painterResource(R.drawable.shock),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                if (it > 1) MKText(text = stringResource(R.string.shock_count_format, it), style = TextStyles.reg11White66)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            MKText(text = score.score.toString(), font = Fonts.Urbanist, textColor = Colors.white, fontSize = 16)
            MKText(
                text = stringResource(R.string.points_short),
                style = TextStyles.reg11White55,
                modifier = Modifier.padding(start = Spacing.s4)
            )
        }
    }
}

/**
 * Bloc d'actions : CTA principal + « Plus d'actions » côte à côte. Le CTA vaut « Course suivante »
 * en cours, « Valider la war » en 12p terminée. En 24p terminée, pas de CTA ici (validation via
 * [OpponentScoresBlock]).
 */
@Composable
private fun ActionsBlock(
    isOver: Boolean,
    is24p: Boolean,
    onAddTrack: () -> Unit,
    onActions: () -> Unit,
    onValidateWar: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
        // CTA principal selon l'état, absent en 24p terminée (validation via les scores adverses).
        when {
            !isOver -> MKButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.next_race),
                onClick = onAddTrack
            )
            !is24p -> MKButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.save_war),
                onClick = onValidateWar
            )
        }
        MKButton(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.more_actions),
            onClick = onActions
        )
    }
}

/**
 * Variante 24p : saisie des scores des équipes adverses + CTA « Saisir & valider ».
 * Le contrôle du total et l'écriture restent côté ViewModel (justesse prioritaire).
 */
@Composable
private fun OpponentScoresBlock(
    teamOpponent: List<TeamEntity>?,
    opponentsScores: Map<String, Int>,
    trackCount: Int,
    onValueChange: (String, String) -> Unit,
    onValidateScore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s9)) {
        StatCard {
            Eyebrow(stringResource(R.string.currentwar_opponent_scores))
            teamOpponent.orEmpty().forEachIndexed { index, team ->
                if (index > 0) Spacer(Modifier.height(Spacing.s8))
                ScoreSetRow(
                    team = team,
                    value = opponentsScores[team.id]?.toString().orEmpty(),
                    onValueChange = { onValueChange(team.id, it) }
                )
            }
            Spacer(Modifier.height(Spacing.s9))
            MKText(
                text = stringResource(R.string.currentwar_opponent_scores_hint, trackCount * ScoringConstants.MAX_POINTS_PER_TRACK_24P),
                style = TextStyles.reg12White55,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
        MKButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.currentwar_save_scores),
            onClick = onValidateScore
        )
    }
}

/** Ligne de saisie d'un score adverse : pastille + nom + champ centré. */
@Composable
private fun ScoreSetRow(team: TeamEntity, value: String, onValueChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
        TeamCrest(team, 30.dp, fontSize = 11)
        MKText(
            text = team.name,
            style = TextStyles.bold13White,
            maxLines = 1,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
        MKTextField(
            value = value,
            onValueChange = { onValueChange(it.filter { c -> c in '0'..'9' }) },
            keyboardType = KeyboardType.Number,
            textColor = Colors.white,
            borderColor = Colors.whiteBorderSoft,
            backgroundColor = Colors.white30,
            modifier = Modifier.width(80.dp)
        )
    }
}
