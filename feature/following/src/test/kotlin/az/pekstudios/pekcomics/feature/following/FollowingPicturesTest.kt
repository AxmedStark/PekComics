package az.pekstudios.pekcomics.feature.following

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the followed series with their saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp-xhdpi")
class FollowingPicturesTest {

    @Test
    fun `what comes next`() = captureRoboImage("src/test/pictures/following.png") { FollowingPreview() }

    @Test
    fun `nothing is followed`() = captureRoboImage("src/test/pictures/following_empty.png") { NothingFollowedPreview() }
}
