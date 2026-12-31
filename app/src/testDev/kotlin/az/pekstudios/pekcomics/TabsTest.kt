package az.pekstudios.pekcomics

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The tabs of the dev app, with its made-up comics. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@Suppress("FunctionNaming") // detekt knows only the folder "test".
class TabsTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `a made-up comic can be found`() {
        search("space duck")

        compose.onNodeWithText("Space Duck: The Moon Years").assertIsDisplayed()
    }

    @Test
    fun `another tab does not forget the search`() {
        search("space duck")

        compose.onNodeWithText("Comics").performClick()
        compose.onNodeWithText("My comics").assertIsDisplayed()
        compose.onNodeWithText("Search").performClick()

        compose.onNodeWithText("Space Duck: The Moon Years").assertIsDisplayed()
    }

    @Test
    fun `back leads to the first tab`() {
        compose.onNodeWithText("Search").performClick()
        compose.onNodeWithText("My comics").assertDoesNotExist()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("My comics").assertIsDisplayed()
    }

    private fun search(query: String) {
        compose.onNodeWithText("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput(query)
        compose.waitUntil(timeoutMillis = 5_000) {
            runCatching { compose.onNodeWithText("Space Duck: The Moon Years").assertIsDisplayed() }.isSuccess
        }
    }
}
