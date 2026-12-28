package fr.harmoniamk.statsmkworld.screen.welcome

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.toCompactString
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.model.local.Stats
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.BottomBarInset
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKSeasonDropdown
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKWarKindFilterRow
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.cells.CurrentWarBanner
import fr.harmoniamk.statsmkworld.ui.cells.OutcomeChip
import fr.harmoniamk.statsmkworld.ui.cells.PlayerMedallion
import fr.harmoniamk.statsmkworld.ui.cells.WarCell
import fr.harmoniamk.statsmkworld.ui.cells.WarCellViewModel
import fr.harmoniamk.statsmkworld.ui.stats.Eyebrow
import fr.harmoniamk.statsmkworld.ui.stats.StatCard
import fr.harmoniamk.statsmkworld.ui.stats.StatTileCell
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf

@Composable
fun WelcomeScreen(
    viewModel: WelcomeViewModel = hiltViewModel(),
    onCurrentWar: () -> Unit,
    onWarDetailsClick: (WarDetails) -> Unit,
    // `isPlayer` = vue Moi : historique filtré sur le joueur courant, qui hérite du
    // filtre Amicaux/Officiels courant.
    onWarListClick: (isPlayer: Boolean, kindFilter: WarKindFilter) -> Unit,
    onSearch: () -> Unit
) {
    val state = viewModel.state.collectAsStateWithLifecycle()
    // État UI local : profil (0 = Moi, 1 = Équipe), fenêtre Momentum (0 = 5, 1 = 10).
    var profileIndex by rememberSaveable { mutableIntStateOf(0) }
    var windowIndex by rememberSaveable { mutableIntStateOf(0) }
    BaseScreen(
        title = stringResource(R.string.home),
        modifier = Modifier.padding(bottom = BottomBarInset),
        onSearch = onSearch,
        // Dropdown de saison : filtre tous les agrégats du dashboard.
        headerTrailing = {
            MKSeasonDropdown(
                seasons = state.value.seasons,
                selectedSeasonNumber = state.value.selectedSeasonNumber,
                onSeasonSelected = viewModel::onSeasonSelected
            )
        }
    ) {

        when {
            // 1er chargement (aucune métadonnée encore) : spinner plein écran.
            state.value.playerName.isNullOrEmpty() -> CircularProgressIndicator()
            else -> {
                // Vue Moi ou Équipe : stats et résultats récents déjà calculés côté VM (switch sans recalcul).
                val selectedStats = when (profileIndex) {
                    0 -> state.value.playerStats
                    else -> state.value.teamStats
                }
                val selectedRecentResults = when (profileIndex) {
                    0 -> state.value.playerRecentResults
                    else -> state.value.teamRecentResults
                }
                // Filtre Amicaux / Officiels, sous le sélecteur de saison.
                MKWarKindFilterRow(
                    filter = state.value.kindFilter,
                    onFilterChange = viewModel::onKindFilterChange
                )
                Spacer(Modifier.height(Spacing.s11))
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s11)
                ) {
                    // 1. Carte de salutation + segmenté Moi/Équipe, toujours visible (invariant à
                    // la saison → reste affiché pendant le recalcul).
                    item {
                        GreetingCard(
                            greeting = stringResource(R.string.home_greeting, state.value.playerName.orEmpty().displayName),
                            subtitle = state.value.teamName.orEmpty(),
                            image = state.value.playerLogo,
                            initials = initialsOf(state.value.playerName?.displayName),
                            crestColor = state.value.teamColor?.let { Color(it) } ?: Colors.blue,
                            profileIndex = profileIndex,
                            onProfileChange = { profileIndex = it }
                        )
                    }

                    when {
                        // Recalcul en cours : spinner sur la zone de données seulement (header +
                        // salutation restent affichés).
                        state.value.loading -> item {
                            Box(Modifier.fillMaxWidth().padding(top = Spacing.s24), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        else -> {
                            // 2. War en cours (→ CurrentWar) : bannière « En direct ».
                            state.value.currentWar?.let { war ->
                                item {
                                    Eyebrow(stringResource(R.string.current_war))
                                    Spacer(Modifier.height(Spacing.s6))
                                    CurrentWarBanner(war = war, onClick = onCurrentWar)
                                }
                            }

                            // 3. Momentum (selon profil + fenêtre).
                            selectedStats?.let { stats ->
                                item {
                                    MomentumCard(
                                        stats = stats,
                                        windowIndex = windowIndex,
                                        isAllSeasons = state.value.selectedSeasonNumber == null,
                                        onWindowChange = { windowIndex = it }
                                    )
                                }
                                // 4. Chiffres clés.
                                item { KeyFiguresCard(stats = stats, isPlayer = profileIndex == 0) }
                                // 5. Bandeau série en cours.
                                stats.currentStreak.takeIf { it != 0 }?.let { item { StreakBanner(stats) } }
                            }

                            // 6. Derniers résultats (→ WarDetails) + « Voir tout » (→ historique).
                            // Bienvenue seulement si l'équipe n'a aucune war ; saison / filtre ou vue Moi
                            // vide → message dédié.
                            when {
                                !state.value.teamHasWars -> item {
                                    Column(Modifier.padding(top = Spacing.s15), horizontalAlignment = Alignment.CenterHorizontally) {
                                        MKText(text = stringResource(R.string.welcome_title), font = Fonts.NunitoBD, fontSize = 16)
                                        MKText(text = stringResource(if (state.value.hasRoster) R.string.welcome_text else R.string.welcome_no_roster_text), style = TextStyles.reg16Black)
                                    }
                                }
                                state.value.teamRecentResults.isEmpty() -> item {
                                    MKText(
                                        text = stringResource(R.string.empty_wars),
                                        style = TextStyles.mutedBody,
                                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.s15)
                                    )
                                }
                                else -> {
                                    item {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Eyebrow(stringResource(R.string.last_results))
                                            MKText(
                                                text = stringResource(R.string.see_all),
                                                font = Fonts.NunitoBD,
                                                textColor = Colors.yellow,
                                                fontSize = 13,
                                                modifier = Modifier
                                                    .clickable(role = Role.Button) { onWarListClick(profileIndex == 0, state.value.kindFilter) }
                                                    .minimumInteractiveComponentSize()
                                            )
                                        }
                                    }
                                    when (selectedRecentResults.isEmpty()) {
                                        true -> item {
                                            MKText(
                                                text = stringResource(R.string.home_no_player_results),
                                                style = TextStyles.mutedBody,
                                                modifier = Modifier.fillMaxWidth().padding(top = Spacing.s6)
                                            )
                                        }
                                        else -> items(selectedRecentResults, key = { it.war.id }) { war ->
                                            WarCell(
                                                viewModel = hiltViewModel(
                                                    key = war.war.id.toString(),
                                                    creationCallback = { factory: WarCellViewModel.Factory -> factory.create(war) }
                                                ),
                                                details = war,
                                                onClick = onWarDetailsClick
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Carte de salutation : pastille couleur/avatar joueur,
 * « Salut, <prénom> » (Bungee), sous-titre équipe, puis segmenté Moi/Équipe.
 */
@Composable
private fun GreetingCard(
    greeting: String,
    subtitle: String,
    image: String?,
    initials: String,
    crestColor: Color,
    profileIndex: Int,
    onProfileChange: (Int) -> Unit
) {
    StatCard {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12), verticalAlignment = Alignment.CenterVertically) {
            PlayerMedallion(
                initials = initials,
                avatarColor = crestColor,
                avatarPath = image,
                size = 46.dp,
                initialsFontSize = 15,
                borderWidth = 2.dp,
                borderColor = Colors.white85
            )
            Column(Modifier.weight(1f)) {
                MKText(text = greeting, font = Fonts.Bungee, textColor = Colors.white, fontSize = 18, textAlign = TextAlign.Start)
                MKText(text = subtitle, style = TextStyles.mutedLabel, textAlign = TextAlign.Start, modifier = Modifier.padding(top = Spacing.s3))
                // Saison en cours montrée par le dropdown du header.
            }
        }
        Spacer(Modifier.height(Spacing.s12))
        MKSegmentedSelector(
            items = listOf(stringResource(R.string.home_scope_me), stringResource(R.string.team)),
            page = profileIndex,
            onDark = true,
            onClick = onProfileChange
        )
    }
}

/**
 * Carte « Momentum » : eyebrow, segmenté 5/10 dernières, bande de pastilles V/N/D
 * (`chronologicalOutcomes`), puis ligne sparkline (`scoreTimeline`) + delta de forme.
 * `isAllSeasons` choisit la légende du delta (moyenne globale vs moyenne de la saison).
 */
@Composable
private fun MomentumCard(stats: Stats, windowIndex: Int, isAllSeasons: Boolean, onWindowChange: (Int) -> Unit) {
    val count = if (windowIndex == 0) 5 else 10
    val outcomes = stats.chronologicalOutcomes.takeLast(count)
    val scores = stats.scoreTimeline.takeLast(count)
    val form = if (windowIndex == 0) stats.recentForm5 else stats.recentForm10
    StatCard {
        Eyebrow(stringResource(R.string.home_momentum))
        Spacer(Modifier.height(Spacing.s11))
        MKSegmentedSelector(
            items = listOf(stringResource(R.string.home_last_5), stringResource(R.string.home_last_10)),
            page = windowIndex,
            onDark = true,
            onClick = onWindowChange
        )
        Spacer(Modifier.height(Spacing.s11))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s6)) {
            outcomes.forEach { OutcomeChip(it) }
            Spacer(Modifier.weight(1f))
            MKText(
                text = stringResource(if (windowIndex == 0) R.string.home_last_5 else R.string.home_last_10),
                style = TextStyles.reg11White55)
        }
        scores.takeIf { it.size >= 2 }?.let { values ->
            // Couleur de tendance : hausse → vert, baisse → rouge, écart nul ou indisponible → blanc.
            val trendDelta = form?.winrateDelta ?: 0.0
            val trendColor = when {
                trendDelta > 0 -> Colors.green
                trendDelta < 0 -> Colors.red
                else -> Colors.white
            }
            Spacer(Modifier.height(Spacing.s12))
            // Deux demi-colonnes égales : gauche = sparkline + hint « évolution score »,
            // droite = delta de forme + hint. IntrinsicSize.Min + SpaceBetween → hints alignés en bas.
            Row(
                Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s12)
            ) {
                // Colonne GAUCHE : sparkline en haut, hint en bas.
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Sparkline(values, trendColor, Modifier.width(110.dp).height(44.dp))
                    MKText(
                        text = pluralStringResource(R.plurals.home_score_evolution_cap, count, count),
                        style = TextStyles.mutedCaption,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = Spacing.s4)
                    )
                }
                // Colonne DROITE : delta en haut, hint en bas.
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    form?.winrateDelta?.let { delta ->
                        MKText(
                            text = when {
                                delta > 0 -> "↗ ${delta.toPercentString(signed = true)}"
                                delta < 0 -> "↘ ${delta.toPercentString(signed = true)}"
                                else -> "→ ${delta.toPercentString()}"
                            },
                            font = Fonts.NunitoBD,
                            textColor = trendColor,
                            fontSize = 20,
                            textAlign = TextAlign.Center
                        )
                    }
                    MKText(
                        text = stringResource(
                            if (isAllSeasons) R.string.home_form_delta_cap_all else R.string.home_form_delta_cap_season,
                            count
                        ),
                        style = TextStyles.mutedCaption,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = Spacing.s4)
                    )
                }
            }
        }
    }
}

/** Sparkline : aire dégradée + ligne + point de fin, teintés par la tendance ([trendColor]). */
@Composable
private fun Sparkline(values: List<Int>, trendColor: Color, modifier: Modifier = Modifier) {
    val min = values.min()
    val max = values.max()
    val range = (max - min).takeIf { it > 0 } ?: 1
    Canvas(modifier) {
        val pad = 9f
        val innerW = size.width - 2 * pad
        val innerH = size.height - 2 * pad
        val stepX = if (values.size > 1) innerW / (values.size - 1) else 0f
        val pointX = { index: Int -> pad + index * stepX }
        val pointY = { value: Int -> size.height - pad - ((value - min).toFloat() / range) * innerH }

        // Aire dégradée sous la courbe (couleur de tendance : opaque → transparent).
        val fill = Path().apply {
            moveTo(pointX(0), size.height - pad)
            values.forEachIndexed { index, value -> lineTo(pointX(index), pointY(value)) }
            lineTo(pointX(values.size - 1), size.height - pad)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(trendColor.copy(alpha = 0.45f), trendColor.copy(alpha = 0f)))
        )
        // Ligne.
        val line = Path().apply {
            values.forEachIndexed { index, value ->
                if (index == 0) moveTo(pointX(index), pointY(value)) else lineTo(pointX(index), pointY(value))
            }
        }
        drawPath(path = line, color = trendColor, style = Stroke(width = 6f))
        // Point sur la dernière valeur.
        drawCircle(color = trendColor, radius = 9f, center = Offset(pointX(values.size - 1), pointY(values.last())))
    }
}

