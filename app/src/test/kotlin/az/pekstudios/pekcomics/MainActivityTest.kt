package az.pekstudios.pekcomics

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** With the real application and manifest, so it also covers Hilt and the theme. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `the app starts and says its name`() {
        compose.onNodeWithText("PekComics").assertIsDisplayed()
        compose.onNodeWithText("Comics are coming soon.").assertIsDisplayed()
    }
}
