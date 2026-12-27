package az.pekstudios.pekcomics.feature.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenFileContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()

    /** A big file takes a while, and it takes space on the phone. */
    @Test
    fun `it tells that the file is copied, and can be left`() {
        show(OpenFileUiState())

        compose.onNodeWithText("copy", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(events).containsExactly("back")
    }

    @Test
    fun `an error can be tried again, and nothing is copied meanwhile`() {
        show(OpenFileUiState(error = DataError.File.Unavailable))

        compose.onNodeWithText("copy", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Retry").performClick()

        assertThat(events).containsExactly("retry")
    }

    private fun show(uiState: OpenFileUiState) = compose.setContent {
        PekTheme {
            OpenFileContent(uiState, onBackClick = { events += "back" }, onRetry = { events += "retry" })
        }
    }
}
