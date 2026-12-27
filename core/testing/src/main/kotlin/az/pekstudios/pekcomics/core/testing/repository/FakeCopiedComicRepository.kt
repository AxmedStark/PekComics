package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.CopiedComicRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeCopiedComicRepository : CopiedComicRepository {

    override val all = MutableStateFlow(emptyList<LibraryComic>())
    var failure: PekResult.Failure? = null

    override suspend fun add(address: String): PekResult<ComicId> = failure ?: run {
        val copy = LibraryComic(ComicId("copy of $address"), address)
        all.update { listOf(copy) + it }
        PekResult.Success(copy.id)
    }

    override suspend fun remove(id: ComicId) = all.update { copies -> copies.filter { it.id != id } }
}
