package az.pekstudios.pekcomics.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val comicId: String,
    /** Counted from 0. */
    val page: Int,
    /** So that a list can show how far a comic is read without opening its file. */
    val pageCount: Int,
)
