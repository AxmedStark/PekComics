package az.pekstudios.pekcomics.feature.series

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the page of a series with its saved pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp-xhdpi")
class SeriesPicturesTest {

    @Test
    fun `a series with its issues`() = captureRoboImage("src/test/pictures/series.png") { SeriesPreview() }

    @Test
    fun `a followed series without issues`() =
        captureRoboImage("src/test/pictures/series_followed.png") { FollowedSeriesPreview() }
}
