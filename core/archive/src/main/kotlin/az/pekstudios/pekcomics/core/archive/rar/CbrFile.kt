package az.pekstudios.pekcomics.core.archive.rar

import android.content.Context
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.FileProblem
import az.pekstudios.pekcomics.core.archive.PagePack
import az.pekstudios.pekcomics.core.archive.readingFile
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import java.io.DataInputStream
import java.io.IOException

/** A comic as a RAR of pictures. Another process unpacks it, see [RarService]. */
internal class CbrFile private constructor(
    private val file: ParcelFileDescriptor,
    private val process: RarProcess,
    private val positions: IntArray,
    private val limits: ArchiveLimits,
) : PagePack {

    override val pageCount: Int = positions.size

    override fun readPage(index: Int): PekResult<ByteArray> = readingFile {
        process.ask({ answer -> file.dup().use { readPage(it, positions[index], answer) } }) {
            ByteArray(readCount(limits.pageBytes)).also(::readFully)
        }
    }

    override fun close() {
        process.close()
        file.close()
    }

    companion object {
        fun open(context: Context, file: ParcelFileDescriptor, limits: ArchiveLimits): CbrFile {
            val process = RarProcess(context)
            try {
                val positions = process.ask({ answer -> file.dup().use { findPages(it, answer) } }) {
                    IntArray(readCount(limits.pages)) { readInt() }
                }
                if (positions.isEmpty()) throw FileProblem(DataError.File.Damaged)
                return CbrFile(file, process, positions, limits)
            } catch (e: IOException) {
                process.close()
                throw e
            }
        }
    }
}

/** A harmful file could have taken over the process that writes this, so it is checked here once more. */
private fun DataInputStream.readCount(max: Number): Int {
    val count = readInt()
    if (count < 0) throw FileProblem(errorOf(count))
    if (count > max.toLong()) throw FileProblem(DataError.File.TooLarge)
    return count
}
