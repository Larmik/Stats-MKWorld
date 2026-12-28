package fr.harmoniamk.statsmkworld.screen.playerProfile

import fr.harmoniamk.statsmkworld.extension.startActivitySafely
import fr.harmoniamk.statsmkworld.ui.TextStyles
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.activity.MainActivity
import fr.harmoniamk.statsmkworld.extension.countryFlag
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.displayedString
import fr.harmoniamk.statsmkworld.extension.getActivity
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.mkcentralUrl
import fr.harmoniamk.statsmkworld.extension.toTeamColor
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.BottomBarInset
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKDialog
import fr.harmoniamk.statsmkworld.ui.MKLoadError
import fr.harmoniamk.statsmkworld.ui.MKLoaderDialog
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.OnLifecycleEvent
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.cells.ProfileInfo
import fr.harmoniamk.statsmkworld.ui.cells.ProfileInfoCard
import fr.harmoniamk.statsmkworld.ui.cells.ProfilePersonCard
import fr.harmoniamk.statsmkworld.model.firebase.Role
import fr.harmoniamk.statsmkworld.ui.cells.ProfileSettingRow
import fr.harmoniamk.statsmkworld.ui.cells.RolePill
import fr.harmoniamk.statsmkworld.ui.stats.StatCard
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf
import java.util.Date

/**
 * Fiche profil joueur autonome (route `Player/Profile/{id}`) : barre de titre + [PlayerProfileContent],
 * ce dernier mutualisé avec l'onglet Joueur du pôle Profil.
 */
@Composable
fun PlayerProfileScreen(
    viewModel: PlayerProfileViewModel,
    onBack: () -> Unit,
    onDisconnect: () -> Unit,
    onDebug: () -> Unit
) {
    BackHandler { onBack() }
    BaseScreen(title = stringResource(R.string.player_profile), onBack = onBack) {
        PlayerProfileContent(
            viewModel = viewModel,
            onDisconnect = onDisconnect,
            onDebug = onDebug
        )
    }
}

/**
 * Contenu du profil joueur (identité, informations, réglages), sans barre de titre : posé dans
 * un [ColumnScope]. Mutualisé entre [PlayerProfileScreen] et l'onglet Joueur du pôle Profil.
 */
