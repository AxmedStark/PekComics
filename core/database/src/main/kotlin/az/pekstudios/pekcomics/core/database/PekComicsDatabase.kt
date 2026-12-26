package az.pekstudios.pekcomics.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ReadingProgressEntity::class], version = 1, exportSchema = true)
abstract class PekComicsDatabase : RoomDatabase() {
    abstract fun readingProgressDao(): ReadingProgressDao
}
