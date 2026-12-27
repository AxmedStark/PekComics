package az.pekstudios.pekcomics.feature.library

import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.testing.repository.FakeCopiedComicRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class OpenFileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val copies = FakeCopiedComicRepository()
    private val viewModel = OpenFileViewModel(copies)

    @Test
    fun `it starts without a comic and without an error`() {
        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState())
    }

    @Test
    fun `the file is copied, and the copy is the comic to read`() {
        viewModel.open(DUCK)

        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState(comicId = copies.all.value.single().id))
    }

    /** The screen asks again after the phone is turned. */
    @Test
    fun `the same file is copied only once`() {
        repeat(2) { viewModel.open(DUCK) }

        assertThat(copies.all.value).hasSize(1)
    }

    @Test
    fun `a file that can't be copied says why, and can be tried again`() {
        copies.failure = PekResult.Failure(DataError.File.Unavailable)
        viewModel.open(DUCK)
        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState(error = DataError.File.Unavailable))

        copies.failure = null
        viewModel.retry()

        assertThat(viewModel.uiState.value).isEqualTo(OpenFileUiState(comicId = ComicId("copy of $DUCK")))
    }

    private companion object {
        const val DUCK = "content://files.example/duck"
    }
}
