package fr.harmoniamk.statsmkworld.repository.render

import android.content.Context
import android.content.res.Configuration
import android.graphics.pdf.PdfDocument
import android.icu.text.MessageFormat
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.model.local.PlayerScoreForTab
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import javax.inject.Inject
import javax.inject.Singleton
import java.util.Locale
import kotlin.math.roundToInt

/** Rendu du tab (gabarit `tab_pdf`) en document PDF ; l'écriture du fichier reste dans `PDFRepository`. */
interface TabRendererInterface {
    fun generatePdf(details: WarDetails, teamWin: TeamEntity?, teamLose: TeamEntity?, hostScores: List<PlayerScoreForTab>, opponentScores: List<PlayerScoreForTab>): PdfDocument
}

@Module
@InstallIn(SingletonComponent::class)
interface TabRendererModule {
    @Singleton
    @Binds
    fun bind(impl: TabRenderer): TabRendererInterface
}

class TabRenderer @Inject constructor(@ApplicationContext private val context: Context) : TabRendererInterface {

    private fun setPdfData(pdfView: View, details: WarDetails, teamWin: TeamEntity?, teamLose: TeamEntity?, allScores: List<Pair<PlayerScoreForTab, String>>) {
        val playersWin: MutableList<Pair<PlayerScoreForTab, Int>> = mutableListOf()
        val playersLose: MutableList<Pair<PlayerScoreForTab, Int>> = mutableListOf()

        allScores.forEach { pair ->
            // Rang à égalité : 1 + nombre de scores strictement supérieurs.
            val rank = 1 + allScores.count { it.first.score > pair.first.score }
            when {
                pair.second == teamWin?.id -> playersWin.add(Pair(pair.first, rank))
                pair.second == teamLose?.id -> playersLose.add(Pair(pair.first, rank))
            }
        }
        pdfView.findViewById<ImageView>(R.id.tab_bg).setImageResource(details.tabBackground)
        pdfView.findViewById<TextView>(R.id.tab_war_date).text = details.date
        pdfView.findViewById<TextView>(R.id.tab_war_diff).text = details.displayedDiff
        pdfView.findViewById<TextView>(R.id.tab_winner_team_tag).text = teamWin?.tag
        pdfView.findViewById<TextView>(R.id.tab_winner_team_name).text = teamWin?.name
        pdfView.findViewById<TextView>(R.id.tab_loser_team_tag).text = teamLose?.tag
        pdfView.findViewById<TextView>(R.id.tab_loser_team_name).text = teamLose?.name
        pdfView.findViewById<TextView>(R.id.tab_winner_team_score).text = when {
            teamWin?.id == details.war.teamHost -> details.scoreHostWithPenalties.toString()
            details.war.teamOpponent.contains(teamWin?.id) -> details.scoreOpponentWithPenalties.toString()
            else -> ""
        }
        pdfView.findViewById<TextView>(R.id.tab_loser_team_score).text  = when {
            teamLose?.id == details.war.teamHost -> details.scoreHostWithPenalties.toString()
            details.war.teamOpponent.contains(teamLose?.id) -> details.scoreOpponentWithPenalties.toString()
            else -> ""
        }

        // À égalité, aucune équipe n'est désignée vainqueur.
        val isTie = details.scoreHostWithPenalties == details.scoreOpponentWithPenalties
        pdfView.findViewById<View>(R.id.tab_winner_team_asset).isInvisible = isTie
        pdfView.findViewById<View>(R.id.tab_loser_team_asset).isInvisible = isTie

        setPlayerRow(pdfView, playersWin.getOrNull(0), R.id.tab_winner_team_first_player_layout, R.id.tab_winner_team_first_player_name, R.id.tab_winner_team_first_player_score, R.id.tab_winner_team_first_player_rank, R.id.tab_winner_team_first_player_asset)
        setPlayerRow(pdfView, playersWin.getOrNull(1), R.id.tab_winner_team_second_player_layout, R.id.tab_winner_team_second_player_name, R.id.tab_winner_team_second_player_score, R.id.tab_winner_team_second_player_rank, R.id.tab_winner_team_second_player_asset)
        setPlayerRow(pdfView, playersWin.getOrNull(2), R.id.tab_winner_team_third_player_layout, R.id.tab_winner_team_third_player_name, R.id.tab_winner_team_third_player_score, R.id.tab_winner_team_third_player_rank, R.id.tab_winner_team_third_player_asset)
        setPlayerRow(pdfView, playersWin.getOrNull(3), R.id.tab_winner_team_fourth_player_layout, R.id.tab_winner_team_fourth_player_name, R.id.tab_winner_team_fourth_player_score, R.id.tab_winner_team_fourth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersWin.getOrNull(4), R.id.tab_winner_team_fifth_player_layout, R.id.tab_winner_team_fifth_player_name, R.id.tab_winner_team_fifth_player_score, R.id.tab_winner_team_fifth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersWin.getOrNull(5), R.id.tab_winner_team_sixth_player_layout, R.id.tab_winner_team_sixth_player_name, R.id.tab_winner_team_sixth_player_score, R.id.tab_winner_team_sixth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersWin.getOrNull(6), R.id.tab_winner_team_seventh_player_layout, R.id.tab_winner_team_seventh_player_name, R.id.tab_winner_team_seventh_player_score, R.id.tab_winner_team_seventh_player_rank, assetId = null)
        setPlayerRow(pdfView, playersWin.getOrNull(7), R.id.tab_winner_team_eighth_player_layout, R.id.tab_winner_team_eighth_player_name, R.id.tab_winner_team_eighth_player_score, R.id.tab_winner_team_eighth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersWin.getOrNull(8), R.id.tab_winner_team_ninth_player_layout, R.id.tab_winner_team_ninth_player_name, R.id.tab_winner_team_ninth_player_score, R.id.tab_winner_team_ninth_player_rank, assetId = null)
        setPenaltyRow(pdfView, details, teamWin, R.id.tab_winner_team_penalty_layout, R.id.tab_winner_team_penalty_score)
        setPlayerRow(pdfView, playersLose.getOrNull(0), R.id.tab_loser_team_first_player_layout, R.id.tab_loser_team_first_player_name, R.id.tab_loser_team_first_player_score, R.id.tab_loser_team_first_player_rank, R.id.tab_loser_team_first_player_asset)
        setPlayerRow(pdfView, playersLose.getOrNull(1), R.id.tab_loser_team_second_player_layout, R.id.tab_loser_team_second_player_name, R.id.tab_loser_team_second_player_score, R.id.tab_loser_team_second_player_rank, R.id.tab_loser_team_second_player_asset)
        setPlayerRow(pdfView, playersLose.getOrNull(2), R.id.tab_loser_team_third_player_layout, R.id.tab_loser_team_third_player_name, R.id.tab_loser_team_third_player_score, R.id.tab_loser_team_third_player_rank, R.id.tab_loser_team_third_player_asset)
        setPlayerRow(pdfView, playersLose.getOrNull(3), R.id.tab_loser_team_fourth_player_layout, R.id.tab_loser_team_fourth_player_name, R.id.tab_loser_team_fourth_player_score, R.id.tab_loser_team_fourth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersLose.getOrNull(4), R.id.tab_loser_team_fifth_player_layout, R.id.tab_loser_team_fifth_player_name, R.id.tab_loser_team_fifth_player_score, R.id.tab_loser_team_fifth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersLose.getOrNull(5), R.id.tab_loser_team_sixth_player_layout, R.id.tab_loser_team_sixth_player_name, R.id.tab_loser_team_sixth_player_score, R.id.tab_loser_team_sixth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersLose.getOrNull(6), R.id.tab_loser_team_seventh_player_layout, R.id.tab_loser_team_seventh_player_name, R.id.tab_loser_team_seventh_player_score, R.id.tab_loser_team_seventh_player_rank, assetId = null)
        setPlayerRow(pdfView, playersLose.getOrNull(7), R.id.tab_loser_team_eighth_player_layout, R.id.tab_loser_team_eighth_player_name, R.id.tab_loser_team_eighth_player_score, R.id.tab_loser_team_eighth_player_rank, assetId = null)
        setPlayerRow(pdfView, playersLose.getOrNull(8), R.id.tab_loser_team_ninth_player_layout, R.id.tab_loser_team_ninth_player_name, R.id.tab_loser_team_ninth_player_score, R.id.tab_loser_team_ninth_player_rank, assetId = null)
        setPenaltyRow(pdfView, details, teamLose, R.id.tab_loser_team_penalty_layout, R.id.tab_loser_team_penalty_score)
    }

