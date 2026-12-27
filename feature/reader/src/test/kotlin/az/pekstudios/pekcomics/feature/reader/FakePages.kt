package az.pekstudios.pekcomics.feature.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.DataError
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.ImageResult
import coil.request.SuccessResult
import coil.size.Size
import kotlinx.coroutines.CompletableDeferred
import org.junit.rules.ExternalResource
import java.util.concurrent.CopyOnWriteArrayList

/** Gives the reader empty pages, without a comic file. */
class FakePages : ExternalResource() {

    val loaded = CopyOnWriteArrayList<ComicPage>()

    @Volatile
    var loadedSize: Size? = null

    @Volatile
    var brokenPage: Int? = null

    /** Width and height of each page. */
    @Volatile
    var shapeOf: (Int) -> Pair<Int, Int> = { 200 to 300 }

    /** Set it to keep new pages loading until it is completed. */
    @Volatile
    var stillLoading: CompletableDeferred<Unit>? = null

    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    override fun before() {
        val pages = Interceptor { chain ->
            val page = chain.request.data as ComicPage
            loaded += page
            loadedSize = chain.size
            stillLoading?.await()
            answer(chain, page.index)
        }
        Coil.setImageLoader(ImageLoader.Builder(context).components { add(pages) }.build())
    }

    override fun after() = Coil.reset()

    private fun answer(chain: Interceptor.Chain, index: Int): ImageResult {
        if (index == brokenPage) {
            return ErrorResult(null, chain.request, ComicPageException(DataError.File.Damaged))
        }
        val (width, height) = shapeOf(index)
        val picture = BitmapDrawable(context.resources, Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888))
        return SuccessResult(picture, chain.request, DataSource.MEMORY)
    }
}
