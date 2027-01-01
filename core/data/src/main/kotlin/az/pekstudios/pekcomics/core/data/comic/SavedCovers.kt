package az.pekstudios.pekcomics.core.data.comic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import az.pekstudios.pekcomics.core.model.ComicId
import coil.annotation.ExperimentalCoilApi
import coil.disk.DiskCache
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Enough for about a thousand covers. The oldest ones make room for new ones. */
private const val MAX_BYTES = 50L * 1024 * 1024
private const val QUALITY = 90

/** Nobody sees it when a cover is drawn this much larger than it is. */
private const val STRETCH = 1.1

/** [width] is what was asked for. The [picture] is narrower when the page is. */
internal class SavedCover(val picture: Bitmap, val width: Int)

/**
 * The small covers, so that not every start of the app has to unpack all comics again.
 * Its functions block, so call them off the main thread.
 */
@Singleton
@OptIn(ExperimentalCoilApi::class)
internal class SavedCovers @Inject constructor(@ApplicationContext context: Context) {

    /** It only keeps hashes of the ids, not the names of the user's files. */
    private val files by lazy {
        DiskCache.Builder().directory(File(context.cacheDir, "covers")).maxSizeBytes(MAX_BYTES).build()
    }

    /** Null when there is none for this [version] of the file that is wide enough. */
    fun read(id: ComicId, version: String, width: Int): SavedCover? = trying {
        files.openSnapshot(id.key)?.use { file ->
            val about = file.metadata.toFile().readText()
            val savedWidth = about.substringBefore('\n').toIntOrNull() ?: 0
            val isUsable = about.substringAfter('\n') == version && savedWidth * STRETCH >= width
            if (isUsable) BitmapFactory.decodeFile(file.data.toString())?.let { SavedCover(it, savedWidth) } else null
        }
    }

    fun save(id: ComicId, version: String, cover: SavedCover) {
        val file = trying { files.openEditor(id.key) } ?: return
        val isWritten = trying {
            file.metadata.toFile().writeText("${cover.width}\n$version")
            // Only a PNG can be transparent.
            val format = if (cover.picture.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            file.data.toFile().outputStream().use { cover.picture.compress(format, QUALITY, it) }
        }
        trying { if (isWritten == true) file.commit() else file.abort() }
    }

    fun remove(id: ComicId) {
        trying { files.remove(id.key) }
    }

    fun removeAll() {
        trying { files.clear() }
    }

    /** A cover can always be made again. So a full phone, for example, is no reason to show nothing. */
    private fun <T> trying(block: () -> T?): T? = try {
        block()
    } catch (e: IOException) {
        logCopyProblem(e)
        null
    }
}