    private fun setPlayerRow(
        pdfView: View,
        entry: Pair<PlayerScoreForTab, Int>?,
        layoutId: Int,
        nameId: Int,
        scoreId: Int,
        rankId: Int,
        assetId: Int?,
    ) {
        entry?.let { (playerScore, rank) ->
            pdfView.findViewById<View>(layoutId).isVisible = true
            pdfView.findViewById<TextView>(nameId).text = playerScore.displayedName
            pdfView.findViewById<TextView>(scoreId).text = playerScore.score.toString()
            val medal = when (rank) {
                1 -> R.drawable.couronne
                2 -> R.drawable.silver
                3 -> R.drawable.bronze
                else -> null
            }
            when {
                // Médaille (or/argent/bronze) réservée aux 3 premières lignes (seules à porter un asset)
                medal != null && assetId != null -> {
                    pdfView.findViewById<TextView>(rankId).isVisible = false
                    pdfView.findViewById<ImageView>(assetId).isVisible = true
                    pdfView.findViewById<ImageView>(assetId).setImageResource(medal)
                }
                else -> {
                    pdfView.findViewById<TextView>(rankId).isVisible = true
                    assetId?.let { pdfView.findViewById<ImageView>(it).isVisible = false }
                    // Ordinal selon la langue de la ressource, pas celle du téléphone (repli anglais).
                    val locale = Locale.forLanguageTag(context.getString(R.string.pdf_rank_locale))
                    pdfView.findViewById<TextView>(rankId).text =
                        MessageFormat(context.getString(R.string.pdf_rank), locale).format(arrayOf(rank))
                }
            }
        } ?: run { pdfView.findViewById<View>(layoutId).isVisible = false }
    }

