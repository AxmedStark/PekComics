package az.pekstudios.pekcomics.core.archive

import az.pekstudios.platform.common.PekResult
import java.io.Closeable

/**
 * An open comic. Its pages are read one by one from where the file is, nothing is copied.
 * Several pages can be read at the same time. Reading blocks, so call it off the main thread.
 */
interface ComicFile : Closeable {

    val pageCount: Int

    /** The picture as it is stored in the file, such as a JPEG. A bad page does not affect the others. */
    fun readPage(index: Int): PekResult<ByteArray>
}
