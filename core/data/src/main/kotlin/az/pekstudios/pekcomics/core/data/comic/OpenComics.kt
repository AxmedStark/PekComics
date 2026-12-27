package az.pekstudios.pekcomics.core.data.comic

import android.graphics.Bitmap
import az.pekstudios.pekcomics.core.archive.ComicFile
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import az.pekstudios.platform.common.onSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Every page takes a lot of memory while it is read. */
private const val PAGES_AT_ONCE = 2

/** Keeps the comic that is being read open, so that its list of pages is read only once. */
@Singleton
internal class OpenComics @Inject constructor(private val files: ComicFiles) {

    private class OpenComic(val id: ComicId, val file: ComicFile, var screens: Int = 0)

    private val dispatcher = Dispatchers.IO.limitedParallelism(PAGES_AT_ONCE)
    private val mutex = Mutex()
    private var current: OpenComic? = null

    suspend fun open(id: ComicId): PekResult<ComicFile> = withContext(dispatcher) {
        mutex.withLock { fileOf(id).onSuccess { current?.let { it.screens++ } } }
    }

    /** Opens the comic again when it is not open, for example after a pause of the app. */
    suspend fun readPage(page: ComicPage, width: Int): PekResult<Bitmap> = withContext(dispatcher) {
        mutex.withLock { fileOf(page.comicId) }.flatMap { it.readPage(page.index, width) }
    }

    /** Closes the file when no other screen shows the same comic. */
    suspend fun close(id: ComicId) = withContext(dispatcher) {
        mutex.withLock {
            val comic = current?.takeIf { it.id == id } ?: return@withLock
            comic.screens--
            if (comic.screens <= 0) closeCurrent()
        }
    }

    private fun fileOf(id: ComicId): PekResult<ComicFile> {
        current?.takeIf { it.id == id }?.let { return PekResult.Success(it.file) }
        closeCurrent()
        return files.open(id).onSuccess { current = OpenComic(id, it) }
    }

    private fun closeCurrent() {
        current?.file?.close()
        current = null
    }
}
