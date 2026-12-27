package az.pekstudios.pekcomics.core.archive.rar

import android.app.Application
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.archive.PagePack
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import kotlin.random.Random

/** The real library in its real process. Everything else is tested without a phone, in CbrFileTest. */
@RunWith(AndroidJUnit4::class)
class RarServiceTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @get:Rule
    val folder = TemporaryFolder(app.filesDir)

    @Test
    fun bothKindsOfRarCanBeRead() {
        val pages = listOf("10.jpg", "notes.txt", "9.jpg", "Bölmə/1 Şəkil.jpg").map(::RarPage).toTypedArray()

        listOf(oldRarOf(*pages), newRarOf(*pages)).forEach { rar ->
            open(rar).use { comic ->
                assertThat(comic.pages()).containsExactly("9.jpg", "10.jpg", "Bölmə/1 Şəkil.jpg").inOrder()
                // Back to the start of the file.
                assertThat(comic.readPage(0).getOrNull()?.decodeToString()).isEqualTo("9.jpg")
            }
        }
    }

    /** It does not fit into the pipe at once. */
    @Test
    fun aLargePageArrivesWhole() {
        val content = Random(1).nextBytes(5_000_000)

        listOf(oldRarOf(RarPage("1.jpg", content)), newRarOf(RarPage("1.jpg", content))).forEach { rar ->
            open(rar).use { assertThat(it.hasPage(0, content)).isTrue() }
        }
    }

    @Test
    fun packedPagesCanBeRead() {
        val old = packedPages(::packedForOld)
        val new = packedPages(::packedForNew)

        mapOf(
            "old" to oldRarOf(*old),
            "new" to newRarOf(*new),
            "new, one block" to newRarOf(*new, isOneBlock = true),
        ).forEach { (kind, rar) ->
            open(rar).use { comic ->
                new.forEachIndexed { index, page ->
                    assertWithMessage("$kind, page $index").that(comic.hasPage(index, page.content)).isTrue()
                }
            }
        }
    }

    /** The library has no code for it. */
    @Test
    fun theOlderKindPackedAsOneBlockIsNotSupported() {
        val rar = oldRarOf(*packedPages(::packedForOld), isOneBlock = true)

        assertThat(errorOf(rar)).isEqualTo(DataError.File.Unsupported)
    }

    private fun packedPages(pack: (ByteArray) -> ByteArray) = Array(3) { index ->
        val content = Random(index).nextBytes(300_000)
        RarPage("$index.jpg", content, pack(content))
    }

    @Test
    fun aFileThatCannotBeReadSaysWhy() {
        assertThat(errorOf(oldRarOf(RarPage("notes.txt")))).isEqualTo(DataError.File.Empty)
        assertThat(errorOf(newRarOf())).isEqualTo(DataError.File.Empty)
        assertThat(errorOf(oldRarOf(RarPage("1.jpg", isLocked = true)))).isEqualTo(DataError.File.Protected)
        assertThat(errorOf(oldRarOf(RarPage("1.jpg"), mainFlags = 0x0080))).isEqualTo(DataError.File.Protected)
        assertThat(errorOf(lockedNewRar())).isEqualTo(DataError.File.Protected)
    }

    /** As after a download that stopped too early. */
    @Test
    fun aFileWithoutItsEndIsDamaged() {
        val page = RarPage("1.jpg", ByteArray(1_000))

        assertThat(errorOf(oldRarOf(page).copyOf(600))).isEqualTo(DataError.File.Damaged)
        assertThat(errorOf(newRarOf(page).copyOf(600))).isEqualTo(DataError.File.Damaged)
    }

    @Test
    fun aBadPageDoesNotAffectTheOthers() {
        val pages =
            arrayOf(RarPage("1.jpg"), RarPage("2.jpg", packed = ByteArray(500) { 0x55 }), RarPage("3.jpg"))

        listOf(oldRarOf(*pages), newRarOf(*pages)).forEach { rar ->
            open(rar).use { comic ->
                assertThat(comic.pages()).containsExactly("1.jpg", DataError.File.Damaged, "3.jpg").inOrder()
            }
        }
    }

    /** Android closes the files of streams that nobody uses any more. The file of an open comic is none of them. */
    @Test
    fun theComicStaysOpenWhenAndroidFreesMemory() {
        open(newRarOf(RarPage("1.jpg"), RarPage("2.jpg"))).use { comic ->
            Runtime.getRuntime().gc()
            System.runFinalization()

            assertThat(comic.pages()).containsExactly("1.jpg", "2.jpg").inOrder()
        }
    }

    @Test
    fun aCrashOfTheProcessDoesNotEndTheComic() {
        open(newRarOf(RarPage("1.jpg"), RarPage("2.jpg"))).use { comic ->
            assertThat(comic.pages()).containsExactly("1.jpg", "2.jpg").inOrder()

            val process = processId()
            shell("am crash $process")
            while (process in shell("ps -A -o PID")) Thread.sleep(50)

            assertThat(comic.pages()).containsExactly("1.jpg", "2.jpg").inOrder()
            assertThat(processId()).isNotEqualTo(process)
        }
    }

    /** Android gives a process without permissions a user of its own, whose name has an "i". */
    @Test
    fun theProcessHasNoRights() {
        open(newRarOf(RarPage("1.jpg"))).use {
            assertThat(shell("ps -o USER -p ${processId()}").lines()[1].trim()).matches("u\\d+_i\\d+")
        }
    }

    private fun processId(): String = shell("ps -A -o PID,NAME").lines()
        .single { "${app.packageName}:rar" in it }
        .trim().substringBefore(' ')

    private fun shell(command: String): String =
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
            .let { ParcelFileDescriptor.AutoCloseInputStream(it) }
            .use { it.readBytes().decodeToString() }

    private fun PagePack.pages(): List<Any?> = List(pageCount) {
        when (val page = readPage(it)) {
            is PekResult.Success -> page.data.decodeToString()
            is PekResult.Failure -> page.error
        }
    }

    /** Without this a failed test would print the whole page. */
    private fun PagePack.hasPage(index: Int, content: ByteArray): Boolean =
        readPage(index).getOrNull().contentEquals(content)

    private fun open(rar: ByteArray): PagePack = openFile(rar).let { checkNotNull(it.getOrNull()) { "$it" } }

    private fun errorOf(rar: ByteArray): DataError? = (openFile(rar) as? PekResult.Failure)?.error

    private fun openFile(rar: ByteArray): PekResult<PagePack> {
        val file = folder.newFile().apply { writeBytes(rar) }
        return ComicFileOpener(app).openPack(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
    }
}
