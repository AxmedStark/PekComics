package az.pekstudios.pekcomics.core.data.comic

import java.io.Closeable
import java.io.File
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Enough for the names, so that they are in the same order as the pages. */
private const val DIGITS = 5

/** Makes a CBZ file out of single pages. The same pages always make the same file. */
internal class ComicWriter(comic: File, private var left: Long) : Closeable {

    private val hash = MessageDigest.getInstance("SHA-256")

    // Pictures don't get smaller.
    private val zip = ZipOutputStream(DigestOutputStream(comic.outputStream().buffered(), hash))
        .apply { setLevel(Deflater.NO_COMPRESSION) }
    private var count = 0

    /** False when there is no space left for it. */
    fun addPage(page: ByteArray): Boolean {
        left -= page.size
        if (left < 0) return false
        // Android looks into a picture for its kind, so the ending can be the same for all.
        zip.putNextEntry(ZipEntry("${(++count).toString().padStart(DIGITS, '0')}.jpg").apply { time = 0 })
        zip.write(page)
        zip.closeEntry()
        return true
    }

    /** Gives back the hash of the whole file. */
    fun finish(): String {
        zip.close()
        return hash.digest().toHexString()
    }

    override fun close() = zip.close()
}
