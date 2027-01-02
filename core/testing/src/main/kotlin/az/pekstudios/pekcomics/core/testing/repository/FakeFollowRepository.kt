package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.FollowRepository
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.MutableStateFlow

class FakeFollowRepository : FollowRepository {

    override val followed = MutableStateFlow(emptySet<SeriesId>())

    /** Why a change fails, if it does. */
    var error: DataError? = null

    override suspend fun setFollowed(id: SeriesId, isFollowed: Boolean): PekResult<Unit> {
        error?.let { return PekResult.Failure(it) }
        followed.value = if (isFollowed) followed.value + id else followed.value - id
        return PekResult.Success(Unit)
    }

    /** Runs before [unfollowAll] does anything, to keep it waiting. */
    var beforeUnfollowAll: suspend () -> Unit = {}

    override suspend fun unfollowAll(): PekResult<Unit> {
        beforeUnfollowAll()
        error?.let { return PekResult.Failure(it) }
        followed.value = emptySet()
        return PekResult.Success(Unit)
    }
}
