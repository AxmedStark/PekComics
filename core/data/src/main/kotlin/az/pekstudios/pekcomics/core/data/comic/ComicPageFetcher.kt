package az.pekstudios.pekcomics.core.data.comic

import android.graphics.drawable.BitmapDrawable
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.PekResult
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options
import coil.size.pxOrElse
import javax.inject.Inject

/** Teaches Coil to show a [ComicPage]. */
internal class ComicPageFetcher(
    private val page: ComicPage,
    private val options: Options,
    private val openComics: OpenComics,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val width = options.size.width.pxOrElse { Int.MAX_VALUE }
        return when (val picture = openComics.readPage(page, width)) {
            is PekResult.Success -> DrawableResult(
                drawable = BitmapDrawable(options.context.resources, picture.data),
                // A picture that is narrower than asked for is all there is, so Coil need not try again.
                isSampled = picture.data.width >= width,
                dataSource = DataSource.DISK,
            )

            is PekResult.Failure -> throw ComicPageException(picture.error)
        }
    }

    class Factory @Inject constructor(private val openComics: OpenComics) : Fetcher.Factory<ComicPage> {
        override fun create(data: ComicPage, options: Options, imageLoader: ImageLoader): Fetcher =
            ComicPageFetcher(data, options, openComics)
    }
}

/** The name under which Coil keeps a page in the memory. */
internal class ComicPageKeyer : Keyer<ComicPage> {
    override fun key(data: ComicPage, options: Options): String = "${data.comicId.key}#${data.index}"
}
