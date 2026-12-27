package az.pekstudios.pekcomics.core.domain.repository

import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult

/** The one folder on the phone where the user keeps comics. */
interface LibraryRepository {

    /** Takes the place of the folder before. [address] comes from Android's folder picker. */
    suspend fun chooseFolder(address: String): PekResult<Unit>

    /** Only the app forgets it. The files stay. */
    suspend fun removeFolder()

    /** What is in the folder now, also in the folders inside it. Null when no folder is chosen. */
    suspend fun comics(): PekResult<List<LibraryComic>?>
}
