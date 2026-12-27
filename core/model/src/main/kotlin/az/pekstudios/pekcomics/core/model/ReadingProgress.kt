package az.pekstudios.pekcomics.core.model

data class ReadingProgress(
    /** Counted from 0. */
    val page: Int,
    val pageCount: Int,
)
