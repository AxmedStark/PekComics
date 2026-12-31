package az.pekstudios.pekcomics.core.archive

import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.getOrNull
import az.pekstudios.platform.testing.FLAGS
import az.pekstudios.platform.testing.HEADER_POSITION
import az.pekstudios.platform.testing.METHOD
import az.pekstudios.platform.testing.UNPACKED_SIZE
import az.pekstudios.platform.testing.withListEntry
import az.pekstudios.platform.testing.zipOf
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Callable
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComicFileOpenerTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `pages come in reading order, whatever the order in the file`() {
        val comic = open(zipOf("10.jpg" to page("ten"), "9.jpg" to page("nine"), "1.jpg" to page("one")))

        assertThat(comic.pages()).containsExactly("one", "nine", "ten").inOrder()
    }

    @Test
    fun `pages that are not compressed can be read`() {
        val comic = open(zipOf("1.jpg" to page("one"), "2.jpg" to page("two"), stored = true))

        assertThat(comic.pages()).containsExactly("one", "two").inOrder()
    }

    @Test
    fun `pages can be read at the same time`() {
        val pages = List(20) { number -> "$number.jpg" to ByteArray(200_000) { (it * (number + 1)).toByte() } }
        val comic = open(zipOf(*pages.toTypedArray()))

        val threads = Executors.newFixedThreadPool(8)
        val read = threads.invokeAll(pages.indices.map { Callable { comic.readPage(it).getOrNull() } }).map { it.get() }
        threads.shutdown()

        assertThat(read.zip(pages).all { (bytes, page) -> bytes.contentEquals(page.second) }).isTrue()
    }

    @Test
    fun `only pictures are pages`() {
        val comic = open(
            zipOf(
                "ComicInfo.xml" to page("info"),
                "scans/" to ByteArray(0),
                "scans/1.JPG" to page("one"),
                "scans/2.webp" to page("two"),
                "scans/Thumbs.db" to page("windows"),
                "__MACOSX/scans/._1.jpg" to page("mac"),
                "scans/.3.jpg" to page("hidden"),
            ),
        )

        assertThat(comic.pages()).containsExactly("one", "two").inOrder()
    }

    @Test
    fun `a file with nothing in it is empty`() {
        assertThat(errorOf(ByteArray(0))).isEqualTo(DataError.File.Empty)
    }

    @Test
    fun `a comic without pictures is empty`() {
        assertThat(errorOf(zipOf())).isEqualTo(DataError.File.Empty)
        assertThat(errorOf(zipOf("readme.txt" to page("hello")))).isEqualTo(DataError.File.Empty)
    }

    @Test
    fun `a comic with a password is protected`() {
        val locked = zipOf("1.jpg" to page("one")).withListEntry { putShort(it + FLAGS, 1) }

        assertThat(errorOf(locked)).isEqualTo(DataError.File.Protected)
    }

    @Test
    fun `a download that stopped halfway is damaged`() {
        val whole = zipOf("1.jpg" to page("one"), "2.jpg" to page("two"))

        assertThat(errorOf(whole.copyOf(whole.size / 2))).isEqualTo(DataError.File.Damaged)
    }

    @Test
    fun `a file of another kind is not supported`() {
        assertThat(errorOf("Just a text".toByteArray())).isEqualTo(DataError.File.Unsupported)
        assertThat(errorOf("x".toByteArray())).isEqualTo(DataError.File.Unsupported)
    }

    @Test
    fun `a list of files with wrong numbers is damaged`() {
        val zip = zipOf("1.jpg" to page("one"))
        val listPosition = zip.size - END_SIZE + LIST_POSITION

        val outside = zip.copyOf().also { it[listPosition + 2] = 0x7F }
        val elsewhere = zip.copyOf().also { it[listPosition] = 0 }

        assertThat(errorOf(outside)).isEqualTo(DataError.File.Damaged)
        assertThat(errorOf(elsewhere)).isEqualTo(DataError.File.Damaged)
    }

    @Test
    fun `too many pages are refused`() {
        val zip = zipOf("1.jpg" to page("one"), "2.jpg" to page("two"), "3.jpg" to page("three"))

        assertThat(errorOf(zip, ArchiveLimits(pages = 2))).isEqualTo(DataError.File.TooLarge)
        assertThat(open(zip, ArchiveLimits(pages = 3)).pageCount).isEqualTo(3)
    }

    @Test
    fun `pages that are too large together are refused`() {
        val zip = zipOf("1.jpg" to ByteArray(600), "2.jpg" to ByteArray(600))

        assertThat(errorOf(zip, ArchiveLimits(totalBytes = 1_199))).isEqualTo(DataError.File.TooLarge)
        assertThat(open(zip, ArchiveLimits(totalBytes = 1_200)).pageCount).isEqualTo(2)
    }

    /** Zips over 4 GB write these highest numbers and put the real ones somewhere else. */
    @Test
    fun `a file over 4 GB is too large`() {
        val zip = zipOf("1.jpg" to page("one"))
        val end = zip.size - END_SIZE
        val hugeCount = zip.copyOf().also { it.fill(-1, end + 8, end + 12) }
        val hugePosition = zip.copyOf().also { it.fill(-1, end + LIST_POSITION, end + LIST_POSITION + 4) }

        assertThat(errorOf(hugeCount)).isEqualTo(DataError.File.TooLarge)
        assertThat(errorOf(hugePosition)).isEqualTo(DataError.File.TooLarge)
    }

    @Test
    fun `a zip with a comment at its end opens`() {
        val zip = zipOf("1.jpg" to page("one"))
        val comment = "Scanned by nobody".toByteArray()
        zip[zip.size - 2] = comment.size.toByte()

        assertThat(open(zip + comment).pages()).containsExactly("one")
    }

    @Test
    fun `one page that is too large does not affect the others`() {
        val comic = open(zipOf("1.jpg" to ByteArray(1_001), "2.jpg" to page("two")), ArchiveLimits(pageBytes = 1_000))

        assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.TooLarge))
        assertThat(comic.readPage(1).text()).isEqualTo("two")
    }

    /** A file can say 10 bytes and unpack to gigabytes. Reading has to stop at the size it promised. */
    @Test
    fun `a page that is larger than the file says is damaged`() {
        val lying = zipOf("1.jpg" to ByteArray(100_000)).withListEntry { putInt(it + UNPACKED_SIZE, 10) }

        assertThat(open(lying).readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
    }

    @Test
    fun `a page that is smaller than the file says is damaged`() {
        val lying = zipOf("1.jpg" to page("one")).withListEntry { putInt(it + UNPACKED_SIZE, 1_000) }

        assertThat(open(lying).readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
    }

    @Test
    fun `a page that does not fit into the memory is too large`() {
        val huge = zipOf("1.jpg" to page("one")).withListEntry { putInt(it + UNPACKED_SIZE, Int.MAX_VALUE) }
        val comic = open(huge, ArchiveLimits(pageBytes = Long.MAX_VALUE))

        assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.TooLarge))
    }

    @Test
    fun `a broken page does not affect the others`() {
        val zip = zipOf("1.jpg" to page("one"), "2.jpg" to page("two"))
        val noise = zip.copyOf().also { it.fill(-1, fromIndex = FIRST_PAGE, toIndex = FIRST_PAGE + 3) }
        val lost = zip.withListEntry { putInt(it + HEADER_POSITION, zip.size - 3) }
        val elsewhere = zip.withListEntry { putInt(it + HEADER_POSITION, 1) }

        listOf(noise, lost, elsewhere).map { open(it) }.forEach { comic ->
            assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
            assertThat(comic.readPage(1).text()).isEqualTo("two")
        }
    }

    @Test
    fun `a page with a rare compression is not supported`() {
        val rare = zipOf("1.jpg" to page("one")).withListEntry { putShort(it + METHOD, 14) }

        assertThat(open(rare).readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Unsupported))
    }

    @Test
    fun `a file that is gone while reading is unavailable`() {
        val comic = open(zipOf("1.jpg" to page("one")))
        comic.close()

        assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `a file that is gone before opening is unavailable`() {
        val file = fileOf(zipOf("1.jpg" to page("one")))
        file.close()

        assertThat(opener().openPack(file)).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `the file is closed with the comic, or at once when it cannot be opened`() {
        val good = fileOf(zipOf("1.jpg" to page("one")))
        val comic = checkNotNull(opener().openPack(good).getOrNull())
        assertThat(good.fileDescriptor.valid()).isTrue()
        comic.close()
        assertThat(good.fileDescriptor.valid()).isFalse()

        val bad = fileOf(page("no comic"))
        opener().openPack(bad)
        assertThat(bad.fileDescriptor.valid()).isFalse()
    }

    private fun page(text: String) = text.toByteArray()

    private fun PagePack.pages() = List(pageCount) { readPage(it).text() }

    private fun PekResult<ByteArray>.text() = getOrNull()?.decodeToString()

    private fun open(bytes: ByteArray, limits: ArchiveLimits = ArchiveLimits()): PagePack {
        val result = opener(limits).openPack(fileOf(bytes))
        return checkNotNull(result.getOrNull()) { "$result" }
    }

    private fun errorOf(bytes: ByteArray, limits: ArchiveLimits = ArchiveLimits()): DataError? =
        (opener(limits).openPack(fileOf(bytes)) as? PekResult.Failure)?.error

    private fun opener(limits: ArchiveLimits = ArchiveLimits()) =
        ComicFileOpener(ApplicationProvider.getApplicationContext(), limits)

    private fun fileOf(bytes: ByteArray): ParcelFileDescriptor = folder.newFile().apply {
        writeBytes(bytes)
    }.forReading()

    private companion object {
        /** Size of the last part of a zip, and where it says at which position the list of files starts. */
        const val END_SIZE = 22
        const val LIST_POSITION = 16

        /** Behind the header (30 bytes) and the name "1.jpg" of the first page. */
        const val FIRST_PAGE = 35
    }
}
