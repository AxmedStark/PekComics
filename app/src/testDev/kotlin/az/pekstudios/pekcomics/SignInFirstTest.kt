package az.pekstudios.pekcomics

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The first open of the dev app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@Suppress("FunctionNaming") // detekt knows only the folder "test".
class SignInFirstTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before
    fun setUp() = startFirebase()

    @Test
    fun `the app opens with the sign-in page, and there is no way around it`() {
        launch(Intent()).use {
            waitFor("Sign in with Google")

            compose.onNodeWithText("This week").assertDoesNotExist()
            compose.onAllNodes(hasClickAction()).assertCountEquals(2)
            compose.onNodeWithText("Privacy policy").assertHasClickAction()
        }
    }

    @Test
    fun `the privacy policy can be read before signing in, and leads nowhere else`() {
        launch(Intent()).use {
            waitFor("Privacy policy")
            compose.onNodeWithText("Privacy policy").performClick()
            waitFor("Your comics")

            compose.onNodeWithContentDescription("Back").performClick()

            waitFor("Sign in with Google")
        }
    }

    @Test
    fun `a comic from another app needs no sign-in`() {
        val gone = Intent(
            Intent.ACTION_VIEW,
        ).setDataAndType(Uri.parse("content://files.example/gone"), "application/x-cbz")
        launch(gone).use {
            waitFor("Retry")
            compose.onNodeWithText("Sign in with Google").assertDoesNotExist()

            compose.onNodeWithContentDescription("Back").performClick()

            waitFor("Sign in with Google")
        }
    }

    private fun launch(intent: Intent): ActivityScenario<MainActivity> =
        ActivityScenario.launch(intent.setClass(app, MainActivity::class.java))

    private fun waitFor(text: String) = compose.waitUntil(timeoutMillis = 5_000) {
        runCatching { compose.onNodeWithText(text).assertIsDisplayed() }.isSuccess
    }
}
