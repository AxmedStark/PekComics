package az.pekstudios.pekcomics.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class SeriesDetailsTest {

    private val today = LocalDate.of(2027, 1, 7)
    private val details = SeriesDetails(
        series = Series(SeriesId("1"), "Space Duck"),
        issues = listOf(
            Issue("5"),
            Issue("4", releaseDate = today.plusDays(28)),
            Issue("1", releaseDate = today.minusDays(28)),
            Issue("3", releaseDate = today.plusDays(1)),
            Issue("2", releaseDate = today),
        ),
    )

    @Test
    fun `the next issue is first, and one without a date is last`() {
        assertThat(details.coming(today).map { it.number }).containsExactly("3", "4", "5").inOrder()
    }

    @Test
    fun `an issue is out on the day it is released, and the newest is first`() {
        assertThat(details.out(today).map { it.number }).containsExactly("2", "1").inOrder()
    }
}
