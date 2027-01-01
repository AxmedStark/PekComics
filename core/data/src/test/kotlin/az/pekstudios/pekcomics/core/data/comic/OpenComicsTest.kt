package az.pekstudios.pekcomics.core.data.comic

import android.graphics.Bitmap
import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class OpenComicsTest {

    private val files = FakeComicFiles()
    private val openComics = OpenComics(files)

    @Test
    fun `a file is opened once for all its pages`() = runTest {
        openComics.open(DUCK)
        openComics.readPage(ComicPage(DUCK, 3), width = 100)
        openComics.readPage(ComicPage(DUCK, 4), width = 200)

        assertThat(files.opened).hasSize(1)
        assertThat(files.opened.single().reads).containsExactly(3 to 100, 4 to 200).inOrder()
    }

    @Test
    fun `leaving a comic closes its file`() = runTest {
        openComics.open(DUCK)
        openComics.close(DUCK)

        assertThat(files.opened.single().isClosed).isTrue()
    }

    /** The first screen may close it after the second one has opened it. */
    @Test
    fun `a comic stays open while another screen shows it`() = runTest {
        openComics.open(DUCK)
        openComics.open(DUCK)
        openComics.close(DUCK)
        assertThat(files.opened.single().isClosed).isFalse()

        openComics.close(DUCK)
        assertThat(files.opened.single().isClosed).isTrue()
    }

    @Test
    fun `opening another comic closes the first one`() = runTest {
        openComics.open(DUCK)
        openComics.open(ROBOT)
        openComics.close(DUCK)

        assertThat(files.opened.map { it.isClosed }).containsExactly(true, false).inOrder()
    }

    @Test
    fun `a page of a closed comic opens the file again`() = runTest {
        openComics.open(DUCK)
        openComics.close(DUCK)

        openComics.readPage(ComicPage(DUCK, 3), width = 100)

        assertThat(files.opened.last().reads).containsExactly(3 to 100)
    }

    @Test
    fun `a comic that can't be opened says why, and can be tried again`() = runTest {
        files.error = DataError.File.Damaged
        assertThat(openComics.open(DUCK)).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        files.error = null
        assertThat(openComics.open(DUCK)).isInstanceOf(PekResult.Success::class.java)
    }

    /** Every page takes a lot of memory while it is read. */
    @Test
    fun `only two pages are read at the same time`() = runTest {
        openComics.open(DUCK)
        repeat(8) { launch { openComics.readPage(ComicPage(DUCK, it), width = 100) } }
        testScheduler.advanceUntilIdle()
        coroutineContext[kotlinx.coroutines.Job]?.children?.forEach { it.join() }

        val file = files.opened.single()
        assertThat(file.reads).hasSize(8)
        assertThat(file.mostAtOnce.get()).isEqualTo(2)
    }

    private class FakeComicFiles : ComicFiles {
        val opened = mutableListOf<FakeComicFile>()
        var error: DataError? = null

        override fun open(id: ComicId): PekResult<ComicFile> =
            error?.let { PekResult.Failure(it) } ?: PekResult.Success(FakeComicFile().also { opened += it })

        override fun title(id: ComicId) = id.key
        override fun version(id: ComicId): String? = null
    }

    private class FakeComicFile : ComicFile {
        val reads: MutableList<Pair<Int, Int>> = java.util.Collections.synchronizedList(mutableListOf())
        val mostAtOnce = AtomicInteger()
        var isClosed = false
        private val now = AtomicInteger()

        override val pageCount = 20

        override fun readPage(index: Int, width: Int): PekResult<Bitmap> {
            reads += index to width
            val atOnce = now.incrementAndGet()
            mostAtOnce.updateAndGet { maxOf(it, atOnce) }
            Thread.sleep(20)
            now.decrementAndGet()
            return PekResult.Failure(DataError.File.Empty)
        }

        override fun close() {
            isClosed = true
        }
    }

    private companion object {
        val DUCK = ComicId("content://comics/duck")
        val ROBOT = ComicId("content://comics/robot")
    }
}
