package az.pekstudios.pekcomics.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingProgressDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        PekComicsDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.readingProgressDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `every comic has its own page`() = runTest {
        dao.save(ReadingProgressEntity("first", page = 3, pageCount = 20))
        dao.save(ReadingProgressEntity("second", page = 7, pageCount = 30))

        assertThat(dao.find("second")).isEqualTo(ReadingProgressEntity("second", page = 7, pageCount = 30))
        assertThat(dao.find("third")).isNull()
    }

    @Test
    fun `reading on replaces the old page`() = runTest {
        dao.save(ReadingProgressEntity("first", page = 3, pageCount = 20))
        dao.save(ReadingProgressEntity("first", page = 4, pageCount = 20))

        assertThat(dao.find("first")?.page).isEqualTo(4)
    }
}
