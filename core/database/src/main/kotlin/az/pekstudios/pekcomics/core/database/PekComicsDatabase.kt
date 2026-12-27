package az.pekstudios.pekcomics.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ReadingProgressEntity::class, ReadingDirectionEntity::class],
    version = 2,
    exportSchema = true,
    // Room writes these itself from the files in schemas/.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class PekComicsDatabase : RoomDatabase() {
    abstract fun readingProgressDao(): ReadingProgressDao
    abstract fun readingDirectionDao(): ReadingDirectionDao
}
