package az.pekstudios.pekcomics.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pekstudios.pekcomics.core.model.ComicCover
import az.pekstudios.pekcomics.core.model.ReadingProgress
import coil.compose.AsyncImage

/** Most comic pages have about this shape. */
private const val COVER_SHAPE = 2f / 3f

/** The cover, grey until it is there, with the title and how far the comic is read. */
@Composable
internal fun ComicCard(comic: LibraryItem, onClick: () -> Unit) {
    Column(modifier = Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick)) {
        AsyncImage(
            model = ComicCover(comic.id),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(COVER_SHAPE)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop,
        )
        Text(
            text = comic.title,
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurface,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            style = MaterialTheme.typography.bodyMedium,
        )
        comic.progress?.let { ProgressLabel(it) }
    }
}

@Composable
private fun ProgressLabel(progress: ReadingProgress) {
    val number = progress.page + 1
    val isFinished = number >= progress.pageCount
    Text(
        text = if (isFinished) {
            stringResource(R.string.finished)
        } else {
            stringResource(R.string.page_of, number, progress.pageCount)
        },
        color = if (isFinished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelMedium,
    )
}
