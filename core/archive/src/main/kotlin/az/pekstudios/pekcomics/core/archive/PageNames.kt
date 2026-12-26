package az.pekstudios.pekcomics.core.archive

private val PICTURE_ENDINGS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif", "heic", "heif")

/** Leaves out notes, folders and the hidden files that macOS and Windows put next to the pages. */
internal fun isPage(path: String): Boolean {
    val parts = path.split('/', '\\')
    val name = parts.last()
    return name.substringAfterLast('.', "").lowercase() in PICTURE_ENDINGS &&
        !name.startsWith('.') &&
        "__MACOSX" !in parts
}
