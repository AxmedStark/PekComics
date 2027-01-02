package az.pekstudios.pekcomics.core.samples

import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Keeps the followed series in [file], one on each line, until there is an account to keep them in. */
class SampleFollowRepository(private val file: File) : FollowRepository {

    private val mutex = Mutex()

    /** Null before the file was read. */
    private val saved = MutableStateFlow<Set<SeriesId>?>(null)

    override val followed: Flow<Set<SeriesId>> = saved
        .onStart { mutex.withLock { load() } }
        .filterNotNull()

    override suspend fun setFollowed(id: SeriesId, isFollowed: Boolean): PekResult<Unit> =
        change { if (isFollowed) it + id else it - id }

    override suspend fun unfollowAll(): PekResult<Unit> = change { emptySet() }

    private suspend fun change(transform: (Set<SeriesId>) -> Set<SeriesId>): PekResult<Unit> = mutex.withLock {
        val changed = transform(load())
        try {
            withContext(Dispatchers.IO) { file.writeText(changed.joinToString("\n") { it.key }) }
            saved.value = changed
            PekResult.Success(Unit)
        } catch (e: IOException) {
            PekResult.Failure(DataError.Unknown(e))
        }
    }

    private suspend fun load(): Set<SeriesId> = saved.value ?: withContext(Dispatchers.IO) {
        if (file.isFile) file.readLines().filter { it.isNotEmpty() }.map(::SeriesId).toSet() else emptySet()
    }.also { saved.value = it }
}
