package fr.harmoniamk.statsmkworld.screen.signup

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.api.DiscordApi
import fr.harmoniamk.statsmkworld.activity.MainActivity
import fr.harmoniamk.statsmkworld.extension.getActivity
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.MKButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SignupScreen(
    viewModel: SignupViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onDebug: () -> Unit = {}
) {

    val context = LocalContext.current
    val activity = context.getActivity() as? MainActivity

    val scope = rememberCoroutineScope()
    val selectedIndex = remember { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(pageCount = { TutorialItem.entries.size })
    val state = viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.value.currentPage) {
        selectedIndex.intValue = state.value.currentPage
        scope.launch { pagerState.animateScrollToPage(selectedIndex.intValue) }
    }

    LaunchedEffect(Unit) {
         viewModel.onNext.collect {
             onNext()
         }
    }


    LaunchedEffect(Unit) {
        viewModel.showNotif.collect { alreadyRequested ->
           if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
               // Refus définitif : on ne bloque pas l'onboarding, on passe à l'authentification.
               activity?.requestNotificationPermission(alreadyRequested, viewModel::onNotificationRequested, viewModel::onNotificationResult)
           } else viewModel.onNotificationResult()
        }
    }
    LaunchedEffect(activity) {
        activity?.sharedNotificationsGranted?.collect { viewModel.onNotificationResult() }
    }

    BackHandler { onBack() }

    BaseScreen(title = stringResource(R.string.welcome)) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    state = pagerState,
                    userScrollEnabled = false
                ) { pagerScope ->
                    TutorialPage(TutorialItem.entries[pagerScope],
                        onClick = {
                            when (it) {
                                TutorialItem.AUTH -> {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        DiscordApi.authorizeUrl.toUri()
                                    )
                                    context.startActivity(intent)
                                }
                                TutorialItem.NOTIFICATIONS -> viewModel.requestNotifications()
                                TutorialItem.OPEN_APP -> {
                                   if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                         val intent = Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                         context.startActivity(intent)
                                   }
                                    selectedIndex.intValue += 1
                                    scope.launch {
                                        delay(500)
                                        pagerState.animateScrollToPage(selectedIndex.intValue)
                                    }
                                }
                                TutorialItem.ERROR -> viewModel.onRetry()
                                else -> {
                                    selectedIndex.intValue += 1
                                    scope.launch { pagerState.animateScrollToPage(selectedIndex.intValue) }
                                }
                            }
                        })
                }
            }

        if (BuildConfig.DEBUG)
            MKButton(modifier = Modifier.align(Alignment.TopEnd), text = stringResource(R.string.debug_button), onClick = onDebug)
        }
    }
}
