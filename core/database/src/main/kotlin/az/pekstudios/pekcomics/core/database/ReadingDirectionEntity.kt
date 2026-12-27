package az.pekstudios.pekcomics.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Not a part of [ReadingProgressEntity], which is written anew with every page. */
@Entity(tableName = "reading_direction")
data class ReadingDirectionEntity(@PrimaryKey val comicId: String, val direction: String)
