package az.pekstudios.pekcomics.feature.auth

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the sign-in page with its saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp-xhdpi")
class LoginPicturesTest {

    @Test
    fun `the first open`() = captureRoboImage("src/test/pictures/login.png") { LoginPreview() }

    @Test
    fun `a failed sign-in`() = captureRoboImage("src/test/pictures/login_failed.png") { LoginFailedPreview() }
}
