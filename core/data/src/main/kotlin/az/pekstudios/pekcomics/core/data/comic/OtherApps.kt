package az.pekstudios.pekcomics.core.data.comic

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract.Document
import az.pekstudios.platform.otherapps.askOtherApp
import az.pekstudios.platform.otherapps.nameOf

/** The name that the other app gives its file, without the ending. */
internal fun ContentResolver.titleOf(address: Uri): String = titleOf(nameOf(address))

/** When the file was changed, and its size. Null when the other app doesn't tell it. */
internal fun ContentResolver.versionOf(address: Uri): String? = askOtherApp {
    val columns = arrayOf(Document.COLUMN_LAST_MODIFIED, Document.COLUMN_SIZE)
    query(address, columns, null, null, null)?.use { row ->
        if (!row.moveToFirst()) return@use null
        val (modified, size) = columns.map { name -> row.getColumnIndex(name).takeIf { it >= 0 }?.let(row::getLong) }
        if (modified != null && modified > 0) "$modified $size" else null
    }
}
