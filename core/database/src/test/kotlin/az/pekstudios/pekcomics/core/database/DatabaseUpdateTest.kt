package az.pekstudios.pekcomics.core.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.database.di.DatabaseModule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What the user has read must not get lost when the app is updated. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseUpdateTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `version 1 keeps its pages`() = runTest {
        createVersion1()

        val database = DatabaseModule.provideDatabase(context)

        assertThat(database.readingProgressDao().find("first"))
            .isEqualTo(ReadingProgressEntity("first", page = 3, pageCount = 20))
        assertThat(database.readingDirectionDao().find("first")).isNull()
        database.close()
    }

    /** As it is written in schemas/1.json. */
    private fun createVersion1() = context.openOrCreateDatabase("pekcomics_db", Context.MODE_PRIVATE, null).use {
        it.execSQL(
            "CREATE TABLE reading_progress (comicId TEXT NOT NULL, page INTEGER NOT NULL, " +
                "pageCount INTEGER NOT NULL, PRIMARY KEY(comicId))",
        )
        it.execSQL("INSERT INTO reading_progress VALUES ('first', 3, 20)")
        it.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        it.execSQL("INSERT INTO room_master_table VALUES (42, '3c461df351ac1090be4dd70b28b798aa')")
        it.version = 1
    }
}
