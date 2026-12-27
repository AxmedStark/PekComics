package az.pekstudios.pekcomics.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.ComicRepository
import az.pekstudios.pekcomics.core.domain.repository.ReadingDirectionRepository
import az.pekstudios.pekcomics.core.domain.repository.ReadingProgressRepository
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingDirection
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
import javax.inject.Inject

/** Without a comic and without an error it is still loading. */
data class ReaderUiState(
    val comic: Comic? = null,
    /** Counted from 0: where the user stopped the last time. */
    val startPage: Int = 0,
    val direction: ReadingDirection = ReadingDirection.LEFT_TO_RIGHT,
    val error: DataError? = null,
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val comicRepository: ComicRepository,
    private val progressRepository: ReadingProgressRepository,
    private val directionRepository: ReadingDirectionRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private var comicId: ComicId? = null

    fun open(id: ComicId) {
        if (id == comicId) return
        comicId = id
        load(id)
    }

    fun retry() {
        comicId?.let(::load)
    }

    /** Not in the scope of this screen: the last page has to be saved even when the user leaves right after it. */
    fun onPageShown(page: Int) {
        val comic = _uiState.value.comic ?: return
        applicationScope.launch { progressRepository.save(comic.id, page, comic.pageCount) }
    }

    fun onDirectionChosen(direction: ReadingDirection) {
        val comic = _uiState.value.comic ?: return
        _uiState.update { it.copy(direction = direction) }
        applicationScope.launch { directionRepository.save(comic.id, direction) }
    }

    override fun onCleared() {
        val id = comicId ?: return
        applicationScope.launch { comicRepository.close(id) }
    }

    private fun load(id: ComicId) {
        _uiState.value = ReaderUiState()
        viewModelScope.launch {
            comicRepository.open(id)
                .onSuccess { comic ->
                    val lastPage = progressRepository.lastPage(id).coerceIn(0, comic.pageCount - 1)
                    _uiState.value = ReaderUiState(comic, startPage = lastPage, directionRepository.direction(id))
                }
                .onFailure { _uiState.value = ReaderUiState(error = it) }
        }
    }
}
