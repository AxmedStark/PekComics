package az.pekstudios.pekcomics.core.archive.rar

import android.app.Application
import android.content.ComponentName
import android.os.DeadObjectException
import android.os.IBinder
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.ComicFileOpener
import az.pekstudios.pekcomics.core.archive.PagePack
import az.pekstudios.pekcomics.core.archive.forReading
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
import java.io.DataOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CbrFileTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val archives = mutableListOf<FakeRarArchive>()

    private lateinit var file: ParcelFileDescriptor

    @Before
    fun answerAtOnce() {
        shadowOf(app).setBindServiceCallsOnServiceConnectedDirectly(true)
    }

    @Test
    fun `pages come in reading order, and only pictures are pages`() {
        val comic = open("notes.txt", "10.jpg", "9.jpg", "__MACOSX/1.jpg", "1.jpg")

        assertThat(comic.pages()).containsExactly("1.jpg", "9.jpg", "10.jpg").inOrder()
    }

    @Test
    fun `a file that cannot be shown says why, and is closed`() {
        assertThat(errorOf()).isEqualTo(DataError.File.Empty)
        assertThat(errorOf(FakeRarFile("1.jpg", isLocked = true))).isEqualTo(DataError.File.Protected)
        assertThat(errorOf(FakeRarFile("1.jpg"), FakeRarFile("2.jpg"), limits = ArchiveLimits(pages = 1)))
            .isEqualTo(DataError.File.TooLarge)

        assertThat(file.fileDescriptor.valid()).isFalse()
        assertThat(shadowOf(app).boundServiceConnections).isEmpty()
    }

    /** The sum of these two is larger than any number, so it turns negative. */
    @Test
    fun `sizes that no phone has are refused`() {
        val huge = listOf("1.jpg", "2.jpg").map { FakeRarFile(it, size = Long.MAX_VALUE) }

        assertThat(errorOf(*huge.toTypedArray())).isEqualTo(DataError.File.TooLarge)
    }

    @Test
    fun `a bad page says why and does not affect the others`() {
        val comic = open(
            FakeRarFile("1.jpg"),
            FakeRarFile("2.jpg", size = 1_001),
            broken("3.jpg", DataError.File.Damaged),
            broken("4.jpg", DataError.File.Unsupported),
            FakeRarFile("5.jpg"),
            limits = ArchiveLimits(pageBytes = 1_000),
        )

        assertThat(comic.pages())
            .containsExactly(
                "1.jpg",
                DataError.File.TooLarge,
                DataError.File.Damaged,
                DataError.File.Unsupported,
                "5.jpg",
            )
            .inOrder()
    }

    @Test
    fun `every archive is closed after use`() {
        open("1.jpg", "2.jpg").pages()

        assertThat(archives).hasSize(3)
        assertThat(archives.all { it.isClosed }).isTrue()
    }

    @Test
    fun `closing the comic closes the file and lets the process go`() {
        val comic = open("1.jpg")
        assertThat(file.fileDescriptor.valid()).isTrue()
        assertThat(shadowOf(app).boundServiceConnections).hasSize(1)

        comic.close()

        assertThat(file.fileDescriptor.valid()).isFalse()
        assertThat(shadowOf(app).boundServiceConnections).isEmpty()
        assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    @Test
    fun `a file that crashes the process is damaged`() {
        answerWith(TestService(find = { throw DeadObjectException() }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        answerWith(TestService(find = { writeInt(2) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))
    }

    /** The answer ends in the middle when the process dies while it writes. */
    @Test
    fun `a page that crashes the process is damaged`() {
        val comic = open(TestService(read = { }))
        assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        val halfway = open(TestService(read = { writeInt(100) }))
        assertThat(halfway.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        val gone = open(TestService(read = { throw DeadObjectException() }))
        assertThat(gone.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Damaged))
    }

    /** Android ends processes when it needs memory, and a bad page crashes the process for the next one too. */
    @Test
    fun `a page gets a new process when the old one is gone`() {
        val comic = open(TestService(read = { throw DeadObjectException() }))
        val old = shadowOf(app).boundServiceConnections.single()
        answerWith(binderOf(FakeRarFile("1.jpg")))

        assertThat(comic.readPage(0).getOrNull()?.decodeToString()).isEqualTo("1.jpg")
        assertThat(shadowOf(app).boundServiceConnections).hasSize(1)
        assertThat(shadowOf(app).boundServiceConnections).doesNotContain(old)
    }

    @Test
    fun `a closed comic does not start the process again`() {
        val comic = open(TestService(read = { throw DeadObjectException() }))
        comic.close()

        assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
        assertThat(shadowOf(app).boundServiceConnections).isEmpty()
    }

    /** A harmful file could take over the process, so its answers are checked as well. */
    @Test
    fun `answers that ask for too much are refused`() {
        answerWith(TestService(find = { writeInt(Int.MAX_VALUE) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.TooLarge))

        answerWith(TestService(find = { writeInt(0) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        answerWith(TestService(find = { writeInt(-1_000) }))
        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Damaged))

        val comic = open(TestService(read = { writeInt(Int.MAX_VALUE) }))
        assertThat(comic.readPage(0)).isEqualTo(PekResult.Failure(DataError.File.TooLarge))
    }

    @Test
    fun `without the process the comic is unavailable`() {
        shadowOf(app).declareComponentUnbindable(ComponentName(app, RarService::class.java))

        assertThat(openFile()).isEqualTo(PekResult.Failure(DataError.File.Unavailable))
    }

    private fun PagePack.pages(): List<Any?> = List(pageCount) {
        when (val page = readPage(it)) {
            is PekResult.Success -> page.data.decodeToString()
            is PekResult.Failure -> page.error
        }
    }

    private fun open(vararg names: String): PagePack = open(*names.map { FakeRarFile(it) }.toTypedArray())

    private fun open(vararg files: FakeRarFile, limits: ArchiveLimits = ArchiveLimits()): PagePack =
        open(binderOf(*files, limits = limits), limits)

    private fun open(service: IBinder, limits: ArchiveLimits = ArchiveLimits()): PagePack {
        answerWith(service)
        val result = openFile(limits)
        return checkNotNull(result.getOrNull()) { "$result" }
    }

    private fun errorOf(vararg files: FakeRarFile, limits: ArchiveLimits = ArchiveLimits()): DataError? {
        answerWith(binderOf(*files, limits = limits))
        return (openFile(limits) as? PekResult.Failure)?.error
    }

    private fun openFile(limits: ArchiveLimits = ArchiveLimits()): PekResult<PagePack> {
        file = folder.newFile().apply { writeBytes(START_OF_RAR) }.forReading()
        return ComicFileOpener(app, limits).openPack(file)
    }

    private fun binderOf(vararg files: FakeRarFile, limits: ArchiveLimits = ArchiveLimits()) =
        RarBinder(limits, giveUp = { }) { FakeRarArchive(files.toList()).also(archives::add) }

    private fun answerWith(service: IBinder) =
        shadowOf(app).setComponentNameAndServiceForBindService(ComponentName(app, RarService::class.java), service)

    private companion object {
        /** "Rar!" and three more bytes. The real library is not here, so nothing has to follow. */
        val START_OF_RAR = byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x01, 0x00)
    }
}

/** Stands for a process that a harmful file has crashed or taken over. */
private class TestService(
    /** By default there is one page. */
    private val find: DataOutputStream.() -> Unit = {
        writeInt(1)
        writeInt(0)
    },
    private val read: DataOutputStream.() -> Unit = { },
) : IRarService.Stub() {

    override fun findPages(rar: ParcelFileDescriptor, answer: ParcelFileDescriptor) = answer.write(find)

    override fun readPage(rar: ParcelFileDescriptor, position: Int, answer: ParcelFileDescriptor) = answer.write(read)

    private fun ParcelFileDescriptor.write(block: DataOutputStream.() -> Unit) =
        DataOutputStream(ParcelFileDescriptor.AutoCloseOutputStream(this)).use(block)
}
