package az.pekstudios.pekcomics.core.archive.rar

import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.FileProblem
import az.pekstudios.pekcomics.core.archive.findPages
import az.pekstudios.pekcomics.core.archive.process.PageBinder
import az.pekstudios.platform.common.DataError
import java.io.DataOutputStream

/** Answers with the pages as they are in the RAR. */
internal class RarBinder(
    private val limits: ArchiveLimits,
    giveUp: () -> Unit,
    open: (ParcelFileDescriptor) -> RarArchive,
) : PageBinder<RarArchive>(giveUp, open) {

    override fun findPages(comic: RarArchive): List<Int> = comic.files().findPages(limits).map { it.position }

    override fun readPage(comic: RarArchive, position: Int, width: Int): DataOutputStream.() -> Unit {
        val page = comic.files().firstOrNull { it.position == position } ?: throw FileProblem(DataError.File.Damaged)
        if (page.size > limits.pageBytes) throw FileProblem(DataError.File.TooLarge)
        val content = comic.read()
        return {
            writeInt(content.size)
            write(content)
        }
    }

    private fun RarArchive.files(): Sequence<RarItem> = generateSequence { next() }
}
