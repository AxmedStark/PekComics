package az.pekstudios.pekcomics.core.data.comic

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.data.di.ImageModule
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.testing.MainDispatcherRule
import coil.decode.DataSource
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.ImageResult
import coil.request.SuccessResult
import coil.size.Dimension
import coil.size.Precision
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ComicPageFetcherTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileApp = TestFileApp.start()
    private val files = phoneComicFiles(context)
    private val openComics = OpenComics(files)

    /** Lazy, because Coil remembers the main thread it finds, and the rule replaces that one first. */
    private val loader by lazy {
        ImageModule.provideImageLoader(
            context,
            ComicPageFetcher.Factory(openComics),
            ComicCoverFetcher.Factory(files, SavedCovers(context)),
            freeComics = { error("A comic of the phone needs no internet") },
        )
    }

    @After
    fun closeComic() = runBlocking { openComics.close(fileApp.idOf("1")) }

    @Test
    fun `coil shows the page it is asked for, not wider than needed`() = runTest {
        val comic = fileApp.addComic("1", 60, 800)

        assertThat(load(ComicPage(comic, 0), width = 200).pictureWidth()).isEqualTo(60)
        assertThat(load(ComicPage(comic, 1), width = 200).pictureWidth()).isEqualTo(200)
    }

    @Test
    fun `a page is read only once`() = runTest {
        val comic = fileApp.addComic("1", 60, 800)

        listOf(ComicPage(comic, 0), ComicPage(comic, 1)).forEach { page ->
            assertThat(load(page, width = 200).source()).isEqualTo(DataSource.DISK)
            assertThat(load(page, width = 200).source()).isEqualTo(DataSource.MEMORY_CACHE)
        }
    }

    @Test
    fun `a page that is needed larger is read again`() = runTest {
        val comic = fileApp.addComic("1", 800)
        load(ComicPage(comic, 0), width = 200)

        assertThat(load(ComicPage(comic, 0), width = 800).pictureWidth()).isEqualTo(800)
    }

    @Test
    fun `a page that can't be shown says why`() = runTest {
        val result = load(ComicPage(fileApp.idOf("gone"), 0), width = 200) as ErrorResult

        assertThat((result.throwable as? ComicPageException)?.error).isEqualTo(DataError.File.Unavailable)
    }

    @Test
    fun `no page is ever written to the phone`() {
        assertThat(loader.diskCache).isNull()
    }

    /** Asks the way a screen does: the width is known, the height comes from the page. */
    private suspend fun load(page: ComicPage, width: Int): ImageResult = loader.execute(
        ImageRequest.Builder(context)
            .data(page)
            .size(Dimension(width), Dimension.Undefined)
            .precision(Precision.INEXACT)
            .build(),
    )

    private fun ImageResult.pictureWidth(): Int = (drawable as BitmapDrawable).bitmap.width

    private fun ImageResult.source(): DataSource = (this as SuccessResult).dataSource
}
