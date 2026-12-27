package az.pekstudios.pekcomics.core.data.repository

import android.database.SQLException
import az.pekstudios.pekcomics.core.database.ReadingProgressDao
import az.pekstudios.pekcomics.core.database.ReadingProgressEntity
import az.pekstudios.pekcomics.core.domain.repository.ReadingProgressRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber
import javax.inject.Inject

internal class ReadingProgressRepositoryImpl @Inject constructor(private val dao: ReadingProgressDao) :
    ReadingProgressRepository {

    override val all: Flow<Map<ComicId, ReadingProgress>> = dao.all()
        .map { comics -> comics.associate { ComicId(it.comicId) to ReadingProgress(it.page, it.pageCount) } }
        .catch { problem ->
            // Anything else is a mistake in the code and has to be seen.
            if (problem !is SQLException) throw problem
            Timber.w(problem, "The last pages could not be read")
            emit(emptyMap())
        }

    override suspend fun lastPage(id: ComicId): Int = try {
        dao.find(id.key)?.page ?: 0
    } catch (e: SQLException) {
        Timber.w(e, "The last page could not be read")
        0
    }

    override suspend fun save(id: ComicId, page: Int, pageCount: Int) = try {
        dao.save(ReadingProgressEntity(id.key, page, pageCount))
    } catch (e: SQLException) {
        Timber.w(e, "The last page could not be saved")
    }
}
