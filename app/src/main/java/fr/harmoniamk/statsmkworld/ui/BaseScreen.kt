package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.harmoniamk.statsmkworld.R

/** Bouton d'action de l'appbar : retour ou loupe/registre. */
@Composable
private fun AppBarIconButton(iconRes: Int, contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(MKShapes.button)
            .background(Colors.white30, MKShapes.button)
            .border(1.dp, Colors.whiteBorderSoft, MKShapes.button)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Colors.white,
            modifier = Modifier.size(17.dp)
        )
    }
}

/**
 * Écran de base : fond dégradé + appbar — retour optionnel
 * ([onBack]) à gauche, titre + sous-titre, action loupe→registre optionnelle ([onSearch]) à droite.
 */
@Composable
fun BaseScreen(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    // Action droite personnalisable (défaut loupe→registre ; ex. Wars « Créer une war »).
    actionIcon: Int = R.drawable.ic_search,
    actionContentDescription: String? = null,
    // Contenu à droite avant l'icône d'action : dropdown de saison (MKSeasonDropdown).
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {

    val viewModel: BaseViewModel = hiltViewModel()
    val colors = viewModel.colors.collectAsStateWithLifecycle()
    // Inset status bar : fond edge-to-edge derrière la barre, contenu décalé dessous.
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(
                colors = colors.value,
                start = Offset(0f, 0f),
                end = Offset.Infinite
            ))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            title?.let {
                // Bande d'appbar pleine largeur jusqu'au bord haut ; contenu repoussé sous la status bar.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Colors.appbar)
                        .padding(top = statusBarTop)
                        .padding(
                            start = if (onBack != null) Spacing.s7 else Spacing.s15,
                            end = if (onSearch != null) Spacing.s7 else Spacing.s15,
                            top = Spacing.s4,
                            bottom = Spacing.s4
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s3)
                ) {
                    onBack?.let { back ->
                        AppBarIconButton(
                            iconRes = R.drawable.ic_arrow_back,
                            contentDescription = stringResource(R.string.back),
                            onClick = back
                        )
                    }
                    Column(Modifier.weight(1f).padding(end = if (headerTrailing != null) Spacing.s8 else Spacing.s0).padding(vertical = Spacing.s8)) {
                        MKText(text = it, style = TextStyles.bungee22White, textAlign = TextAlign.Start)
                        subtitle?.let { sub ->
                            MKText(text = sub, style = TextStyles.bold14White66, textAlign = TextAlign.Start, modifier = Modifier.padding(top = Spacing.s2))
                        }
                    }
                    headerTrailing?.invoke()
                    onSearch?.let { action ->
                        AppBarIconButton(
                            iconRes = actionIcon,
                            contentDescription = actionContentDescription ?: stringResource(R.string.search),
                            onClick = action
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.s20))
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Spacing.s16)
                    // Sans appbar, compenser soi-même l'inset status bar.
                    .padding(top = if (title == null) statusBarTop + Spacing.s16 else Spacing.s0)
                    .padding(bottom = Spacing.s16),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                content()
            }
        }
    }
}
