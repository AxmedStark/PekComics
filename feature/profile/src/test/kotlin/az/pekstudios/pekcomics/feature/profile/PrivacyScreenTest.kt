package az.pekstudios.pekcomics.feature.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** With a large font, because the text must stay within reach. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp", fontScale = 2f)
class PrivacyScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var backs = 0

    @Test
    fun `it says what happens with the comics, the account and the free comics, and how to delete`() {
        show()

        listOf("Your comics", "Your account", "Series you follow", "Free comics", "Ads and tracking", "Deleting")
            .forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        listOf("stay on your phone", "email address", "peppercarrot.com", "\"Delete account\" in your profile")
            .forEach { compose.onNodeWithText(it, substring = true).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun `back closes it`() {
        show()

        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(backs).isEqualTo(1)
    }

    private fun show() = compose.setContent {
        PekTheme { PrivacyScreen(onBackClick = { backs++ }) }
    }
}
