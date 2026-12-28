package fr.harmoniamk.statsmkworld.ui.cells

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.is24p
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import fr.harmoniamk.statsmkworld.model.firebase.War
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing

/**
 * Bannière « War en cours » de l'Accueil. Dégradé vert→sombre, pastille « En direct » ;
 * corps issu de [CurrentWarCell].
 */
@Composable
fun CurrentWarBanner(
    war: War,
    onClick: () -> Unit
) {
    // Nombre de joueurs : 12p (1 adversaire) → 12, 24p (3 équipes) → 24.
    val players = if (war.is24p) ScoringConstants.PLAYERS_24P else ScoringConstants.PLAYERS_12P
    val eyebrow = stringResource(R.string.home_live_players, players)
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(Colors.greenGlow, Colors.blackAlphaed)),
                MKShapes.card
            )
            .border(1.dp, Colors.green, MKShapes.card)
            .clip(MKShapes.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Spacing.s12)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s6)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Colors.green))
            MKText(text = eyebrow, font = Fonts.NunitoBD, textColor = Colors.green, fontSize = 11, textAlign = TextAlign.Start)
        }
        Spacer(Modifier.height(Spacing.s6))
        CurrentWarCell(
            war = war,
            viewModel = hiltViewModel(
                key = "current-${war.id}",
                creationCallback = { factory: CurrentWarCellViewModel.Factory -> factory.create(war) }
            )
        )
    }
}
