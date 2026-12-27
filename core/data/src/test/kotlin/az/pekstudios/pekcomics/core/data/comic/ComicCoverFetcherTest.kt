package az.pekstudios.pekcomics.core.data.comic

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.data.di.ImageModule
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicCover
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.map
import az.pekstudios.platform.testing.MainDispatcherRule
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.ImageResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ComicCoverFetcherTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileApp = TestFileApp.start()
    private val files = CountingFiles(PhoneComicFiles(context, ComicFileOpener(context)))
    private val loader by lazy {
        ImageModule.provideImageLoader(
            context,
            ComicPageFetcher.Factory(OpenComics(files)),
            ComicCoverFetcher.Factory(files),
        )
    }

    @Test
    fun `the cover is the first page, and small`() = runTest {
        val cover = load(fileApp.addComic("1", 800, 60))

        assertThat((cover.drawable as BitmapDrawable).bitmap.width).isEqualTo(200)
    }

    /** A folder can hold thousands of comics. */
    @Test
    fun `the file is closed right after`() = runTest {
        load(fileApp.addComic("1", 800))

        assertThat(files.opened).isEqualTo(1)
        assertThat(files.closed).isEqualTo(1)
    }

    @Test
    fun `the cover is read only once`() = runTest {
        val comic = fileApp.addComic("1", 800)

        repeat(2) { load(comic) }

        assertThat(files.opened).isEqualTo(1)
    }

    @Test
    fun `a file without a cover says why`() = runTest {
        val result = load(fileApp.idOf("gone")) as ErrorResult

        assertThat((result.throwable as? ComicPageException)?.error).isEqualTo(DataError.File.Unavailable)
    }

    private suspend fun load(comic: ComicId): ImageResult =
        loader.execute(ImageRequest.Builder(context).data(ComicCover(comic)).size(200, 300).build())

    private class CountingFiles(private val files: ComicFiles) : ComicFiles by files {
        var opened = 0
        var closed = 0

        override fun open(id: ComicId): PekResult<ComicFile> = files.open(id).map { file ->
            opened++
            object : ComicFile by file {
                override fun close() {
                    closed++
                    file.close()
                }
            }
        }
    }
}
