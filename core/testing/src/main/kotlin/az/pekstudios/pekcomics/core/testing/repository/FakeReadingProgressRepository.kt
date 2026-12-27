package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.ReadingProgressRepository
import az.pekstudios.pekcomics.core.model.ComicId

class FakeReadingProgressRepository : ReadingProgressRepository {

    val lastPages = mutableMapOf<ComicId, Int>()
    var savedPageCount = 0

    override suspend fun lastPage(id: ComicId): Int = lastPages[id] ?: 0

    override suspend fun save(id: ComicId, page: Int, pageCount: Int) {
        lastPages[id] = page
        savedPageCount = pageCount
    }
}
