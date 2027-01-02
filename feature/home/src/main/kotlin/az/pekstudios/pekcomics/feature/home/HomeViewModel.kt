package az.pekstudios.pekcomics.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.model.SeriesIssue
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

enum class Week { THIS, NEXT }

/** What comes out on one [date]. */
data class Day(val date: LocalDate, val isToday: Boolean, val issues: List<SeriesIssue>)

data class HomeUiState(
    val isLoading: Boolean = false,
    val week: Week = Week.THIS,
    /** Of both weeks, so that they don't change with the week. */
    val publishers: List<String> = emptyList(),
    /** Null for all of them. */
    val publisher: String? = null,
    /** Only days with a new issue, the first one first. */
    val days: List<Day> = emptyList(),
    val followed: Set<SeriesId> = emptySet(),
    val error: DataError? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val seriesRepository: SeriesRepository,
    followRepository: FollowRepository,
) : ViewModel() {

    private val retries = MutableStateFlow(0)
    private val choice = MutableStateFlow(Choice())

    private var latest = Releases(isLoading = true)

    /** What was loaded before stays on the screen while it is loaded again. */
    private val releases = retries.mapLatest { load() }.onEach { latest = it }.onStart { emit(latest) }

    val uiState: StateFlow<HomeUiState> = combine(releases, choice, followRepository.followed, ::uiState).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = HomeUiState(isLoading = true),
    )

    fun retry() = retries.update { it + 1 }

    fun showWeek(week: Week) = choice.update { it.copy(week = week) }

    /** Null for all of them. */
    fun showPublisher(publisher: String?) = choice.update { it.copy(publisher = publisher) }

    private suspend fun load(): Releases {
        val today = LocalDate.now()
        val monday = today.with(DayOfWeek.MONDAY)
        return when (val result = seriesRepository.releases(monday..monday.plusDays(2 * DAYS - 1))) {
            is PekResult.Success -> Releases(today, result.data)
            is PekResult.Failure -> Releases(today, latest.issues, error = result.error)
        }
    }

    private data class Choice(val week: Week = Week.THIS, val publisher: String? = null)

    private class Releases(
        val today: LocalDate = LocalDate.now(),
        val issues: List<SeriesIssue> = emptyList(),
        val isLoading: Boolean = false,
        val error: DataError? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val DAYS = 7L

        fun uiState(releases: Releases, choice: Choice, followed: Set<SeriesId>): HomeUiState {
            val publishers = releases.issues.mapNotNull { it.series.publisher }.distinct().sortedBy { it.lowercase() }
            val publisher = choice.publisher?.takeIf { it in publishers }
            return HomeUiState(
                isLoading = releases.isLoading,
                week = choice.week,
                publishers = publishers,
                publisher = publisher,
                days = days(releases, choice.week, publisher),
                followed = followed,
                error = releases.error,
            )
        }

        fun days(releases: Releases, week: Week, publisher: String?): List<Day> {
            val monday = releases.today.with(DayOfWeek.MONDAY).plusDays(DAYS * week.ordinal)
            return (0 until DAYS).map(monday::plusDays).mapNotNull { date ->
                releases.issues
                    .filter { it.issue.releaseDate == date && (publisher == null || it.series.publisher == publisher) }
                    .sortedBy { it.series.title.lowercase() }
                    .takeIf { it.isNotEmpty() }
                    ?.let { Day(date, isToday = date == releases.today, it) }
            }
        }
    }
}
