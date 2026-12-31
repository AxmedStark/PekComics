package az.pekstudios.pekcomics.feature.free

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.model.FreeLanguage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
class FreeComicsContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()

    /** The license asks for it. */
    @Test
    fun `it names the author and the license`() {
        show(LOADED)

        compose.onNodeWithText("David Revoy", substring = true).assertIsDisplayed()
        compose.onNodeWithText("CC BY 4.0", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an episode can be downloaded, and a downloaded one can be read`() {
        show(LOADED.copy(downloaded = mapOf(PICNIC.id to ComicId("picnic"))))

        compose.onNodeWithContentDescription("Get Episode 1: Flight").performClick()
        compose.onNodeWithContentDescription("Read Episode 20: Picnic").performClick()

        assertThat(events).containsExactly("get ep01_Flight", "read picnic").inOrder()
    }

    @Test
    fun `during a download its pages are counted, and the rest has to wait`() {
        show(LOADED.copy(download = FreeDownload(FLIGHT.id, pagesDone = 2)))

        compose.onNodeWithText("2 / 5").assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Get Episode 20: Picnic").assertIsNotEnabled()
        compose.onNodeWithText("Language: English").assertIsNotEnabled()
    }

    @Test
    fun `a failed download is explained and can be tried again`() {
        show(LOADED.copy(failedDownload = FailedDownload(FLIGHT.id, DataError.File.TooLarge)))

        compose.onNodeWithText("too large", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Get Episode 1: Flight").assertIsEnabled()
    }

    @Test
    fun `another language can be chosen`() {
        show(LOADED)

        compose.onNodeWithText("Language: English").performClick()
        compose.onNodeWithText("Русский").performClick()

        assertThat(events).containsExactly("language ru")
        compose.onNodeWithText("Русский").assertDoesNotExist()
    }

    @Test
    fun `without the internet it can be tried again or left`() {
        show(FreeComicsUiState(error = DataError.Network))

        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(events).containsExactly("retry", "back").inOrder()
    }

    @Test
    fun `a language without episodes says so`() {
        show(LOADED.copy(episodes = emptyList()))

        compose.onNodeWithText("no episodes", substring = true).assertIsDisplayed()
    }

    private fun show(uiState: FreeComicsUiState) = compose.setContent {
        PekTheme {
            FreeComicsContent(
                uiState = uiState,
                onBackClick = { events += "back" },
                onRetry = { events += "retry" },
                onLanguageClick = { events += "language $it" },
                onDownload = { events += "get ${it.name}" },
                onRead = { events += "read ${it.key}" },
            )
        }
    }

    private companion object {
        val FLIGHT = FreeEpisode("ep01_Flight", "en", "Episode 1: Flight", pageCount = 5, cover = "")
        val PICNIC = FreeEpisode("ep20_Picnic", "en", "Episode 20: Picnic", pageCount = 9, cover = "")
        val LOADED = FreeComicsUiState(
            languages = listOf(FreeLanguage("en", "English"), FreeLanguage("ru", "Русский")),
            episodes = listOf(FLIGHT, PICNIC),
        )
    }
}
