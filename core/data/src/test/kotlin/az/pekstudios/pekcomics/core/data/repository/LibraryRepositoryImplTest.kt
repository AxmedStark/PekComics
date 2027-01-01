package az.pekstudios.pekcomics.core.data.repository

import android.content.Context
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.data.comic.ComicFolder
import az.pekstudios.pekcomics.core.data.comic.SavedCover
import az.pekstudios.pekcomics.core.data.comic.SavedCovers
import az.pekstudios.pekcomics.core.data.comic.TestFolderApp
import az.pekstudios.pekcomics.core.data.comic.TestFolderApp.Companion.addressOf
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class LibraryRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fileApp = TestFolderApp.start()
    private val covers = SavedCovers(context)
    private val library = LibraryRepositoryImpl(ComicFolder(context), covers)

    @Test
    fun `at first no folder is chosen`() = runTest {
        assertThat(library.comics()).isEqualTo(PekResult.Success(null))
    }

    @Test
    fun `it finds the comics in the folder, in the order a person expects`() = runTest {
        fileApp.addFile("comics", "Space Duck 10.cbz")
        fileApp.addFile("comics", "Space Duck 9.CBZ")
        fileApp.addFile("comics", "Space Duck 11.cbr")
        fileApp.addFile("comics", "Space Duck 12.pdf")
        fileApp.addFile("comics", "holiday.jpg")
        fileApp.addFile("comics", name = null, id = "nameless")

        library.chooseFolder(addressOf("comics"))

        assertThat(titles())
            .containsExactly("Space Duck 9", "Space Duck 10", "Space Duck 11", "Space Duck 12")
            .inOrder()
    }

    @Test
    fun `it looks into the folders inside too`() = runTest {
        fileApp.addFolder("comics", "Duck")
        fileApp.addFolder("comics/Duck", "Old")
        fileApp.addFile("comics/Duck/Old", "Space Duck 1.cbz")

        library.chooseFolder(addressOf("comics"))

        assertThat(titles()).containsExactly("Space Duck 1")
    }

    /** The address that opens the file, with the permission for the whole folder in it. */
    @Test
    fun `a comic can be opened by its id`() = runTest {
        fileApp.addFile("comics", "a.cbz", id = "id of a")

        library.chooseFolder(addressOf("comics"))

        val id = ComicId(addressOf("comics") + "/document/id%20of%20a")
        assertThat(library.comics().getOrNull()).containsExactly(LibraryComic(id, "a"))
    }

    @Test
    fun `a folder that contains itself does not go on forever`() = runTest {
        fileApp.addFolder("comics", "again", id = "comics")
        fileApp.addFile("comics", "a.cbz")

        library.chooseFolder(addressOf("comics"))

        assertThat(titles()).containsExactly("a")
    }

    @Test
    fun `one broken folder does not hide the others`() = runTest {
        fileApp.addFolder("comics", "bad")
        fileApp.addFile("comics", "a.cbz")
        fileApp.broken += "comics/bad"

        library.chooseFolder(addressOf("comics"))

        assertThat(titles()).containsExactly("a")
    }

    /** Google Drive can do that. The list on the screen crashes with two of the same. */
    @Test
    fun `a comic that is in two folders is found once`() = runTest {
        fileApp.addFolder("comics", "Duck")
        fileApp.addFile("comics", "a.cbz", id = "id of a")
        fileApp.addFile("comics/Duck", "a.cbz", id = "id of a")

        library.chooseFolder(addressOf("comics"))

        assertThat(titles()).containsExactly("a")
    }

    /** For example on a memory card that was taken out. */
    @Test
    fun `a folder that is gone says so`() = runTest {
        library.chooseFolder(addressOf("gone"))

        assertThat(library.comics()).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `a new folder takes the place of the old one`() = runTest {
        fileApp.addFile("old", "a.cbz")
        fileApp.addFile("new", "b.cbz")

        library.chooseFolder(addressOf("old"))
        library.chooseFolder(addressOf("new"))

        assertThat(titles()).containsExactly("b")
        assertThat(context.contentResolver.persistedUriPermissions.map { it.uri })
            .containsExactly(addressOf("new").toUri())
    }

    @Test
    fun `a removed folder is forgotten together with the permission`() = runTest {
        fileApp.addFile("comics", "a.cbz")
        library.chooseFolder(addressOf("comics"))

        library.removeFolder()

        assertThat(library.comics()).isEqualTo(PekResult.Success(null))
        assertThat(context.contentResolver.persistedUriPermissions).isEmpty()
    }

    @Test
    fun `the saved covers go together with the folder`() = runTest {
        suspend fun hasCoverAfter(change: suspend () -> Unit): Boolean {
            covers.save(ComicId("a"), "1", SavedCover(createBitmap(10, 10), width = 10))
            assertThat(covers.read(ComicId("a"), "1", width = 10)).isNotNull()
            change()
            return covers.read(ComicId("a"), "1", width = 10) != null
        }

        assertThat(hasCoverAfter { library.chooseFolder(addressOf("comics")) }).isFalse()
        assertThat(hasCoverAfter { library.removeFolder() }).isFalse()
    }

    @Test
    fun `choosing the same folder again keeps it`() = runTest {
        fileApp.addFile("comics", "a.cbz")

        repeat(2) { library.chooseFolder(addressOf("comics")) }

        assertThat(titles()).containsExactly("a")
    }

    /** Someone with an endless number of files must not fill the memory. */
    @Test
    fun `the number of comics is limited`() = runTest {
        repeat(5_001) { fileApp.addFile("comics", "$it.cbz") }

        library.chooseFolder(addressOf("comics"))

        assertThat(titles()).hasSize(5_000)
    }

    private suspend fun titles(): List<String>? = library.comics().getOrNull()?.map { it.title }
}
