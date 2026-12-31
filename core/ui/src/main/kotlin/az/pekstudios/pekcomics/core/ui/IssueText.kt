package az.pekstudios.pekcomics.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import az.pekstudios.pekcomics.core.model.Issue
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** "#3 · The Landing". A name like "Annual 1" stays as it is. */
@Composable
fun Issue.label(): String {
    val name = if (number.firstOrNull()?.isDigit() == true) stringResource(R.string.issue, number) else number
    return listOfNotNull(name, title).joinToString(" · ")
}

/** The day it comes out, written as the user's language does it. */
@Composable
fun Issue.releaseText(): String = releaseDate?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    ?: stringResource(R.string.no_date)
