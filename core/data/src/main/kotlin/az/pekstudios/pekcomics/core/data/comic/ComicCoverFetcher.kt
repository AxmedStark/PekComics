package az.pekstudios.pekcomics.core.data.comic

import android.graphics.drawable.BitmapDrawable
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicCover
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.flatMap
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options
import coil.size.pxOrElse
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Every cover opens a file, and takes a lot of memory while it is read. */
private const val COVERS_AT_ONCE = 2

/** Teaches Coil to show a [ComicCover]. The comic that is being read stays open meanwhile. */
internal class ComicCoverFetcher(
    private val cover: ComicCover,
    private val options: Options,
    private val files: ComicFiles,
    private val covers: SavedCovers,
    private val dispatcher: CoroutineDispatcher,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val width = options.size.width.pxOrElse { Int.MAX_VALUE }
        val version = withContext(Dispatchers.IO) { files.version(cover.comicId) }
        // Not in the queue of those that open a file, because they can take seconds.
        val saved = version?.let { withContext(Dispatchers.IO) { covers.read(cover.comicId, it, width) } }
        return (saved ?: withContext(dispatcher) { readFirstPage(width, version) }).toResult()
    }

    private fun readFirstPage(width: Int, version: String?): SavedCover =
        when (val page = files.open(cover.comicId).flatMap { file -> file.use { it.readPage(0, width) } }) {
            is PekResult.Success -> SavedCover(page.data, width).also {
                if (version != null) covers.save(cover.comicId, version, it)
            }

            is PekResult.Failure -> throw ComicPageException(page.error)
        }

    private fun SavedCover.toResult() = DrawableResult(
        drawable = BitmapDrawable(options.context.resources, picture),
        // A picture that is narrower than asked for is all there is, so Coil need not try again.
        isSampled = picture.width >= width,
        dataSource = DataSource.DISK,
    )

    class Factory @Inject constructor(private val files: ComicFiles, private val covers: SavedCovers) :
        Fetcher.Factory<ComicCover> {

        private val dispatcher = Dispatchers.IO.limitedParallelism(COVERS_AT_ONCE)

        override fun create(data: ComicCover, options: Options, imageLoader: ImageLoader): Fetcher =
            ComicCoverFetcher(data, options, files, covers, dispatcher)
    }
}

/** The name under which Coil keeps a cover in the memory. */
internal class ComicCoverKeyer : Keyer<ComicCover> {
    override fun key(data: ComicCover, options: Options): String = "${data.comicId.key}#cover"
}
