package az.pekstudios.pekcomics.core.samples

import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.PekResult

/** Made-up comics, to try the screens before there is a server. Only the dev app has them. */
class SampleSeriesRepository : SeriesRepository {

    override suspend fun search(query: String): PekResult<List<Series>> {
        val words = query.lowercase().split(' ').filter { it.isNotEmpty() }
        return PekResult.Success(
            sampleSeries.filter { series ->
                words.all { it in series.title.lowercase() || it in series.publisher.orEmpty().lowercase() }
            },
        )
    }
}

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
