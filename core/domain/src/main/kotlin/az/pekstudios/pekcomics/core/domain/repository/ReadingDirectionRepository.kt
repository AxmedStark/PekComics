package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingDirection

/** In which direction the user reads each comic. A problem here never stops the reading. */
interface ReadingDirectionRepository {

    /** From left to right, until the user chooses something else. */
    suspend fun direction(id: ComicId): ReadingDirection

    suspend fun save(id: ComicId, direction: ReadingDirection)
}
