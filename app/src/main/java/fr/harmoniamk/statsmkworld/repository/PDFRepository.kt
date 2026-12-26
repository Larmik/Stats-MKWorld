package fr.harmoniamk.statsmkworld.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

interface PDFRepositoryInterface {
    companion object {
        const val MIME_JPEG = "image/jpeg"
        const val MIME_PNG = "image/png"
    }

    fun write(pdfDocument: PdfDocument, fileName: String): Flow<Uri?>
    /** Enregistre une image déjà encodée (ex. PNG HLorenzi) dans Pictures ; `null` si l'écriture échoue. */
    suspend fun writeImage(bytes: ByteArray, fileName: String, mimeType: String): Uri?
    fun generatePdf(details: WarDetails, teamWin: TeamEntity?, teamLose: TeamEntity?, hostScores: List<PlayerScoreForTab>, opponentScores: List<PlayerScoreForTab>): PdfDocument
}


@Module
@InstallIn(SingletonComponent::class)
interface PDFRepositoryModule {
    @Singleton
    @Binds
    fun bind(impl: PDFRepository): PDFRepositoryInterface
}

class PDFRepository @Inject constructor(@ApplicationContext private val context: Context) : PDFRepositoryInterface {

    override fun write(pdfDocument: PdfDocument, fileName: String) = flow {
        try {
            saveToPictures(fileName, PDFRepositoryInterface.MIME_JPEG) { pdfToJpg(pdfDocument, it) }?.let { emit(it) }
        } catch (_: IOException) {
            emit(value = null)
        } finally {
            pdfDocument.close()
        }
    }.flowOn(context = Dispatchers.IO)

    override suspend fun writeImage(bytes: ByteArray, fileName: String, mimeType: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                saveToPictures(fileName, mimeType) { it.write(bytes) }
            } catch (_: IOException) {
                null
            }
        }

    /** MediaStore (API ≥ 29) ou fichier public + FileProvider ; `null` si MediaStore refuse l'insertion. */
    private fun saveToPictures(fileName: String, mimeType: String, writeContent: (OutputStream) -> Unit): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            }
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)?.takeIf { uri ->
                resolver.openOutputStream(uri)?.use(writeContent) != null
            }
        } else {
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            if (!picturesDir.exists()) picturesDir.mkdirs()
            val imageFile = File(picturesDir, fileName)
            FileOutputStream(imageFile).use(writeContent)
            FileProvider.getUriForFile(context, "${context.packageName}.provider", imageFile)
        }


    private fun setPdfData(pdfView: View, details: WarDetails, teamWin: TeamEntity?, teamLose: TeamEntity?, allScores: List<Pair<PlayerScoreForTab, String>>) {
        val playersWin: MutableList<Pair<PlayerScoreForTab, Int>> = mutableListOf()
        val playersLose: MutableList<Pair<PlayerScoreForTab, Int>> = mutableListOf()

        allScores.forEachIndexed { index, pair ->
            val rank = when (pair.first.score == allScores.getOrNull(index-1)?.first?.score) {
                true -> index
                else -> index + 1
            }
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
                    pdfView.findViewById<TextView>(rankId).text = context.getString(R.string.pdf_rank, rank)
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
        val pdfView: View = View.inflate(context, R.layout.tab_pdf, null)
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

    private fun pdfToJpg(pdfDocument: PdfDocument, outputStream: OutputStream) {
        val tempFile = File(context.cacheDir, "temp_doc.pdf")
        FileOutputStream(tempFile).use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        val fileDescriptor = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val pdfRenderer = PdfRenderer(fileDescriptor)
        val page = pdfRenderer.openPage(0)
        val bitmap = createBitmap(page.width, page.height)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
        page.close()
        pdfRenderer.close()
        fileDescriptor.close()
        tempFile.delete()
    }

    private fun scale(value: Int): Int {
        val targetDpi = context.resources.displayMetrics.densityDpi
        val referenceDpi = 440f
        return (value * targetDpi / referenceDpi).roundToInt()
    }

}