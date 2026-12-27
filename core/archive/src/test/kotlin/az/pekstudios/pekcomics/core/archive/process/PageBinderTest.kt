package az.pekstudios.pekcomics.core.archive.process

import android.os.Looper
import android.os.ParcelFileDescriptor
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.forReading
import az.pekstudios.pekcomics.core.archive.rar.FakeRarArchive
import az.pekstudios.pekcomics.core.archive.rar.FakeRarFile
import az.pekstudios.pekcomics.core.archive.rar.RarBinder
import az.pekstudios.platform.common.DataError
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PageBinderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private var hasGivenUp = false

    /** A harmful file can keep the library busy forever. */
    @Test
    fun `a file that takes too long is given up, and the app hears about it`() {
        assertThat(findPagesIn(Duration.ofSeconds(31))).isEqualTo(DataError.File.TooLarge.toAnswer())
        assertThat(hasGivenUp).isTrue()
    }

    @Test
    fun `a file that is read in time is not given up later`() {
        assertThat(findPagesIn(Duration.ofSeconds(29))).isEqualTo(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(5))

        assertThat(hasGivenUp).isFalse()
    }

    /** The number that the answer starts with. */
    private fun findPagesIn(time: Duration): Int {
        val binder = RarBinder(ArchiveLimits(), giveUp = { hasGivenUp = true }) {
            shadowOf(Looper.getMainLooper()).idleFor(time)
            FakeRarArchive(listOf(FakeRarFile("1.jpg")))
        }
        val (answer, target) = ParcelFileDescriptor.createPipe()
        binder.findPages(folder.newFile().forReading(), target)
        return DataInputStream(ParcelFileDescriptor.AutoCloseInputStream(answer)).use { it.readInt() }
    }
}
