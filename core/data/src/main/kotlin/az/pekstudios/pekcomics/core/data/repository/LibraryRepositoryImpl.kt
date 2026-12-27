package az.pekstudios.pekcomics.core.data.repository

import az.pekstudios.pekcomics.core.data.comic.ComicFolder
import az.pekstudios.pekcomics.core.domain.repository.LibraryRepository
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class LibraryRepositoryImpl @Inject constructor(private val folder: ComicFolder) : LibraryRepository {
    override suspend fun chooseFolder(address: String): PekResult<Unit> =
        withContext(Dispatchers.IO) { folder.choose(address) }

    override suspend fun removeFolder() = withContext(Dispatchers.IO) { folder.remove() }

    override suspend fun comics(): PekResult<List<LibraryComic>?> = withContext(Dispatchers.IO) { folder.comics() }
}
