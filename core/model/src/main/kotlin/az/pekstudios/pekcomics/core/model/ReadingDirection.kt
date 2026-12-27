package az.pekstudios.pekcomics.core.model

/** Where the next page is. The names are saved on the phone, so they have to stay as they are. */
enum class ReadingDirection {
    LEFT_TO_RIGHT,

    /** Manga. */
    RIGHT_TO_LEFT,

    /** Webtoons: all pages in one long strip. */
    TOP_TO_BOTTOM,
}
