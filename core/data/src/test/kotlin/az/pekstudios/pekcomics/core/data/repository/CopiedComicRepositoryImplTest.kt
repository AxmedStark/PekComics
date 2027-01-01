package az.pekstudios.pekcomics.core.data.repository

import android.app.Application
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.data.comic.ComicCopies
import az.pekstudios.pekcomics.core.data.comic.CopyLimits
import az.pekstudios.pekcomics.core.data.comic.OpenComics
import az.pekstudios.pekcomics.core.data.comic.SavedCover
import az.pekstudios.pekcomics.core.data.comic.SavedCovers
import az.pekstudios.pekcomics.core.data.comic.TestFileApp
import az.pekstudios.pekcomics.core.data.comic.phoneComicFiles
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class CopiedComicRepositoryImplTest {

    private val fileApp = TestFileApp.start()
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val covers = SavedCovers(context)
    private val copies = CopiedComicRepositoryImpl(comicCopies(), covers)

    @Test
    fun `at first there are no copies`() = runTest {
        assertThat(copies.all.first()).isEmpty()
    }

    /** The other app gives its file only for a while. */
    @Test
    fun `a copy can be read when the other app does not give the file any more`() = runTest {
        val address = fileApp.addComic("1", 10, 10, 10).key

        val id = copies.add(address).getOrNull()!!
        fileApp.removeFile("1")

        assertThat(open(id)).isEqualTo(PekResult.Success(Comic(id, title = "Space Duck 01", pageCount = 3)))
    }

    @Test
    fun `the list knows about a new copy and a removed one at once`() = runTest {
        val address = fileApp.addComic("1", 10).key

        copies.all.test {
            assertThat(awaitItem()).isEmpty()

            val id = copies.add(address).getOrNull()!!
            assertThat(awaitItem()).containsExactly(LibraryComic(id, "Space Duck 01"))

            copies.remove(id)
            assertThat(awaitItem()).isEmpty()
        }
    }

    @Test
    fun `the newest copy comes first`() = runTest {
        add("a.cbz", 10)
        add("c.cbz", 20)
        add("b.cbz", 30)

        assertThat(titles()).containsExactly("b", "c", "a").inOrder()
    }

    @Test
    fun `the same file is kept only once, with its newest name`() = runTest {
        val first = add("a.cbz", 10)
        add("b.cbz", 20)
        val second = add("a (1).cbz", 10)

        assertThat(second).isEqualTo(first)
        assertThat(titles()).containsExactly("a (1)", "b").inOrder()
    }

    @Test
    fun `a removed copy takes no space any more`() = runTest {
        copies.remove(add("a.cbz", 10))

        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `a removed copy takes its saved cover along, and no other`() = runTest {
        val ids = listOf(add("a.cbz", 10), add("b.cbz", 20))
        ids.forEach { covers.save(it, "1", SavedCover(createBitmap(10, 10), width = 10)) }

        copies.remove(ids.first())

        assertThat(ids.map { covers.read(it, "1", width = 10) != null }).containsExactly(false, true).inOrder()
    }

    @Test
    fun `a file that is no comic is not kept`() = runTest {
        val broken = fileApp.addFile("broken", ByteArray(100)).key
        val empty = fileApp.addComic("empty").key

        assertThat(copies.add(broken)).isInstanceOf(PekResult.Failure::class.java)
        assertThat(copies.add(empty)).isEqualTo(PekResult.Failure(DataError.File.Empty))
        assertThat(filesOfTheApp()).isEmpty()
    }

    /** Another app could send bytes without end. */
    @Test
    fun `a file that is too large is not kept`() = runTest {
        val address = fileApp.addComic("1", 10).key
        val size = context.contentResolver.openInputStream(address.toUri())!!.use { it.readBytes() }.size.toLong()

        assertThat(CopiedComicRepositoryImpl(comicCopies(CopyLimits(bytes = size - 1)), covers).add(address))
            .isEqualTo(PekResult.Failure(DataError.File.TooLarge))
        assertThat(filesOfTheApp()).isEmpty()
        assertThat(CopiedComicRepositoryImpl(comicCopies(CopyLimits(bytes = size)), covers).add(address))
            .isInstanceOf(PekResult.Success::class.java)
    }

    @Test
    fun `a copy never fills the phone`() = runTest {
        val address = fileApp.addComic("1", 10).key

        assertThat(CopiedComicRepositoryImpl(comicCopies(CopyLimits(keepFree = Long.MAX_VALUE)), covers).add(address))
            .isEqualTo(PekResult.Failure(DataError.File.TooLarge))
        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `a file that is gone and an app that crashes are not available`() = runTest {
        assertThat(copies.add(fileApp.idOf("gone").key)).isEqualTo(UNAVAILABLE)

        val address = fileApp.addComic("1", 10).key
        fileApp.crash = IllegalStateException("broken file app")
        assertThat(copies.add(address)).isEqualTo(UNAVAILABLE)
        assertThat(filesOfTheApp()).isEmpty()
    }

    /** Otherwise another app could make this one read its own files. */
    @Test
    fun `a path is not copied`() = runTest {
        val own = File(context.cacheDir, "own.cbz")
        val address = fileApp.addComic("1", 10).key
        context.contentResolver.openInputStream(address.toUri())!!.use { it.copyTo(own.outputStream()) }

        assertThat(copies.add(own.toUri().toString())).isEqualTo(UNAVAILABLE)
        assertThat(copies.add(own.path)).isEqualTo(UNAVAILABLE)
    }

    @Test
    fun `a name never decides where the copy is written`() = runTest {
        add("../../evil.cbz", 10)

        assertThat(filesOfTheApp()).hasSize(2)
        assertThat(filesOfTheApp().filter { it.path.contains("evil") }).isEmpty()
    }

    @Test
    fun `a very long name is cut`() = runTest {
        add("a".repeat(100_000), 10)

        assertThat(titles().single()).hasLength(200)
    }

    @Test
    fun `an id that points out of the folder opens nothing`() = runTest {
        val id = add("a.cbz", 10)
        val hash = id.key.substringAfter(":")

        assertThat(open(ComicId(id.key.replace(hash, "../copies/$hash")))).isEqualTo(UNAVAILABLE)
        copies.remove(ComicId(id.key.replace(hash, "../copies/$hash")))
        copies.remove(ComicId(id.key.replace(hash, "")))
        assertThat(titles()).containsExactly("a")
    }

    @Test
    fun `leaving in the middle stops the copy`() = runTest {
        val address = fileApp.addComic("1", 10).key

        val job = launch { copies.add(address) }
        fileApp.onQuestion = { job.cancel() }
        job.join()

        assertThat(filesOfTheApp()).isEmpty()
        assertThat(copies.all.first()).isEmpty()
    }

    /** For example because the phone is full by now. */
    @Test
    fun `a copy that can't be written to the end does not crash the app`() = runTest {
        val address = fileApp.addComic("1", 10).key
        var questions = 0
        // The second question is the one for the name. Then only the title is left to write.
        fileApp.onQuestion = { if (++questions == 2) File(context.filesDir, "copies").deleteRecursively() }

        assertThat(copies.add(address)).isEqualTo(UNAVAILABLE)
    }

    /** Android can end the app at any moment, also while it copies. */
    @Test
    fun `half a copy from an earlier start is cleaned up`() = runTest {
        File(context.filesDir, "copies/new-1").apply { mkdirs() }.resolve("comic").writeText("half")

        assertThat(copies.all.first()).isEmpty()

        assertThat(filesOfTheApp()).isEmpty()
    }

    @Test
    fun `copies are still there after a new start`() = runTest {
        add("a.cbz", 10)

        assertThat(CopiedComicRepositoryImpl(comicCopies(), covers).all.first().map { it.title }).containsExactly("a")
    }

    private fun comicCopies(limits: CopyLimits = CopyLimits()) = ComicCopies(context, ComicFileOpener(context), limits)

    private suspend fun open(id: ComicId): PekResult<Comic> {
        val files = phoneComicFiles(context)
        val repository = ComicRepositoryImpl(OpenComics(files), files)
        return repository.open(id).also { repository.close(id) }
    }

    /** The width makes the files different from each other. */
    private suspend fun add(fileName: String, width: Int): ComicId {
        // The clock of the file system can be slow.
        Thread.sleep(20)
        fileApp.fileName = fileName
        return copies.add(fileApp.addComic("1", width).key).getOrNull()!!
    }

    private suspend fun titles() = copies.all.first().map { it.title }

    private fun filesOfTheApp() = File(context.filesDir, "copies").walk().filter { it.isFile }.toList()

    private companion object {
        val UNAVAILABLE = PekResult.Failure(DataError.File.Unavailable)
    }
}
