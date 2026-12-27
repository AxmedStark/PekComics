package az.pekstudios.pekcomics.core.archive.rar

import android.content.Context
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.PagePack
import az.pekstudios.pekcomics.core.archive.process.PagesInProcess
import az.pekstudios.pekcomics.core.archive.process.readCount
import az.pekstudios.pekcomics.core.archive.readingFile
import az.pekstudios.platform.common.PekResult
import java.io.Closeable

/** A comic as a RAR of pictures. Another process unpacks it, see [RarService]. */
internal class CbrFile private constructor(private val pages: PagesInProcess, private val limits: ArchiveLimits) :
    PagePack,
    Closeable by pages {

    override val pageCount: Int = pages.count

    override fun readPage(index: Int): PekResult<ByteArray> = readingFile {
        pages.read(index, WHOLE_PAGE) { ByteArray(readCount(limits.pageBytes)).also(::readFully) }
    }

    companion object {
        /** The page comes as it is in the file, so nobody looks at the width. */
        private const val WHOLE_PAGE = 0

        fun open(context: Context, file: ParcelFileDescriptor, limits: ArchiveLimits): CbrFile =
            CbrFile(PagesInProcess.find(context, RarService::class.java, file, limits), limits)
    }
}
