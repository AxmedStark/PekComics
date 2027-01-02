package az.pekstudios.pekcomics.feature.following

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.model.SeriesIssue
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
class FollowingContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val duck = Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics", startYear = 2019)
    private var retries = 0
    private val opened = mutableListOf<SeriesId>()

    @Test
    fun `shows what comes next, and opens its series`() {
        show(FollowingUiState(coming = listOf(SeriesIssue(duck, ISSUE)), series = listOf(duck)))

        compose.onNodeWithText("#4 · Jan 14, 2027").assertIsDisplayed()
        compose.onNodeWithText("Space Duck").performClick()

        assertThat(opened).containsExactly(SeriesId("1"))
    }

    @Test
    fun `the second list has all followed series`() {
        show(FollowingUiState(series = listOf(duck)))
        compose.onNodeWithText("No new issues are announced for the series you follow.").assertIsDisplayed()

        compose.onNodeWithText("Series").performClick()
        compose.onNodeWithText("Sample Comics · 2019").assertIsDisplayed()
        compose.onNodeWithText("Space Duck").performClick()

        assertThat(opened).containsExactly(SeriesId("1"))
    }

    @Test
    fun `says how to follow the first series`() {
        show(FollowingUiState())

        compose.onNodeWithText("You don't follow any series yet.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an error does not hide the rest`() {
        show(
            FollowingUiState(
                coming = listOf(SeriesIssue(duck, ISSUE)),
                series = listOf(duck),
                error = DataError.Network,
            ),
        )

        compose.onNodeWithText("Space Duck").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()

        assertThat(retries).isEqualTo(1)
    }

    @Test
    fun `an error without any series does not say that nothing is followed`() {
        show(FollowingUiState(error = DataError.Network))

        compose.onNodeWithText("Retry").assertIsDisplayed()
        compose.onNodeWithText("You don't follow any series yet.", substring = true).assertDoesNotExist()
    }

    private fun show(state: FollowingUiState) = compose.setContent {
        PekTheme { FollowingContent(state, onRetry = { retries++ }, onSeriesClick = { opened += it }) }
    }

    private companion object {
        val ISSUE = Issue("4", releaseDate = LocalDate.of(2027, 1, 14))
    }
}
