package az.pekstudios.pekcomics.feature.following

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

data class ComingIssue(val series: Series, val issue: Issue)

data class FollowingUiState(
    val isLoading: Boolean = false,
    /** Of all followed series, the next one first. */
    val coming: List<ComingIssue> = emptyList(),
    /** By title. */
    val series: List<Series> = emptyList(),
    /** Why some or all of the followed series are missing here. */
    val error: DataError? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FollowingViewModel @Inject constructor(
    private val seriesRepository: SeriesRepository,
    followRepository: FollowRepository,
) : ViewModel() {

    private val retries = MutableStateFlow(0)

    /** The lists stay on the screen while new ones are loaded. */
    val uiState: StateFlow<FollowingUiState> = followRepository.followed
        .combine(retries) { followed, _ -> followed }
        .mapLatest { load(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = FollowingUiState(isLoading = true),
        )

    fun retry() = retries.update { it + 1 }

    private suspend fun load(followed: Set<SeriesId>): FollowingUiState = coroutineScope {
        val results = followed.map { async { seriesRepository.details(it) } }.awaitAll()
        val details = results.mapNotNull { it.getOrNull() }
        val today = LocalDate.now()
        FollowingUiState(
            coming = details
                .flatMap { series -> series.coming(today).map { ComingIssue(series.series, it) } }
                .sortedWith(compareBy(nullsLast()) { it.issue.releaseDate }),
            series = details.map { it.series }.sortedBy { it.title.lowercase() },
            error = results.firstNotNullOfOrNull { (it as? PekResult.Failure)?.error },
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
