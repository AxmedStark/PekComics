package az.pekstudios.pekcomics.core.data.repository

import az.pekstudios.pekcomics.core.data.comic.ComicFolder
import az.pekstudios.pekcomics.core.data.comic.SavedCovers
import az.pekstudios.pekcomics.core.domain.repository.LibraryRepository
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.onSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class LibraryRepositoryImpl @Inject constructor(
    private val folder: ComicFolder,
    private val covers: SavedCovers,
) : LibraryRepository {

    override suspend fun chooseFolder(address: String): PekResult<Unit> = withContext(Dispatchers.IO) {
        folder.choose(address).onSuccess { covers.removeAll() }
    }

    override suspend fun removeFolder() = withContext(Dispatchers.IO) {
        folder.remove()
        covers.removeAll()
    }

    override suspend fun comics(): PekResult<List<LibraryComic>?> = withContext(Dispatchers.IO) { folder.comics() }
}
