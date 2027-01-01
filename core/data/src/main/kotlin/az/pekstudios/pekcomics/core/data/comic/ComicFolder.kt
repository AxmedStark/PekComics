package az.pekstudios.pekcomics.core.data.comic

import android.content.Context
import androidx.core.net.toUri
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.map
import az.pekstudios.platform.files.NaturalOrder
import az.pekstudios.platform.otherapps.ChosenFolder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The comics in the folder that the user picked. Its functions block, so call them off the main thread. */
internal class ComicFolder @Inject constructor(@ApplicationContext context: Context) {

    private val folder = ChosenFolder(context)

    fun choose(address: String): PekResult<Unit> = folder.choose(address.toUri())

    /** The files stay, only the permission to read them ends. */
    fun remove() = folder.remove()

    /** Null when no folder is chosen. */
    fun comics(): PekResult<List<LibraryComic>?> = folder.files(::isComic).map { files ->
        files?.sortedWith(compareBy(NaturalOrder) { it.name })?.map { file ->
            LibraryComic(ComicId(file.address.toString()), title = titleOf(file.name))
        }
    }
}
