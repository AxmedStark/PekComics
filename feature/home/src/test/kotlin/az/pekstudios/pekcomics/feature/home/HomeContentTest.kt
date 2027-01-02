package az.pekstudios.pekcomics.feature.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
class HomeContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<Any?>()

    @Test
    fun `shows what comes out on which day, and opens its series`() {
        show(STATE)

        compose.onNodeWithText("Today").assertIsDisplayed()
        compose.onNodeWithText("Thursday, January 7").assertIsDisplayed()
        compose.onNodeWithText("#4 · The Way Home · Duck Press").assertIsDisplayed()
        compose.onNodeWithText("#8").assertIsDisplayed()
        compose.onNodeWithText("Space Duck").performClick()

        assertThat(taps).containsExactly(DUCK.id)
    }

    @Test
    fun `a followed series is marked`() {
        show(STATE.copy(followed = setOf(DUCK.id)))

        compose.onNodeWithContentDescription("Followed").assertIsDisplayed()
    }

    @Test
    fun `the other week can be chosen`() {
        show(STATE)
        compose.onNodeWithText("This week").assertIsSelected()

        compose.onNodeWithText("Next week").performClick()

        assertThat(taps).containsExactly(Week.NEXT)
    }

    @Test
    fun `a publisher can be chosen, and all of them`() {
        show(STATE.copy(publisher = "Duck Press"))
        compose.onNodeWithText("Duck Press").assertIsSelected()

        compose.onNodeWithText("Frog Books").performClick()
        compose.onNodeWithText("All").performClick()

        assertThat(taps).containsExactly("Frog Books", null).inOrder()
    }

    @Test
    fun `an empty week says so`() {
        show(HomeUiState(week = Week.NEXT))

        compose.onNodeWithText("No new comics are known for next week.").assertIsDisplayed()
    }

    @Test
    fun `an empty week of a publisher names it`() {
        show(HomeUiState(publishers = listOf("Duck Press"), publisher = "Duck Press"))

        compose.onNodeWithText("Duck Press has no new comics this week.").assertIsDisplayed()
    }

    @Test
    fun `an error does not hide the comics`() {
        show(STATE.copy(error = DataError.Network))

        compose.onNodeWithText("Space Duck").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()

        assertThat(taps).containsExactly("retry")
    }

    @Test
    fun `an error without comics does not say that there are none`() {
        show(HomeUiState(error = DataError.Network))

        compose.onNodeWithText("Retry").assertIsDisplayed()
        compose.onNodeWithText("No new comics", substring = true).assertDoesNotExist()
    }

    private fun show(state: HomeUiState) = compose.setContent {
        PekTheme {
            HomeContent(
                state,
                HomeActions(
                    onWeek = { taps += it },
                    onPublisher = { taps += it },
                    onSeries = { taps += it },
                    onRetry = { taps += "retry" },
                ),
            )
        }
    }

    private companion object {
        val DUCK = Series(SeriesId("1"), "Space Duck", publisher = "Duck Press")
        val FROG = Series(SeriesId("2"), "Moon Frog")
        val WEDNESDAY: LocalDate = LocalDate.of(2027, 1, 6)
        val STATE = HomeUiState(
            publishers = listOf("Duck Press", "Frog Books"),
            days = listOf(
                Day(WEDNESDAY, isToday = true, listOf(SeriesIssue(DUCK, Issue("4", "The Way Home", WEDNESDAY)))),
                Day(
                    WEDNESDAY.plusDays(1),
                    isToday = false,
                    listOf(SeriesIssue(FROG, Issue("8", releaseDate = WEDNESDAY.plusDays(1)))),
                ),
            ),
        )
    }
}
