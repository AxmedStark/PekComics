package az.pekstudios.pekcomics.core.archive

import android.graphics.Bitmap
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.map
import az.pekstudios.platform.common.onFailure
import java.io.Closeable
import java.nio.channels.FileChannel
import javax.inject.Inject

class ComicFileOpener internal constructor(private val limits: ArchiveLimits) {

    @Inject
    constructor() : this(ArchiveLimits())

    /** Takes over [channel]: it is closed together with the comic, or right away when opening fails. */
    fun open(channel: FileChannel): PekResult<ComicFile> =
        openPack(channel).map { PictureComicFile(it, PictureDecoder(limits)) }

    internal fun openPack(channel: FileChannel): PekResult<PagePack> = readingFile { CbzFile.open(channel, limits) }
        .onFailure { channel.close() }
}

/** A comic whose pages are pictures already, so they only have to be decoded. */
private class PictureComicFile(private val pack: PagePack, private val decoder: PictureDecoder) :
    ComicFile,
    Closeable by pack {

    override val pageCount: Int = pack.pageCount

    override fun readPage(index: Int, width: Int): PekResult<Bitmap> =
        pack.readPage(index).flatMap { bytes -> readingFile { decoder.decode(bytes, width) } }
}
