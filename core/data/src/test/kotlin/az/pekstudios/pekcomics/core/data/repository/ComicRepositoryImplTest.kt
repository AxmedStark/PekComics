package az.pekstudios.pekcomics.core.data.repository

import android.app.Application
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.data.comic.OpenComics
import az.pekstudios.pekcomics.core.data.comic.PhoneComicFiles
import az.pekstudios.pekcomics.core.data.comic.TestFileApp
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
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
class ComicRepositoryImplTest {

    private val fileApp = TestFileApp.start()
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val files = PhoneComicFiles(context, ComicFileOpener(context))
    private val repository = ComicRepositoryImpl(OpenComics(files), files)

    @Test
    fun `a comic of the user opens where it is`() = runTest {
        val id = fileApp.addComic("1", 10, 10, 10)

        val comic = repository.open(id)
        repository.close(id)

        assertThat(comic).isEqualTo(PekResult.Success(Comic(id, title = "Space Duck 01", pageCount = 3)))
    }

    @Test
    fun `the title is the name of the file without its ending`() = runTest {
        val id = fileApp.addComic("1", 10)

        assertThat(titleOf(id, fileName = "Duck Vol. 2.CBZ")).isEqualTo("Duck Vol. 2")
        assertThat(titleOf(id, fileName = "Duck Vol. 2")).isEqualTo("Duck Vol. 2")
        assertThat(titleOf(id, fileName = ".cbz")).isEqualTo(".cbz")
    }

    @Test
    fun `a file app that gives no name still gives a title`() = runTest {
        val id = fileApp.addComic("Duck 7.cbz", 10)

        assertThat(titleOf(id, fileName = null)).isEqualTo("Duck 7")
    }

    @Test
    fun `a deleted comic is not available`() = runTest {
        assertThat(repository.open(fileApp.idOf("gone"))).isEqualTo(UNAVAILABLE)
    }

    @Test
    fun `an app that crashes on its own file does not take this one with it`() = runTest {
        val id = fileApp.addComic("1", 10)
        fileApp.crash = IllegalStateException("broken file app")

        assertThat(repository.open(id)).isEqualTo(UNAVAILABLE)
    }

    /** Only files that the user picked in Android come in, never the app's own. */
    @Test
    fun `a path is not an address of a comic`() = runTest {
        val id = fileApp.addComic("1", 10)
        val copy = File(context.cacheDir, "own.cbz")
        context.contentResolver.openInputStream(id.key.toUri())!!.use { it.copyTo(copy.outputStream()) }

        assertThat(repository.open(ComicId(copy.toUri().toString()))).isEqualTo(UNAVAILABLE)
        assertThat(repository.open(ComicId("not an address"))).isEqualTo(UNAVAILABLE)
    }

    private suspend fun titleOf(id: ComicId, fileName: String?): String? {
        fileApp.fileName = fileName
        val comic = repository.open(id)
        repository.close(id)
        return comic.getOrNull()?.title
    }

    private companion object {
        val UNAVAILABLE = PekResult.Failure(DataError.File.Unavailable)
    }
}
