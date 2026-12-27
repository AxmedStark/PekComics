package az.pekstudios.pekcomics.core.data.comic

private val ENDING = Regex("(?<=.)\\.(cbz|cbr|zip|rar|pdf)$", RegexOption.IGNORE_CASE)

/** The kinds of files that the app can open by now. */
private val READABLE_ENDINGS = listOf(".cbz", ".cbr", ".pdf")

internal fun titleOf(fileName: String): String = fileName.replace(ENDING, "")

internal fun isComic(fileName: String): Boolean = READABLE_ENDINGS.any { fileName.endsWith(it, ignoreCase = true) }
