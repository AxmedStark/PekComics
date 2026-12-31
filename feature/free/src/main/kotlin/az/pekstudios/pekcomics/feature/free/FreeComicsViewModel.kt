package az.pekstudios.pekcomics.feature.free

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.FreeComicRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.model.FreeEpisodeId
import az.pekstudios.pekcomics.core.model.FreeLanguage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val ENGLISH = "en"

data class FreeDownload(
    val id: FreeEpisodeId,
    val pagesDone: Int = 0,
    /** Not when the user reads something else meanwhile. */
    val opensWhenDone: Boolean = true,
)

data class FailedDownload(val id: FreeEpisodeId, val error: DataError)

data class FreeComicsUiState(
    val languages: List<FreeLanguage> = emptyList(),
    /** The code of the chosen one. */
    val language: String = ENGLISH,
    /** Null while they are loading. */
    val episodes: List<FreeEpisode>? = null,
    val downloaded: Map<FreeEpisodeId, ComicId> = emptyMap(),
    /** Only one at a time. */
    val download: FreeDownload? = null,
    val failedDownload: FailedDownload? = null,
    /** Why there are no episodes. */
    val error: DataError? = null,
    val comicToRead: ComicId? = null,
)

@HiltViewModel
class FreeComicsViewModel @Inject constructor(private val repository: FreeComicRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(FreeComicsUiState())
    val uiState: StateFlow<FreeComicsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            repository.downloaded.collect { downloaded -> _uiState.update { it.copy(downloaded = downloaded) } }
        }
        load()
    }

    fun retry() = load()

    fun chooseLanguage(code: String) {
        _uiState.update { it.copy(language = code) }
        load()
    }

    /** Leaving the screen stops it, and then nothing of the episode is kept. */
    fun download(episode: FreeEpisode) {
        if (uiState.value.download != null) return
        _uiState.update { it.copy(download = FreeDownload(episode.id), failedDownload = null) }

        viewModelScope.launch {
            val result = repository.download(episode) { pagesDone ->
                _uiState.update { it.copy(download = it.download?.copy(pagesDone = pagesDone)) }
            }
            _uiState.update { state ->
                when (result) {
                    is PekResult.Success -> state.copy(
                        download = null,
                        comicToRead = if (state.download?.opensWhenDone == true) result.data else state.comicToRead,
                    )

                    is PekResult.Failure -> state.copy(
                        download = null,
                        failedDownload = FailedDownload(episode.id, result.error),
                    )
                }
            }
        }
    }

    fun read(id: ComicId) = _uiState.update {
        it.copy(comicToRead = id, download = it.download?.copy(opensWhenDone = false))
    }

    fun onReaderOpened() = _uiState.update { it.copy(comicToRead = null) }

    private fun load() {
        _uiState.update { it.copy(episodes = null, error = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val result = languages().flatMap { languages ->
                repository.episodes(uiState.value.language).map { languages to it }
            }
            _uiState.update { state ->
                when (result) {
                    is PekResult.Success -> state.copy(languages = result.data.first, episodes = result.data.second)
                    is PekResult.Failure -> state.copy(error = result.error)
                }
            }
        }
    }

    /** They don't change while the screen is open. */
    private suspend fun languages(): PekResult<List<FreeLanguage>> =
        uiState.value.languages.ifEmpty { null }?.let { PekResult.Success(it) } ?: repository.languages()
}
