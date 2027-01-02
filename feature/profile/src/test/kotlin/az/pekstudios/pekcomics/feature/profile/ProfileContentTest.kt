package az.pekstudios.pekcomics.feature.profile

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp")
class ProfileContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    @Test
    fun `who has no account can sign in`() {
        show(isSignedIn = false)

        compose.onNodeWithText("Log Out").assertDoesNotExist()
        compose.onNodeWithText("Sign in").performClick()

        assertThat(taps).containsExactly("in")
    }

    @Test
    fun `who is signed in can log out`() {
        show(isSignedIn = true)

        compose.onNodeWithText("Sign in").assertDoesNotExist()
        compose.onNodeWithText("Log Out").performClick()

        assertThat(taps).containsExactly("out")
    }

    private fun show(isSignedIn: Boolean) = compose.setContent {
        PekTheme { ProfileScreen(isSignedIn, onSignIn = { taps += "in" }, onLogOut = { taps += "out" }) }
    }
}
