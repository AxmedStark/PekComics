package az.pekstudios.pekcomics.core.archive

import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.files.FileProblem
import az.pekstudios.platform.files.NaturalOrder

/** One file inside an archive, as the archive describes it. Nothing of it is certain. */
internal interface PackedFile {
    val name: String
    val isLocked: Boolean

    /** Unpacked. */
    val size: Long
}

/** The pictures in reading order, when all of them together are something the phone can show. */
internal fun <T : PackedFile> Sequence<T>.findPages(limits: ArchiveLimits): List<T> {
    // One more than allowed is enough to know that there are too many.
    val pages = filter { isPage(it.name) }
        .take(limits.pages + 1)
        .sortedWith(compareBy(NaturalOrder) { it.name })
        .toList()

    val problem = when {
        pages.isEmpty() -> DataError.File.Empty

        pages.any { it.isLocked } -> DataError.File.Protected

        pages.size > limits.pages -> DataError.File.TooLarge

        // Each one is cut to the limit first, because the sum of wrong sizes can be too large for a number.
        pages.sumOf { it.size.coerceIn(0, limits.totalBytes) } > limits.totalBytes -> DataError.File.TooLarge

        else -> null
    }
    if (problem != null) throw FileProblem(problem)
    return pages
}
