package fr.harmoniamk.statsmkworld.screen.profile

import fr.harmoniamk.statsmkworld.ui.MKSearchStatus
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.screen.Routes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.screen.playerProfile.PlayerProfileContent
import fr.harmoniamk.statsmkworld.screen.playerProfile.PlayerProfileViewModel
import fr.harmoniamk.statsmkworld.screen.teamProfile.TeamProfileContent
import fr.harmoniamk.statsmkworld.screen.teamProfile.TeamProfileViewModel
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.MKBottomSheet
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.cells.PlayerCell
import kotlinx.coroutines.launch

/**
 * Pôle Profil — onglets fusionnés Joueur / Équipe (segmented partagé, sans re-navigation).
 * Chaque onglet réutilise [PlayerProfileContent] / [TeamProfileContent] sur « moi »
 * (`id = Routes.ME_ID`). Le sheet « Ajouter un ally » est hébergé ici.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onPlayerClick: (String) -> Unit,
    onDisconnect: () -> Unit,
    onDebug: () -> Unit
) {
    val playerViewModel: PlayerProfileViewModel = hiltViewModel(
        key = "me-player-profile",
        creationCallback = { factory: PlayerProfileViewModel.Factory -> factory.create(Routes.ME_ID) }
    )
    val teamViewModel: TeamProfileViewModel = hiltViewModel(
        key = "me-team-profile",
        creationCallback = { factory: TeamProfileViewModel.Factory -> factory.create(Routes.ME_ID) }
    )

    // 0 = Joueur, 1 = Équipe. État réactif survivant à la rotation.
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }

    val bottomSheetState = rememberModalBottomSheetState(initialValue = ModalBottomSheetValue.Hidden)
    val scope = rememberCoroutineScope()
    val teamState = teamViewModel.state.collectAsStateWithLifecycle()
    val playerSearch = rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        teamViewModel.onDismiss.collect { bottomSheetState.hide() }
    }

    MKBottomSheet(
        sheetState = bottomSheetState,
        onBack = onBack,
        sheetContent = {
            BaseScreen(title = stringResource(R.string.ajouter_un_ally)) {
                MKTextField(
                    backgroundColor = Colors.blackAlphaed,
                    placeHolderRes = R.string.rechercher_un_joueur,
                    value = playerSearch.value,
                    onValueChange = {
                        playerSearch.value = it
                        teamViewModel.onSearchPlayers(it)
                    }
                )
                MKSearchStatus(teamState.value.searchStatus, teamState.value.playerList.isEmpty())
                LazyVerticalGrid(columns = GridCells.Adaptive(150.dp)) {
                    items(teamState.value.playerList, key = { it.id }) { player ->
                        PlayerCell(
                            player = PlayerEntity(player, isAlly = false),
                            onClick = { teamViewModel.addAlly(player) }
                        )
                    }
                }
            }
        }
    ) {
        BaseScreen(title = stringResource(R.string.profil)) {
            MKSegmentedSelector(
                items = listOf(
                    stringResource(R.string.profile_tab_player),
                    stringResource(R.string.profile_tab_team)
                ),
                page = tabIndex,
                onClick = { tabIndex = it }
            )
            Spacer(Modifier.height(Spacing.s11))
            when (tabIndex) {
                1 -> TeamProfileContent(
                    viewModel = teamViewModel,
                    onPlayerClick = onPlayerClick,
                    onAddAllyClick = {
                        // Bottomsheet réinitialisé à chaque ouverture.
                        playerSearch.value = ""
                        teamViewModel.onSearchPlayers("")
                        scope.launch { bottomSheetState.show() }
                    }
                )
                else -> PlayerProfileContent(
                    viewModel = playerViewModel,
                    onDisconnect = onDisconnect,
                    onDebug = onDebug
                )
            }
        }
    }
}
