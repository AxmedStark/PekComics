package az.pekstudios.pekcomics

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** For which files Android offers "Open with PekComics". */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FileTypesTest {

    @Test
    fun `comics are recognized by their type`() {
        val types = listOf(
            "application/vnd.comicbook+zip",
            "application/vnd.comicbook-rar",
            "application/x-cbz",
            "application/x-cbr",
            "application/pdf",
        )

        assertThat(types.filterNot { isOffered("$FILES/17", it) }).isEmpty()
    }

    /** Older phones and some apps don't know the types of comics. */
    @Test
    fun `comics of an unknown type are recognized by their name`() {
        val names = listOf("Duck.cbz", "Duck.cbr", "Duck.pdf")

        assertThat(names.filterNot { isOffered("$FILES/$it", "application/octet-stream") }).isEmpty()
        assertThat(isOffered("$FILES/Duck.cbz", "application/zip")).isTrue()
    }

    @Test
    @Config(sdk = [28])
    fun `older phones look at the name too`() {
        assertThat(isOffered("$FILES/Duck.cbz", "application/octet-stream")).isTrue()
    }

    @Test
    fun `other files are left to other apps`() {
        assertThat(isOffered("$FILES/17", "application/octet-stream")).isFalse()
        assertThat(isOffered("$FILES/letters.zip", "application/zip")).isFalse()
        assertThat(isOffered("$FILES/duck.png", "image/png")).isFalse()
    }

    /** The app has no right to use the internet, and gets files only through the app that has them. */
    @Test
    fun `links and paths are not offered`() {
        assertThat(isOffered("https://comics.example/Duck.cbz", "application/x-cbz")).isFalse()
        assertThat(isOffered("file:///sdcard/Duck.cbz", "application/x-cbz")).isFalse()
    }

    private fun isOffered(address: String, type: String): Boolean {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse(address), type)
            .addCategory(Intent.CATEGORY_DEFAULT)
            .setPackage(app.packageName)
        return app.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
    }

    private companion object {
        const val FILES = "content://files.example/document"
    }
}
