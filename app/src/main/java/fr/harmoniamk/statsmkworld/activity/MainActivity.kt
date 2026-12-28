package fr.harmoniamk.statsmkworld.activity

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.emit
import fr.harmoniamk.statsmkworld.extension.startActivitySafely
import fr.harmoniamk.statsmkworld.screen.RootScreen
import fr.harmoniamk.statsmkworld.ui.MKDialog
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach


@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val _sharedNotificationsGranted = MutableSharedFlow<Boolean>()

    val sharedNotificationsGranted = _sharedNotificationsGranted.asSharedFlow()

    val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            _sharedNotificationsGranted.emit(granted, lifecycleScope)
        }

    // Décision unique (Signup + Profil) : première demande ou rationale → dialogue système, sinon réglages.
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun requestNotificationPermission(alreadyRequested: Boolean, onRequested: () -> Unit, onSettings: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted && alreadyRequested && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
            onSettings()
        else {
            onRequested()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.onNewIntent(intent)
    }

    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashscreen = installSplashScreen()
        splashscreen.setKeepOnScreenCondition { true }
        super.onCreate(savedInstanceState)
        // Edge-to-edge : BaseScreen compense l'inset haut sur son contenu seul.
        enableEdgeToEdge()
        viewModel.processIntent(intent)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        viewModel.state
            .filterNotNull()
            .onEach {
                if (it.needUpdate) {
                    splashscreen.setKeepOnScreenCondition { false }
                    setContent {
                        MKDialog(
                            title = stringResource(R.string.force_update_title),
                            message = stringResource(R.string.force_update_message),
                            buttonText = stringResource(R.string.force_update_button),
                            secondButtonText = stringResource(R.string.close),
                            onButtonClick = {
                                startActivitySafely(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                                    )
                                )
                            },
                            onSecondButtonClick = { finish() }
                        )
                    }
                    // Version bloquée : rien d'autre ne doit remplacer le dialogue
                    return@onEach
                }
                it.startDestination?.let { destination ->
                    viewModel.initStats()
                    setContent {
                        val code by viewModel.signupCode.collectAsStateWithLifecycle()
                        RootScreen(
                            startDestination = destination,
                            code = code,
                            onDisconnected = viewModel::onDisconnected,
                        ) { finish() }
                    }
                    splashscreen.setKeepOnScreenCondition { false }
                }
            }.launchIn(lifecycleScope)
    }

}