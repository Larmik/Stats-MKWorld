package fr.harmoniamk.statsmkworld.screen.stats.ranking

import fr.harmoniamk.statsmkworld.ui.TextStyles
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.displayedMap
import fr.harmoniamk.statsmkworld.extension.displayedTag
import fr.harmoniamk.statsmkworld.extension.displayName
import fr.harmoniamk.statsmkworld.extension.mkCard
import fr.harmoniamk.statsmkworld.extension.toPercentString
import fr.harmoniamk.statsmkworld.extension.trackScoreToDiff
import fr.harmoniamk.statsmkworld.screen.stats.StatsType
import fr.harmoniamk.statsmkworld.ui.BaseScreen
import fr.harmoniamk.statsmkworld.ui.BottomBarInset
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.MKSeasonDropdown
import fr.harmoniamk.statsmkworld.ui.MKSegmentedSelector
import fr.harmoniamk.statsmkworld.ui.MKEmptyState
import fr.harmoniamk.statsmkworld.ui.MKShapes
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.MKTextField
import fr.harmoniamk.statsmkworld.ui.MKWarKindFilterRow
import fr.harmoniamk.statsmkworld.ui.Spacing
import fr.harmoniamk.statsmkworld.ui.cells.playerAvatarColor
import fr.harmoniamk.statsmkworld.ui.stats.PodiumEntry
import fr.harmoniamk.statsmkworld.ui.stats.SectionLabel
import fr.harmoniamk.statsmkworld.ui.stats.initialsOf
import fr.harmoniamk.statsmkworld.ui.stats.podiumRows

/**
 * Pôle Classements — sous-onglets Joueurs / Adversaires / Circuits. Palmarès triable,
 * cherchable, avec un curseur « occurrences minimum ». Chaque ligne mène à sa fiche (cellules
 * `PodiumCell` mutualisées). Onglet Joueurs sectionné Membres / Alliés.
 *
 * Navigation : `PlayerStats` → `StatsFullScreen(showTabs = false)` du joueur ;
 * `OpponentStats` / `MapStats` → fiches Adversaire/Circuit, routées dans `RootScreen`.
 */
@Composable
fun StatsRankingScreen(
    viewModel: StatsRankingViewModel,
    onStats: (StatsType) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val is24p = state.is24PEnabled == true

    BaseScreen(
        title = stringResource(R.string.classements),
        modifier = Modifier.padding(bottom = BottomBarInset),
        // Sélecteur de saison (MKSeasonDropdown partagé). Change l'état VM ⇒
        // recalcul à la volée (pas de re-nav).
        headerTrailing = {
            MKSeasonDropdown(
                seasons = state.seasons,
                selectedSeasonNumber = state.selectedSeasonNumber,
                onSeasonSelected = viewModel::onSeasonSelected
            )
        }
    ) {
        MKSegmentedSelector(
            items = listOf(
                stringResource(R.string.rankings_tab_players),
                stringResource(R.string.rankings_tab_opponents),
                stringResource(R.string.rankings_tab_tracks)
            ),
            page = state.tab.ordinal,
            onClick = viewModel::onTabSelected
        )
        Spacer(Modifier.height(Spacing.s6))

        // Recherche.
        MKTextField(
            value = state.search,
            backgroundColor = Colors.blackAlphaed,
            onValueChange = viewModel::onSearch,
            placeHolderRes = when (state.tab) {
                RankingTab.PLAYERS -> R.string.rankings_search_player
                RankingTab.OPPONENTS -> R.string.rankings_search_opponent
                RankingTab.TRACKS -> R.string.rankings_search_track
            }
        )
        Spacer(Modifier.height(Spacing.s6))

        // Chips de tri : COUNT (défaut, libellé variable Participation/Occurrences/Fréquence),
        // Winrate, Score moy. — ordre calé sur SortType.entries. Joueurs : COUNT = participation.
        MKSegmentedSelector(
            items = listOf(
                stringResource(
                    when (state.tab) {
                        RankingTab.PLAYERS -> R.string.participation_rate_short
                        RankingTab.OPPONENTS -> R.string.rankings_sort_occurrences
                        RankingTab.TRACKS -> R.string.rankings_sort_frequency
                    }
                ),
                stringResource(R.string.rankings_sort_winrate),
                stringResource(R.string.rankings_sort_score)
            ),
            page = state.sort.ordinal,
            onClick = viewModel::onSortSelected
        )
        Spacer(Modifier.height(Spacing.s11))

        // Filtre Amicaux / Officiels, propagé aux fiches ouvertes depuis la liste.
        MKWarKindFilterRow(filter = state.kindFilter, onFilterChange = viewModel::onKindFilterChange)
        Spacer(Modifier.height(Spacing.s11))

        // Curseur « occurrences minimum » (min = 1, max = plus haut compteur de l'onglet).
        MinOccurrencesSlider(
            value = state.minOccurrences,
            max = state.maxOccurrences,
            onChange = viewModel::onMinOccurrencesChange
        )

        // Zone de données : au changement de saison, seul ce bloc passe en chargement ;
        // le header et les sélecteurs restent affichés.
        when {
            state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            when (state.tab) {
                RankingTab.PLAYERS -> state.playerSections.isEmpty()
                RankingTab.OPPONENTS -> state.opponents.isEmpty()
                RankingTab.TRACKS -> state.tracks.isEmpty()
            } -> MKEmptyState(if (state.search.isNotBlank() || state.minOccurrences > 1) R.string.search_no_result else R.string.empty_wars)
            // Liste par onglet — PodiumCell (3/ligne) sur cadre transparent-noir.
            else -> LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(MKShapes.card)
                    .mkCard()
                    .padding(Spacing.s10),
                verticalArrangement = Arrangement.spacedBy(Spacing.s6)
            ) {
                when (state.tab) {
                    RankingTab.PLAYERS -> state.playerSections.forEach { section ->
                        item(key = "section-${section.titleRes}") { SectionLabel(stringResource(section.titleRes)) }
                        podiumRows(section.players.map { podiumEntryOf(it) }, contentColor = Colors.white) { player ->
                            onStats(StatsType.PlayerStats(player.player.id, is24p = is24p, seasonNumber = state.selectedSeasonNumber, kindFilter = state.kindFilter))
                        }
                    }

                    RankingTab.OPPONENTS -> podiumRows(state.opponents.map { podiumEntryOf(it) }, contentColor = Colors.white) { opponent ->
                        // Propage la saison active → la fiche détail est filtrée comme le classement.
                        onStats(
                            StatsType.OpponentStats(
                                teamId = opponent.team.id,
                                is24p = is24p,
                                seasonNumber = state.selectedSeasonNumber,
                                kindFilter = state.kindFilter
                            )
                        )
                    }

                    RankingTab.TRACKS -> podiumRows(state.tracks.map { podiumEntryOf(it, is24p) }, contentColor = Colors.white) { track ->
                        onStats(
                            StatsType.MapStats(
                                trackIndex = track.stats.map?.map { it.ordinal },
                                is24p = is24p,
                                // Propage la saison active et le filtre Amicaux/Officiels.
                                seasonNumber = state.selectedSeasonNumber,
                                kindFilter = state.kindFilter
                            )
                        )
                    }
                }
            }
        }
    }
}

