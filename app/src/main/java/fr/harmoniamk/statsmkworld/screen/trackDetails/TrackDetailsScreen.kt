package fr.harmoniamk.statsmkworld.screen.trackDetails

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.diffColor
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.positionColor
import fr.harmoniamk.statsmkworld.model.local.PlayerPosition
import fr.harmoniamk.statsmkworld.model.local.WarTrackDetails
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.TrackHeaderCard
import fr.harmoniamk.statsmkworld.ui.stats.StatCard

/**
 * Relecture en lecture seule d'une course jouée : carte en-tête ([CourseHeaderCard]),
 * grille « Positions & shocks », et bouton « Éditer la course » (visible tant que la war n'est
 * pas validée, cf. [TrackDetailsViewModel]). Graphe racine → pas de bottombar.
 */
@Composable
fun TrackDetailsScreen(
    viewModel: TrackDetailsViewModel,
    onBack: () -> Unit,
    onEditTrack: (WarTrackDetails, Boolean) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BaseScreen(title = stringResource(R.string.trackdetails_title), onBack = onBack, modifier = Modifier.fillMaxSize()) {
        // Défilant : le bouton reste atteignable en grande police.
        Column(Modifier.verticalScroll(rememberScrollState())) {
            state.track?.let { track ->
                CourseHeaderCard(track = track, courseNumber = state.courseNumber)
                Spacer(Modifier.height(Spacing.s9))

                StatCard(title = stringResource(R.string.trackdetails_positions_shocks)) {
                    // Une tuile par joueur, triée par position (1, 3, 5…).
                    val players = remember(state.positions) { state.positions.sortedBy { it.position.position } }
                    players.chunked(2).forEach { pair ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = Spacing.s9).height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s9)
                        ) {
                            pair.forEach { playerPosition ->
                                PositionShockTile(
                                    playerPosition = playerPosition,
                                    is24p = track.is24p,
                                    shockCount = state.shocks[playerPosition.position.playerId] ?: 0,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                if (state.buttonVisible) {
                    Spacer(Modifier.height(Spacing.s9))
                    MKButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.edit_track),
                        onClick = { onEditTrack(track, track.is24p) }
                    )
                }
            }
        }
    }
}

/**
 * Tuile joueur (lecture seule) : nom + position (font `MKPosition`, colorée par [Int.positionColor])
 * + icône shock `x{n}` si [shockCount] > 0.
 */
@Composable
private fun PositionShockTile(
    playerPosition: PlayerPosition,
    is24p: Boolean,
    shockCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .background(Colors.white30, MKShapes.card)
            .padding(Spacing.s11)
    ) {
        MKText(
            text = playerPosition.player?.name?.displayName ?: stringResource(R.string.unknown_player),
            style = TextStyles.bold10White66,
            textAlign = TextAlign.Start,
            maxLines = 1
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s6),
            modifier = Modifier.padding(top = Spacing.s5)
        ) {
            MKText(
                text = playerPosition.position.position.toString(),
                font = Fonts.MKPosition,
                textColor = playerPosition.position.position.positionColor(is24p),
                fontSize = 26,
                resizable = false
            )
            // Icône shock + compteur, seulement s'il y a au moins un shock.
            if (shockCount > 0) {
                Image(
                    painter = painterResource(R.drawable.shock),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                MKText(
                    text = stringResource(R.string.shock_count_format, shockCount),
                    font = Fonts.Urbanist,
                    textColor = Colors.white,
                    fontSize = 12,
                    resizable = false
                )
            }
        }
    }
}

/** Carte en-tête : circuit + sous-titre « Course N · score (±diff) », diff colorisée ([Int.diffColor]). En 24p, pas de score/diff par manche. */
@Composable
private fun CourseHeaderCard(track: WarTrackDetails, courseNumber: Int) {
    TrackHeaderCard(maps = track.maps) {
        MKText(
            text = stringResource(R.string.trackdetails_course_prefix, courseNumber),
            style = TextStyles.mutedCaption)
        if (!track.is24p) {
            MKText(text = " · ", style = TextStyles.mutedCaption)
            MKText(text = track.displayedResult, style = TextStyles.bold12White)
            MKText(
                text = " (${track.displayedDiff})",
                font = Fonts.NunitoBD,
                textColor = track.diffScore.diffColor(),
                fontSize = 12
            )
        }
    }
}
