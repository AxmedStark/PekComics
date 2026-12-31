package az.pekstudios.pekcomics.core.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.ui.theme.PekTheme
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

    private fun show(series: Series) = compose.setContent { PekTheme { SeriesCard(series) } }
}
