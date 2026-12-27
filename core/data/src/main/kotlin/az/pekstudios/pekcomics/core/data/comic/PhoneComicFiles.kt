package az.pekstudios.pekcomics.core.data.comic

import android.content.ContentResolver
import android.content.Context
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.net.toUri
import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.IOException
import java.nio.channels.FileChannel
import javax.inject.Inject

private val COMIC_ENDING = Regex("(?<=.)\\.(cbz|cbr|zip|rar|pdf)$", RegexOption.IGNORE_CASE)

/** The user's own files. Android gives them out through other apps, such as the file app. */
internal class PhoneComicFiles @Inject constructor(
    @ApplicationContext private val context: Context,
    private val opener: ComicFileOpener,
) : ComicFiles {

    override fun open(id: ComicId): PekResult<ComicFile> =
        channelOf(id)?.let(opener::open) ?: PekResult.Failure(DataError.File.Unavailable)

    override fun title(id: ComicId): String {
        val name = askOtherApp { fileName(id) } ?: id.key.toUri().lastPathSegment.orEmpty()
        return name.replace(COMIC_ENDING, "")
    }

    /** Closing the channel closes the file. */
    private fun channelOf(id: ComicId): FileChannel? = askOtherApp {
        val uri = id.key.toUri()
        // Any other kind of address could point to the app's own files.
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@askOtherApp null
        context.contentResolver.openFileDescriptor(uri, "r")
            ?.let { ParcelFileDescriptor.AutoCloseInputStream(it).channel }
    }

    private fun fileName(id: ComicId): String? =
        context.contentResolver.query(id.key.toUri(), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }

    /** The code that answers belongs to another app, so any exception can come out of it. */
    @Suppress("TooGenericExceptionCaught")
    private fun <T> askOtherApp(question: () -> T?): T? = try {
        question()
    } catch (e: IOException) {
        logProblem(e)
    } catch (e: RuntimeException) {
        logProblem(e)
    }

    /** Only the kind of the problem: its message can hold the name of the user's file. */
    private fun logProblem(e: Exception): Nothing? {
        Timber.w("A comic could not be read: %s", e.javaClass.simpleName)
        return null
    }
}
