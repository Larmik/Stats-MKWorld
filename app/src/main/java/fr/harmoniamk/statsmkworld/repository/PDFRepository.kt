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
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.model.local.PlayerScoreForTab
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.repository.render.TabRendererInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

interface PDFRepositoryInterface {
    companion object {
        const val MIME_JPEG = "image/jpeg"
        const val MIME_PNG = "image/png"
    }

    suspend fun write(pdfDocument: PdfDocument, fileName: String): Uri?
    /** Enregistre une image déjà encodée (ex. PNG HLorenzi) pour le partage ; `null` si l'écriture échoue. */
    suspend fun writeImage(bytes: ByteArray, fileName: String, mimeType: String): Uri?
    suspend fun generatePdf(details: WarDetails, teamWin: TeamEntity?, teamLose: TeamEntity?, hostScores: List<PlayerScoreForTab>, opponentScores: List<PlayerScoreForTab>): PdfDocument
}


@Module
@InstallIn(SingletonComponent::class)
interface PDFRepositoryModule {
    @Singleton
    @Binds
    fun bind(impl: PDFRepository): PDFRepositoryInterface
}

class PDFRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tabRenderer: TabRendererInterface
) : PDFRepositoryInterface {

    // Gabarit non attaché à une fenêtre : inflation, mesure et dessin hors du thread UI.
    override suspend fun generatePdf(details: WarDetails, teamWin: TeamEntity?, teamLose: TeamEntity?, hostScores: List<PlayerScoreForTab>, opponentScores: List<PlayerScoreForTab>) =
        withContext(Dispatchers.Default) {
            tabRenderer.generatePdf(details, teamWin, teamLose, hostScores, opponentScores)
        }

    override suspend fun write(pdfDocument: PdfDocument, fileName: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                saveForSharing(fileName, PDFRepositoryInterface.MIME_JPEG) { pdfToJpg(pdfDocument, it) }
            } catch (_: IOException) {
                null
            } finally {
                pdfDocument.close()
            }
        }

    override suspend fun writeImage(bytes: ByteArray, fileName: String, mimeType: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                saveForSharing(fileName, mimeType) { it.write(bytes) }
            } catch (_: IOException) {
                null
            }
        }

    /** MediaStore (API ≥ 29) ou cache + FileProvider (aucune permission) ; `null` si MediaStore refuse l'insertion. */
    private fun saveForSharing(fileName: String, mimeType: String, writeContent: (OutputStream) -> Unit): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            }
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)?.let { uri ->
                var written = false
                try {
                    written = resolver.openOutputStream(uri)?.use(writeContent) != null
                } finally {
                    // Écriture en échec : pas d'entrée vide laissée dans la galerie.
                    if (!written) resolver.delete(uri, null, null)
                }
                uri.takeIf { written }
            }
        } else {
            val tabsDir = File(context.cacheDir, "tabs").apply { mkdirs() }
            // Seul le dernier partage reste en cache.
            tabsDir.listFiles()?.forEach { it.delete() }
            // MediaStore ajoute l'extension d'après le type MIME, pas un fichier.
            val imageFile = File(tabsDir, "$fileName.${mimeType.substringAfter('/')}")
            FileOutputStream(imageFile).use(writeContent)
            FileProvider.getUriForFile(context, "${context.packageName}.provider", imageFile)
        }


    private fun pdfToJpg(pdfDocument: PdfDocument, outputStream: OutputStream) {
        val tempFile = File(context.cacheDir, "temp_doc.pdf")
        val compressed = try {
            FileOutputStream(tempFile).use { pdfDocument.writeTo(it) }
            pdfDocument.close()
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { fileDescriptor ->
                PdfRenderer(fileDescriptor).use { pdfRenderer ->
                    pdfRenderer.openPage(0).use { page ->
                        val bitmap = createBitmap(page.width, page.height)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
                    }
                }
            }
        } finally {
            tempFile.delete()
        }
        // `compress` signale un échec par `false` : levé pour que l'entrée MediaStore soit supprimée.
        if (!compressed) throw IOException("Compression JPEG en échec")
    }

}
