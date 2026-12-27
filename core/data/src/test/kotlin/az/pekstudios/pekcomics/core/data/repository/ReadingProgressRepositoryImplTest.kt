package az.pekstudios.pekcomics.core.data.repository

import android.database.SQLException
import az.pekstudios.pekcomics.core.database.ReadingProgressDao
import az.pekstudios.pekcomics.core.database.ReadingProgressEntity
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ReadingProgressRepositoryImplTest {

    private val dao = FakeReadingProgressDao()
    private val repository = ReadingProgressRepositoryImpl(dao)

    @Test
    fun `a comic goes on where the user stopped`() = runTest {
        repository.save(COMIC, page = 12, pageCount = 40)

        assertThat(repository.lastPage(COMIC)).isEqualTo(12)
        assertThat(dao.saved).containsExactly(COMIC.key, ReadingProgressEntity(COMIC.key, page = 12, pageCount = 40))
    }

    @Test
    fun `a new comic starts at its first page`() = runTest {
        assertThat(repository.lastPage(COMIC)).isEqualTo(0)
    }

    @Test
    fun `it tells how far every comic is read`() = runTest {
        repository.save(COMIC, page = 12, pageCount = 40)

        assertThat(repository.all.firstOrNull()).containsExactly(COMIC, ReadingProgress(page = 12, pageCount = 40))
    }

    /** For example because the phone has no space left. Reading has to go on. */
    @Test
    fun `a broken database does not stop the reading`() = runTest {
        dao.error = SQLException("disk full")

        repository.save(COMIC, page = 12, pageCount = 40)

        assertThat(repository.lastPage(COMIC)).isEqualTo(0)
        assertThat(repository.all.firstOrNull()).isEmpty()
    }

    private class FakeReadingProgressDao : ReadingProgressDao {
        val saved = mutableMapOf<String, ReadingProgressEntity>()
        var error: SQLException? = null

        override suspend fun find(comicId: String): ReadingProgressEntity? {
            error?.let { throw it }
            return saved[comicId]
        }

        override fun all() = flow {
            error?.let { throw it }
            emit(saved.values.toList())
        }

        override suspend fun save(progress: ReadingProgressEntity) {
            error?.let { throw it }
            saved[progress.comicId] = progress
        }
    }

    private companion object {
        val COMIC = ComicId("content://comics/1")
    }
}
