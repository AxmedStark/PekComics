package az.pekstudios.pekcomics.feature.series

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesDetails
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp")
class SeriesContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val clicks = mutableListOf<String>()
    private val duck = SeriesDetails(Series(SeriesId("1"), "Space Duck"), about = "A duck flies to the moon.")

    @Test
    fun `shows the issues with their dates`() {
        show(
            SeriesUiState(
                details = duck,
                coming = listOf(Issue("3", "The Landing", LocalDate.of(2027, 1, 14)), Issue("4")),
                out = listOf(Issue("2", releaseDate = LocalDate.of(2026, 12, 17))),
            ),
        )

        listOf(
            "Space Duck", "A duck flies to the moon.",
            "Coming", "#3 · The Landing", "Jan 14, 2027", "#4", "No date yet",
            "Out now", "#2", "Dec 17, 2026",
        ).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `only a number gets a number sign`() {
        show(SeriesUiState(details = duck, coming = listOf(Issue("Annual 1"), Issue("1/2"))))

        compose.onNodeWithText("Annual 1").assertIsDisplayed()
        compose.onNodeWithText("#1/2").assertIsDisplayed()
    }

    @Test
    fun `a part without issues has no title`() {
        show(SeriesUiState(details = duck, out = listOf(Issue("1", releaseDate = LocalDate.of(2026, 12, 17)))))

        compose.onNodeWithText("Out now").assertIsDisplayed()
        compose.onNodeWithText("Coming").assertDoesNotExist()
    }

    @Test
    fun `says that no issues are known`() {
        show(SeriesUiState(details = duck))

        compose.onNodeWithText("No issues are known yet.").assertIsDisplayed()
    }

    @Test
    fun `the button follows the series`() {
        show(SeriesUiState(details = duck))

        compose.onNodeWithText("Follow").performClick()

        assertThat(clicks).containsExactly("follow")
    }

    @Test
    fun `a followed series can be left, and an error is shown`() {
        show(SeriesUiState(details = duck, isFollowed = true, followError = DataError.Network))

        compose.onNodeWithText("Unfollow").assertIsDisplayed()
        compose.onNodeWithText("No internet", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an error can be tried again, or left`() {
        show(SeriesUiState(error = DataError.Network))
        compose.onNodeWithText("Follow").assertDoesNotExist()

        compose.onNodeWithText("Retry").performClick()
        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(clicks).containsExactly("retry", "back").inOrder()
    }

    private fun show(state: SeriesUiState) = compose.setContent {
        PekTheme {
            SeriesContent(
                uiState = state,
                onBackClick = { clicks += "back" },
                onRetry = { clicks += "retry" },
                onFollow = { clicks += "follow" },
            )
        }
    }
}
