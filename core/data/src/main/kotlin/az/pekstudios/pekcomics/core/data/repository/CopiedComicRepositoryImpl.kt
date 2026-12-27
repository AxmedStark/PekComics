package az.pekstudios.pekcomics.core.data.repository

import az.pekstudios.pekcomics.core.data.comic.ComicCopies
import az.pekstudios.pekcomics.core.domain.repository.CopiedComicRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.onSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class CopiedComicRepositoryImpl @Inject constructor(private val copies: ComicCopies) : CopiedComicRepository {

    private val changes = MutableStateFlow(0)

    override val all: Flow<List<LibraryComic>> = changes.map { copies.all() }.flowOn(Dispatchers.IO)

    override suspend fun add(address: String): PekResult<ComicId> = withContext(Dispatchers.IO) {
        copies.add(address, isWanted = { isActive }).onSuccess { changed() }
    }

    override suspend fun remove(id: ComicId) = withContext(Dispatchers.IO) {
        copies.remove(id)
        changed()
    }

    private fun changed() = changes.update { it + 1 }
}
