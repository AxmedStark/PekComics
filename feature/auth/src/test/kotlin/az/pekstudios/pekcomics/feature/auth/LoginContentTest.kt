package az.pekstudios.pekcomics.feature.auth

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp")
class LoginContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    @Test
    fun `a failed sign-in says why and can be tried again`() {
        show(LoginUiState(error = DataError.Auth.InvalidCredentials))

        compose.onNodeWithText("Google could not confirm this account. Please try again.").assertIsDisplayed()
        compose.onNodeWithText("Sign in with Google").performClick()

        assertThat(taps).containsExactly("in")
    }

    @Test
    fun `the privacy policy can be read before signing in`() {
        show(LoginUiState())

        compose.onNodeWithText("Privacy policy").performClick()

        assertThat(taps).containsExactly("privacy")
    }

    @Test
    fun `while Google is asked there is no second sign-in`() {
        show(LoginUiState(isSubmitting = true))

        compose.onNodeWithText("Sign in with Google").assertDoesNotExist()
        compose.onAllNodes(hasClickAction()).assertCountEquals(1)
        compose.onNodeWithText("Privacy policy").assertHasClickAction()
    }

    private fun show(state: LoginUiState) = compose.setContent {
        PekTheme { LoginContent(state, onSignIn = { taps += "in" }, onPrivacyPolicy = { taps += "privacy" }) }
    }
}
