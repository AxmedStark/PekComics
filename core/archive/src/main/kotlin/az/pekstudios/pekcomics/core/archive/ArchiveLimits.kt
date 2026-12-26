package az.pekstudios.pekcomics.core.archive

/**
 * What a comic file may ask of the phone. Files come from anywhere, and a small one can
 * unpack to something huge. Real comics stay far below these numbers.
 */
internal data class ArchiveLimits(
    val pages: Int = 5_000,
    /** One page, as it is stored in the file and not yet drawn. */
    val pageBytes: Long = 32L * 1024 * 1024,
    /** All pages together, unpacked. */
    val totalBytes: Long = 4L * 1024 * 1024 * 1024,
    /** Width times height of a page. Some kinds of pictures need all of it in the memory, also for a small result. */
    val pagePixels: Long = 64L * 1024 * 1024,
    /** One page as it is drawn. Android refuses to draw more than 100 MB. */
    val pictureBytes: Long = 64L * 1024 * 1024,
)
