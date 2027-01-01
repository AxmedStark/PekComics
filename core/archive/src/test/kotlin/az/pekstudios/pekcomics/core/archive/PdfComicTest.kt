package az.pekstudios.pekcomics.core.archive

import android.app.Application
import android.content.ComponentName
import android.graphics.Color
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Only that a PDF gets to the reader of PDF files. What that one does is tested in pek-platform. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PdfComicTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    private lateinit var file: ParcelFileDescriptor

    @Before
    fun answerAtOnce() {
        shadowOf(app).setBindServiceCallsOnServiceConnectedDirectly(true)
    }

    @Test
    fun `the pages of a PDF are drawn by its own process`() {
        val redPixel = TestService(read = { listOf(1, 1, Color.RED).forEach(::writeInt) })

        val comic = checkNotNull(open(redPixel).getOrNull())

        assertThat(shadowOf(app).boundServiceConnections).hasSize(1)
        assertThat(comic.pageCount).isEqualTo(1)
        assertThat(comic.readPage(0, width = 100).getOrNull()?.getPixel(0, 0)).isEqualTo(Color.RED)

        comic.close()

        assertThat(file.fileDescriptor.valid()).isFalse()
        assertThat(shadowOf(app).boundServiceConnections).isEmpty()
    }

    @Test
    fun `a PDF whose process finds no pages is damaged, and is closed`() {
        assertThat(open(TestService(find = { writeInt(0) })))
            .isEqualTo(PekResult.Failure(DataError.File.Damaged))

        assertThat(file.fileDescriptor.valid()).isFalse()
    }

    private fun open(service: TestService): PekResult<ComicFile> {
        shadowOf(app).setComponentNameAndServiceForBindService(ComponentName(app, "pdf"), service)
        file = folder.newFile().apply { writeText("%PDF-1.7") }.forReading()
        return ComicFileOpener(app, ArchiveLimits()).open(file)
    }
}
