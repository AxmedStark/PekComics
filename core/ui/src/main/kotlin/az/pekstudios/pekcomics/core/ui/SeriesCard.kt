package az.pekstudios.pekcomics.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.platform.ui.component.PekCard
import az.pekstudios.platform.ui.component.PreviewScreen

/** One series in a list, with its publisher and first year if they are known, or with a [note] in their place. */
@Composable
fun SeriesCard(
    series: Series,
    modifier: Modifier = Modifier,
    note: String? = null,
    isFollowed: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val about = note ?: listOfNotNull(series.publisher, series.startYear?.toString()).joinToString(" · ")

    PekCard(modifier = modifier, onClick = onClick) {
        SeriesCover(series.title, series.cover, modifier = Modifier.size(60.dp, 90.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                series.title,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleMedium,
            )
            if (about.isNotEmpty()) {
                Text(
                    text = about,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (isFollowed) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.followed),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Preview
@Composable
internal fun SeriesCardPreview() = PreviewScreen {
    SeriesCard(Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics", startYear = 2019), isFollowed = true)
    SeriesCard(
        Series(
            SeriesId("2"),
            "The Lighthouse at the End of the Tram Line",
            publisher = "Sample Press",
            startYear = 2021,
        ),
    )
    SeriesCard(Series(SeriesId("3"), "Only a title"))
}
