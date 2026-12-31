package az.pekstudios.pekcomics.feature.free

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekCard
import az.pekstudios.platform.ui.component.toUserMessage
import coil.compose.AsyncImage

private val COVER_WIDTH = 120.dp

/** The covers of this comic lie on their side. */
private const val COVER_SHAPE = 1100f / 765f

/** The cover, the title, and a button to download the episode or to read it. */
@Composable
internal fun EpisodeCard(
    episode: FreeEpisode,
    uiState: FreeComicsUiState,
    onDownload: (FreeEpisode) -> Unit,
    onRead: (ComicId) -> Unit,
) {
    PekCard {
        AsyncImage(
            model = episode.cover,
            contentDescription = null,
            modifier = Modifier
                .width(COVER_WIDTH)
                .aspectRatio(COVER_SHAPE)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = episode.title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            uiState.failedDownload?.takeIf { it.id == episode.id }?.let { failed ->
                Text(
                    text = failed.error.toUserMessage(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            EpisodeButton(episode, uiState, onDownload, onRead)
        }
    }
}

/** With the title for a screen reader, because every episode has the same button. */
@Composable
private fun EpisodeButton(
    episode: FreeEpisode,
    uiState: FreeComicsUiState,
    onDownload: (FreeEpisode) -> Unit,
    onRead: (ComicId) -> Unit,
) {
    val copy = uiState.downloaded[episode.id]
    val download = uiState.download
    when {
        copy != null -> {
            val description = stringResource(R.string.read_episode, episode.title)
            PekButton(
                text = stringResource(R.string.read),
                onClick = { onRead(copy) },
                modifier = Modifier.semantics { contentDescription = description },
                isQuiet = true,
            )
        }

        download?.id == episode.id -> PekButton(
            text = stringResource(R.string.pages_done, download.pagesDone, episode.pageCount),
            onClick = {},
            enabled = false,
        )

        else -> {
            val description = stringResource(R.string.get_episode, episode.title)
            PekButton(
                text = stringResource(R.string.get),
                onClick = { onDownload(episode) },
                modifier = Modifier.semantics { contentDescription = description },
                enabled = download == null,
            )
        }
    }
}
