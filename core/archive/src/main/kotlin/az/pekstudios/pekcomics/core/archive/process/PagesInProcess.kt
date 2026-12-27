package az.pekstudios.pekcomics.core.archive.process

import android.app.Service
import android.content.Context
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.FileProblem
import az.pekstudios.platform.common.DataError
import java.io.Closeable
import java.io.DataInputStream
import java.io.IOException

/** The pages of a comic that another process reads. They come one after the other. */
internal class PagesInProcess private constructor(
    private val file: ParcelFileDescriptor,
    private val process: PageProcess,
    private val positions: IntArray,
) : Closeable {

    val count: Int = positions.size

    fun <T> read(index: Int, width: Int, readAnswer: DataInputStream.() -> T): T =
        process.ask({ answer -> file.dup().use { readPage(it, positions[index], width, answer) } }, readAnswer)

    override fun close() {
        process.close()
        file.close()
    }

    companion object {
        fun find(
            context: Context,
            service: Class<out Service>,
            file: ParcelFileDescriptor,
            limits: ArchiveLimits,
        ): PagesInProcess {
            val process = PageProcess(context, service)
            try {
                val positions = process.ask({ answer -> file.dup().use { findPages(it, answer) } }) {
                    IntArray(readCount(limits.pages)) { readInt() }
                }
                if (positions.isEmpty()) throw FileProblem(DataError.File.Damaged)
                return PagesInProcess(file, process, positions)
            } catch (e: IOException) {
                process.close()
                throw e
            }
        }
    }
}

/** A harmful file could have taken over the process that writes this, so it is checked here once more. */
internal fun DataInputStream.readCount(max: Number): Int {
    val count = readInt()
    if (count < 0) throw FileProblem(errorOf(count))
    if (count > max.toLong()) throw FileProblem(DataError.File.TooLarge)
    return count
}
