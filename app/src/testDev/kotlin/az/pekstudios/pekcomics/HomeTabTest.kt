package az.pekstudios.pekcomics

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Where the dev app starts, with its made-up comics. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@Suppress("FunctionNaming") // detekt knows only the folder "test".
class HomeTabTest {

    @get:Rule(order = 0)
    val pastSignIn = PastSignInRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `the app starts with the new comics, which lead to their series and back`() {
        // Which ones depends on the day.
        waitFor { compose.onAllNodesWithText(" · Sample", substring = true).onFirst() }
        compose.onNodeWithText("This week").assertIsSelected()

        compose.onAllNodesWithText(" · Sample", substring = true).onFirst().performClick()
        waitFor { compose.onNodeWithText("Follow") }
        compose.onNodeWithContentDescription("Back").performClick()

        waitFor { compose.onNodeWithText("This week") }
    }

    private fun waitFor(node: () -> SemanticsNodeInteraction) = compose.waitUntil(timeoutMillis = 5_000) {
        runCatching { node().assertIsDisplayed() }.isSuccess
    }
}