// Entrées PodiumEntry (grille `podiumRows` mutualisée — ui/stats/PodiumGrid.kt)
private fun podiumEntryOf(ranking: RankingItem.PlayerRanking): Pair<PodiumEntry, RankingItem.PlayerRanking> =
    PodiumEntry(
        name = ranking.player.name.displayName,
        initials = initialsOf(ranking.player.name.displayName),
        avatar = ranking.player.avatar,
        avatarColor = playerAvatarColor(ranking.player.id),
        stats = listOf(
            R.string.times_played_short to ranking.warsPlayedLabel,
            R.string.participation_rate_short to ranking.participationRateLabel,
            R.string.form_winrate to ranking.winrateLabel,
            R.string.form_score to ranking.averageLabel
        )
    ) to ranking

private fun podiumEntryOf(ranking: RankingItem.OpponentRanking): Pair<PodiumEntry, RankingItem.OpponentRanking> =
    // Nom/tag du roster, logo de l'équipe (non résolu déjà dégradé côté données).
    PodiumEntry(
        name = ranking.team.name,
        logo = ranking.team.logo,
        stats = listOf(
            R.string.times_played_short to ranking.warsPlayedLabel,
            R.string.form_winrate to ranking.winrateLabel,
            R.string.form_score to ranking.averageLabel
        )
    ) to ranking

private fun podiumEntryOf(ranking: RankingItem.TrackRanking, is24p: Boolean): Pair<PodiumEntry, RankingItem.TrackRanking> {
    val map = ranking.stats.map.orEmpty().displayedMap()
    val scoreValue = when (is24p) {
        true -> ranking.stats.teamScore?.toString() ?: "-"
        else -> ranking.stats.teamScore?.trackScoreToDiff(false) ?: "-"
    }
    return PodiumEntry(
        labelRes = map?.label,
        tag = ranking.stats.map.orEmpty().displayedTag(),
        pictureRes = map?.picture,
        stats = listOf(
            R.string.times_played_short to ranking.stats.totalPlayed.toString(),
            R.string.form_winrate to (ranking.stats.winRate ?: 0.0).toPercentString(),
            R.string.form_score to scoreValue
        )
    ) to ranking
}

// Composants locaux
/**
 * Curseur « occurrences minimum » : `Slider` Material3 continu (`steps = 0`, ticks transparents),
 * libellé de valeur au-dessus, léger padding horizontal (pouce au min entièrement visible).
 * Masqué si max ≤ 1 (rien à filtrer).
 */
@Composable
private fun ColumnScope.MinOccurrencesSlider(value: Int, max: Int, onChange: (Int) -> Unit) {
    if (max <= 1) return
    MKText(
        text = stringResource(R.string.rankings_min_occurrences, value),
        style = TextStyles.bold12Black,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth()
    )
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.toInt()) },
        valueRange = 1f..max.toFloat(),
        steps = 0, // piste continue, aucune graduation
        colors = SliderDefaults.colors(
            thumbColor = Colors.white,
            activeTrackColor = Colors.green,
            inactiveTrackColor = Colors.blackAlphaed,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent
        ),
        // Zone tactile contrainte à 24 dp (défaut ~48) pour resserrer la barre.
        modifier = Modifier.fillMaxWidth().height(24.dp).padding(horizontal = Spacing.s6)
    )
    Spacer(Modifier.height(Spacing.s6))
}
