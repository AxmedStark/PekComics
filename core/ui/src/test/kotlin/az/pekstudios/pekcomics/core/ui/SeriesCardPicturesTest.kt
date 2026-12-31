package az.pekstudios.pekcomics.core.ui

import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Compares the card with its saved picture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h400dp-xhdpi")
class SeriesCardPicturesTest {

    @Test
    fun `the cards`() = captureRoboImage("src/test/pictures/series_card.png") { SeriesCardPreview() }
}
