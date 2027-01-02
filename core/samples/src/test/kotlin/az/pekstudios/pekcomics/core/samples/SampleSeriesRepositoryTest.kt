package az.pekstudios.pekcomics.core.samples

import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class SampleSeriesRepositoryTest {

    private val repository = SampleSeriesRepository { TODAY }

    @Test
    fun `finds a series by any part of its title`() = runTest {
        assertThat(titles("DUCK spa")).containsExactly("Space Duck", "Space Duck: The Moon Years")
    }

    @Test
    fun `finds the series of a publisher`() = runTest {
        assertThat(titles("sample manga")).contains("Ramen Samurai")
        assertThat(titles("sample manga")).doesNotContain("Space Duck")
    }

    @Test
    fun `finds nothing for a word that no series has`() = runTest {
        assertThat(titles("zzz")).isEmpty()
        assertThat(titles("space zzz")).isEmpty()
    }

    /** Nobody should take them for real ones. */
    @Test
    fun `every publisher says that it is a sample`() = runTest {
        val series = repository.search("a").getOrNull().orEmpty()

        assertThat(series).isNotEmpty()
        series.forEach { assertThat(it.publisher).startsWith("Sample") }
    }

    @Test
    fun `every series can be opened`() = runTest {
        repository.search("sample").getOrNull().orEmpty().forEach { series ->
            val details = repository.details(series.id).getOrNull()

            assertThat(details?.series).isEqualTo(series)
            assertThat(details?.out(TODAY)).isNotEmpty()
        }
    }

    /** Or the list of what is coming would be empty some months after this was written. */
    @Test
    fun `there is always something coming`() = runTest {
        val details = repository.details(SeriesId("sample-1")).getOrNull()

        assertThat(details?.coming(TODAY)).isNotEmpty()
    }

    /** Or a page with the comics of a week would be empty on some days. */
    @Test
    fun `every week has new issues of more than one series`() = runTest {
        (0L..6L).map(TODAY::plusDays).forEach { today ->
            val monday = today.with(DayOfWeek.MONDAY)

            listOf(monday, monday.plusWeeks(1)).forEach { start ->
                val days = start..start.plusDays(6)
                val issues = SampleSeriesRepository { today }.releases(days).getOrNull().orEmpty()

                assertThat(issues.map { it.series }.distinct().size).isAtLeast(2)
                assertThat(issues.all { it.issue.releaseDate!! in days }).isTrue()
            }
        }
    }

    @Test
    fun `an unknown series is not found`() = runTest {
        assertThat(repository.details(SeriesId("zzz"))).isEqualTo(PekResult.Failure(DataError.NotFound))
    }

    private suspend fun titles(query: String) = repository.search(query).getOrNull()?.map { it.title }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2040, 2, 29)
    }
}
