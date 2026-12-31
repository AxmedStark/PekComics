package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesDetails
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.PekResult

/** The comics and manga of all publishers. Only what they are and when they come out, not their pages. */
interface SeriesRepository {

    /** Empty if nothing fits. */
    suspend fun search(query: String): PekResult<List<Series>>

    suspend fun details(id: SeriesId): PekResult<SeriesDetails>
}
