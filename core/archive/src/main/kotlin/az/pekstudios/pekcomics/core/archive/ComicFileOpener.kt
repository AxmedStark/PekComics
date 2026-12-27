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
import java.nio.channels.FileChannel
import javax.inject.Inject

class ComicFileOpener internal constructor(private val context: Context, private val limits: ArchiveLimits) {

    @Inject
    constructor(@ApplicationContext context: Context) : this(context, ArchiveLimits())

    /** Takes over [file]: it is closed together with the comic, or right away when opening fails. */
    fun open(file: ParcelFileDescriptor): PekResult<ComicFile> =
        openPack(file).map { PictureComicFile(it, PictureDecoder(limits)) }

    internal fun openPack(file: ParcelFileDescriptor): PekResult<PagePack> {
        // Closing the channel closes the file.
        val channel = ParcelFileDescriptor.AutoCloseInputStream(file).channel
        return readingFile {
            if (channel.isRar()) CbrFile.open(context, file, limits) else CbzFile.open(channel, limits)
        }.onFailure { channel.close() }
    }

    /** The name does not tell: many files that are called ".cbr" are zips. */
    private fun FileChannel.isRar(): Boolean =
        size() >= START_OF_RAR.size && readFully(0, START_OF_RAR.size).array().contentEquals(START_OF_RAR)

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