    private fun setPenaltyRow(pdfView: View, details: WarDetails, team: TeamEntity?, layoutId: Int, scoreId: Int) {
        details.penaltyOf(team?.id).takeIf { it > 0 }?.let { penalty ->
            pdfView.findViewById<View>(layoutId).isVisible = true
            pdfView.findViewById<TextView>(scoreId).text = "-$penalty"
        }
    }

    override fun generatePdf(
        details: WarDetails,
        teamWin: TeamEntity?,
        teamLose: TeamEntity?,
        hostScores: List<PlayerScoreForTab>,
        opponentScores: List<PlayerScoreForTab>
    ): PdfDocument {

        val allScores = (hostScores.map { Pair(it, details.war.teamHost) } +
                opponentScores.map { Pair(it, details.war.teamOpponent.first()) })
            .sortedByDescending { it.first.score }

        val doc = PdfDocument()
        val pageWidthPx = scale(1630)
        // Taille de police du téléphone ignorée : l'image partagée a une largeur fixe.
        val tabContext = ContextThemeWrapper(context, R.style.SplashScreen).apply {
            applyOverrideConfiguration(Configuration().apply { fontScale = 1f })
        }
        val pdfView: View = View.inflate(tabContext, R.layout.tab_pdf, null)
        // Peupler AVANT de mesurer : la hauteur dépend des lignes visibles (jusqu'à
        // 9 joueurs/équipe + pénalités).
        setPdfData(pdfView, details, teamWin, teamLose, allScores)
        // Largeur figée, hauteur libre (UNSPECIFIED) → la vue s'étend au contenu.
        val widthSpec = View.MeasureSpec.makeMeasureSpec(pageWidthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        pdfView.measure(widthSpec, heightSpec)
        val pageHeightPx = pdfView.measuredHeight
        pdfView.layout(0, 0, pageWidthPx, pageHeightPx)
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPx, pageHeightPx, 1).create()
        val page = doc.startPage(pageInfo)
        pdfView.draw(page.canvas)
        doc.finishPage(page)
        return doc
    }

    private fun scale(value: Int): Int {
        val targetDpi = context.resources.displayMetrics.densityDpi
        val referenceDpi = 440f
        return (value * targetDpi / referenceDpi).roundToInt()
    }

}
