package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.PekResult

interface ComicRepository {

    /** Keeps the file open for its pages, until [close] was called as often as this. */
    suspend fun open(id: ComicId): PekResult<Comic>

    suspend fun close(id: ComicId)
}
