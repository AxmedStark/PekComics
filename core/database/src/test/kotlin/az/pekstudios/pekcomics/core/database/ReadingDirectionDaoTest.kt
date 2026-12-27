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
class ReadingDirectionDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        PekComicsDatabase::class.java,
    ).allowMainThreadQueries().build()
    private val dao = database.readingDirectionDao()

    @After
    fun tearDown() = database.close()

    @Test
    fun `every comic has its own direction, and the last choice counts`() = runTest {
        dao.save(ReadingDirectionEntity("manga", "RIGHT_TO_LEFT"))
        dao.save(ReadingDirectionEntity("comic", "RIGHT_TO_LEFT"))
        dao.save(ReadingDirectionEntity("comic", "LEFT_TO_RIGHT"))

        assertThat(dao.find("manga")).isEqualTo("RIGHT_TO_LEFT")
        assertThat(dao.find("comic")).isEqualTo("LEFT_TO_RIGHT")
        assertThat(dao.find("new")).isNull()
    }
}
