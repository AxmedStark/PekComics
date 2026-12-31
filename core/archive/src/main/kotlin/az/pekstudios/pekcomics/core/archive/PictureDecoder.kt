package az.pekstudios.pekcomics.core.archive

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem

/** Turns the bytes of a page into a picture that surely fits into the memory. */
internal class PictureDecoder(private val limits: ArchiveLimits) {

    /** At least [width] wide, unless the page is narrower or takes too much memory. */
    fun decode(bytes: ByteArray, width: Int): Bitmap {
        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        options.problemWith(bytes)?.let { throw FileProblem(it) }

        options.inSampleSize = options.sampleSizeFor(width)
        options.inJustDecodeBounds = false
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw FileProblem(DataError.File.Damaged)
    }

    /** Looks only at the size, so a harmful page is refused before it takes any memory. */
    private fun BitmapFactory.Options.problemWith(bytes: ByteArray): DataError.File? = when {
        outWidth <= 0 || outHeight <= 0 -> errorOfUnreadable(bytes)
        pixels() > limits.pagePixels -> DataError.File.TooLarge
        else -> null
    }

    /** Android makes a picture 2, 4, 8 or more times smaller while it reads it, without loading all of it. */
    private fun BitmapFactory.Options.sampleSizeFor(width: Int): Int {
        val bytesPerPixel = if (outConfig == Bitmap.Config.RGBA_F16) 8 else 4
        var size = 1
        while (outWidth / (size * 2) >= width.coerceAtLeast(1)) size *= 2
        while (pixels() * bytesPerPixel / size / size > limits.pictureBytes) size *= 2
        return size
    }

    private fun BitmapFactory.Options.pixels(): Long = outWidth.toLong() * outHeight

    /** AVIF and HEIC pictures name themselves right after the first four bytes. Android 8 reads neither. */
    private fun errorOfUnreadable(bytes: ByteArray): DataError.File {
        val isNewKind = bytes.size > 8 && String(bytes, 4, 4, Charsets.ISO_8859_1) == "ftyp"
        return if (isNewKind) DataError.File.Unsupported else DataError.File.Damaged
    }
}
