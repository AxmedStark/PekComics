package az.pekstudios.pekcomics.core.model

/** An episode of a free comic in one language. */
data class FreeEpisode(
    /** The name of its folder on the site. */
    val name: String,
    /** The site's own code, not always the one of the standard. */
    val language: String,
    val title: String,
    /** With the picture with the title, which comes first. */
    val pageCount: Int,
    /** The address of a picture. */
    val cover: String,
) {
    val id: FreeEpisodeId get() = FreeEpisodeId("$language/$name")
}

/** The same episode in another language has another one. */
@JvmInline
value class FreeEpisodeId(val key: String)

/** [name] is in the language itself. */
data class FreeLanguage(val code: String, val name: String)
