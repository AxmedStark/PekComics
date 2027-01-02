package az.pekstudios.pekcomics

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** From the file of another app to the reader, with the real application. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OpenWithTest {

    @get:Rule(order = 0)
    val pastSignIn = PastSignInRule()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a comic from another app opens in the reader and stays in the list`() {
        giveOutComic()

        launch(openWith(DUCK)).use {
            waitFor("1 / 2")
            compose.onNodeWithContentDescription("Back").performClick()

            compose.openComicsTab()
            waitFor("My comics")
            waitFor("Single comics")
        }
    }

    @Test
    fun `a file that can't be read says so, and leads back to the comics`() {
        launch(openWith("content://files.example/gone")).use {
            waitFor("Retry")
            compose.onNodeWithContentDescription("Back").performClick()

            compose.openComicsTab()
            waitFor("My comics")
        }
    }

    @Test
    fun `a comic can arrive while the app is open`() {
        giveOutComic()

        // An ActivityScenario would lose the activity, because it finds it by its first intent.
        Robolectric.buildActivity(MainActivity::class.java).use { activity ->
            activity.setup()
            compose.openComicsTab()
            waitFor("My comics")

            activity.newIntent(openWith(DUCK))

            waitFor("1 / 2")
        }
    }

    /** Android creates the activity again, with the same intent. */
    @Test
    fun `turning the phone does not open the file again`() {
        launch(openWith("content://files.example/gone")).use { scenario ->
            waitFor("Retry")
            compose.onNodeWithContentDescription("Back").performClick()
            compose.openComicsTab()
            waitFor("My comics")

            scenario.recreate()

            waitFor("My comics")
            compose.onNodeWithText("Retry").assertDoesNotExist()
        }
    }

    /** Android sends the old intent again, but the permission for the file has ended. */
    @Test
    fun `coming back from the recent apps starts with the comics`() {
        launch(openWith("content://files.example/gone").addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)).use {
            compose.openComicsTab()
            waitFor("My comics")
            compose.onNodeWithText("Retry").assertDoesNotExist()
        }
    }

    @Test
    fun `a comic chosen in the app opens in the reader and stays in the list`() {
        giveOutComic()

        launch(Intent()).use { scenario ->
            compose.openComicsTab()
            waitFor("Open a comic")
            compose.onNodeWithText("Open a comic").performClick()
            scenario.answerFilePicker(Activity.RESULT_OK, Intent().setData(Uri.parse(DUCK)))

            waitFor("1 / 2")
            compose.onNodeWithContentDescription("Back").performClick()

            waitFor("Single comics")
        }
    }

    @Test
    fun `leaving the file app without a choice leads back to the comics`() {
        launch(Intent()).use { scenario ->
            compose.openComicsTab()
            waitFor("Open a comic")
            compose.onNodeWithText("Open a comic").performClick()
            scenario.answerFilePicker(Activity.RESULT_CANCELED, null)

            waitFor("My comics")
            compose.onNodeWithText("Retry").assertDoesNotExist()
        }
    }

    private fun ActivityScenario<MainActivity>.answerFilePicker(result: Int, data: Intent?) = onActivity { activity ->
        val question = shadowOf(activity).nextStartedActivityForResult.intent
        assertThat(question.action).isEqualTo(Intent.ACTION_OPEN_DOCUMENT)
        // Some file apps don't know the types of comics and would show them in gray.
        assertThat(question.type).isEqualTo("*/*")
        shadowOf(activity).receiveResult(question, result, data)
    }

    private fun launch(intent: Intent): ActivityScenario<MainActivity> =
        ActivityScenario.launch(intent.setClass(app, MainActivity::class.java))

    private fun openWith(address: String) =
        Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(address), "application/x-cbz")

    private fun waitFor(text: String) = compose.waitUntil(timeoutMillis = 5_000) {
        runCatching { compose.onNodeWithText(text).assertIsDisplayed() }.isSuccess
    }

    /** A comic with two pages. */
    private fun giveOutComic() {
        val page = ByteArrayOutputStream()
        Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, page)
        val comic = ByteArrayOutputStream()
        ZipOutputStream(comic).use { zip ->
            for (name in listOf("1.png", "2.png")) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(page.toByteArray())
            }
        }
        shadowOf(app.contentResolver).registerInputStream(Uri.parse(DUCK), comic.toByteArray().inputStream())
    }

    private companion object {
        const val DUCK = "content://files.example/Duck.cbz"
    }
}
