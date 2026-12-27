package az.pekstudios.pekcomics.feature.reader

import androidx.lifecycle.ViewModelStore
import az.pekstudios.pekcomics.core.testing.repository.FakeComicRepository
import az.pekstudios.pekcomics.core.testing.repository.FakeComicRepository.Companion.COMIC
import az.pekstudios.pekcomics.core.testing.repository.FakeReadingProgressRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import org.junit.Rule
import org.junit.Test

class ReaderViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val comics = FakeComicRepository()
    private val progress = FakeReadingProgressRepository()
    private val viewModel by lazy {
        ReaderViewModel(comics, progress, CoroutineScope(mainDispatcherRule.dispatcher))
    }

    @Test
    fun `a comic opens where the user stopped`() {
        progress.lastPages[COMIC.id] = 7

        viewModel.open(COMIC.id)

        assertThat(viewModel.uiState.value).isEqualTo(ReaderUiState(comic = COMIC, startPage = 7))
    }

    /** The file can be replaced with a shorter one. */
    @Test
    fun `a saved page that is gone opens the last page`() {
        progress.lastPages[COMIC.id] = 99

        viewModel.open(COMIC.id)

        assertThat(viewModel.uiState.value.startPage).isEqualTo(19)
    }

    @Test
    fun `every page the user reaches is remembered`() {
        viewModel.open(COMIC.id)

        viewModel.onPageShown(5)

        assertThat(progress.lastPages).containsExactly(COMIC.id, 5)
        assertThat(progress.savedPageCount).isEqualTo(20)
    }

    @Test
    fun `turning the phone does not open the comic again`() {
        viewModel.open(COMIC.id)
        viewModel.open(COMIC.id)

        assertThat(comics.openCallCount).isEqualTo(1)
    }

    @Test
    fun `a comic that can't be opened shows why, and can be tried again`() {
        comics.openResult = PekResult.Failure(DataError.File.Unavailable)
        viewModel.open(COMIC.id)
        assertThat(viewModel.uiState.value).isEqualTo(ReaderUiState(error = DataError.File.Unavailable))

        comics.openResult = PekResult.Success(COMIC)
        viewModel.retry()
        assertThat(viewModel.uiState.value).isEqualTo(ReaderUiState(comic = COMIC))
    }

    @Test
    fun `leaving the reader closes the file`() {
        val screen = ViewModelStore().apply { put("reader", viewModel) }
        viewModel.open(COMIC.id)
        assertThat(comics.open).containsExactly(COMIC.id)

        screen.clear()

        assertThat(comics.open).isEmpty()
    }

    @Test
    fun `leaving while the comic is still opening closes the file too`() {
        comics.stillOpening = CompletableDeferred()
        val screen = ViewModelStore().apply { put("reader", viewModel) }
        viewModel.open(COMIC.id)
        assertThat(comics.open).containsExactly(COMIC.id)

        screen.clear()

        assertThat(comics.open).isEmpty()
    }
}
