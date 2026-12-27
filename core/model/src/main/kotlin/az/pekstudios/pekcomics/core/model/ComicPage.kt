package az.pekstudios.pekcomics.core.model

/** One page as a picture. Give it to Coil like the address of a picture on the internet. */
data class ComicPage(
    val comicId: ComicId,
    /** Counted from 0. */
    val index: Int,
)
