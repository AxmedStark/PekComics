package az.pekstudios.pekcomics.feature.series

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.SeriesDetails
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.ApplicationScope
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.onFailure
import az.pekstudios.platform.common.onSuccess
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class SeriesUiState(
    /** Null while they are loading. */
    val details: SeriesDetails? = null,
    val coming: List<Issue> = emptyList(),
    val out: List<Issue> = emptyList(),
    val isFollowed: Boolean = false,
    /** Why there are no details. */
    val error: DataError? = null,
    val followError: DataError? = null,
)

@HiltViewModel
class SeriesViewModel @Inject constructor(
    private val seriesRepository: SeriesRepository,
    private val followRepository: FollowRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SeriesUiState())
    val uiState: StateFlow<SeriesUiState> = _uiState.asStateFlow()

    private var seriesId: SeriesId? = null

    fun open(id: SeriesId) {
        if (id == seriesId) return
        seriesId = id
        load(id)
        viewModelScope.launch {
            followRepository.followed.collect { followed -> _uiState.update { it.copy(isFollowed = id in followed) } }
        }
    }

    fun retry() {
        seriesId?.let(::load)
    }

    /** Not in the scope of this screen: the choice has to be saved even when the user leaves right after it. */
    fun toggleFollow() {
        val id = seriesId ?: return
        val follow = !_uiState.value.isFollowed
        _uiState.update { it.copy(followError = null) }
        applicationScope.launch {
            followRepository.setFollowed(id, follow)
                .onFailure { error -> _uiState.update { it.copy(followError = error) } }
        }
    }

    private fun load(id: SeriesId) {
        _uiState.update { it.copy(details = null, error = null) }
        viewModelScope.launch {
            seriesRepository.details(id)
                .onSuccess { details ->
                    val today = LocalDate.now()
                    _uiState.update {
                        it.copy(details = details, coming = details.coming(today), out = details.out(today))
                    }
                }
                .onFailure { error -> _uiState.update { it.copy(error = error) } }
        }
    }
}
