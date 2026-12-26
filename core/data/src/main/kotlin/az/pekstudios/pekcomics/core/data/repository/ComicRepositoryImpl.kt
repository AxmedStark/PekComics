package az.pekstudios.pekcomics.core.data.repository

import az.pekstudios.pekcomics.core.data.comic.ComicFiles
import az.pekstudios.pekcomics.core.data.comic.OpenComics
import az.pekstudios.pekcomics.core.domain.repository.ComicRepository
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class ComicRepositoryImpl @Inject constructor(
    private val openComics: OpenComics,
    private val files: ComicFiles,
) : ComicRepository {

    override suspend fun open(id: ComicId): PekResult<Comic> = openComics.open(id).map { file ->
        Comic(id, title = withContext(Dispatchers.IO) { files.title(id) }, pageCount = file.pageCount)
    }

    override suspend fun close(id: ComicId) = openComics.close(id)
}
