package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.Flow

/** Comics that were opened one by one. They are copied, because the permission to read the file ends. */
interface CopiedComicRepository {

    /** The newest first. */
    val all: Flow<List<LibraryComic>>

    /** [address] comes from the other app. The same file is kept only once. */
    suspend fun add(address: String): PekResult<ComicId>

    /** Deletes only the copy. */
    suspend fun remove(id: ComicId)
}
