package az.pekstudios.pekcomics.core.data.comic

import android.content.ContentResolver
import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.core.net.toUri
import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.otherapps.askOtherApp
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The user's own files. Android gives them out through other apps, such as the file app. Or they are copies. */
internal class PhoneComicFiles @Inject constructor(
    @ApplicationContext private val context: Context,
    private val opener: ComicFileOpener,
    private val copies: ComicCopies,
) : ComicFiles {

    override fun open(id: ComicId): PekResult<ComicFile> =
        (copies.open(id) ?: fileOf(id))?.let(opener::open) ?: PekResult.Failure(DataError.File.Unavailable)

    override fun title(id: ComicId): String = copies.title(id) ?: context.contentResolver.titleOf(id.key.toUri())

    override fun version(id: ComicId): String? =
        // The name of a copy is the hash of what is in it, so it never changes.
        if (copies.title(id) != null) "copy" else context.contentResolver.versionOf(id.key.toUri())

    private fun fileOf(id: ComicId): ParcelFileDescriptor? = askOtherApp {
        val uri = id.key.toUri()
        // Any other kind of address could point to the app's own files.
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@askOtherApp null
        context.contentResolver.openFileDescriptor(uri, "r")
    }
}
