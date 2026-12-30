package az.pekstudios.pekcomics.core.archive

import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import az.pekstudios.platform.testing.zipOf
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ComicPicturesTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `the pages of a comic become pictures, and a bad one says why it doesn't`() {
        val zip = zipOf("1.png" to pngOf(800, 1_200), "2.png" to "no picture".toByteArray(), "3.png" to pngOf(40, 60))
        val file = folder.newFile().apply { writeBytes(zip) }.forReading()

        val comic = checkNotNull(ComicFileOpener(ApplicationProvider.getApplicationContext()).open(file).getOrNull())

        assertThat(comic.pageCount).isEqualTo(3)
        assertThat(comic.readPage(0, width = 200).getOrNull()?.width).isEqualTo(200)
        assertThat(comic.readPage(1, width = 200)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
        assertThat(comic.readPage(2, width = 200).getOrNull()?.width).isEqualTo(40)

        comic.close()
        assertThat(file.fileDescriptor.valid()).isFalse()
    }
}
