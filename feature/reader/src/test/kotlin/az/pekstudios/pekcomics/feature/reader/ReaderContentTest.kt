package az.pekstudios.pekcomics.feature.reader

import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.LayoutDirection
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.pekcomics.core.model.ReadingDirection
import az.pekstudios.pekcomics.core.testing.repository.FakeComicRepository.Companion.COMIC
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import coil.size.Dimension
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ReaderContentTest {

    @get:Rule(order = 0)
    val pages = FakePages()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var uiState by mutableStateOf(ReaderUiState(comic = COMIC, startPage = 7))
    private val shownPages = mutableListOf<Int>()
    private var backClicks = 0
    private var retries = 0
    private var layoutDirection = LayoutDirection.Ltr

    @Test
    fun `the comic goes on at the page where the user stopped`() {
        show()

        compose.onNodeWithContentDescription("Page 8").assertIsDisplayed()
        compose.onNodeWithText("8 / 20").assertIsDisplayed()
        compose.onNodeWithText("Space Duck 01").assertIsDisplayed()
        assertThat(pages.loaded).contains(ComicPage(COMIC.id, 7))
    }

    @Test
    fun `swiping turns the pages`() {
        show()

        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("9 / 20").assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText("8 / 20").assertIsDisplayed()

        assertThat(shownPages).containsExactly(7, 8, 7).inOrder()
    }

    @Test
    fun `the next page of a manga is on the left`() {
        uiState = uiState.copy(direction = ReadingDirection.RIGHT_TO_LEFT)
        show()

        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText("9 / 20").assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("8 / 20").assertIsDisplayed()
    }

    @Test
    fun `an Arabic phone does not turn a comic around`() {
        layoutDirection = LayoutDirection.Rtl
        show()

        compose.onRoot().performTouchInput { swipeLeft() }

        compose.onNodeWithText("9 / 20").assertIsDisplayed()
    }

    @Test
    fun `choosing the direction of a manga stays on the page`() {
        show()
        compose.onRoot().performTouchInput { swipeLeft() }

        compose.onNodeWithContentDescription("Reading direction").performClick()
        compose.onNodeWithText("Left to right").assertIsSelected()
        compose.onNodeWithText("Right to left (manga)").assertIsNotSelected().performClick()

        compose.onNodeWithText("Right to left (manga)").assertDoesNotExist()
        compose.onNodeWithText("9 / 20").assertIsDisplayed()
        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText("10 / 20").assertIsDisplayed()
    }

    @Test
    fun `a tap hides everything but the page, another one brings it back`() {
        show()

        tapPage()
        compose.onNodeWithText("8 / 20").assertDoesNotExist()
        compose.onNodeWithContentDescription("Page 8").assertIsDisplayed()

        tapPage()
        compose.onNodeWithText("8 / 20").assertIsDisplayed()
    }

    @Test
    fun `the arrow leads back`() {
        show()

        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(backClicks).isEqualTo(1)
    }

    @Test
    fun `a comic that can't be opened says why`() {
        uiState = ReaderUiState(error = DataError.File.Damaged)
        show()

        compose.onNodeWithText("This file is damaged", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        assertThat(retries).isEqualTo(1)
    }

    @Test
    fun `one broken page does not stop the others`() {
        pages.brokenPage = 7
        show()
        compose.onNodeWithText("This file is damaged", substring = true).assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeLeft() }

        compose.onNodeWithContentDescription("Page 9").assertIsDisplayed()
        compose.onNodeWithText("This file is damaged", substring = true).assertIsNotDisplayed()
    }

    @Test
    fun `a broken page can be tried again`() {
        pages.brokenPage = 7
        show()

        pages.brokenPage = null
        compose.onNodeWithText("Retry").performClick()

        compose.onNodeWithText("Retry").assertDoesNotExist()
        assertThat(pages.loaded.count { it.index == 7 }).isEqualTo(2)
    }

    @Test
    fun `hiding the title hides the bars of the phone too`() {
        show()
        assertThat(areSystemBarsShown()).isTrue()

        tapPage()
        assertThat(areSystemBarsShown()).isFalse()

        tapPage()
        assertThat(areSystemBarsShown()).isTrue()
    }

    @Test
    fun `leaving the reader brings the bars of the phone back`() {
        show()
        tapPage()

        uiState = ReaderUiState()
        compose.waitForIdle()

        assertThat(areSystemBarsShown()).isTrue()
    }

    /** The screen is 720 wide. */
    @Test
    fun `a page is sharp when it is zoomed in`() {
        show()

        assertThat(pages.loadedSize?.width).isEqualTo(Dimension(1440))
    }

    @Test
    fun `a page that is zoomed in moves first, and turns at its edge`() {
        show()
        compose.onRoot().performTouchInput { doubleClick() }

        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("8 / 20").assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeLeft() }
        compose.onNodeWithText("9 / 20").assertIsDisplayed()
    }

    @Test
    fun `two fingers zoom in`() {
        show()
        compose.onRoot().performTouchInput {
            val near = Offset(50f, 0f)
            val far = Offset(150f, 0f)
            pinch(start0 = center - near, end0 = center - far, start1 = center + near, end1 = center + far)
        }

        compose.onRoot().performTouchInput { swipeLeft() }

        compose.onNodeWithText("8 / 20").assertIsDisplayed()
    }

    @Test
    fun `a page is whole again when the user comes back to it`() {
        show()
        compose.onRoot().performTouchInput { doubleClick() }
        repeat(2) { compose.onRoot().performTouchInput { swipeLeft() } }
        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText("8 / 20").assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeLeft() }

        compose.onNodeWithText("9 / 20").assertIsDisplayed()
    }

    /** One tap only counts when no second one follows. */
    private fun tapPage() {
        compose.onNodeWithContentDescription("Page 8").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun areSystemBarsShown() =
        compose.activity.window.decorView.rootWindowInsets.isVisible(WindowInsets.Type.statusBars())

    private fun show() {
        compose.setContent {
            PekTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    ReaderContent(
                        uiState = uiState,
                        onBackClick = { backClicks++ },
                        onRetry = { retries++ },
                        onPageShown = { shownPages += it },
                        onDirectionChosen = { uiState = uiState.copy(direction = it) },
                    )
                }
            }
        }
        compose.waitForIdle()
    }
}
