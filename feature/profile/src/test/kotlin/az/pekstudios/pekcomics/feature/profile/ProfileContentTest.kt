package az.pekstudios.pekcomics.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.platform.common.UserAccount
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
    fun `the user can log out`() {
        show()

        compose.onNodeWithText("Log Out").performClick()

        assertThat(taps).containsExactly("out")
    }

    @Test
    fun `the user can delete the account`() {
        show()

        compose.onNodeWithText("Delete account").performClick()

        assertThat(taps).containsExactly("delete")
    }

    @Test
    fun `the page shows the account, the numbers and the version`() {
        val account = UserAccount("Jane Doe", "jane@example.com")
        show(ProfileUiState(account, followedSeries = 12, finishedComics = 34, readPages = 567))

        listOf("Jane Doe", "jane@example.com", "12", "34", "567", "v1.2.3")
            .forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `without a name the email takes its place`() {
        show(ProfileUiState(UserAccount(email = "jane@example.com")))

        compose.onNodeWithText("jane@example.com").assertIsDisplayed()
    }

    private fun show(state: ProfileUiState = ProfileUiState()) = compose.setContent {
        PekTheme {
            ProfileContent(state, "1.2.3", onLogOut = { taps += "out" }, onDeleteAccount = { taps += "delete" })
        }
    }
}
