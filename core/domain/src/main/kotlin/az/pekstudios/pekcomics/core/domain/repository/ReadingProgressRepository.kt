package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import kotlinx.coroutines.flow.Flow

/** How far each comic has been read. A problem here never stops the reading. */
interface ReadingProgressRepository {

    /** Every comic that was ever opened, and again after each change. */
    val all: Flow<Map<ComicId, ReadingProgress>>

    /** Counted from 0, so it is also the answer for a comic that was never opened. */
    suspend fun lastPage(id: ComicId): Int

    suspend fun save(id: ComicId, page: Int, pageCount: Int)
}
