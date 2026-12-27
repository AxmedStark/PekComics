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
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val COMIC = "comic"
private const val TITLE = "title"
private const val MAX_TITLE = 200

/** A copy that is being made or deleted. */
private const val UNFINISHED = "new-"

/** What comes after the colon becomes a path, so it can only be a hash. */
private val COPY_ID = Regex("copy:([0-9a-f]{64})")

internal data class CopyLimits(
    val bytes: Long = 4L * 1024 * 1024 * 1024,
    /** The phone needs some space too. */
    val keepFree: Long = 500L * 1024 * 1024,
)

/**
 * The app's own copies of comics that were opened one by one. Its functions block, so call them off the main thread.
 *
 * Every copy is a folder with the file and its title. It gets its real name, the hash of the file,
 * only when both are there: so a copy is there as a whole or not at all, and the same file only once.
 */
@Singleton
internal class ComicCopies(
    private val context: Context,
    private val opener: ComicFileOpener,
    private val limits: CopyLimits,
) {

    @Inject
    constructor(@ApplicationContext context: Context, opener: ComicFileOpener) : this(context, opener, CopyLimits())

    private val folder: File by lazy {
        File(context.filesDir, "copies").apply {
            mkdirs()
            // Android ended the app in the middle of it.
            listFiles { file -> file.name.startsWith(UNFINISHED) }?.forEach { it.deleteRecursively() }
        }
    }

    /** The newest first. */
    fun all(): List<LibraryComic> = folder.listFiles { file -> !file.name.startsWith(UNFINISHED) }.orEmpty()
        .sortedByDescending { it.lastModified() }
        .map { ComicId("copy:${it.name}") }
        .mapNotNull { id -> title(id)?.let { LibraryComic(id, it) } }

    /** Null when there is no such copy. */
    fun title(id: ComicId): String? = read(id) { File(it, TITLE).readText() }

    /** Null when there is no such copy. */
    fun open(id: ComicId): ParcelFileDescriptor? = read(id) { open(File(it, COMIC)) }

    /** Stops when it is not [isWanted] any more. */
    fun add(address: String, isWanted: () -> Boolean): PekResult<ComicId> {
        val uri = address.toUri()
        val new = unfinished().apply { mkdirs() }
        val limit = minOf(limits.bytes, folder.usableSpace - limits.keepFree)
        return try {
            val comic = File(new, COMIC)
            context.contentResolver.copyFile(uri, comic, limit, isWanted)
                .flatMap { hash -> opener.open(open(comic)).onSuccess { it.close() }.map { hash } }
                .map { hash ->
                    File(new, TITLE).writeText(context.contentResolver.titleOf(uri).take(MAX_TITLE))
                    keep(new, hash)
                }
        } catch (e: IOException) {
            logProblem(e)
            PekResult.Failure(DataError.File.Unavailable)
        } finally {
            new.deleteRecursively()
        }
    }

    fun remove(id: ComicId) {
        folderOf(id)?.let(::discard)
    }

    private fun keep(new: File, hash: String): ComicId {
        val copy = File(folder, hash)
        discard(copy)
        new.renameTo(copy)
        return ComicId("copy:$hash")
    }

    /** Out of the list at once, so nobody sees half a copy. */
    private fun discard(copy: File) {
        val old = unfinished()
        if (copy.renameTo(old)) old.deleteRecursively()
    }

    private fun unfinished() = File(folder, "$UNFINISHED${UUID.randomUUID()}")

    private fun folderOf(id: ComicId): File? = COPY_ID.matchEntire(id.key)?.let { File(folder, it.groupValues[1]) }

    /** The copy can be removed at the same time. */
    private fun <T> read(id: ComicId, block: (File) -> T): T? = try {
        folderOf(id)?.let(block)
    } catch (e: IOException) {
        logProblem(e)
        null
    }
}

private fun open(file: File) = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)

/** Only the kind of the problem, as for other apps. */
private fun logProblem(e: IOException) = Timber.w("A copy can't be read or written: %s", e.javaClass.simpleName)
