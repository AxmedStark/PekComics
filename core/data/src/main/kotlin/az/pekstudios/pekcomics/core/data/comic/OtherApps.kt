package az.pekstudios.pekcomics.core.data.comic

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract.Document
import android.provider.OpenableColumns
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.common.PekResult
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestOutputStream
import java.security.MessageDigest

private const val BUFFER = 64 * 1024

/** The code that answers belongs to another app, so any exception can come out of it. */
@Suppress("TooGenericExceptionCaught")
internal fun <T> askOtherApp(question: () -> T?): T? = try {
    question()
} catch (e: IOException) {
    logProblem(e)
} catch (e: RuntimeException) {
    logProblem(e)
}

/** The name that the other app gives its file, without the ending. */
internal fun ContentResolver.titleOf(address: Uri): String {
    val name = askOtherApp {
        query(address, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    }
    return titleOf(name ?: address.lastPathSegment.orEmpty())
}

/** When the file was changed, and its size. Null when the other app doesn't tell it. */
internal fun ContentResolver.versionOf(address: Uri): String? = askOtherApp {
    val columns = arrayOf(Document.COLUMN_LAST_MODIFIED, Document.COLUMN_SIZE)
    query(address, columns, null, null, null)?.use { row ->
        if (!row.moveToFirst()) return@use null
        val (modified, size) = columns.map { name -> row.getColumnIndex(name).takeIf { it >= 0 }?.let(row::getLong) }
        if (modified != null && modified > 0) "$modified $size" else null
    }
}

/**
 * Copies a file of another app and gives back its hash, the same for every copy of it.
 * Stops when there is more than [limit], or when it is not [isWanted] any more.
 */
internal fun ContentResolver.copyFile(
    address: Uri,
    copy: File,
    limit: Long,
    isWanted: () -> Boolean,
): PekResult<String> {
    // Any other kind of address could point to the app's own files.
    if (address.scheme != ContentResolver.SCHEME_CONTENT) return PekResult.Failure(DataError.File.Unavailable)
    val hash = MessageDigest.getInstance("SHA-256")
    val size = askOtherApp {
        openInputStream(address)?.use { input ->
            DigestOutputStream(copy.outputStream(), hash).use { input.copyTo(it, limit, isWanted) }
        }
    }
    return when {
        size == null -> PekResult.Failure(DataError.File.Unavailable)
        size > limit -> PekResult.Failure(DataError.File.TooLarge)
        else -> PekResult.Success(hash.digest().toHexString())
    }
}

/** The size, which is larger than [limit] when there is more. Null when it is not wanted any more. */
private fun InputStream.copyTo(output: OutputStream, limit: Long, isWanted: () -> Boolean): Long? {
    val buffer = ByteArray(BUFFER)
    var size = 0L
    while (size <= limit) {
        if (!isWanted()) return null
        val count = read(buffer)
        if (count < 0) break
        output.write(buffer, 0, count)
        size += count
    }
    return size
}

/** Only the kind of the problem: its message can hold the name of the user's file. */
private fun logProblem(e: Exception): Nothing? {
    Timber.w("Another app could not answer: %s", e.javaClass.simpleName)
    return null
}
