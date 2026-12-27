package az.pekstudios.pekcomics.core.archive.pdf

import android.content.Context
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.archive.process.PagesInProcess
import az.pekstudios.pekcomics.core.archive.readingFile
import az.pekstudios.platform.common.PekResult
import java.io.Closeable

/** A comic as a PDF. Another process draws its pages, see [PdfService]. */
internal class PdfFile private constructor(private val pages: PagesInProcess, private val limits: ArchiveLimits) :
    ComicFile,
    Closeable by pages {

    override val pageCount: Int = pages.count

    override fun readPage(index: Int, width: Int): PekResult<Bitmap> = readingFile {
        pages.read(index, width) { readPicture(limits) }
    }

    companion object {
        fun open(context: Context, file: ParcelFileDescriptor, limits: ArchiveLimits): PdfFile =
            PdfFile(PagesInProcess.find(context, PdfService::class.java, file, limits), limits)
    }
}
