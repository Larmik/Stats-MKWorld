package fr.harmoniamk.statsmkworld.ui.stats

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import fr.harmoniamk.statsmkworld.ui.TextStyles
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing

/**
 * Carte « podium » Top3 / Flop3 (lignes de 3 `PodiumCell`), mutualisée par les fiches
 * Adversaire et Circuit. En-tête + lien optionnel « Voir le classement en entier » ([onSeeAll]).
 * [top]/[flop] = [PodiumEntry] déjà triées (3 max). [selector] optionnel rendu en tête.
 * [completeRowsOnly] (classements circuits/adversaires) : carte toujours rendue, chaque ligne
 * dégrade en message sous 3 entrées ([PodiumOrMessage]) ; sinon (pilotes, baggeurs) podium
 * partiel, flop masqué si vide, rien si tout est vide.
 */
@Composable
fun PodiumSectionCard(
    title: String,
    top: List<PodiumEntry>,
    flop: List<PodiumEntry>,
    onSeeAll: (() -> Unit)? = null,
    topLabel: String = stringResource(R.string.stats_podium_top),
    flopLabel: String = stringResource(R.string.stats_podium_flop),
    completeRowsOnly: Boolean = false,
    selector: (@Composable ColumnScope.() -> Unit)? = null
) {
    if (!completeRowsOnly && top.isEmpty() && flop.isEmpty()) return
    StatCard(
        title = title,
        titleTrailing = onSeeAll?.let { { SeeAllLink(it) } }
    ) {
        selector?.let {
            it()
            Spacer(Modifier.height(Spacing.s11))
        }
        when (completeRowsOnly) {
            true -> {
                PodiumOrMessage(topLabel, top)
                Spacer(Modifier.height(Spacing.s8))
                PodiumOrMessage(flopLabel, flop)
            }
            else -> {
                PodiumSubLabel(topLabel)
                PodiumRow(top)
                if (flop.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.s8))
                    PodiumSubLabel(flopLabel)
                    PodiumRow(flop)
                }
            }
        }
    }
}

/** Lien « Classement entier → » en tête de carte. */
@Composable
fun SeeAllLink(onClick: () -> Unit) {
    MKText(
        text = stringResource(R.string.stats_see_full_ranking),
        style = TextStyles.bold12Yellow,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick).minimumInteractiveComponentSize()
    )
}

/**
 * Podium sous label : [PodiumRow] complète si 3 entrées, sinon message de
 * dégradation — jamais un podium tronqué (seuil d'échantillon, top/flop disjoints). Le label
 * reste affiché → la section ne disparaît pas au changement de période/tri.
 */
@Composable
fun ColumnScope.PodiumOrMessage(label: String, entries: List<PodiumEntry>) {
    PodiumSubLabel(label)
    when (entries.size) {
        3 -> PodiumRow(entries)
        else -> MKText(
            text = stringResource(R.string.stats_podium_not_enough),
            style = TextStyles.reg12White55,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.s6)
        )
    }
}

@Composable
private fun PodiumSubLabel(text: String) {
    MKText(
        text = text.uppercase(),
        font = Fonts.NunitoBD,
        textColor = Colors.white66,
        fontSize = 11,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s4)
    )
}
