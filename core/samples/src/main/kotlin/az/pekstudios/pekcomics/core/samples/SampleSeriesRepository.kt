package az.pekstudios.pekcomics.core.samples

import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesDetails
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.model.SeriesIssue
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import java.time.LocalDate

/** Made-up comics, to try the screens before there is a server. Only the dev app has them. */
class SampleSeriesRepository(private val today: () -> LocalDate = LocalDate::now) : SeriesRepository {

    override suspend fun search(query: String): PekResult<List<Series>> {
        val words = query.lowercase().split(' ').filter { it.isNotEmpty() }
        return PekResult.Success(
            sampleSeries.filter { series ->
                words.all { it in series.title.lowercase() || it in series.publisher.orEmpty().lowercase() }
            },
        )
    }

    override suspend fun details(id: SeriesId): PekResult<SeriesDetails> {
        val series = sampleSeries.find { it.id == id } ?: return PekResult.Failure(DataError.NotFound)
        return PekResult.Success(SeriesDetails(series, about = ABOUT, issues = issues(series)))
    }

    override suspend fun releases(days: ClosedRange<LocalDate>): PekResult<List<SeriesIssue>> = PekResult.Success(
        sampleSeries.flatMap { series -> issues(series).map { SeriesIssue(series, it) } }
            .filter { (_, issue) -> issue.releaseDate?.let { it in days } == true },
    )

    /** One every two weeks around [today], so that there is always something out and something coming. */
    private fun issues(series: Series): List<Issue> {
        // On different days, so that every week has some of them.
        val next = today().plusDays(1L + sampleSeries.indexOf(series) * 3 % DAYS_BETWEEN)
        val dated = (1..ISSUES).map { Issue("$it", releaseDate = next.minusDays((ISSUES - 1L - it) * DAYS_BETWEEN)) }
        return dated + Issue("${ISSUES + 1}")
    }
}

/** The last two of them are not out yet. */
private const val ISSUES = 12

private const val DAYS_BETWEEN = 14

private const val ABOUT = "This comic is made up. It is only here to try the app."

private const val COMICS = "Sample Comics"
private const val MANGA = "Sample Manga"
private const val PRESS = "Sample Press"

private val sampleSeries = listOf(
    Series(SeriesId("sample-1"), "Space Duck", COMICS, startYear = 2019),
    Series(SeriesId("sample-2"), "Space Duck: The Moon Years", COMICS, startYear = 2024),
    Series(SeriesId("sample-3"), "Moon Frog", COMICS, startYear = 2022),
    Series(SeriesId("sample-4"), "Captain Teapot", COMICS, startYear = 2016),
    Series(SeriesId("sample-5"), "Ramen Samurai", MANGA, startYear = 2020),
    Series(SeriesId("sample-6"), "My Neighbour Is a Volcano", MANGA, startYear = 2023),
    Series(SeriesId("sample-7"), "The Lighthouse at the End of the Tram Line", PRESS, startYear = 2021),
    Series(SeriesId("sample-8"), "Granny Rocket", PRESS),
)
