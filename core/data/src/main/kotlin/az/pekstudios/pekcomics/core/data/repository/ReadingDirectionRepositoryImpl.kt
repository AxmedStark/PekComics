package az.pekstudios.pekcomics.core.data.repository

import android.database.SQLException
import az.pekstudios.pekcomics.core.database.ReadingDirectionDao
import az.pekstudios.pekcomics.core.database.ReadingDirectionEntity
import az.pekstudios.pekcomics.core.domain.repository.ReadingDirectionRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingDirection
import timber.log.Timber
import javax.inject.Inject

internal class ReadingDirectionRepositoryImpl @Inject constructor(private val dao: ReadingDirectionDao) :
    ReadingDirectionRepository {

    override suspend fun direction(id: ComicId): ReadingDirection {
        val saved = try {
            dao.find(id.key)
        } catch (e: SQLException) {
            Timber.w(e, "The reading direction could not be read")
            null
        }
        return ReadingDirection.entries.find { it.name == saved } ?: ReadingDirection.LEFT_TO_RIGHT
    }

    override suspend fun save(id: ComicId, direction: ReadingDirection) = try {
        dao.save(ReadingDirectionEntity(id.key, direction.name))
    } catch (e: SQLException) {
        Timber.w(e, "The reading direction could not be saved")
    }
}
