package az.pekstudios.pekcomics.feature.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class LibraryContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()

    @Test
    fun `without comics it offers to open one or to choose a folder`() {
        show(LibraryUiState(isLoading = false))

        compose.onNodeWithText("choose the folder", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Open a comic").performClick()
        compose.onNodeWithText("Choose a folder").performClick()
        compose.onNodeWithText("Free comics").performClick()

        assertThat(events).containsExactly("open", "choose", "free").inOrder()
    }

    @Test
    fun `one comic can be opened next to a folder`() {
        show(DUCK)

        compose.onNodeWithContentDescription("Open a comic").performClick()

        assertThat(events).containsExactly("open")
    }

    @Test
    fun `free comics can be found next to a folder`() {
        show(DUCK)

        compose.onNodeWithContentDescription("Free comics").performClick()

        assertThat(events).containsExactly("free")
    }

    /** The other buttons are below all the copies. */
    @Test
    fun `with copies but without a folder the next comic is opened from the top`() {
        show(LibraryUiState(copies = listOf(FROG), isLoading = false))

        compose.onNodeWithContentDescription("Open a comic").performClick()

        assertThat(events).containsExactly("open")
    }

    @Test
    fun `a comic shows how far it is read, and opens`() {
        show(
            LibraryItem(ComicId("new"), "New Duck"),
            LibraryItem(ComicId("started"), "Started Duck", ReadingProgress(page = 6, pageCount = 24)),
            LibraryItem(ComicId("finished"), "Finished Duck", ReadingProgress(page = 23, pageCount = 24)),
        )

        compose.onNodeWithText("7 / 24").assertIsDisplayed()
        compose.onNodeWithText("Finished").assertIsDisplayed()
        compose.onNodeWithText("New Duck").performClick()

        assertThat(events).containsExactly("new")
    }

    @Test
    fun `an empty folder says so, and another one can be chosen`() {
        show()

        compose.onNodeWithText("There are no comics in this folder", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Choose a folder").performClick()

        assertThat(events).containsExactly("choose")
    }

    @Test
    fun `a folder that is gone can be tried again or replaced`() {
        show(LibraryUiState(isLoading = false, error = DataError.File.Unavailable))

        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithContentDescription("Choose a folder").performClick()

        assertThat(events).containsExactly("retry", "choose").inOrder()
    }

    @Test
    fun `pulling the list down looks for new files`() {
        show(LibraryItem(ComicId("new"), "New Duck"))

        compose.onRoot().performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.9f) }

        assertThat(events).containsExactly("refresh")
    }

    @Test
    fun `single comics have a place of their own`() {
        show(LibraryUiState(comics = listOf(DUCK), copies = listOf(FROG), isLoading = false))

        compose.onNodeWithText("Single comics").assertIsDisplayed()
        compose.onNodeWithText("From your folder").assertIsDisplayed()
        compose.onNodeWithText("Frog").performClick()

        assertThat(events).containsExactly("frog")
    }

    @Test
    fun `without a single comic there is only the folder`() {
        show(DUCK)

        compose.onNodeWithText("Single comics").assertDoesNotExist()
        compose.onNodeWithText("From your folder").assertIsDisplayed()
    }

    @Test
    fun `the folder is removed only after a question`() {
        show(DUCK)

        compose.onNodeWithContentDescription("Remove the folder").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertThat(events).isEmpty()

        compose.onNodeWithContentDescription("Remove the folder").performClick()
        compose.onNodeWithText("Your files stay", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Remove").performClick()

        assertThat(events).containsExactly("remove folder")
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    /** Nothing else could get rid of the message. */
    @Test
    fun `a folder that is gone can be removed`() {
        show(LibraryUiState(isLoading = false, error = DataError.File.Unavailable))

        compose.onNodeWithContentDescription("Remove the folder").performClick()
        compose.onNodeWithText("Remove").performClick()

        assertThat(events).containsExactly("remove folder")
    }

    @Test
    fun `with a copy but without a folder it still asks for one`() {
        show(LibraryUiState(copies = listOf(FROG), isLoading = false))

        compose.onNodeWithText("Frog").assertIsDisplayed()
        compose.onNodeWithText("Choose a folder").performScrollTo().performClick()

        assertThat(events).containsExactly("choose")
    }

    @Test
    fun `copies are shown while the folder is still loading`() {
        show(LibraryUiState(copies = listOf(FROG), isLoading = true))

        compose.onNodeWithText("Frog").assertIsDisplayed()
        compose.onNodeWithText("Choose a folder").assertDoesNotExist()
    }

    @Test
    fun `a copy is removed only after a question`() {
        show(LibraryUiState(copies = listOf(FROG), isLoading = false))

        compose.onNodeWithContentDescription("Remove Frog").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertThat(events).isEmpty()

        compose.onNodeWithContentDescription("Remove Frog").performClick()
        compose.onNodeWithText("The original stays", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Remove").performClick()

        assertThat(events).containsExactly("remove frog")
        compose.onNodeWithText("Remove").assertDoesNotExist()
    }

    /** They are the user's own files. */
    @Test
    fun `one comic of the folder can't be removed`() {
        show(DUCK)

        compose.onNodeWithContentDescription("Remove Duck").assertDoesNotExist()
    }

    private fun show(vararg comics: LibraryItem) = show(LibraryUiState(comics.toList(), isLoading = false))

    private fun show(uiState: LibraryUiState) = compose.setContent {
        PekTheme {
            LibraryContent(
                uiState = uiState,
                onOpenFile = { events += "open" },
                onChooseFolder = { events += "choose" },
                onFreeComics = { events += "free" },
                onRefresh = { events += "refresh" },
                onRetry = { events += "retry" },
                onComicClick = { events += it.key },
                onRemoveCopy = { events += "remove ${it.key}" },
                onRemoveFolder = { events += "remove folder" },
            )
        }
    }

    private companion object {
        val DUCK = LibraryItem(ComicId("duck"), "Duck")
        val FROG = LibraryItem(ComicId("frog"), "Frog")
    }
}
