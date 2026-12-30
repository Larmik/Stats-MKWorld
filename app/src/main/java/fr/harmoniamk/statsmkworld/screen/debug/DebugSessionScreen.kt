package fr.harmoniamk.statsmkworld.screen.debug

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKCheckbox
import fr.harmoniamk.statsmkworld.ui.MKLoaderDialog
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.Spacing

/** Session par joueur sans OAuth (build debug) : ids dans docs/recette/test-data/JOUEURS_MATRICE.md. */
@Composable
fun DebugSessionScreen(viewModel: DebugSessionViewModel = hiltViewModel(), onSession: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var playerId by remember { mutableStateOf("") }
    var unlinkedDiscord by remember { mutableStateOf(false) }
    val loading = viewModel.sharedLoading.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.sharedToast.collect { Toast.makeText(context, resources.getString(it), Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(Unit) { viewModel.sessionStarted.collect { onSession() } }

    loading.value?.let { MKLoaderDialog(stringResource(it)) }

    BaseScreen(title = stringResource(R.string.debug_session_title)) {
        Column(
            Modifier.fillMaxSize().padding(Spacing.s20),
            verticalArrangement = Arrangement.spacedBy(Spacing.s16)
        ) {
            MKTextField(value = playerId, onValueChange = { playerId = it }, placeHolder = stringResource(R.string.debug_session_player_id))
            MKCheckbox(label = stringResource(R.string.debug_session_discord_unlinked), checked = unlinkedDiscord, onClick = { unlinkedDiscord = !unlinkedDiscord })
            MKButton(text = stringResource(R.string.debug_session_login), onClick = { viewModel.onSession(playerId, unlinkedDiscord) })
        }
    }
}
