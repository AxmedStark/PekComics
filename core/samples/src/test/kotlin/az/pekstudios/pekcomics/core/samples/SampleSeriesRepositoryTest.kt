package az.pekstudios.pekcomics.core.samples

import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SampleSeriesRepositoryTest {

    private val repository = SampleSeriesRepository()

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

    private suspend fun titles(query: String) = repository.search(query).getOrNull()?.map { it.title }
}
