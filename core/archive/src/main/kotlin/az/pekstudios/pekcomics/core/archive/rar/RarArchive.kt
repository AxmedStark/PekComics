package az.pekstudios.pekcomics.core.archive.rar

import az.pekstudios.pekcomics.core.archive.PackedFile
import java.io.Closeable

/** A RAR file. It can only be read from its start to its end. */
internal interface RarArchive : Closeable {

    /** Goes to the next file in the archive. Null after the last one. */
    fun next(): RarItem?

    /** The content of the file that [next] went to. */
    fun read(): ByteArray
}

internal data class RarItem(
    /** Counts everything in the archive, also what is not a page. */
    val position: Int,
    override val name: String,
    override val isLocked: Boolean,
    override val size: Long,
) : PackedFile
