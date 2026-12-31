package az.pekstudios.pekcomics.feature.following

import app.cash.turbine.test
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesDetails
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.testing.repository.FakeFollowRepository
import az.pekstudios.pekcomics.core.testing.repository.FakeSeriesRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class FollowingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val series = FakeSeriesRepository().apply { all += listOf(DUCK, FROG).associateBy { it.series.id } }
    private val follows = FakeFollowRepository()
    private val viewModel by lazy { FollowingViewModel(series, follows) }

    @Test
    fun `nothing is loaded if nothing is followed`() = runTest {
        viewModel.uiState.test {
            assertThat(expectMostRecentItem()).isEqualTo(FollowingUiState())
        }
    }

    @Test
    fun `the next issue of all series is first, the series are sorted by title`() = runTest {
        follows.followed.value = setOf(DUCK.series.id, FROG.series.id)

        viewModel.uiState.test {
            val state = expectMostRecentItem()

            assertThat(state.series).containsExactly(FROG.series, DUCK.series).inOrder()
            assertThat(state.coming.map { it.series.title to it.issue.number })
                .containsExactly("Space Duck" to "2", "Moon Frog" to "8", "Space Duck" to "3").inOrder()
            assertThat(state.isLoading).isFalse()
        }
    }

    @Test
    fun `a series that is left disappears at once`() = runTest {
        follows.followed.value = setOf(DUCK.series.id, FROG.series.id)

        viewModel.uiState.test {
            expectMostRecentItem()

            follows.setFollowed(DUCK.series.id, isFollowed = false)

            // The next state is already the new list: the screen does not flash.
            assertThat(awaitItem().series).containsExactly(FROG.series)
        }
    }

    @Test
    fun `what can be loaded is shown, and the rest can be tried again`() = runTest {
        follows.followed.value = setOf(DUCK.series.id, FROG.series.id)
        series.all -= DUCK.series.id
        series.details = PekResult.Failure(DataError.Network)

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            assertThat(state.series).containsExactly(FROG.series)
            assertThat(state.error).isEqualTo(DataError.Network)

            series.all += DUCK.series.id to DUCK
            viewModel.retry()

            val complete = expectMostRecentItem()
            assertThat(complete.series).hasSize(2)
            assertThat(complete.error).isNull()
        }
    }

    private companion object {
        val FAR: LocalDate = LocalDate.of(2999, 1, 1)
        val DUCK = SeriesDetails(
            series = Series(SeriesId("1"), "Space Duck"),
            issues = listOf(
                Issue("1", releaseDate = LocalDate.of(2000, 1, 1)),
                Issue("2", releaseDate = FAR),
                Issue("3"),
            ),
        )
        val FROG = SeriesDetails(
            series = Series(SeriesId("2"), "Moon Frog"),
            issues = listOf(Issue("8", releaseDate = FAR.plusDays(1))),
        )
    }
}
