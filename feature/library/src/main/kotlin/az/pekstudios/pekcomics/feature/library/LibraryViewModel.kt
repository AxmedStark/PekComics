package az.pekstudios.pekcomics.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.CopiedComicRepository
import az.pekstudios.pekcomics.core.domain.repository.LibraryRepository
import az.pekstudios.pekcomics.core.domain.repository.ReadingProgressRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.pekcomics.core.model.ReadingProgress
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryItem(
    val id: ComicId,
    val title: String,
    /** Null when it was never opened. */
    val progress: ReadingProgress? = null,
)

data class LibraryUiState(
    /** Null when no folder is chosen, or it is not known yet. */
    val comics: List<LibraryItem>? = null,
    /** Opened one by one, from another app or in this one. */
    val copies: List<LibraryItem> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: DataError? = null,
) {
    /** It can still be a folder that can't be read. */
    val hasFolder get() = comics != null || error != null
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val copiedComicRepository: CopiedComicRepository,
    progressRepository: ReadingProgressRepository,
) : ViewModel() {

    /** What is in the folder, without how far it is read. */
    private data class Folder(
        val comics: List<LibraryComic>? = null,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val error: DataError? = null,
    )

    private val folder = MutableStateFlow(Folder())
    private var loadJob: Job? = null

    val uiState: StateFlow<LibraryUiState> = combine(
        folder,
        copiedComicRepository.all,
        progressRepository.all,
    ) { folder, copies, progress ->
        LibraryUiState(
            comics = folder.comics?.withProgress(progress),
            copies = copies.withProgress(progress),
            isLoading = folder.isLoading,
            isRefreshing = folder.isRefreshing,
            error = folder.error,
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = LibraryUiState())

    init {
        load()
    }

    fun chooseFolder(address: String) = load { libraryRepository.chooseFolder(address) }

    fun removeFolder() = load { PekResult.Success(libraryRepository.removeFolder()) }

    /** Looks for new files. The comics on the screen stay meanwhile. */
    fun refresh() {
        folder.update { it.copy(isRefreshing = true) }
        launchLoad { libraryRepository.comics() }
    }

    fun retry() = load()

    fun removeCopy(id: ComicId) {
        viewModelScope.launch { copiedComicRepository.remove(id) }
    }

    private fun load(prepare: suspend () -> PekResult<Unit> = { PekResult.Success(Unit) }) {
        folder.value = Folder()
        launchLoad { prepare().flatMap { libraryRepository.comics() } }
    }

    private fun launchLoad(comics: suspend () -> PekResult<List<LibraryComic>?>) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            folder.value = when (val result = comics()) {
                is PekResult.Success -> Folder(result.data, isLoading = false)
                is PekResult.Failure -> Folder(isLoading = false, error = result.error)
            }
        }
    }

    private fun List<LibraryComic>.withProgress(progress: Map<ComicId, ReadingProgress>) =
        map { LibraryItem(it.id, it.title, progress[it.id]) }
}
