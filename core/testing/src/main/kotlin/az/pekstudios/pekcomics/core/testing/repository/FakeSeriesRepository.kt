package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesDetails
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.model.SeriesIssue
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import java.time.LocalDate

class FakeSeriesRepository : SeriesRepository {

    /** The same answer for every query. */
    var found: PekResult<List<Series>> = PekResult.Success(emptyList())
    val queries = mutableListOf<String>()

    /** What the series of these ids have. */
    val all = mutableMapOf<SeriesId, SeriesDetails>()

    /** For every other id. */
    var details: PekResult<SeriesDetails> = PekResult.Failure(DataError.NotFound)

    /** The same answer for all days. */
    var releases: PekResult<List<SeriesIssue>> = PekResult.Success(emptyList())
    val askedDays = mutableListOf<ClosedRange<LocalDate>>()

    override suspend fun search(query: String): PekResult<List<Series>> {
        queries += query
        return found
    }

    override suspend fun details(id: SeriesId): PekResult<SeriesDetails> =
        all[id]?.let { PekResult.Success(it) } ?: details

    override suspend fun releases(days: ClosedRange<LocalDate>): PekResult<List<SeriesIssue>> {
        askedDays += days
        return releases
    }
}
