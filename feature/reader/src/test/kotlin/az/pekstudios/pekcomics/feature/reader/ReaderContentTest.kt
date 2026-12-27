package az.pekstudios.pekcomics.feature.reader

import android.graphics.drawable.ColorDrawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.pekcomics.core.testing.repository.FakeComicRepository.Companion.COMIC
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.theme.PekTheme
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.SuccessResult
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ReaderContentTest {

    @get:Rule
    val compose = createComposeRule()

    private var uiState by mutableStateOf(ReaderUiState(comic = COMIC, startPage = 7))
    private val shownPages = mutableListOf<Int>()
    private var backClicks = 0
    private var retries = 0

    private val loadedPages = CopyOnWriteArrayList<ComicPage>()

    @Volatile
    private var brokenPage: Int? = null

    @Before
    fun `load blue pages`() {
        val pages = Interceptor { chain ->
            val page = chain.request.data as ComicPage
            loadedPages += page
            if (page.index == brokenPage) {
                ErrorResult(null, chain.request, ComicPageException(DataError.File.Damaged))
            } else {
                SuccessResult(ColorDrawable(0xFF3F51B5.toInt()), chain.request, DataSource.MEMORY)
            }
        }
        Coil.setImageLoader(
            ImageLoader.Builder(ApplicationProvider.getApplicationContext()).components { add(pages) }.build(),
        )
    }

    @After
    fun `forget the blue pages`() = Coil.reset()

    @Test
    fun `the comic goes on at the page where the user stopped`() {
        show()

        compose.onNodeWithContentDescription("Page 8").assertIsDisplayed()
        compose.onNodeWithText("8 / 20").assertIsDisplayed()
        compose.onNodeWithText("Space Duck 01").assertIsDisplayed()
        assertThat(loadedPages).contains(ComicPage(COMIC.id, 7))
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
    fun `a tap hides everything but the page, another one brings it back`() {
        show()

        compose.onNodeWithContentDescription("Page 8").performClick()
        compose.onNodeWithText("8 / 20").assertDoesNotExist()
        compose.onNodeWithContentDescription("Page 8").assertIsDisplayed()

        compose.onNodeWithContentDescription("Page 8").performClick()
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
        brokenPage = 7
        show()
        compose.onNodeWithText("This file is damaged", substring = true).assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeLeft() }

        compose.onNodeWithContentDescription("Page 9").assertIsDisplayed()
        compose.onNodeWithText("This file is damaged", substring = true).assertIsNotDisplayed()
    }

    @Test
    fun `a broken page can be tried again`() {
        brokenPage = 7
        show()

        brokenPage = null
        compose.onNodeWithText("Retry").performClick()

        compose.onNodeWithText("Retry").assertDoesNotExist()
        assertThat(loadedPages.count { it.index == 7 }).isEqualTo(2)
    }

    private fun show() {
        compose.setContent {
            PekTheme {
                ReaderContent(
                    uiState = uiState,
                    onBackClick = { backClicks++ },
                    onRetry = { retries++ },
                    onPageShown = { shownPages += it },
                )
            }
        }
        compose.waitForIdle()
    }
}
