package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.model.FreeEpisodeId
import az.pekstudios.pekcomics.core.model.FreeLanguage
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.flow.Flow

/** Pepper&Carrot by David Revoy. Its license, CC BY 4.0, lets everybody share it, with the name of the author. */
interface FreeComicRepository {

    /** The downloaded episodes. They are copies in the app like the others, and can be removed there. */
    val downloaded: Flow<Map<FreeEpisodeId, ComicId>>

    /** Sorted by name. */
    suspend fun languages(): PekResult<List<FreeLanguage>>

    /** The episodes that exist in this language, the first one first. */
    suspend fun episodes(language: String): PekResult<List<FreeEpisode>>

    /** Keeps the whole episode or nothing. [onPage] gets the number of pages that are there. */
    suspend fun download(episode: FreeEpisode, onPage: (Int) -> Unit = {}): PekResult<ComicId>
}
