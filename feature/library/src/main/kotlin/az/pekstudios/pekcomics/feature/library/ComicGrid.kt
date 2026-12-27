package az.pekstudios.pekcomics.feature.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView

/** Three covers next to each other on a phone, more on a tablet. */
private val COVER_WIDTH = 100.dp

/**
 * The copies, then the comics of the folder, or what there is to say instead.
 * Always a list, because only a list can be pulled down to refresh.
 */
@Composable
internal fun ComicGrid(
    uiState: LibraryUiState,
    onOpenFile: () -> Unit,
    onChooseFolder: () -> Unit,
    onRetry: () -> Unit,
    onComicClick: (ComicId) -> Unit,
    onRemove: (ComicId) -> Unit,
    onRemoveFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(COVER_WIDTH),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (uiState.copies.isNotEmpty()) {
            wideItem { Heading(R.string.single_comics) }
            items(uiState.copies, key = { it.id.key }) { copy ->
                ComicCard(copy, onClick = { onComicClick(copy.id) }, onRemove = { onRemove(copy.id) })
            }
        }
        if (uiState.hasFolder) wideItem { FolderHeading(onRemoveFolder) }

        when {
            uiState.error != null -> wideItem { PekErrorView(uiState.error, onRetry = onRetry) }
            uiState.comics != null -> folder(uiState.comics, onComicClick)
            uiState.isLoading -> wideItem { PekLoadingView() }
            else -> wideItem { NoFolder(onOpenFile, onChooseFolder) }
        }
    }
}

private fun LazyGridScope.folder(comics: List<LibraryItem>, onComicClick: (ComicId) -> Unit) {
    if (comics.isEmpty()) wideItem { PekEmptyView(stringResource(R.string.no_comics)) }

    items(comics, key = { it.id.key }) { comic -> ComicCard(comic, onClick = { onComicClick(comic.id) }) }
}

@Composable
private fun Heading(@StringRes text: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        modifier = modifier.fillMaxWidth().semantics { heading() },
        color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.titleMedium,
    )
}

/** The comics below can't be removed one by one, because they are the user's own files. */
@Composable
private fun FolderHeading(onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Heading(R.string.from_your_folder, modifier = Modifier.weight(1f))
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.remove_folder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LazyGridScope.wideItem(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) {
    content()
}
