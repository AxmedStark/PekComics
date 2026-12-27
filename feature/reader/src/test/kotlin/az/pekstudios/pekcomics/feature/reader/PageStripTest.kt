package az.pekstudios.pekcomics.feature.reader

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.pekcomics.core.model.ReadingDirection
import az.pekstudios.pekcomics.core.testing.repository.FakeComicRepository.Companion.COMIC
import az.pekstudios.platform.ui.theme.PekTheme
import coil.size.Dimension
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A webtoon in the reader. The screen is 720 wide and 1280 high, so an usual page here is 1080 high. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class PageStripTest {

    @get:Rule(order = 0)
    val pages = FakePages()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var uiState by mutableStateOf(
        ReaderUiState(comic = COMIC, startPage = 7, direction = ReadingDirection.TOP_TO_BOTTOM),
    )
    private val shownPages = mutableListOf<Int>()

    @Test
    fun `a webtoon goes on at the page where the user stopped`() {
        show()

        compose.onNodeWithContentDescription("Page 8").assertTopPositionInRootIsEqualTo(0.dp)
        compose.onNodeWithText("8 / 20").assertIsDisplayed()
        assertThat(shownPages).containsExactly(7)
    }

    @Test
    fun `the pages follow each other without a gap`() {
        show()
        compose.onNodeWithContentDescription("Page 9").assertTopPositionInRootIsEqualTo(540.dp)

        scrollBy(1080f)

        compose.onNodeWithContentDescription("Page 9").assertTopPositionInRootIsEqualTo(0.dp)
        compose.onNodeWithText("9 / 20").assertIsDisplayed()
        assertThat(shownPages).containsExactly(7, 8).inOrder()
    }

    @Test
    fun `the last page counts at the end, however short it is`() {
        pages.shapeOf = { index -> if (index == 19) 200 to 10 else 200 to 300 }
        show()

        scrollBy(100_000f)

        compose.onNodeWithText("20 / 20").assertIsDisplayed()
        assertThat(shownPages.last()).isEqualTo(19)
    }

    /** Or a webtoon of short pages would go on a little every time it is opened. */
    @Test
    fun `opening a webtoon does not move it on`() {
        pages.shapeOf = { 200 to 50 }

        show()

        compose.onNodeWithText("8 / 20").assertIsDisplayed()
        assertThat(shownPages).containsExactly(7)
    }

    /** Pages are loaded one screen ahead as well, but Compose does not do that in a test like this. */
    @Test
    fun `a long webtoon is not loaded all at once`() {
        pages.stillLoading = CompletableDeferred()

        show()

        assertThat(pages.loaded).containsExactly(ComicPage(COMIC.id, 7))
    }

    /** Before a page is loaded nobody knows how long it is. */
    @Test
    fun `a page that loads above does not push away what the user reads`() {
        pages.shapeOf = { 200 to 1000 }
        show()
        pages.stillLoading = CompletableDeferred()
        scrollBy(-300f)
        compose.onNodeWithContentDescription("Page 8").assertTopPositionInRootIsEqualTo(150.dp)

        pages.stillLoading?.complete(Unit)
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Page 8").assertTopPositionInRootIsEqualTo(150.dp)
        compose.onNodeWithContentDescription("Page 7").assertTopPositionInRootIsEqualTo((150 - 1800).dp)
    }

    @Test
    fun `a short page that loads above does not pull down what the user reads`() {
        pages.shapeOf = { 200 to 50 }
        show()
        pages.stillLoading = CompletableDeferred()
        scrollBy(-300f)

        pages.stillLoading?.complete(Unit)
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Page 8").assertTopPositionInRootIsEqualTo(150.dp)
        compose.onNodeWithContentDescription("Page 7").assertTopPositionInRootIsEqualTo(60.dp)
    }

    /** Going down, the user has not seen the page yet and starts at its top. */
    @Test
    fun `a page that loads below grows downwards`() {
        pages.shapeOf = { 200 to 1000 }
        show()
        pages.stillLoading = CompletableDeferred()
        scrollBy(3600f + 100f)

        pages.stillLoading?.complete(Unit)
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Page 9").assertTopPositionInRootIsEqualTo((-50).dp)
    }

    @Test
    fun `a page as thin as a thread is no problem`() {
        pages.shapeOf = { 1 to 5_000 }

        show()

        compose.onNodeWithContentDescription("Page 8").assertIsDisplayed()
    }

    @Test
    fun `a page is loaded as wide as the screen`() {
        show()

        assertThat(pages.loadedSize?.width).isEqualTo(Dimension(720))
    }

    @Test
    fun `a broken page does not stop the others, and can be tried again`() {
        pages.brokenPage = 7
        show()
        compose.onNodeWithText("This file is damaged", substring = true).assertIsDisplayed()

        pages.brokenPage = null
        compose.onNodeWithText("Retry").performClick()

        compose.onNodeWithText("Retry").assertDoesNotExist()
        compose.onNodeWithContentDescription("Page 9").assertTopPositionInRootIsEqualTo(540.dp)
    }

    @Test
    fun `a tap hides everything but the pages, another one brings it back`() {
        show()

        compose.onNodeWithContentDescription("Page 8").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("8 / 20").assertDoesNotExist()

        compose.onNodeWithContentDescription("Page 8").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("8 / 20").assertIsDisplayed()
    }

    @Test
    fun `the direction can change in the middle of a comic`() {
        uiState = uiState.copy(direction = ReadingDirection.LEFT_TO_RIGHT)
        show()
        compose.onRoot().performTouchInput { swipeLeft() }

        choose("Top to bottom (webtoon)")
        compose.onNodeWithContentDescription("Page 9").assertTopPositionInRootIsEqualTo(0.dp)
        compose.onNodeWithText("9 / 20").assertIsDisplayed()

        scrollBy(1080f)
        choose("Left to right")
        compose.onNodeWithText("10 / 20").assertIsDisplayed()
        compose.onNodeWithContentDescription("Page 10").assertIsDisplayed()
    }

    @Test
    fun `turning the phone stays on the page`() {
        val phone = StateRestorationTester(compose)
        phone.setContent { Reader() }
        scrollBy(1080f)

        phone.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("9 / 20").assertIsDisplayed()
        compose.onNodeWithContentDescription("Page 9").assertTopPositionInRootIsEqualTo(0.dp)
    }

    /** In pixels. A finger would go on a little after it is lifted. */
    private fun scrollBy(distance: Float) {
        compose.onNode(hasScrollToIndexAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, distance) }
        compose.waitForIdle()
    }

    private fun choose(direction: String) {
        compose.onNodeWithContentDescription("Reading direction").performClick()
        compose.onNodeWithText(direction).performClick()
        compose.waitForIdle()
    }

    private fun show() {
        compose.setContent { Reader() }
        compose.waitForIdle()
    }

    @Composable
    private fun Reader() = PekTheme {
        ReaderContent(
            uiState = uiState,
            onBackClick = {},
            onRetry = {},
            onPageShown = { shownPages += it },
            onDirectionChosen = { uiState = uiState.copy(direction = it) },
        )
    }
}
