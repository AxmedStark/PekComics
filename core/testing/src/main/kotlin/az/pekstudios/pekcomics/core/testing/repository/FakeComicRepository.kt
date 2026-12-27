package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.ComicRepository
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.CompletableDeferred

class FakeComicRepository : ComicRepository {

    var openResult: PekResult<Comic> = PekResult.Success(COMIC)

    /** The comics that are open now. */
    val open = mutableListOf<ComicId>()
    var openCallCount = 0

    /** Set it to keep a comic opening until it is completed. */
    var stillOpening: CompletableDeferred<Unit>? = null

    override suspend fun open(id: ComicId): PekResult<Comic> {
        openCallCount++
        if (openResult is PekResult.Success) open += id
        stillOpening?.await()
        return openResult
    }

    override suspend fun close(id: ComicId) {
        open -= id
    }

    companion object {
        val COMIC = Comic(ComicId("content://comics/duck"), title = "Space Duck 01", pageCount = 20)
    }
}
