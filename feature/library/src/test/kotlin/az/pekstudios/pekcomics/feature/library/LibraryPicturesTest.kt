package az.pekstudios.pekcomics.feature.library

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
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the list of comics with its saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
class LibraryPicturesTest {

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
    fun `the comics`() = captureRoboImage("src/test/pictures/library.png") { LibraryPreview() }

    @Test
    fun `no folder yet`() = captureRoboImage("src/test/pictures/library_no_folder.png") { NoFolderPreview() }

    @Test
    fun `single comics`() = captureRoboImage("src/test/pictures/library_copies.png") { CopiesPreview() }

    @Test
    fun `removing a copy`() =
        captureRoboImage("src/test/pictures/library_remove.png", roborazziOptions = oneStep) { RemoveCopyPreview() }

    @Test
    fun `removing the folder`() =
        captureRoboImage("src/test/pictures/library_remove_folder.png", roborazziOptions = oneStep) {
            RemoveFolderPreview()
        }

    /**
     * Linux and macOS draw the round corners of a dialog one step of 255 apart,
     * in the colors and the transparency. The default allows that in three of
     * the four only.
     */
    private val oneStep = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(
            imageComparator = SimpleImageComparator(maxDistance = 0.008F),
        ),
    )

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
