package az.pekstudios.pekcomics

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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

    @get:Rule(order = 0)
    val pastSignIn = PastSignInRule()

    @get:Rule(order = 1)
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

    @Test
    fun `a found series can be followed, and the search shows it`() {
        search("space duck")

        compose.onNodeWithText("Space Duck: The Moon Years").performClick()
        waitFor { compose.onNodeWithText("Follow") }
        compose.onNodeWithText("Follow").performClick()
        waitFor { compose.onNodeWithText("Unfollow") }
        compose.onNodeWithContentDescription("Back").performClick()

        waitFor { compose.onNodeWithContentDescription("Followed") }
        compose.onNodeWithText("Space Duck: The Moon Years").assertIsDisplayed()
    }

    @Test
    fun `a followed series is in its own tab`() {
        search("space duck")
        compose.onNodeWithText("Space Duck: The Moon Years").performClick()
        waitFor { compose.onNodeWithText("Follow") }
        compose.onNodeWithText("Follow").performClick()
        waitFor { compose.onNodeWithText("Unfollow") }
        compose.onNodeWithContentDescription("Back").performClick()

        waitFor { compose.onNodeWithText("Following") }
        compose.onNodeWithText("Following").performClick()

        waitFor { compose.onNodeWithText("#11 ·", substring = true) }
    }

    @Test
    fun `the profile shows who is signed in, and logging out leads to the sign-in page`() {
        compose.onNodeWithText("Profile").performClick()
        waitFor { compose.onNodeWithText("Jane Doe") }
        compose.onNodeWithText("jane@example.com").assertIsDisplayed()

        compose.onNodeWithText("Log Out").performClick()

        waitFor { compose.onNodeWithText("Sign in with Google") }
    }

    @Test
    fun `the account is not deleted without a question`() {
        compose.onNodeWithText("Profile").performClick()
        waitFor { compose.onNodeWithText("Delete account") }

        compose.onNodeWithText("Delete account").performClick()
        waitFor { compose.onNodeWithText("Delete your account?") }
        compose.onNodeWithText("Cancel").performClick()

        compose.onNodeWithText("Delete your account?").assertDoesNotExist()
        compose.onNodeWithText("Jane Doe").assertIsDisplayed()
    }

    @Test
    fun `the privacy policy leads back to the profile`() {
        compose.onNodeWithText("Profile").performClick()
        waitFor { compose.onNodeWithText("Privacy policy") }
        compose.onNodeWithText("Privacy policy").performClick()
        waitFor { compose.onNodeWithText("Your comics") }

        compose.onNodeWithContentDescription("Back").performClick()

        waitFor { compose.onNodeWithText("Jane Doe") }
    }

    private fun waitFor(node: () -> SemanticsNodeInteraction) = compose.waitUntil(timeoutMillis = 5_000) {
        runCatching { node().assertIsDisplayed() }.isSuccess
    }

    private fun search(query: String) {
        compose.onNodeWithText("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput(query)
        waitFor { compose.onNodeWithText("Space Duck: The Moon Years") }
    }
}
