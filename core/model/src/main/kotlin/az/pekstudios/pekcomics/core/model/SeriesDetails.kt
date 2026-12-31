package az.pekstudios.pekcomics.core.model

import java.time.LocalDate

data class SeriesDetails(
    val series: Series,
    val about: String? = null,
    /** In no particular order. */
    val issues: List<Issue> = emptyList(),
) {
    /** What is not out on [today], the next one first and those without a date last. */
    fun coming(today: LocalDate): List<Issue> = issues
        .filter { it.releaseDate == null || it.releaseDate > today }
        .sortedWith(compareBy(nullsLast()) { it.releaseDate })

    /** What can be read on [today], the newest first. */
    fun out(today: LocalDate): List<Issue> = issues
        .filter { it.releaseDate != null && it.releaseDate <= today }
        .sortedByDescending { it.releaseDate }
}

data class Issue(
    /** Not always a number: there are issues like "1/2" and "Annual 3". */
    val number: String,
    val title: String? = null,
    /** Null if it is announced without a date. */
    val releaseDate: LocalDate? = null,
)
