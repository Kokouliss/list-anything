package com.kokouliss.listanything.core.data.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.net.toUri
import androidx.core.content.edit
import com.googlecode.tesseract.android.TessBaseAPI
import com.kokouliss.listanything.core.data.di.IoDispatcher
import com.kokouliss.listanything.core.data.firebase.fitWithin
import com.kokouliss.listanything.core.domain.repository.ReceiptReader
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Reads receipts with Tesseract, on the phone, in Greek and English. Google's ML Kit reads no Greek,
 * so it is not used. The language files ship inside the app and are copied out once, because
 * Tesseract opens them by path.
 */
internal class TesseractReceiptReader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ReceiptReader {

    // One reading at a time: each holds the picture and both languages in memory.
    private val busy = Mutex()

    private val corrections by lazy { context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE) }

    override suspend fun read(photoUri: String): String = busy.withLock {
        withContext(io) {
            val dataPath = installLanguages()
            val picture = decode(photoUri.toUri())
            val tesseract = TessBaseAPI()
            try {
                check(tesseract.init(dataPath.absolutePath, LANGUAGES)) { "Tesseract could not load $LANGUAGES" }
                // One column of lines keeps each price on the line of its name; the automatic layout splits them off.
                tesseract.pageSegMode = TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK
                tesseract.setImage(picture)
                tesseract.getUTF8Text().orEmpty()
            } finally {
                tesseract.recycle()
                picture.recycle()
            }
        }
    }

    override fun corrections(): Map<String, String> =
        corrections.all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap()

    // shortcut: pairs are kept for good, a few dozen bytes each. Drop the oldest if a phone ever holds thousands.
    override fun remember(corrections: Map<String, String>) {
        this.corrections.edit { corrections.forEach { (key, item) -> putString(key, item) } }
    }

    /** The folder that holds `tessdata/`, with the language files in it. */
    private fun installLanguages(): File {
        val tessdata = File(context.noBackupFilesDir, "ocr/tessdata").apply { mkdirs() }
        LANGUAGES.split('+').forEach { language ->
            val file = File(tessdata, "$language.traineddata")
            if (!file.exists()) {
                // Through a second file, so a copy cut short by the app closing is never taken for a whole one.
                val part = File(tessdata, "$language.part")
                context.assets.open("tessdata/$language.traineddata").use { input -> part.outputStream().use { input.copyTo(it) } }
                check(part.renameTo(file)) { "Could not install $language" }
            }
        }
        return tessdata.parentFile!!
    }

    private fun decode(uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        // ImageDecoder turns the photo upright from its camera rotation.
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val (width, height) = fitWithin(info.size.width, info.size.height, MAX_PX)
            decoder.setTargetSize(width, height)
        }
        // Tesseract takes 8-bit colour only; a wide-gamut photo decodes to something else.
        return if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, false).also { bitmap.recycle() }
    }

    private companion object {
        // shortcut: the files are copied only when missing. Give new ones another folder name if they are ever replaced.
        const val LANGUAGES = "ell+eng"

        // Enough for small receipt print on a phone photo, without spending seconds on pixels.
        const val MAX_PX = 2400
        const val PREFERENCES = "receipt_corrections"
    }
}
