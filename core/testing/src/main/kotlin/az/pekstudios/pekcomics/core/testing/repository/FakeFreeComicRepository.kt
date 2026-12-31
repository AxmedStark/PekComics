package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.FreeComicRepository
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.model.FreeEpisodeId
import az.pekstudios.pekcomics.core.model.FreeLanguage
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeFreeComicRepository : FreeComicRepository {

    override val downloaded = MutableStateFlow(emptyMap<FreeEpisodeId, ComicId>())
    val episodes = mutableListOf<FreeEpisode>()
    var failure: PekResult.Failure? = null

    /** A download waits after its first page until this is completed. */
    var restOfDownload = CompletableDeferred(Unit)

    override suspend fun languages(): PekResult<List<FreeLanguage>> = failure
        ?: PekResult.Success(episodes.map { it.language }.distinct().map { FreeLanguage(it, "Language $it") })

    override suspend fun episodes(language: String): PekResult<List<FreeEpisode>> = failure
        ?: PekResult.Success(episodes.filter { it.language == language })

    override suspend fun download(episode: FreeEpisode, onPage: (Int) -> Unit): PekResult<ComicId> {
        onPage(1)
        restOfDownload.await()
        failure?.let { return it }
        val copy = ComicId("copy of ${episode.id.key}")
        downloaded.update { it + (episode.id to copy) }
        return PekResult.Success(copy)
    }
}
