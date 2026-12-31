package az.pekstudios.pekcomics.core.archive

import android.graphics.Bitmap
import android.graphics.Color
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Native graphics: Android's real decoder reads the pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class PictureDecoderTest {

    @Test
    fun `a small page keeps its size`() {
        val picture = decode(pngOf(40, 60), width = 1_080)

        assertThat(picture.size()).isEqualTo(40 to 60)
        assertThat(picture.getPixel(20, 30)).isEqualTo(Color.rgb(0x55, 0x55, 0x55))
    }

    @Test
    fun `a page is not decoded much larger than needed`() {
        assertThat(decode(pngOf(800, 1_200), width = 200).size()).isEqualTo(200 to 300)
    }

    @Test
    fun `a page is never smaller than needed`() {
        assertThat(decode(pngOf(800, 1_200), width = 201).size()).isEqualTo(400 to 600)
    }

    /** A screen can ask before it knows its own size. */
    @Test
    fun `a page for a width of 0 is tiny`() {
        assertThat(decode(pngOf(800, 1_200), width = 0).width).isAtMost(8)
    }

    @Test
    fun `a page that takes too much memory gets smaller`() {
        val limits = ArchiveLimits(pictureBytes = 1_000_000)

        assertThat(decode(pngOf(800, 1_200), width = 800, limits).size()).isEqualTo(400 to 600)
    }

    /** Android gives such a page twice the memory for each pixel. */
    @Test
    fun `a page with more colors is held to the same memory`() {
        val limits = ArchiveLimits(pictureBytes = 1_000_000)

        val picture = decode(pngOf(800, 1_200, bits = 16), width = 800, limits)

        assertThat(picture.allocationByteCount).isAtMost(1_000_000)
        assertThat(picture.width).isAtLeast(200)
    }

    @Test
    fun `a small file that claims to be a gigantic page is too large`() {
        assertThat(errorOf(pngOf(100_000, 100_000, rows = 1))).isEqualTo(DataError.File.TooLarge)
    }

    @Test
    fun `a page that stops halfway shows what is there`() {
        val picture = decode(pngOf(40, 60, rows = 30), width = 40)

        assertThat(picture.size()).isEqualTo(40 to 60)
        assertThat(picture.getPixel(20, 10)).isEqualTo(Color.rgb(0x55, 0x55, 0x55))
    }

    @Test
    fun `a page that is no picture is damaged`() {
        assertThat(errorOf("Not found".toByteArray())).isEqualTo(DataError.File.Damaged)
        assertThat(errorOf(ByteArray(0))).isEqualTo(DataError.File.Damaged)
        assertThat(errorOf(pngOf(40, 60).copyOf(40))).isEqualTo(DataError.File.Damaged)
    }

    /** AVIF and HEIC start like this. Old phones cannot read them. */
    @Test
    fun `a picture that this phone cannot read is not supported`() {
        val avif = byteArrayOf(0, 0, 0, 0x1C) + "ftypavif".toByteArray() + ByteArray(16)

        assertThat(errorOf(avif)).isEqualTo(DataError.File.Unsupported)
    }

    private fun decode(bytes: ByteArray, width: Int, limits: ArchiveLimits = ArchiveLimits()): Bitmap =
        PictureDecoder(limits).decode(bytes, width)

    private fun errorOf(bytes: ByteArray): DataError =
        assertThrows(FileProblem::class.java) { decode(bytes, width = 100) }.error

    private fun Bitmap.size() = width to height
}
