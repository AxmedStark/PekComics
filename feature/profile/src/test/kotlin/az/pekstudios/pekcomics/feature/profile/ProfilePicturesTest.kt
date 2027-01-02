package az.pekstudios.pekcomics.feature.profile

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

/** Compares the profile page with its saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp-xhdpi")
class ProfilePicturesTest {

    @Before
    fun `load a blue square instead of the photo`() {
        val blueSquare = Interceptor { chain ->
            SuccessResult(ColorDrawable(0xFF3F51B5.toInt()), chain.request, DataSource.MEMORY)
        }
        Coil.setImageLoader(
            ImageLoader.Builder(ApplicationProvider.getApplicationContext())
                .components { add(blueSquare) }
                .build(),
        )
    }

    @After
    fun `forget the blue square`() = Coil.reset()

    @Test
    fun `nobody is signed in`() = captureRoboImage("src/test/pictures/signed_out.png") { SignedOutPreview() }

    @Test
    fun `somebody is signed in`() = captureRoboImage("src/test/pictures/signed_in.png") { SignedInPreview() }
}
