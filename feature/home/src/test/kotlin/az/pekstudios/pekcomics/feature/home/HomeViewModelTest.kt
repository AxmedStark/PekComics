package az.pekstudios.pekcomics.feature.home

import app.cash.turbine.test
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.model.SeriesIssue
import az.pekstudios.pekcomics.core.testing.repository.FakeFollowRepository
import az.pekstudios.pekcomics.core.testing.repository.FakeSeriesRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.now()
    private val monday = today.with(DayOfWeek.MONDAY)
    private val duck = SeriesIssue(DUCK, Issue("4", releaseDate = monday.plusDays(2)))
    private val frog = SeriesIssue(FROG, Issue("8", releaseDate = monday))
    private val cat = SeriesIssue(CAT, Issue("1", releaseDate = monday.plusDays(2)))
    private val nextDuck = SeriesIssue(DUCK, Issue("5", releaseDate = monday.plusDays(13)))

    private val series = FakeSeriesRepository().apply {
        releases = PekResult.Success(listOf(nextDuck, duck, frog, cat))
    }
    private val follows = FakeFollowRepository()
    private val viewModel by lazy { HomeViewModel(series, follows) }

    @Test
    fun `this week is shown by day, and a day by title`() = runTest {
        viewModel.uiState.test {
            val state = expectMostRecentItem()

            assertThat(state.week).isEqualTo(Week.THIS)
            assertThat(state.days.map { it.date }).containsExactly(monday, monday.plusDays(2)).inOrder()
            assertThat(state.days.map { it.issues }).containsExactly(listOf(frog), listOf(cat, duck)).inOrder()
            assertThat(state.isLoading).isFalse()
        }
        assertThat(series.askedDays).containsExactly(monday..monday.plusDays(13))
    }

    @Test
    fun `only the day of today is marked`() = runTest {
        series.releases = PekResult.Success((0L..6L).map { frog.on(monday.plusDays(it)) })

        viewModel.uiState.test {
            assertThat(expectMostRecentItem().days.filter { it.isToday }.map { it.date }).containsExactly(today)
        }
    }

    @Test
    fun `the last day of next week belongs to it`() = runTest {
        viewModel.uiState.test {
            viewModel.showWeek(Week.NEXT)

            val state = expectMostRecentItem()
            assertThat(state.week).isEqualTo(Week.NEXT)
            assertThat(state.days.flatMap { it.issues }).containsExactly(nextDuck)
        }
        // Both weeks are there already.
        assertThat(series.askedDays).hasSize(1)
    }

    @Test
    fun `one publisher can be chosen, and all of them again`() = runTest {
        viewModel.uiState.test {
            assertThat(expectMostRecentItem().publishers).containsExactly("Duck Press", "Frog Books").inOrder()

            viewModel.showPublisher("Frog Books")
            val frogs = expectMostRecentItem()
            assertThat(frogs.publisher).isEqualTo("Frog Books")
            assertThat(frogs.days.flatMap { it.issues }).containsExactly(frog)

            viewModel.showPublisher(null)
            assertThat(expectMostRecentItem().days.flatMap { it.issues }).hasSize(3)
        }
    }

    /** Its button is still there, so it stays chosen. */
    @Test
    fun `a publisher without comics next week stays chosen`() = runTest {
        viewModel.uiState.test {
            viewModel.showPublisher("Frog Books")
            viewModel.showWeek(Week.NEXT)

            val state = expectMostRecentItem()
            assertThat(state.publisher).isEqualTo("Frog Books")
            assertThat(state.days).isEmpty()
        }
    }

    /** Or the page would stay empty without a button that says why. */
    @Test
    fun `a publisher that is gone after loading again is not chosen any more`() = runTest {
        viewModel.uiState.test {
            viewModel.showPublisher("Frog Books")
            series.releases = PekResult.Success(listOf(duck))
            viewModel.retry()

            val state = expectMostRecentItem()
            assertThat(state.publisher).isNull()
            assertThat(state.days.flatMap { it.issues }).containsExactly(duck)
        }
    }

    @Test
    fun `the followed series are known`() = runTest {
        viewModel.uiState.test {
            follows.setFollowed(DUCK.id, isFollowed = true)

            assertThat(expectMostRecentItem().followed).containsExactly(DUCK.id)
        }
    }

    @Test
    fun `after an error it can be tried again`() = runTest {
        val comics = series.releases
        series.releases = PekResult.Failure(DataError.Network)

        viewModel.uiState.test {
            val failed = expectMostRecentItem()
            assertThat(failed.error).isEqualTo(DataError.Network)
            assertThat(failed.isLoading).isFalse()

            series.releases = comics
            viewModel.retry()

            val complete = expectMostRecentItem()
            assertThat(complete.error).isNull()
            assertThat(complete.days).hasSize(2)
        }
    }

    @Test
    fun `comics that were loaded before stay after an error`() = runTest {
        viewModel.uiState.test {
            expectMostRecentItem()
            series.releases = PekResult.Failure(DataError.Network)
            viewModel.retry()

            val state = expectMostRecentItem()
            assertThat(state.error).isEqualTo(DataError.Network)
            assertThat(state.days).hasSize(2)
        }
    }

    private fun SeriesIssue.on(date: LocalDate) = copy(issue = issue.copy(releaseDate = date))

    private companion object {
        val DUCK = Series(SeriesId("1"), "Space Duck", publisher = "Duck Press")
        val FROG = Series(SeriesId("2"), "Moon Frog", publisher = "Frog Books")
        val CAT = Series(SeriesId("3"), "a cat without a publisher")
    }
}
