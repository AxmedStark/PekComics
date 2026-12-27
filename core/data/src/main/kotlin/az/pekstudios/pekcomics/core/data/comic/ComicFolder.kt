package az.pekstudios.pekcomics.core.data.comic

import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.core.net.toUri
import az.pekstudios.pekcomics.core.archive.NaturalOrder
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.LibraryComic
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

private const val MAX_COMICS = 5_000
private const val MAX_FOLDERS = 1_000

/**
 * The folder that the user picked. Android remembers it together with the permission
 * to read it, so the two can never disagree. Its functions block, so call them off the main thread.
 */
internal class ComicFolder @Inject constructor(@ApplicationContext private val context: Context) {

    private class Entry(val id: String, val name: String, val isFolder: Boolean)

    private val resolver = context.contentResolver

    fun choose(address: String): PekResult<Unit> {
        val folder = address.toUri()
        askOtherApp { resolver.takePersistableUriPermission(folder, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            ?: return PekResult.Failure(DataError.File.Unavailable)
        forget(chosenFolders() - folder)
        return PekResult.Success(Unit)
    }

    /** The files stay, only the permission to read them ends. */
    fun remove() = forget(chosenFolders())

    /** Null when no folder is chosen. */
    fun comics(): PekResult<List<LibraryComic>?> {
        val folder = chosenFolders().firstOrNull() ?: return PekResult.Success(null)
        val comics = filesIn(folder)?.sortedWith(compareBy(NaturalOrder) { it.name })?.map { file ->
            val address = DocumentsContract.buildDocumentUriUsingTree(folder, file.id)
            LibraryComic(ComicId(address.toString()), title = titleOf(file.name))
        }
        return if (comics != null) PekResult.Success(comics) else PekResult.Failure(DataError.File.Unavailable)
    }

    private fun forget(folders: List<Uri>) = folders.forEach { folder ->
        askOtherApp { resolver.releasePersistableUriPermission(folder, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    private fun chosenFolders(): List<Uri> = resolver.persistedUriPermissions
        .filter { it.isReadPermission && DocumentsContract.isTreeUri(it.uri) }
        .map { it.uri }

    /** One folder after the other. Null when the chosen one can't be read; a broken one inside it is skipped. */
    private fun filesIn(folder: Uri): List<Entry>? {
        val root = DocumentsContract.getTreeDocumentId(folder)
        val comics = mutableListOf<Entry>()
        // A set, because a folder can contain itself.
        val folders = linkedSetOf(root)
        var next: String? = root
        var done = 0
        while (next != null && comics.size < MAX_COMICS) {
            val entries = entriesOf(folder, next)
            if (entries == null && next == root) return null
            entries.orEmpty().forEach { entry ->
                if (!entry.isFolder && isComic(entry.name)) comics += entry
                if (entry.isFolder && folders.size < MAX_FOLDERS) folders += entry.id
            }
            done++
            next = folders.elementAtOrNull(done)
        }
        return comics.take(MAX_COMICS)
    }

    private fun entriesOf(folder: Uri, id: String): List<Entry>? = askOtherApp {
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
        resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(folder, id), columns, null, null, null)
            ?.use { rows -> generateSequence { if (rows.moveToNext()) rows else null }.mapNotNull(::entryOf).toList() }
    }

    private fun entryOf(row: Cursor): Entry? {
        val id = row.getString(0)
        val name = row.getString(1)
        val isFolder = row.getString(2) == Document.MIME_TYPE_DIR
        return if (id != null && name != null) Entry(id, name, isFolder) else null
    }
}
