package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.platform.common.PekResult

class FakeSeriesRepository : SeriesRepository {

    /** The same answer for every query. */
    var found: PekResult<List<Series>> = PekResult.Success(emptyList())
    val queries = mutableListOf<String>()

    override suspend fun search(query: String): PekResult<List<Series>> {
        queries += query
        return found
    }
}
