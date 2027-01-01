package az.pekstudios.pekcomics.core.data.comic

import az.pekstudios.pekcomics.core.model.ComicId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.util.UUID

/** A copy that is being made or deleted. */
private const val UNFINISHED = "new-"

/** What comes after the colon becomes a path, so it can only be a hash. */
private val COPY_ID = Regex("copy:([0-9a-f]{64})")

/**
 * Every copy is a folder in here. It gets its real name, the hash of the comic, only when everything is in it:
 * so a copy is there as a whole or not at all, and the same file only once.
 */
internal class CopyFolder(private val filesDir: File) {

    private val root: File by lazy {
        File(filesDir, "copies").apply {
            mkdirs()
            // Android ended the app in the middle of it.
            listFiles { file -> file.name.startsWith(UNFINISHED) }?.forEach { it.deleteRecursively() }
        }
    }

    private val _changes = MutableStateFlow(0)

    /** Another number after every new or removed copy. */
    val changes: StateFlow<Int> = _changes.asStateFlow()

    val usableSpace: Long get() = root.usableSpace

    /** The newest first. */
    fun ids(): List<ComicId> = root.listFiles { file -> !file.name.startsWith(UNFINISHED) }.orEmpty()
        .sortedByDescending { it.lastModified() }
        .map { ComicId("copy:${it.name}") }

    /** Null when there is no such copy. It can also be removed at the same time. */
    fun <T> read(id: ComicId, block: (File) -> T?): T? = try {
        folderOf(id)?.let(block)
    } catch (e: IOException) {
        logCopyProblem(e)
        null
    }

    /** A place to write a copy. It is not in the list before [keep]. */
    fun unfinished() = File(root, "$UNFINISHED${UUID.randomUUID()}")

    fun keep(new: File, hash: String): ComicId {
        val copy = File(root, hash)
        discard(copy)
        new.renameTo(copy)
        _changes.update { it + 1 }
        return ComicId("copy:$hash")
    }

    fun remove(id: ComicId) {
        folderOf(id)?.let(::discard)
        _changes.update { it + 1 }
    }

    /** Out of the list at once, so nobody sees half a copy. */
    private fun discard(copy: File) {
        val old = unfinished()
        if (copy.renameTo(old)) old.deleteRecursively()
    }

    private fun folderOf(id: ComicId): File? = COPY_ID.matchEntire(id.key)?.let { File(root, it.groupValues[1]) }
}

/** Only the kind of the problem, as for other apps. */
internal fun logCopyProblem(e: IOException) =
    Timber.w("A file of the app can't be read or written: %s", e.javaClass.simpleName)
