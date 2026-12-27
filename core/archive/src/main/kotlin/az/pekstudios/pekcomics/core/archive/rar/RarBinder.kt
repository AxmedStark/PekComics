package az.pekstudios.pekcomics.core.archive.rar

import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.FileProblem
import az.pekstudios.pekcomics.core.archive.findPages
import az.pekstudios.pekcomics.core.archive.readingFile
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import java.io.DataOutputStream

/** Answers the app from inside the process that reads RAR files. */
internal class RarBinder(
    private val limits: ArchiveLimits,
    /** Ends the process, because the library cannot be stopped in any other way. */
    private val giveUp: () -> Unit,
    private val open: (ParcelFileDescriptor) -> RarArchive,
) : IRarService.Stub() {

    private val timer = Handler(Looper.getMainLooper())

    override fun findPages(rar: ParcelFileDescriptor, answer: ParcelFileDescriptor) = answer(
        rar,
        answer,
        read = { archive -> archive.files().findPages(limits).map { it.position } },
        write = { positions ->
            writeInt(positions.size)
            positions.forEach(::writeInt)
        },
    )

    override fun readPage(rar: ParcelFileDescriptor, position: Int, answer: ParcelFileDescriptor) = answer(
        rar,
        answer,
        read = { it.readPage(position) },
        write = { page ->
            writeInt(page.size)
            write(page)
        },
    )

    private fun RarArchive.readPage(position: Int): ByteArray {
        val page = files().firstOrNull { it.position == position } ?: throw FileProblem(DataError.File.Damaged)
        if (page.size > limits.pageBytes) throw FileProblem(DataError.File.TooLarge)
        return read()
    }

    private fun RarArchive.files(): Sequence<RarItem> = generateSequence { next() }

    private fun <T> answer(
        rar: ParcelFileDescriptor,
        answer: ParcelFileDescriptor,
        read: (RarArchive) -> T,
        write: DataOutputStream.(T) -> Unit,
    ) {
        // The app may have stopped listening, because nobody waits for this page any more. That is fine.
        readingFile {
            DataOutputStream(ParcelFileDescriptor.AutoCloseOutputStream(answer).buffered()).use { stream ->
                val result = inTime(stream) {
                    readingFile { rar.use { open(it).use(read) } }
                }
                when (result) {
                    is PekResult.Success -> stream.write(result.data)
                    is PekResult.Failure -> stream.writeInt(result.error.toAnswer())
                }
            }
        }
    }

    private fun <T> inTime(stream: DataOutputStream, block: () -> T): T {
        val end = Runnable {
            readingFile {
                stream.writeInt(DataError.File.TooLarge.toAnswer())
                stream.flush()
            }
            giveUp()
        }
        timer.postDelayed(end, MAX_MILLIS)
        return try {
            block()
        } finally {
            timer.removeCallbacks(end)
        }
    }

    private companion object {
        /** A page near the end of a large comic can take some seconds, when all pages are packed as one block. */
        const val MAX_MILLIS = 30_000L
    }
}
