package az.pekstudios.pekcomics.core.data.comic

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.model.ComicId
import org.robolectric.Robolectric
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Stands for the file app of the phone, which gives out the user's files. */
internal class TestFileApp : ContentProvider() {

    var fileName: String? = "Space Duck 01.cbz"
    var crash: RuntimeException? = null
    private val files = mutableMapOf<String, File>()

    /** A comic with one picture for each of [pageWidths]. */
    fun addComic(name: String, vararg pageWidths: Int): ComicId {
        val file = File.createTempFile(
            "comic",
            ".cbz",
            ApplicationProvider.getApplicationContext<android.app.Application>().cacheDir,
        )
        ZipOutputStream(file.outputStream()).use { zip ->
            pageWidths.forEachIndexed { index, width ->
                zip.putNextEntry(ZipEntry("$index.png"))
                zip.write(pictureOf(width))
            }
        }
        files[name] = file
        return idOf(name)
    }

    fun idOf(name: String) = ComicId("content://$AUTHORITY/$name")

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        crash?.let { throw it }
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
        val name = fileName ?: return null
        return MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf(name)) }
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
