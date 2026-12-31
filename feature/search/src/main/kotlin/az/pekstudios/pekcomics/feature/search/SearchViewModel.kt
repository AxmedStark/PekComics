package az.pekstudios.pekcomics.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.domain.repository.SeriesRepository
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

sealed interface SearchUiState {
    /** The query is too short to be worth a request. */
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(val series: List<Series>) : SearchUiState
    data class Empty(val query: String) : SearchUiState
    data class Error(val error: DataError) : SearchUiState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: SeriesRepository,
    followRepository: FollowRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val followed: StateFlow<Set<SeriesId>> = followRepository.followed.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptySet(),
    )

    private val retries = MutableStateFlow(0)

    /** A new query cancels the search before it, so a slow old answer never replaces a newer one. */
    val uiState: StateFlow<SearchUiState> = _query
        .debounce(DEBOUNCE_MS)
        .map { it.trim() }
        .distinctUntilChanged()
        .combine(retries) { query, _ -> query }
        .flatMapLatest { if (it.length < MIN_QUERY_LENGTH) flowOf(SearchUiState.Idle) else search(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SearchUiState.Idle,
        )

    fun onQueryChange(query: String) {
        _query.value = query
    }

    /** Sends the same query again. Setting it again would do nothing, because it did not change. */
    fun retry() = retries.update { it + 1 }

    private fun search(query: String): Flow<SearchUiState> = flow {
        emit(SearchUiState.Loading)
        emit(
            when (val result = repository.search(query)) {
                is PekResult.Failure -> SearchUiState.Error(result.error)

                is PekResult.Success ->
                    if (result.data.isEmpty()) SearchUiState.Empty(query) else SearchUiState.Success(result.data)
            },
        )
    }

    private companion object {
        const val DEBOUNCE_MS = 400L
        const val MIN_QUERY_LENGTH = 3
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
