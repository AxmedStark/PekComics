package az.pekstudios.pekcomics.feature.profile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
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

    @Test
    fun `the privacy policy can be opened`() {
        show()

        compose.onNodeWithText("Privacy policy").performClick()

        assertThat(taps).containsExactly("privacy")
    }

    /** Their licenses ask for it. */
    @Test
    fun `the credits name whose work is in the app, and link to it`() {
        val opened = mutableListOf<String>()
        val browser = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        compose.setContent {
            PekTheme { CompositionLocalProvider(LocalUriHandler provides browser) { Credits() } }
        }

        compose.onNodeWithText("Credits").assertIsDisplayed()
        listOf("David Revoy", "CC BY 4.0", "libarchive").forEach(::tapLink)

        assertThat(opened).containsExactly(
            "https://www.peppercarrot.com",
            "https://creativecommons.org/licenses/by/4.0/",
            "https://github.com/libarchive/libarchive/blob/master/COPYING",
        ).inOrder()
    }

    @Test
    fun `the page ends with the credits`() {
        show()

        compose.onNodeWithText("Credits").performScrollTo().assertIsDisplayed()
    }

    private fun tapLink(name: String) {
        val node = compose.onNodeWithText(name, substring = true)
        val text = node.fetchSemanticsNode().config[SemanticsProperties.Text].first()
        node.performFirstLinkClick { text.substring(it.start, it.end) == name }
    }

    private fun show(state: ProfileUiState = ProfileUiState()) = compose.setContent {
        PekTheme {
            ProfileContent(state, "1.2.3", onLogOut = {
                taps += "out"
            }, onDeleteAccount = { taps += "delete" }, onPrivacyPolicy = {
                taps +=
                    "privacy"
            })
        }
    }
}
