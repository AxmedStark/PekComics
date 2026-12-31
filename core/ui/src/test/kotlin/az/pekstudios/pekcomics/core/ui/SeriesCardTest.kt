package az.pekstudios.pekcomics.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SeriesCardTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `says who publishes the series and since when`() {
        show(Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics", startYear = 2019))

        compose.onNodeWithText("Space Duck").assertIsDisplayed()
        compose.onNodeWithText("Sample Comics · 2019").assertIsDisplayed()
    }

    @Test
    fun `leaves out what is not known`() {
        show(Series(SeriesId("1"), "Space Duck", startYear = 2019))

        compose.onNodeWithText("2019").assertIsDisplayed()
    }

    @Test
    fun `without a cover it shows the first letter`() {
        show(Series(SeriesId("1"), "space Duck"))

        compose.onNodeWithText("S").assertIsDisplayed()
    }

    @Test
    fun `only a followed series is marked`() {
        compose.setContent {
            PekTheme {
                Column {
                    SeriesCard(Series(SeriesId("1"), "Space Duck"), isFollowed = true)
                    SeriesCard(Series(SeriesId("2"), "Moon Frog"))
                }
            }
        }

        compose.onAllNodesWithContentDescription("Followed").assertCountEquals(1)
    }

    @Test
    fun `a note takes the place of the publisher`() {
        val series = Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics")
        compose.setContent { PekTheme { SeriesCard(series, note = "#4") } }

        compose.onNodeWithText("#4").assertIsDisplayed()
        compose.onNodeWithText("Sample Comics").assertDoesNotExist()
    }

    @Test
    fun `it can be tapped`() {
        var clicks = 0
        compose.setContent { PekTheme { SeriesCard(Series(SeriesId("1"), "Space Duck"), onClick = { clicks++ }) } }

        compose.onNodeWithText("Space Duck").performClick()

        assertThat(clicks).isEqualTo(1)
    }

    private fun show(series: Series) = compose.setContent { PekTheme { SeriesCard(series) } }
}
