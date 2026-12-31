package az.pekstudios.pekcomics.feature.series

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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class SeriesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val series = FakeSeriesRepository().apply { details = PekResult.Success(DUCK) }
    private val follows = FakeFollowRepository()
    private val viewModel by lazy {
        SeriesViewModel(series, follows, CoroutineScope(Dispatchers.Unconfined))
    }
    private val state get() = viewModel.uiState.value

    @Test
    fun `shows the series, with what is coming apart from what is out`() {
        viewModel.open(ID)

        assertThat(state.details).isEqualTo(DUCK)
        assertThat(state.coming.map { it.number }).containsExactly("2")
        assertThat(state.out.map { it.number }).containsExactly("1")
    }

    @Test
    fun `a series that can't be loaded can be tried again`() {
        series.details = PekResult.Failure(DataError.Network)
        viewModel.open(ID)
        assertThat(state.error).isEqualTo(DataError.Network)

        series.details = PekResult.Success(DUCK)
        viewModel.retry()

        assertThat(state.error).isNull()
        assertThat(state.details).isEqualTo(DUCK)
    }

    @Test
    fun `knows that the series is already followed`() {
        follows.followed.value = setOf(ID)

        viewModel.open(ID)

        assertThat(state.isFollowed).isTrue()
    }

    @Test
    fun `follows the series, and leaves it again`() {
        viewModel.open(ID)

        viewModel.toggleFollow()
        assertThat(state.isFollowed).isTrue()
        assertThat(follows.followed.value).containsExactly(ID)

        viewModel.toggleFollow()
        assertThat(state.isFollowed).isFalse()
        assertThat(follows.followed.value).isEmpty()
    }

    @Test
    fun `says why following failed, until it works`() {
        viewModel.open(ID)
        follows.error = DataError.Network

        viewModel.toggleFollow()
        assertThat(state.followError).isEqualTo(DataError.Network)
        assertThat(state.isFollowed).isFalse()

        follows.error = null
        viewModel.toggleFollow()
        assertThat(state.followError).isNull()
        assertThat(state.isFollowed).isTrue()
    }

    private companion object {
        val ID = SeriesId("1")
        val DUCK = SeriesDetails(
            series = Series(ID, "Space Duck"),
            issues = listOf(
                Issue("1", releaseDate = LocalDate.of(2000, 1, 1)),
                Issue("2", releaseDate = LocalDate.of(2999, 1, 1)),
            ),
        )
    }
}
