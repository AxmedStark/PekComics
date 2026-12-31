package az.pekstudios.pekcomics.feature.search

import app.cash.turbine.test
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.testing.repository.FakeFollowRepository
import az.pekstudios.pekcomics.core.testing.repository.FakeSeriesRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    // Standard, not Unconfined, so the test decides when the user has stopped typing.
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeSeriesRepository()
    private val follows = FakeFollowRepository()
    private val viewModel by lazy { SearchViewModel(repository, follows) }

    @Test
    fun `a query shorter than three characters is not sent`() = runTest {
        viewModel.uiState.test {
            assertThat(awaitItem()).isEqualTo(SearchUiState.Idle)

            viewModel.onQueryChange(" sp ")
            advanceTimeBy(1_000)

            assertThat(viewModel.query.value).isEqualTo(" sp ")
            assertThat(repository.queries).isEmpty()
            expectNoEvents()
        }
    }

    @Test
    fun `shows what was found`() = runTest {
        repository.found = PekResult.Success(listOf(DUCK))

        viewModel.uiState.test {
            assertThat(awaitItem()).isEqualTo(SearchUiState.Idle)

            viewModel.onQueryChange("  duck  ")

            assertThat(awaitItem()).isEqualTo(SearchUiState.Loading)
            assertThat(awaitItem()).isEqualTo(SearchUiState.Success(listOf(DUCK)))
            assertThat(repository.queries).containsExactly("duck")
        }
    }

    @Test
    fun `quick typing sends only the last query`() = runTest {
        viewModel.uiState.test {
            awaitItem()

            listOf("spa", "spac", "space").forEach {
                viewModel.onQueryChange(it)
                advanceTimeBy(100)
            }
            advanceTimeBy(1_000)

            assertThat(repository.queries).containsExactly("space")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `says which query found nothing`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            viewModel.onQueryChange("zzz ")
            awaitItem() // Loading

            assertThat(awaitItem()).isEqualTo(SearchUiState.Empty("zzz"))
        }
    }

    @Test
    fun `a failed search can be sent again`() = runTest {
        repository.found = PekResult.Failure(DataError.Network)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onQueryChange("duck")
            awaitItem() // Loading
            assertThat(awaitItem()).isEqualTo(SearchUiState.Error(DataError.Network))

            repository.found = PekResult.Success(listOf(DUCK))
            viewModel.retry()

            assertThat(awaitItem()).isEqualTo(SearchUiState.Loading)
            assertThat(awaitItem()).isEqualTo(SearchUiState.Success(listOf(DUCK)))
            assertThat(repository.queries).containsExactly("duck", "duck")
        }
    }

    @Test
    fun `knows which series are followed`() = runTest {
        viewModel.followed.test {
            assertThat(awaitItem()).isEmpty()

            follows.setFollowed(DUCK.id, isFollowed = true)

            assertThat(awaitItem()).containsExactly(DUCK.id)
        }
    }

    private companion object {
        val DUCK = Series(SeriesId("1"), "Space Duck")
    }
}
