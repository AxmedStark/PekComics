package az.pekstudios.pekcomics.core.data.comic

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.OpenableColumns
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.model.ComicId
import org.robolectric.Robolectric
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal fun phoneComicFiles(context: Context): PhoneComicFiles {
    val opener = ComicFileOpener(context)
    return PhoneComicFiles(context, opener, ComicCopies(context, opener))
}

/** Stands for the file app of the phone, which gives out the user's files. */
internal class TestFileApp : ContentProvider() {

    var fileName: String? = "Space Duck 01.cbz"

    /** Null for an app that doesn't tell it. */
    var lastModified: Long? = 1_000
    var crash: RuntimeException? = null

    /** Happens while another app asks for a file or its name. */
    var onQuestion: () -> Unit = {}
    private val files = mutableMapOf<String, File>()

    /** A comic with one picture for each of [pageWidths]. */
    fun addComic(name: String, vararg pageWidths: Int): ComicId {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            pageWidths.forEachIndexed { index, width ->
                // Without a fixed time the same comic would have other bytes two seconds later.
                zip.putNextEntry(ZipEntry("$index.png").apply { time = 0 })
                zip.write(pictureOf(width))
            }
        }
        return addFile(name, bytes.toByteArray())
    }

    fun addFile(name: String, bytes: ByteArray): ComicId {
        val cacheDir = ApplicationProvider.getApplicationContext<android.app.Application>().cacheDir
        files[name] = File.createTempFile("comic", ".cbz", cacheDir).apply { writeBytes(bytes) }
        return idOf(name)
    }

    fun removeFile(name: String) {
        files.remove(name)
    }

    fun idOf(name: String) = ComicId("content://$AUTHORITY/$name")

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        crash?.let { throw it }
        onQuestion()
        val file = files[uri.lastPathSegment] ?: throw FileNotFoundException()
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? {
        crash?.let { throw it }
        onQuestion()
        val name = fileName ?: return null
        return MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, Document.COLUMN_LAST_MODIFIED))
            .apply { addRow(arrayOf<Any?>(name, lastModified)) }
    }

    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0

    companion object {
        private const val AUTHORITY = "az.pekstudios.test.files"

        fun start(): TestFileApp = Robolectric.buildContentProvider(TestFileApp::class.java).create(AUTHORITY).get()

        private fun pictureOf(width: Int): ByteArray {
            val bytes = ByteArrayOutputStream()
            Bitmap.createBitmap(width, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, bytes)
            return bytes.toByteArray()
        }
    }
}
