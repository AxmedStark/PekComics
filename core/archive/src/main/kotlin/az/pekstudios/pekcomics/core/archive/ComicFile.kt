package az.pekstudios.pekcomics.core.archive

import android.graphics.Bitmap
import az.pekstudios.platform.common.PekResult
import java.io.Closeable

/**
 * An open comic. Its pages are read one by one from where the file is, nothing is copied.
 * Several pages can be read at the same time. Reading blocks, so call it off the main thread.
 */
interface ComicFile : Closeable {

    val pageCount: Int

    /**
     * [width] is how wide the picture is needed. It can come wider, but it is only narrower
     * when the page itself is, or when it would take too much memory.
     */
    fun readPage(index: Int, width: Int): PekResult<Bitmap>
}
