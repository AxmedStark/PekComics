package az.pekstudios.pekcomics.feature.free

import android.content.Context
import android.graphics.drawable.ColorDrawable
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

/** Compares the free comics with their saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
class FreeComicsPicturesTest {

    @Before
    fun `load a cover of one color`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val covers = Interceptor { chain ->
            SuccessResult(ColorDrawable(0xFF3F51B5.toInt()), chain.request, DataSource.MEMORY)
        }
        Coil.setImageLoader(ImageLoader.Builder(context).components { add(covers) }.build())
    }

    @After
    fun `forget the cover`() = Coil.reset()

    @Test
    fun `the episodes`() = captureRoboImage("src/test/pictures/free_comics.png") { FreeComicsPreview() }

    @Test
    fun `no internet`() = captureRoboImage("src/test/pictures/free_comics_error.png") { FreeComicsErrorPreview() }
}
