package az.pekstudios.pekcomics.core.data.comic

import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.PekResult

/** Where the comics are. Its functions block, so call them off the main thread. */
internal interface ComicFiles {
    fun open(id: ComicId): PekResult<ComicFile>
    fun title(id: ComicId): String

    /** Another text when the file has changed. Null when nobody knows. */
    fun version(id: ComicId): String?
}
