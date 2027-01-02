package az.pekstudios.pekcomics.feature.profile

import com.github.takahirom.roborazzi.captureRoboImage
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

    @Test
    fun `nobody is signed in`() = captureRoboImage("src/test/pictures/signed_out.png") { SignedOutPreview() }

    @Test
    fun `somebody is signed in`() = captureRoboImage("src/test/pictures/signed_in.png") { SignedInPreview() }
}
