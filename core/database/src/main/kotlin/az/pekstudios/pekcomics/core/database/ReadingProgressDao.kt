package az.pekstudios.pekcomics.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface ReadingProgressDao {

    @Query("SELECT * FROM reading_progress WHERE comicId = :comicId")
    suspend fun find(comicId: String): ReadingProgressEntity?

    @Upsert
    suspend fun save(progress: ReadingProgressEntity)
}
