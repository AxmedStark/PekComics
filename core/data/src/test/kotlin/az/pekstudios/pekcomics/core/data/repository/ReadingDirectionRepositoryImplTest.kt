package az.pekstudios.pekcomics.core.data.repository

import android.database.SQLException
import az.pekstudios.pekcomics.core.database.ReadingDirectionDao
import az.pekstudios.pekcomics.core.database.ReadingDirectionEntity
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingDirection
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ReadingDirectionRepositoryImplTest {

    private val dao = FakeReadingDirectionDao()
    private val repository = ReadingDirectionRepositoryImpl(dao)

    @Test
    fun `a manga stays a manga`() = runTest {
        repository.save(MANGA, ReadingDirection.RIGHT_TO_LEFT)

        assertThat(repository.direction(MANGA)).isEqualTo(ReadingDirection.RIGHT_TO_LEFT)
        assertThat(dao.saved).containsExactly(MANGA.key, "RIGHT_TO_LEFT")
    }

    @Test
    fun `a new comic is read from left to right`() = runTest {
        assertThat(repository.direction(MANGA)).isEqualTo(ReadingDirection.LEFT_TO_RIGHT)
    }

    /** A newer app can know directions that this one doesn't. */
    @Test
    fun `an unknown direction is read from left to right`() = runTest {
        dao.saved[MANGA.key] = "BOTTOM_TO_TOP"

        assertThat(repository.direction(MANGA)).isEqualTo(ReadingDirection.LEFT_TO_RIGHT)
    }

    /** For example because the phone has no space left. Reading has to go on. */
    @Test
    fun `a broken database does not stop the reading`() = runTest {
        dao.error = SQLException("disk full")

        repository.save(MANGA, ReadingDirection.RIGHT_TO_LEFT)

        assertThat(repository.direction(MANGA)).isEqualTo(ReadingDirection.LEFT_TO_RIGHT)
    }

    private class FakeReadingDirectionDao : ReadingDirectionDao {
        val saved = mutableMapOf<String, String>()
        var error: SQLException? = null

        override suspend fun find(comicId: String): String? {
            error?.let { throw it }
            return saved[comicId]
        }

        override suspend fun save(direction: ReadingDirectionEntity) {
            error?.let { throw it }
            saved[direction.comicId] = direction.direction
        }
    }

    private companion object {
        val MANGA = ComicId("content://comics/manga")
    }
}
