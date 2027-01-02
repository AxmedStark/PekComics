package az.pekstudios.pekcomics.feature.home

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the new comics with their saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp-xhdpi")
class HomePicturesTest {

    @Test
    fun `the new comics of a week`() = captureRoboImage("src/test/pictures/home.png") { HomePreview() }

    @Test
    fun `a week without new comics`() = captureRoboImage("src/test/pictures/home_empty.png") { NothingNewPreview() }
}
