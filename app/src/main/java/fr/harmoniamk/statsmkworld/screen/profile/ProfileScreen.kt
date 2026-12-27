package fr.harmoniamk.statsmkworld.screen.profile

import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.screen.Routes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.screen.playerProfile.PlayerProfileContent
import fr.harmoniamk.statsmkworld.screen.playerProfile.PlayerProfileViewModel
import fr.harmoniamk.statsmkworld.screen.teamProfile.AddAllySheet
import fr.harmoniamk.statsmkworld.screen.teamProfile.TeamProfileContent
import fr.harmoniamk.statsmkworld.screen.teamProfile.TeamProfileViewModel
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector

/**
 * Pôle Profil — onglets fusionnés Joueur / Équipe (segmented partagé, sans re-navigation).
 * Chaque onglet réutilise [PlayerProfileContent] / [TeamProfileContent] sur « moi »
 * (`id = Routes.ME_ID`). Le sheet « Ajouter un ally » vient d'[AddAllySheet].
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

    AddAllySheet(viewModel = teamViewModel, onBack = onBack) { onAddAllyClick ->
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
                    onAddAllyClick = onAddAllyClick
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
