package az.pekstudios.pekcomics.feature.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the reader with its saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
class ReaderPicturesTest {

    @Before
    fun `load a drawn page`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val page = BitmapDrawable(context.resources, drawnPage())
        val pages = Interceptor { chain -> SuccessResult(page, chain.request, DataSource.MEMORY) }
        Coil.setImageLoader(ImageLoader.Builder(context).components { add(pages) }.build())
    }

    @After
    fun `forget the drawn page`() = Coil.reset()

    @Test
    fun `a page`() = captureRoboImage("src/test/pictures/reader.png") { ReaderPreview() }

    @Test
    fun `a comic that can't be opened`() =
        captureRoboImage("src/test/pictures/reader_error.png") { ReaderErrorPreview() }

    /** White with four boxes, in the shape of a comic page. */
    private fun drawnPage(): Bitmap {
        val bitmap = Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply { color = 0xFF3F51B5.toInt() }
        Canvas(bitmap).apply {
            drawColor(Color.WHITE)
            for (left in listOf(10f, 105f)) {
                for (top in listOf(10f, 155f)) drawRect(left, top, left + 85f, top + 135f, paint)
            }
        }
        return bitmap
    }
}
