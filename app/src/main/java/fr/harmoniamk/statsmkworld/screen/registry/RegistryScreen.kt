package fr.harmoniamk.statsmkworld.screen.registry

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.toTeamColor
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKEmptyState
import fr.harmoniamk.statsmkworld.ui.MKSearchStatus
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKTeamLogo
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.PlayerCell
import kotlinx.coroutines.launch

@Composable
fun RegistryScreen(
    viewModel: RegistryViewModel = hiltViewModel(),
    onBack: (() -> Unit)? = null,
    onPlayerProfile: (String) -> Unit,
    onTeamProfile: (String) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val state = viewModel.state.collectAsStateWithLifecycle()
    val playerQuery = viewModel.playerQuery.collectAsStateWithLifecycle()
    val teamQuery = viewModel.teamQuery.collectAsStateWithLifecycle()
    BaseScreen(title = stringResource(R.string.registry), onBack = onBack) {

        MKSegmentedSelector(
            items = listOf(stringResource(R.string.players), stringResource(R.string.teams)),
            page = pagerState.currentPage,
            onClick = {
                scope.launch {
                    pagerState.animateScrollToPage(it)
                }
            }
        )

        HorizontalPager(
            beyondViewportPageCount = 2,
            state = pagerState
        ) { page ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = Spacing.s15),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (page) {
                    0 -> {
                        MKTextField(
                            backgroundColor = Colors.blackAlphaed,
                            placeHolderRes = R.string.search_player_hint,
                            value = playerQuery.value,
                            onValueChange = {
                                viewModel.onSearchPlayers(it)
                            }
                        )

                        MKSearchStatus(state.value.playerStatus, state.value.playerList.isEmpty())
                        LazyVerticalGrid(columns = GridCells.Adaptive(150.dp)) {
                            items(state.value.playerList, key = { it.id }) {
                                PlayerCell(
                                    player = PlayerEntity(it, isAlly = false),
                                    onClick = { onPlayerProfile(it.id) })
                            }
                        }
                    }


                    else -> {
                        MKTextField(
                            backgroundColor = Colors.blackAlphaed,
                            placeHolderRes = R.string.search_team,
                            value = teamQuery.value,
                            onValueChange = {
                                viewModel.onSearchTeams(it)
                            }
                        )
                        // Sans requête, la liste vide initiale (chargement Room) ne doit pas afficher « aucun résultat ».
                        if (teamQuery.value.isNotEmpty() && state.value.teamList.isEmpty()) MKEmptyState(R.string.search_no_result)
                        LazyVerticalGrid(columns = GridCells.Adaptive(150.dp)) {
                            items(state.value.teamList, key = { it.id }) {
                                TeamCell(team = it, onClick = { onTeamProfile(it.id) })
                            }
                        }

                    }
                }
            }
        }
    }
}

@Composable
private fun TeamCell(
    modifier: Modifier = Modifier,
    team: TeamEntity?,
    onClick: (TeamEntity) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier
            .background(Colors.blackAlphaed, MKShapes.cell)
            .border(1.dp, Colors.white, MKShapes.cell)
            .clip(MKShapes.cell)
            .clickable(role = Role.Button) {
                keyboardController?.hide()
                team?.let(onClick)
            }, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.padding(Spacing.s15), horizontalAlignment = Alignment.CenterHorizontally) {
            MKTeamLogo(team, 50.dp, Modifier.clip(CircleShape))
            Spacer(Modifier.height(Spacing.s10))
            MKText(
                text = team?.name.orEmpty(),
                style = TextStyles.bold14White,
                maxLines = 1
            )
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 60.dp)
                    .background(
                        color = team?.color.toTeamColor(),
                        shape = MKShapes.cell
                    )
            )
            {
                MKText(
                    text = team?.tag.orEmpty(),
                    style = TextStyles.bold12White,
                    modifier = Modifier.padding(Spacing.s5)
                )
            }
        }
    }
}

@Preview
@Composable
private fun TeamCellPreview() {
    TeamCell(
        team = TeamEntity(
            id = "874",
            name = "Harmonia",
            tag = "HR",
            color = 5,
            logo = "/img/mkcv1_images/team_logos/yC17RqXyH5j921D7KQ6t7CWj6ISysnzV9tzgJWyf.png"
        )
    ) {

    }
}
