package az.pekstudios.pekcomics.core.data.comic

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.core.net.toUri
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.map
import az.pekstudios.platform.common.onSuccess
import az.pekstudios.platform.otherapps.copyFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private const val COMIC = "comic"
private const val TITLE = "title"

/** Only in a copy that the app downloaded itself. */
private const val SOURCE = "source"
private const val MAX_TITLE = 200

internal data class CopyLimits(
    val bytes: Long = 4L * 1024 * 1024 * 1024,
    /** The phone needs some space too. */
    val keepFree: Long = 500L * 1024 * 1024,
)

/**
 * The app's own copies of comics: those that were opened one by one, and downloaded ones.
 * Its functions block, so call them off the main thread.
 */
@Singleton
internal class ComicCopies(
    private val context: Context,
    private val opener: ComicFileOpener,
    private val limits: CopyLimits,
) {

    @Inject
    constructor(@ApplicationContext context: Context, opener: ComicFileOpener) : this(context, opener, CopyLimits())

    private val folder = CopyFolder(context.filesDir)

    /** Another number after every new or removed copy. */
    val changes: StateFlow<Int> get() = folder.changes

    /** The newest first. */
    fun all(): List<LibraryComic> = folder.ids().mapNotNull { id -> title(id)?.let { LibraryComic(id, it) } }

    /** Where the downloaded comics came from, with their ids. */
    fun sources(): Map<String, ComicId> = folder.ids().mapNotNull { id -> source(id)?.let { it to id } }.toMap()

    /** Null when there is no such copy. */
    fun title(id: ComicId): String? = folder.read(id) { File(it, TITLE).readText() }

    /** Null when there is no such copy. */
    fun open(id: ComicId): ParcelFileDescriptor? = folder.read(id) { open(File(it, COMIC)) }

    /** Stops when it is not [isWanted] any more. */
    suspend fun add(address: String, isWanted: () -> Boolean): PekResult<ComicId> {
        val uri = address.toUri()
        return add(title = { context.contentResolver.titleOf(uri) }, source = null) { comic, limit ->
            context.contentResolver.copyFile(uri, comic, limit, isWanted)
        }
    }

    /** For a comic that is not a file yet. [write] may use as many bytes as it is told, and gives back the hash. */
    suspend fun add(
        title: String,
        source: String,
        write: suspend (comic: File, limit: Long) -> PekResult<String>,
    ): PekResult<ComicId> = add({ title }, source, write)

    fun remove(id: ComicId) = folder.remove(id)

    private suspend fun add(
        title: () -> String,
        source: String?,
        write: suspend (File, Long) -> PekResult<String>,
    ): PekResult<ComicId> {
        val new = folder.unfinished().apply { mkdirs() }
        val limit = minOf(limits.bytes, folder.usableSpace - limits.keepFree)
        return try {
            val comic = File(new, COMIC)
            write(comic, limit)
                .flatMap { hash -> opener.open(open(comic)).onSuccess { it.close() }.map { hash } }
                .map { hash ->
                    File(new, TITLE).writeText(title().take(MAX_TITLE))
                    if (source != null) File(new, SOURCE).writeText(source)
                    folder.keep(new, hash)
                }
        } catch (e: IOException) {
            logCopyProblem(e)
            PekResult.Failure(DataError.File.Unavailable)
        } finally {
            new.deleteRecursively()
        }
    }

    private fun source(id: ComicId): String? =
        folder.read(id) { copy -> File(copy, SOURCE).takeIf { it.exists() }?.readText() }
}

private fun open(file: File) = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
