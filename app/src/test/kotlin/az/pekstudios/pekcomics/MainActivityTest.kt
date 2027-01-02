package az.pekstudios.pekcomics

import androidx.activity.compose.setContent
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.ui.theme.PekTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/** With the real application and manifest, so it also covers Hilt and the theme. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityTest {

    @get:Rule(order = 0)
    val pastSignIn = PastSignInRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private lateinit var navController: NavHostController

    @Test
    fun `the comics ask for a folder`() {
        compose.openComicsTab()
        compose.onNodeWithText("My comics").assertIsDisplayed()
        compose.waitUntil { compose.onNodeWithText("Choose a folder").isShown() }
    }

    /** Android's addresses are full of signs that mean something in a route. */
    @Test
    fun `the reader gets the address of the comic unchanged`() {
        openReader()

        assertThat(navController.currentBackStackEntry?.comicId()).isEqualTo(COMIC)
    }

    @Test
    fun `the arrow of the reader leads back to the comics`() {
        openReader()

        compose.onNodeWithContentDescription("Back").performClick()

        compose.openComicsTab()
        compose.onNodeWithText("My comics").assertIsDisplayed()
    }

    @Test
    fun `leaving the reader twice does not leave an empty screen`() {
        openReader()

        compose.runOnUiThread { repeat(2) { navController.leaveReader() } }

        compose.openComicsTab()
        compose.onNodeWithText("My comics").assertIsDisplayed()
    }

    /** Two quick taps on a comic. */
    @Test
    fun `the same comic opens only once`() {
        openReader()
        compose.runOnUiThread { navController.openReader(COMIC) }
        compose.runOnUiThread { navController.leaveReader() }

        compose.openComicsTab()
        compose.onNodeWithText("My comics").assertIsDisplayed()
    }

    /** The test must not ask the real site, so there is no internet. */
    @Test
    fun `the free comics open from the comics, and lead back`() {
        val proxies = ProxySelector.getDefault()
        ProxySelector.setDefault(NoInternet)
        try {
            compose.openComicsTab()
            compose.waitUntil { compose.onNodeWithText("Free comics").isShown() }
            compose.onNodeWithText("Free comics").performClick()
            compose.waitUntil(timeoutMillis = 10_000) { compose.onNodeWithText("Retry").isShown() }

            compose.onNodeWithContentDescription("Back").performClick()

            compose.onNodeWithText("My comics").assertIsDisplayed()
        } finally {
            ProxySelector.setDefault(proxies)
        }
    }

    /** Samsung phones can stop drawing for good when an app is opened about four seconds after it was left. */
    @Test
    fun `a window that gets the focus asks for a new frame`() {
        compose.runOnUiThread {
            val window = shadowOf(compose.activity.window.decorView)
            window.clearWasInvalidated()

            compose.activity.onWindowFocusChanged(true)

            assertThat(window.wasInvalidated()).isTrue()
        }
    }

    private fun openReader() {
        compose.runOnUiThread {
            compose.activity.setContent {
                navController = rememberNavController()
                PekTheme { PekComicsApp(MutableStateFlow(null), onFileHandled = {}, navController) }
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread { navController.openReader(COMIC) }
        compose.onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    private fun SemanticsNodeInteraction.isShown() = runCatching { assertIsDisplayed() }.isSuccess

    /** Nothing listens there. */
    private object NoInternet : ProxySelector() {
        private val nowhere = Proxy(Proxy.Type.HTTP, InetSocketAddress.createUnresolved("127.0.0.1", 9))

        override fun select(uri: URI) = listOf(nowhere)

        override fun connectFailed(uri: URI, address: SocketAddress, e: IOException) = Unit
    }

    private companion object {
        val COMIC =
            ComicId("content://files.example/tree/primary%3AComics/document/primary%3AComics%2FDuck%20%231%3F.cbz")
    }
}
