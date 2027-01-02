package az.pekstudios.pekcomics.core.samples

import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.isSuccess
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SampleFollowRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "follows") }

    @Test
    fun `the followed series are still there after a restart`() = runTest {
        val repository = SampleFollowRepository(file)
        repository.setFollowed(DUCK, isFollowed = true)
        repository.setFollowed(FROG, isFollowed = true)
        repository.setFollowed(DUCK, isFollowed = false)

        assertThat(repository.followed.first()).containsExactly(FROG)
        assertThat(SampleFollowRepository(file).followed.first()).containsExactly(FROG)
    }

    @Test
    fun `nothing is followed at first, and again after the last one is left`() = runTest {
        assertThat(SampleFollowRepository(file).followed.first()).isEmpty()

        SampleFollowRepository(file).setFollowed(DUCK, isFollowed = true)
        SampleFollowRepository(file).setFollowed(DUCK, isFollowed = false)

        assertThat(SampleFollowRepository(file).followed.first()).isEmpty()
    }

    @Test
    fun `nothing is left after following none any more`() = runTest {
        val repository = SampleFollowRepository(file)
        repository.setFollowed(DUCK, isFollowed = true)
        repository.setFollowed(FROG, isFollowed = true)

        assertThat(repository.unfollowAll().isSuccess).isTrue()

        assertThat(repository.followed.first()).isEmpty()
        assertThat(SampleFollowRepository(file).followed.first()).isEmpty()
    }

    @Test
    fun `a change that can't be saved is not shown`() = runTest {
        // A folder can't be written like a file.
        val repository = SampleFollowRepository(folder.root)

        assertThat(repository.setFollowed(DUCK, isFollowed = true).isSuccess).isFalse()
        assertThat(repository.followed.first()).isEmpty()
    }

    private companion object {
        val DUCK = SeriesId("sample-1")
        val FROG = SeriesId("sample-3")
    }
}
