package az.pekstudios.pekcomics.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface ReadingDirectionDao {

    @Query("SELECT direction FROM reading_direction WHERE comicId = :comicId")
    suspend fun find(comicId: String): String?

    @Upsert
    suspend fun save(direction: ReadingDirectionEntity)
}
