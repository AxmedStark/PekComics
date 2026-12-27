package az.pekstudios.pekcomics.feature.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
    fun `without a folder it asks for one`() {
        show(LibraryUiState(isLoading = false))

        compose.onNodeWithText("Choose the folder", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Choose a folder").performClick()

        assertThat(events).containsExactly("choose")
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

    private fun show(vararg comics: LibraryItem) = show(LibraryUiState(comics.toList(), isLoading = false))

    private fun show(uiState: LibraryUiState) = compose.setContent {
        PekTheme {
            LibraryContent(
                uiState = uiState,
                onChooseFolder = { events += "choose" },
                onRefresh = { events += "refresh" },
                onRetry = { events += "retry" },
                onComicClick = { events += it.key },
            )
        }
    }
}
