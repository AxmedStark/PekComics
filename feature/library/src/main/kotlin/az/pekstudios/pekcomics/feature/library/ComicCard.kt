package az.pekstudios.pekcomics.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pekstudios.pekcomics.core.model.ComicCover
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import coil.compose.AsyncImage

/** Most comic pages have about this shape. */
private const val COVER_SHAPE = 2f / 3f

/** The cover with the title and how far the comic is read. With [onRemove] there is a button for it on the cover. */
@Composable
internal fun ComicCard(comic: LibraryItem, onClick: () -> Unit, onRemove: (() -> Unit)? = null) {
    Column(modifier = Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick)) {
        Box {
            Cover(comic.id)
            if (onRemove != null) {
                RemoveButton(comic.title, onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd))
            }
        }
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

/** Grey until the picture is there. */
@Composable
private fun Cover(id: ComicId) {
    AsyncImage(
        model = ComicCover(id),
        contentDescription = null,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(COVER_SHAPE)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentScale = ContentScale.Crop,
    )
}

/** Dark behind the icon, because the cover can have any color. */
@Composable
private fun RemoveButton(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.remove_comic, title),
            modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(4.dp).size(20.dp),
            tint = Color.White,
        )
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
