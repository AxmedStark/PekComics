package az.pekstudios.pekcomics.core.data.comic

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.data.di.ImageModule
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicCover
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.map
import az.pekstudios.platform.testing.MainDispatcherRule
import coil.ImageLoader
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.ImageResult
import coil.request.SuccessResult
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ComicCoverFetcherTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileApp = TestFileApp.start()
    private val files = CountingFiles(phoneComicFiles(context))

    /** Made in the test itself, because Coil keeps the main dispatcher that it finds. */
    private var loader: ImageLoader? = null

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

    /** Every CBR and PDF starts a process of its own, so reading all covers again takes seconds. */
    @Test
    fun `after a new start of the app the cover is there without opening the comic`() = runTest {
        val comic = fileApp.addComic("1", 800, 60)
        load(comic)

        restartApp()

        assertThat(widthOf(load(comic))).isEqualTo(200)
        assertThat(files.opened).isEqualTo(1)
    }

    /** It is narrower than asked for, but there is no more of it. */
    @Test
    fun `the cover of a small page is saved too`() = runTest {
        val comic = fileApp.addComic("1", 60)
        load(comic)

        restartApp()

        assertThat(widthOf(load(comic))).isEqualTo(60)
        assertThat(files.opened).isEqualTo(1)
    }

    @Test
    fun `a file that has changed gets its new cover`() = runTest {
        load(fileApp.addComic("1", 800))
        val changed = fileApp.addComic("1", 60)
        fileApp.lastModified = 2_000

        restartApp()

        assertThat(widthOf(load(changed))).isEqualTo(60)
    }

    /** Otherwise an old cover could stay forever. */
    @Test
    fun `a file without a date is read again`() = runTest {
        fileApp.lastModified = null
        load(fileApp.addComic("1", 800))
        val changed = fileApp.addComic("1", 60)

        restartApp()

        assertThat(widthOf(load(changed))).isEqualTo(60)
    }

    /** The columns of the list are not all equally wide, and nobody sees a few pixels. */
    @Test
    fun `a saved cover is used for a place that is a little wider, but not for a much wider one`() = runTest {
        val comic = fileApp.addComic("1", 800)
        load(comic)

        restartApp()
        load(comic, width = 210)
        assertThat(files.opened).isEqualTo(1)

        restartApp()
        assertThat(widthOf(load(comic, width = 400))).isEqualTo(400)
    }

    @Test
    fun `a damaged saved cover is read again`() = runTest {
        val comic = fileApp.addComic("1", 800)
        load(comic)

        listOf("picture" to "1", "description" to "0").forEachIndexed { index, (name, ending) ->
            savedFile(ending).writeText("damaged")
            restartApp()

            assertWithMessage(name).that(load(comic)).isInstanceOf(SuccessResult::class.java)
            assertWithMessage(name).that(files.opened).isEqualTo(index + 2)
        }
    }

    @Test
    fun `a file without a cover says why`() = runTest {
        val result = load(fileApp.idOf("gone")) as ErrorResult

        assertThat((result.throwable as? ComicPageException)?.error).isEqualTo(DataError.File.Unavailable)
    }

    private fun newLoader() = ImageModule.provideImageLoader(
        context,
        ComicPageFetcher.Factory(OpenComics(files)),
        ComicCoverFetcher.Factory(files, SavedCovers(context)),
        freeComics = { error("A comic of the phone needs no internet") },
    )

    /** Nothing is in the memory any more. */
    private fun restartApp() {
        loader = null
    }

    private suspend fun load(comic: ComicId, width: Int = 200): ImageResult {
        val loader = this.loader ?: newLoader().also { this.loader = it }
        return loader.execute(
            ImageRequest.Builder(context).data(ComicCover(comic)).size(width, width * 3 / 2).build(),
        )
    }

    private fun savedFile(ending: String): File =
        File(context.cacheDir, "covers").walk().single { it.isFile && it.extension == ending }

    private fun widthOf(cover: ImageResult) = (cover.drawable as BitmapDrawable).bitmap.width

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
