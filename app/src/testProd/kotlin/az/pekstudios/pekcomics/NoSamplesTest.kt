package az.pekstudios.pekcomics

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Made-up comics must never reach Google Play. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@Suppress("FunctionNaming") // detekt knows only the folder "test".
class NoSamplesTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `there is no search as long as there is no server`() {
        compose.onNodeWithText("My comics").assertIsDisplayed()
        compose.onNodeWithText("Search").assertDoesNotExist()
    }

    @Test
    fun `the made-up comics are not in the app`() {
        val error = assertThrows(ClassNotFoundException::class.java) {
            Class.forName("az.pekstudios.pekcomics.core.samples.SampleSeriesRepository")
        }
        assertThat(error).hasMessageThat().contains("SampleSeriesRepository")
    }
}
