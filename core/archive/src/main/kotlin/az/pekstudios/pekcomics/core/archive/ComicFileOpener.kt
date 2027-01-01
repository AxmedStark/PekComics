package az.pekstudios.pekcomics.core.archive

import android.content.Context
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.rar.CbrFile
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.map
import az.pekstudios.platform.common.onFailure
import az.pekstudios.platform.files.readFully
import az.pekstudios.platform.files.readingFile
import az.pekstudios.platform.pdf.PdfFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.Closeable
import java.io.FileInputStream
import javax.inject.Inject

class ComicFileOpener internal constructor(private val context: Context, private val limits: ArchiveLimits) {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context, ArchiveLimits())

    /** Takes over [file]: it is closed together with the comic, or right away when opening fails. */
    fun open(file: ParcelFileDescriptor): PekResult<ComicFile> = readingFile { file.startsWith(START_OF_PDF) }
        .flatMap { isPdf -> if (isPdf) openPdf(file) else openPictures(file) }
        .onFailure { file.close() }

    private fun openPdf(file: ParcelFileDescriptor): PekResult<ComicFile> =
        PdfFile.open(context, file).map(::PdfComicFile)

    private fun openPictures(file: ParcelFileDescriptor): PekResult<ComicFile> =
        readingFile { PictureComicFile(packOf(file), PictureDecoder(limits)) }

    internal fun openPack(file: ParcelFileDescriptor): PekResult<PagePack> =
        readingFile { packOf(file) }.onFailure { file.close() }

    private fun packOf(file: ParcelFileDescriptor): PagePack = if (file.startsWith(START_OF_RAR)) {
        CbrFile.open(context, file, limits)
    } else {
        CbzFile.open(ParcelFileDescriptor.AutoCloseInputStream(file).channel, limits)
    }

    /**
     * The name does not tell what a file is: many that are called ".cbr" are zips.
     *
     * This stream does not own the file. One that does would close it as soon as Android cleans the stream up,
     * while the comic is still open.
     */
    private fun ParcelFileDescriptor.startsWith(start: ByteArray): Boolean {
        val channel = FileInputStream(fileDescriptor).channel
        return channel.size() >= start.size && channel.readFully(0, start.size).array().contentEquals(start)
    }

    private companion object {
        /** Both kinds of RAR start with it, the older and the newer one. */
        val START_OF_RAR = "Rar!\u001A\u0007".toByteArray()
        val START_OF_PDF = "%PDF-".toByteArray()
    }
}

/** A comic as a PDF. Its pages have to be drawn. */
private class PdfComicFile(private val pdf: PdfFile) :
    ComicFile,
    Closeable by pdf {

    override val pageCount: Int = pdf.pageCount

    override fun readPage(index: Int, width: Int): PekResult<Bitmap> = pdf.readPage(index, width)
}

/** A comic whose pages are pictures already, so they only have to be decoded. */
private class PictureComicFile(private val pack: PagePack, private val decoder: PictureDecoder) :
    ComicFile,
    Closeable by pack {

    override val pageCount: Int = pack.pageCount

    override fun readPage(index: Int, width: Int): PekResult<Bitmap> =
        pack.readPage(index).flatMap { bytes -> readingFile { decoder.decode(bytes, width) } }
}
