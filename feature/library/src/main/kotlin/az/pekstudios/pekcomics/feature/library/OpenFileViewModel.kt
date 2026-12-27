package az.pekstudios.pekcomics.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekcomics.core.domain.repository.CopiedComicRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Without a comic and without an error it is still copying. */
data class OpenFileUiState(val comicId: ComicId? = null, val error: DataError? = null)

/** Copies a file from another app into PekComics, so that it can be read later too. */
@HiltViewModel
class OpenFileViewModel @Inject constructor(private val copiedComicRepository: CopiedComicRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(OpenFileUiState())
    val uiState: StateFlow<OpenFileUiState> = _uiState.asStateFlow()

    private var address: String? = null

    /** Leaving the screen stops the copying. */
    fun open(address: String) {
        if (address == this.address) return
        this.address = address
        copy(address)
    }

    fun retry() {
        address?.let(::copy)
    }

    private fun copy(address: String) {
        _uiState.value = OpenFileUiState()
        viewModelScope.launch {
            _uiState.value = when (val result = copiedComicRepository.add(address)) {
                is PekResult.Success -> OpenFileUiState(comicId = result.data)
                is PekResult.Failure -> OpenFileUiState(error = result.error)
            }
        }
    }
}
