package az.pekstudios.pekcomics.core.archive

import android.content.Context
import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.rar.CbrFile
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.map
import az.pekstudios.platform.common.onFailure
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.Closeable
import java.io.FileInputStream
import javax.inject.Inject

class ComicFileOpener internal constructor(private val context: Context, private val limits: ArchiveLimits) {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context, ArchiveLimits())

    /** Takes over [file]: it is closed together with the comic, or right away when opening fails. */
    fun open(file: ParcelFileDescriptor): PekResult<ComicFile> =
        openPack(file).map { PictureComicFile(it, PictureDecoder(limits)) }

    internal fun openPack(file: ParcelFileDescriptor): PekResult<PagePack> = readingFile {
        if (file.isRar()) {
            CbrFile.open(context, file, limits)
        } else {
            CbzFile.open(ParcelFileDescriptor.AutoCloseInputStream(file).channel, limits)
        }
    }.onFailure { file.close() }

    /**
     * The name does not tell: many files that are called ".cbr" are zips.
     *
     * This stream does not own the file. One that does would close it as soon as Android cleans the stream up,
     * while the comic is still open.
     */
    private fun ParcelFileDescriptor.isRar(): Boolean {
        val channel = FileInputStream(fileDescriptor).channel
        return channel.size() >= START_OF_RAR.size &&
            channel.readFully(0, START_OF_RAR.size).array().contentEquals(START_OF_RAR)
    }

    private companion object {
        /** Both kinds of RAR start with it, the older and the newer one. */
        val START_OF_RAR = "Rar!\u001A\u0007".toByteArray()
    }
}

/** A comic whose pages are pictures already, so they only have to be decoded. */
private class PictureComicFile(private val pack: PagePack, private val decoder: PictureDecoder) :
    ComicFile,
    Closeable by pack {

    override val pageCount: Int = pack.pageCount

    override fun readPage(index: Int, width: Int): PekResult<Bitmap> =
        pack.readPage(index).flatMap { bytes -> readingFile { decoder.decode(bytes, width) } }
}
