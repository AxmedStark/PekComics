package az.pekstudios.pekcomics.core.archive

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import java.io.DataInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

/** A comic as a zip of pictures. */
internal class CbzFile private constructor(
    private val channel: FileChannel,
    private val pages: List<ZipItem>,
    private val limits: ArchiveLimits,
) : ComicFile {

    override val pageCount: Int = pages.size

    override fun readPage(index: Int): PekResult<ByteArray> = readingFile {
        val page = pages[index]
        if (page.size > limits.pageBytes) throw FileProblem(DataError.File.TooLarge)

        when (page.method) {
            STORED -> readStored(page)
            DEFLATED -> readDeflated(page)
            else -> throw FileProblem(DataError.File.Unsupported)
        }
    }

    override fun close() = channel.close()

    private fun readStored(page: ZipItem): ByteArray {
        if (page.packedSize != page.size) throw FileProblem(DataError.File.Damaged)
        return channel.readFully(channel.contentPosition(page), page.size.toInt()).array()
    }

    private fun readDeflated(page: ZipItem): ByteArray {
        val packed = ChannelSlice(channel, channel.contentPosition(page), page.packedSize)
        val inflater = Inflater(true)
        try {
            val unpacked = DataInputStream(InflaterInputStream(packed, inflater, BUFFER_BYTES))
            val bytes = ByteArray(page.size.toInt())
            unpacked.readFully(bytes)
            // More than the file promised. It may go on for gigabytes.
            if (unpacked.read() != -1) throw FileProblem(DataError.File.Damaged)
            return bytes
        } finally {
            inflater.end()
        }
    }

    companion object {
        private const val STORED = 0
        private const val DEFLATED = 8
        private const val BUFFER_BYTES = 64 * 1024

        fun open(channel: FileChannel, limits: ArchiveLimits): CbzFile {
            val pages = channel.readZipList()
                .filter { isPage(it.name) }
                .sortedWith(compareBy(NaturalOrder) { it.name })

            val problem = when {
                pages.isEmpty() -> DataError.File.Empty
                pages.any { it.isLocked } -> DataError.File.Protected
                pages.size > limits.pages -> DataError.File.TooLarge
                pages.sumOf { it.size } > limits.totalBytes -> DataError.File.TooLarge
                else -> null
            }
            if (problem != null) throw FileProblem(problem)
            return CbzFile(channel, pages, limits)
        }
    }
}

/** The bytes of one page, read from the comic without moving the position that other threads use. */
private class ChannelSlice(private val channel: FileChannel, private var position: Long, size: Long) : InputStream() {

    private val end = position + size

    override fun read(): Int {
        val one = ByteArray(1)
        return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 0xFF
    }

    override fun read(target: ByteArray, offset: Int, length: Int): Int {
        val wanted = minOf(length.toLong(), end - position).toInt()
        val count = if (wanted > 0) channel.read(ByteBuffer.wrap(target, offset, wanted), position) else -1
        if (count > 0) position += count
        return count
    }
}
