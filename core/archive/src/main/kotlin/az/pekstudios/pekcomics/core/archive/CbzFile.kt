package az.pekstudios.pekcomics.core.archive

import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.files.SafeZip
import az.pekstudios.platform.files.ZipItem
import az.pekstudios.platform.files.readingFile
import java.io.Closeable
import java.nio.channels.FileChannel

/** A comic as a zip of pictures. */
internal class CbzFile private constructor(
    private val zip: SafeZip,
    private val pages: List<ZipPage>,
    private val limits: ArchiveLimits,
) : PagePack,
    Closeable by zip {

    override val pageCount: Int = pages.size

    override fun readPage(index: Int): PekResult<ByteArray> = readingFile {
        zip.read(pages[index].item, limits.pageBytes)
    }

    companion object {
        fun open(channel: FileChannel, limits: ArchiveLimits): CbzFile {
            val zip = SafeZip.open(channel)
            return CbzFile(zip, zip.items.asSequence().map(::ZipPage).findPages(limits), limits)
        }
    }
}

private class ZipPage(val item: ZipItem) : PackedFile {
    override val name = item.name
    override val isLocked = item.isLocked
    override val size = item.size
}
