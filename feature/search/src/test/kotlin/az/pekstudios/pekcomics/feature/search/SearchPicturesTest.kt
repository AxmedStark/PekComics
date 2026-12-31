package az.pekstudios.pekcomics.feature.search

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the search with its saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h720dp-xhdpi")
class SearchPicturesTest {

    @Test
    fun `what was found`() = captureRoboImage("src/test/pictures/search.png") { SearchPreview() }

    @Test
    fun `before typing`() = captureRoboImage("src/test/pictures/search_start.png") { SearchStartPreview() }

    @Test
    fun `no internet`() = captureRoboImage("src/test/pictures/search_error.png") { SearchErrorPreview() }
}