@Composable
fun ColumnScope.PlayerProfileContent(
    viewModel: PlayerProfileViewModel,
    onDisconnect: () -> Unit,
    onDebug: () -> Unit
) {
    val state = viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context.getActivity() as? MainActivity
    val showPopup = remember { mutableStateOf(false) }
    val showHelpPopup = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.backToLogin.collect {
            onDisconnect()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.restartRequired.collect { showHelpPopup.value = true }
    }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    LaunchedEffect(Unit) {
        viewModel.showNotif.collect { alreadyRequested ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                activity?.requestNotificationPermission(alreadyRequested, viewModel::onNotificationRequested) { showPopup.value = true }
            // Sous Android 13, pas de permission à demander : seuls les réglages système réactivent.
            else showPopup.value = true
        }
    }

    OnLifecycleEvent { _, event ->
        if (event == Lifecycle.Event.ON_RESUME)
            viewModel.onResume()
    }

    LaunchedEffect(activity?.sharedNotificationsGranted) {
        activity?.sharedNotificationsGranted?.collect {
            viewModel.onResume()
        }
    }

    state.value.dialogTitle?.let {
        MKLoaderDialog(stringResource(it))
    }
    state.value.confirmDialog?.let {
        MKDialog(
            title = stringResource(R.string.logout),
            message = stringResource(it),
            buttonText = stringResource(R.string.logout_btn),
            secondButtonText = stringResource(R.string.back),
            onButtonClick = viewModel::onLogout,
            onSecondButtonClick = viewModel::dismissPopup
        )
    }

    if (showPopup.value) {
        MKDialog(
            title = stringResource(R.string.notif_permission_title),
            message = stringResource(R.string.notif_permission_message),
            buttonText = stringResource(R.string.notif_permission_button),
            onButtonClick = {
                showPopup.value = false
                context.startActivitySafely(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                )
            },
            onDismiss = { showPopup.value = false }
        )
    }
    if (showHelpPopup.value) {
        MKDialog(
            title = stringResource(R.string.multi_roster),
            message = stringResource(R.string.multi_roster_popup_message),
            buttonText = stringResource(R.string.ok),
            onButtonClick = {
                showHelpPopup.value = false
            },
            onDismiss = { showHelpPopup.value = false }
        )
    }

    when (val player = state.value.player) {
        null -> when (state.value.loadError) {
            true -> MKLoadError(onRetry = viewModel::onRetry)
            else -> CircularProgressIndicator()
        }
        else -> {
            val roster = player.mkWorldRoster()
            val avatar = player.userSettings?.avatar?.mkcentralUrl
            val role = Role.entries.firstOrNull { it.labelRes == state.value.role }
                ?: Role.LEADER.takeIf { state.value.role == R.string.manager }

            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                // Marge basse : contenu partagé avec le pôle Profil (bottombar).
                contentPadding = PaddingValues(bottom = BottomBarInset),
                verticalArrangement = Arrangement.spacedBy(Spacing.s11)
            ) {
                // Carte identité (pcard) : avatar, nom, pays + rôle, bio, badge MKCentral.
                item {
                    ProfilePersonCard(
                        name = player.name.displayName,
                        avatarUrl = avatar,
                        avatarColor = roster?.teamColor?.toInt().toTeamColor(),
                        avatarFallback = initialsOf(player.name.displayName),
                        badgeRes = R.string.profile_badge_player,
                        bio = player.userSettings?.aboutMe
                    ) {
                        MKText(text = player.countryCode.countryFlag, style = TextStyles.reg16Black, resizable = false)
                        MKText(text = player.countryCode.uppercase(), style = TextStyles.reg13WhiteA72, resizable = false)
                        role?.let {
                            MKText(text = "·", style = TextStyles.reg13WhiteA72, resizable = false)
                            RolePill(it, stringResource(R.string.manager).takeIf { _ -> state.value.role == R.string.manager })
                        }
                    }
                }

                // Carte Informations : équipe, membre depuis, code ami, discord, inscription, rôle.
                item {
                    val infos = buildList {
                        roster?.let {
                            add(ProfileInfo(stringResource(R.string.team), it.teamName, it.teamTag))
                            add(ProfileInfo(stringResource(R.string.profile_info_member_since), Date(it.joinDate * 1000).displayedString("dd/MM/yyyy")))
                        }
                        player.friendCodes?.firstOrNull { it.type == "switch" }?.fc?.let {
                            add(ProfileInfo(stringResource(R.string.profile_info_friend_code), it))
                        }
                        player.discord?.username?.let {
                            add(ProfileInfo(stringResource(R.string.profile_info_discord), "@$it"))
                        }
                        add(ProfileInfo(stringResource(R.string.profile_info_join), Date(player.joinDate * 1000).displayedString("dd/MM/yyyy")))
                        state.value.role?.let {
                            add(ProfileInfo(stringResource(R.string.profile_info_role), stringResource(it)))
                        }
                    }
                    ProfileInfoCard(infos)
                }

                // Actions sur la fiche d'un autre joueur : ajout ally, changement de rôle
                // (Leader-only), message « déjà ally ». Boutons centrés en largeur intrinsèque.
                if (state.value.buttonVisible) item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        MKButton(
                            text = stringResource(R.string.add_as_ally),
                            onClick = viewModel::onAddAlly
                        )
                    }
                }
                if (state.value.isAlly) item {
                    MKText(
                        text = stringResource(R.string.already_ally),
                        font = Fonts.NunitoIT,
                        fontSize = 14,
                        textColor = Colors.black,
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.s4)
                    )
                }
                state.value.adminButtonLabel?.takeIf { state.value.role != null }?.let { label ->
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            MKButton(
                                text = stringResource(label),
                                onClick = viewModel::onSwitchRole
                            )
                        }
                    }
                }

                // Réglages (profil « me » uniquement) : carte à lignes setrow.
                if (state.value.showMenu) {
                    item {
                        val showDebug = (state.value.debugPlayerId.isNotEmpty() && state.value.player?.id?.toString() == state.value.debugPlayerId) || state.value.isMatrixMode
                        StatCard(title = stringResource(R.string.settings)) {
                            ProfileSettingRow(
                                title = stringResource(R.string.refresh),
                                leadingIcon = R.drawable.ic_refresh,
                                subtitle = stringResource(R.string.profile_setting_refresh_sub),
                                onClick = viewModel::onRefresh
                            )
                            ProfileSettingRow(
                                title = stringResource(R.string.notifications),
                                leadingIcon = R.drawable.ic_bell,
                                subtitle = stringResource(R.string.profile_setting_notif_sub),
                                onClick = viewModel::onNotification
                            ) {
                                ProfileSwitch(
                                    checked = state.value.notificationsEnabled == true,
                                    onChange = { viewModel.onNotification() }
                                )
                            }
                            if (state.value.hasMultiRoster)
                                ProfileSettingRow(
                                    title = stringResource(R.string.multi_roster),
                                    leadingIcon = R.drawable.ic_podium,
                                    subtitle = stringResource(R.string.profile_setting_multiroster_sub),
                                    onClick = viewModel::onMultiRoster
                                ) {
                                    ProfileSwitch(
                                        checked = state.value.multiRosterEnabled,
                                        onChange = { viewModel.onMultiRoster() }
                                    )
                                }
                            if (showDebug)
                                ProfileSettingRow(
                                    title = stringResource(R.string.profile_setting_debug),
                                    leadingIcon = R.drawable.ic_cog,
                                    subtitle = stringResource(R.string.profile_setting_debug_sub),
                                    onClick = onDebug
                                )
                            ProfileSettingRow(
                                title = stringResource(R.string.logout),
                                leadingIcon = R.drawable.ic_logout,
                                danger = true,
                                divider = false,
                                onClick = viewModel::onLogoutClick
                            ) { Spacer(Modifier) }
                        }
                    }
                    // Ligne version : « Stats MKWorld · vX » + dernière synchro.
                    item {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            MKText(
                                text = stringResource(R.string.profile_version_line, stringResource(R.string.app_name), BuildConfig.VERSION_NAME),
                                font = Fonts.Urbanist,
                                fontSize = 11,
                                textColor = Colors.white.copy(alpha = 0.4f)
                            )
                            state.value.lastUpdate?.let {
                                MKText(
                                    text = stringResource(R.string.last_update, it),
                                    fontSize = 11,
                                    textColor = Colors.white.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(top = Spacing.s4)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Toggle des réglages, teinté à la charte (piste verte quand actif). */
@Composable
private fun ProfileSwitch(checked: Boolean, onChange: () -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = { onChange() },
        colors = SwitchDefaults.colors(
            checkedTrackColor = Colors.green,
            checkedThumbColor = Colors.white,
            uncheckedTrackColor = Colors.white30,
            uncheckedThumbColor = Colors.white,
            uncheckedBorderColor = Colors.whiteBorderSoft,
            checkedBorderColor = Colors.transparent
        )
    )
}
