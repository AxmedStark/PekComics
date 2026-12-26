package az.pekstudios.pekcomics.core.archive

import az.pekstudios.platform.common.PekResult
import java.io.Closeable

/** The pages of a comic as its file holds them, such as JPEGs in a zip. */
internal interface PagePack : Closeable {

    val pageCount: Int

    /** A bad page does not affect the others. */
    fun readPage(index: Int): PekResult<ByteArray>
}
