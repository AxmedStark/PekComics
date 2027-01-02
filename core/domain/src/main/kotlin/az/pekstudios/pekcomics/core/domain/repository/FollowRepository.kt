package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.Flow

/** The series whose new issues the user wants to hear about. */
interface FollowRepository {

    /** Gives a new set after every change. */
    val followed: Flow<Set<SeriesId>>

    suspend fun setFollowed(id: SeriesId, isFollowed: Boolean): PekResult<Unit>

    /** For a user who leaves for good. */
    suspend fun unfollowAll(): PekResult<Unit>
}
