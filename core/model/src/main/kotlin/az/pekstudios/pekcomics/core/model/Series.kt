package az.pekstudios.pekcomics.core.model

/** Which series it is, in the list of comics on the server. Not a file: that is a [ComicId]. */
@JvmInline
value class SeriesId(val key: String)

/** A comic or manga that comes out in issues. */
data class Series(
    val id: SeriesId,
    val title: String,
    val publisher: String? = null,
    /** Tells series with the same title apart. */
    val startYear: Int? = null,
    /** The address of a picture. */
    val cover: String? = null,
)
