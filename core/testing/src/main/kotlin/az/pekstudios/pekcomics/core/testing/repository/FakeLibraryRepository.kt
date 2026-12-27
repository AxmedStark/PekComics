package az.pekstudios.pekcomics.core.testing.repository

import az.pekstudios.pekcomics.core.domain.repository.LibraryRepository
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult

class FakeLibraryRepository : LibraryRepository {

    /** Null while no folder is chosen. */
    var folder: String? = null
    var comics = emptyList<LibraryComic>()
    var chooseResult: PekResult<Unit> = PekResult.Success(Unit)
    var failure: PekResult.Failure? = null

    override suspend fun chooseFolder(address: String): PekResult<Unit> {
        if (chooseResult is PekResult.Success) folder = address
        return chooseResult
    }

    override suspend fun removeFolder() {
        folder = null
        failure = null
    }

    override suspend fun comics(): PekResult<List<LibraryComic>?> =
        failure ?: PekResult.Success(comics.takeIf { folder != null })
}