private val KeyTilePadding = PaddingValues(vertical = Spacing.s12, horizontal = Spacing.s8)

/** Carte « Chiffres clés » : winrate · score moyen (joueur) / écart moyen (équipe) · 3ᵉ tuile selon la vue (position / maps gagnées). */
@Composable
private fun KeyFiguresCard(stats: Stats, isPlayer: Boolean) {
    StatCard {
        Eyebrow(stringResource(R.string.home_key_figures))
        Spacer(Modifier.height(Spacing.s11))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s9)) {
            StatTileCell(value = stats.allTimeForm?.winrate?.toPercentString() ?: "-", label = stringResource(R.string.winrate), valueStyle = TextStyles.bold22White, contentPadding = KeyTilePadding, centered = true)
            when (isPlayer) {
                true -> {
                    StatTileCell(value = stats.allTimeForm?.averageScore?.toCompactString() ?: "-", label = stringResource(R.string.form_score), valueStyle = TextStyles.bold22White, contentPadding = KeyTilePadding, centered = true)
                    StatTileCell(value = stats.averagePlayerPosition?.toCompactString() ?: "-", label = stringResource(R.string.average_position_short), valueStyle = TextStyles.bold22White, contentPadding = KeyTilePadding, centered = true)
                }
                else -> {
                    StatTileCell(value = stats.averagePointsLabel, label = stringResource(R.string.form_score_team), valueStyle = TextStyles.bold22White, contentPadding = KeyTilePadding, centered = true)
                    StatTileCell(value = stats.mapsWon ?: "-", label = stringResource(R.string.maps_won_title), valueStyle = TextStyles.bold22White, contentPadding = KeyTilePadding, centered = true)
                }
            }
        }
    }
}

/** Bandeau série : flamme colorée (vert = victoires, rouge = défaites) + titre + record. */
@Composable
private fun StreakBanner(stats: Stats) {
    val streak = stats.currentStreak
    val isWin = streak > 0
    val (title, record) = when {
        isWin -> pluralStringResource(R.plurals.home_win_streak, streak, streak) to stats.bestWinStreak
        else -> pluralStringResource(R.plurals.home_loss_streak, -streak, -streak) to stats.worstLossStreak
    }
    val accent = if (isWin) Colors.green else Colors.red
    StatCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.25f))
                    .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_flame),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                MKText(text = title, style = TextStyles.bold15White, textAlign = TextAlign.Start)
                MKText(text = stringResource(R.string.home_streak_record, record), style = TextStyles.mutedCaption, textAlign = TextAlign.Start, modifier = Modifier.padding(top = Spacing.s2))
            }
        }
    }
}
