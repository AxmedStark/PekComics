package az.pekstudios.pekcomics.feature.library

import app.cash.turbine.test
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.pekcomics.core.model.ReadingProgress
import az.pekstudios.pekcomics.core.testing.repository.FakeCopiedComicRepository
import az.pekstudios.pekcomics.core.testing.repository.FakeLibraryRepository
import az.pekstudios.pekcomics.core.testing.repository.FakeReadingProgressRepository
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class LibraryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private val copies = FakeCopiedComicRepository()
    private val progress = FakeReadingProgressRepository()
    private val viewModel by lazy { LibraryViewModel(library, copies, progress) }

    @Test
    fun `at first there is no folder`() = runTest {
        viewModel.uiState.test {
            assertThat(expectMostRecentItem()).isEqualTo(LibraryUiState(comics = null, isLoading = false))
        }
    }

    @Test
    fun `the comics of the chosen folder are shown`() = runTest {
        library.comics = listOf(DUCK, FROG)

        viewModel.uiState.test {
            viewModel.chooseFolder("folder")

            assertThat(expectMostRecentItem().comics)
                .containsExactly(LibraryItem(DUCK.id, "Duck"), LibraryItem(FROG.id, "Frog")).inOrder()
        }
    }

    /** The user comes back from the reader, and the list has to know it. */
    @Test
    fun `reading on is seen at once`() = runTest {
        library.folder = "folder"
        library.comics = listOf(DUCK, FROG)

        viewModel.uiState.test {
            progress.all.value = mapOf(FROG.id to ReadingProgress(page = 3, pageCount = 10))

            assertThat(expectMostRecentItem().comics?.map { it.progress })
                .containsExactly(null, ReadingProgress(page = 3, pageCount = 10)).inOrder()
        }
    }

    @Test
    fun `refreshing finds new files`() = runTest {
        library.folder = "folder"

        viewModel.uiState.test {
            assertThat(expectMostRecentItem().comics).isEmpty()
            library.comics = listOf(DUCK)

            viewModel.refresh()

            assertThat(expectMostRecentItem())
                .isEqualTo(LibraryUiState(listOf(LibraryItem(DUCK.id, "Duck")), isLoading = false))
        }
    }

    @Test
    fun `a folder that is gone says so, and can be tried again`() = runTest {
        library.folder = "folder"
        library.failure = PekResult.Failure(DataError.File.Unavailable)

        viewModel.uiState.test {
            assertThat(expectMostRecentItem())
                .isEqualTo(LibraryUiState(isLoading = false, error = DataError.File.Unavailable))
            library.failure = null

            viewModel.retry()

            assertThat(expectMostRecentItem()).isEqualTo(LibraryUiState(emptyList(), isLoading = false))
        }
    }

    @Test
    fun `a folder that can't be chosen says so`() = runTest {
        library.chooseResult = PekResult.Failure(DataError.File.Unavailable)

        viewModel.uiState.test {
            viewModel.chooseFolder("folder")

            assertThat(expectMostRecentItem().error).isEqualTo(DataError.File.Unavailable)
        }
    }

    @Test
    fun `single comics are shown without a folder too`() = runTest {
        copies.all.value = listOf(DUCK, FROG)
        progress.all.value = mapOf(FROG.id to ReadingProgress(page = 3, pageCount = 10))

        viewModel.uiState.test {
            assertThat(expectMostRecentItem()).isEqualTo(
                LibraryUiState(
                    copies = listOf(
                        LibraryItem(DUCK.id, "Duck"),
                        LibraryItem(FROG.id, "Frog", ReadingProgress(page = 3, pageCount = 10)),
                    ),
                    isLoading = false,
                ),
            )
        }
    }

    @Test
    fun `a copy can be removed, and the comics of the folder stay`() = runTest {
        library.folder = "folder"
        library.comics = listOf(DUCK)
        copies.all.value = listOf(FROG)

        viewModel.uiState.test {
            viewModel.removeCopy(FROG.id)

            val state = expectMostRecentItem()
            assertThat(state.copies).isEmpty()
            assertThat(state.comics).containsExactly(LibraryItem(DUCK.id, "Duck"))
        }
    }

    @Test
    fun `the folder can be removed, and the single comics stay`() = runTest {
        library.folder = "folder"
        library.comics = listOf(DUCK)
        copies.all.value = listOf(FROG)

        viewModel.uiState.test {
            viewModel.removeFolder()

            assertThat(expectMostRecentItem())
                .isEqualTo(LibraryUiState(copies = listOf(LibraryItem(FROG.id, "Frog")), isLoading = false))
        }
    }

    private companion object {
        val DUCK = LibraryComic(ComicId("duck"), "Duck")
        val FROG = LibraryComic(ComicId("frog"), "Frog")
    }
}
