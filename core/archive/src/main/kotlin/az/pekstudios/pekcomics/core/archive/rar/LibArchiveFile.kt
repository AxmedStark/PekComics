package az.pekstudios.pekcomics.core.archive.rar

import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import az.pekstudios.pekcomics.core.archive.FileProblem
import az.pekstudios.platform.common.DataError
import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import me.zhanghai.android.libarchive.ArchiveException
import java.io.IOException
import java.nio.ByteBuffer

/**
 * A RAR file, read by libarchive. Use it only inside [RarService].
 *
 * It cannot read comics from the older kind of RAR (before 2013) that have all pages packed as one block.
 */
internal class LibArchiveFile(file: ParcelFileDescriptor) : RarArchive {

    private val archive = Archive.readNew()
    private var position = -1
    private var size = 0L

    init {
        try {
            reading {
                Archive.setCharset(archive, Charsets.UTF_8.name().toByteArray())
                // Only these two. Every other kind of file would be more code that can be attacked.
                Archive.readSupportFormatRar(archive)
                Archive.readSupportFormatRar5(archive)
                // Everyone who has the file open shares one place in it, and it is still at the last page.
                Os.lseek(file.fileDescriptor, 0, OsConstants.SEEK_SET)
                Archive.readOpenFd(archive, file.fd, BLOCK_BYTES)
            }
        } catch (e: IOException) {
            close()
            throw e
        }
    }

    override fun next(): RarItem? = reading {
        var entry = nextEntry()
        // Folders and links are not files, whatever their names say.
        while (entry != END && ArchiveEntry.filetype(entry) != ArchiveEntry.AE_IFREG) entry = nextEntry()
        if (entry == END) return@reading null

        size = ArchiveEntry.size(entry)
        // Letters such as "ə" come only as bytes from the older kind of RAR, and only as text from the newer one.
        val name = ArchiveEntry.pathname(entry)?.decodeToString() ?: ArchiveEntry.pathnameUtf8(entry).orEmpty()
        RarItem(position, name, ArchiveEntry.isEncrypted(entry), size)
    }

    private fun nextEntry(): Long {
        position++
        return Archive.readNextHeader(archive)
    }

    override fun read(): ByteArray = reading {
        if (size < 0) throw FileProblem(DataError.File.Damaged)
        val content = ByteBuffer.allocate(size.toInt())
        Archive.readData(archive, content)
        if (content.hasRemaining()) throw FileProblem(DataError.File.Damaged)
        content.array()
    }

    override fun close() = Archive.free(archive)

    private inline fun <T> reading(block: () -> T): T = try {
        block()
    } catch (e: ArchiveException) {
        throw FileProblem(problemOf(e))
    } catch (e: ErrnoException) {
        throw IOException(e)
    }

    private fun problemOf(e: ArchiveException): DataError.File = when {
        Archive.readHasEncryptedEntries(archive) > 0 -> DataError.File.Protected

        // The library has no code for it, only sentences such as "RAR solid archive support unavailable".
        "support" in e.message.orEmpty() -> DataError.File.Unsupported

        else -> DataError.File.Damaged
    }

    private companion object {
        const val END = 0L
        const val BLOCK_BYTES = 64L * 1024
    }
}
