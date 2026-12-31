package az.pekstudios.pekcomics.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SearchContentTest {

    @get:Rule
    val compose = createComposeRule()

    private var query by mutableStateOf("")
    private var retries = 0
    private val opened = mutableListOf<SeriesId>()

    @Test
    fun `typing changes the query`() {
        show(SearchUiState.Idle)
        compose.onNodeWithText("Type at least 3 characters to search.").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextInput("duck")

        assertThat(query).isEqualTo("duck")
    }

    @Test
    fun `the clear button empties the field and keeps it ready for typing`() {
        query = "duck"
        show(SearchUiState.Idle)

        compose.onNodeWithContentDescription("Clear search").performClick()

        assertThat(query).isEmpty()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithContentDescription("Clear search").assertDoesNotExist()
    }

    @Test
    fun `shows the series`() {
        show(SearchUiState.Success(listOf(Series(SeriesId("1"), "Space Duck"))))

        compose.onNodeWithText("Space Duck").assertIsDisplayed()
    }

    @Test
    fun `a series can be opened, and a followed one is marked`() {
        show(SearchUiState.Success(listOf(Series(SeriesId("1"), "Space Duck"))), followed = setOf(SeriesId("1")))

        compose.onNodeWithContentDescription("Followed").assertIsDisplayed()
        compose.onNodeWithText("Space Duck").performClick()

        assertThat(opened).containsExactly(SeriesId("1"))
    }

    @Test
    fun `says that nothing was found`() {
        show(SearchUiState.Empty("zzz"))

        compose.onNodeWithText("No comics match “zzz”.").assertIsDisplayed()
    }

    @Test
    fun `an error can be tried again`() {
        show(SearchUiState.Error(DataError.Network))

        compose.onNodeWithText("Retry").performClick()

        assertThat(retries).isEqualTo(1)
    }

    private fun show(state: SearchUiState, followed: Set<SeriesId> = emptySet()) = compose.setContent {
        PekTheme {
            SearchContent(
                query = query,
                uiState = state,
                followed = followed,
                onQueryChange = { query = it },
                onRetry = { retries++ },
                onSeriesClick = { opened += it },
            )
        }
    }
}
