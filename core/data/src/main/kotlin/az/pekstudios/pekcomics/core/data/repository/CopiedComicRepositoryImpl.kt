package az.pekstudios.pekcomics.core.data.repository

import az.pekstudios.pekcomics.core.data.comic.ComicCopies
import az.pekstudios.pekcomics.core.data.comic.SavedCovers
import az.pekstudios.pekcomics.core.domain.repository.CopiedComicRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class CopiedComicRepositoryImpl @Inject constructor(
    private val copies: ComicCopies,
    private val covers: SavedCovers,
) : CopiedComicRepository {

    override val all: Flow<List<LibraryComic>> = copies.changes.map { copies.all() }.flowOn(Dispatchers.IO)

    override suspend fun add(address: String): PekResult<ComicId> = withContext(Dispatchers.IO) {
        copies.add(address, isWanted = { isActive })
    }

    override suspend fun remove(id: ComicId) = withContext(Dispatchers.IO) {
        copies.remove(id)
        covers.remove(id)
    }
}
