package az.pekstudios.pekcomics.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

/** Three covers next to each other on a phone, more on a tablet. */
private val COVER_WIDTH = 100.dp

@Composable
fun LibraryScreen(onComicClick: (ComicId) -> Unit, viewModel: LibraryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val folderPicker = rememberLauncherForActivityResult(OpenDocumentTree()) { folder ->
        // Null when the user left without choosing one.
        if (folder != null) viewModel.chooseFolder(folder.toString())
    }

    LibraryContent(
        uiState = uiState,
        onChooseFolder = { folderPicker.launch(null) },
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onComicClick = onComicClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryContent(
    uiState: LibraryUiState,
    onChooseFolder: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onComicClick: (ComicId) -> Unit,
) {
    val hasFolder = uiState.comics != null || uiState.error != null

    Scaffold(
        topBar = { LibraryBar(onChooseFolder = onChooseFolder.takeIf { hasFolder }) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        when {
            hasFolder -> PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                ComicGrid(uiState, onRetry, onComicClick)
            }

            uiState.isLoading -> PekLoadingView(modifier = Modifier.padding(padding))

            else -> NoFolder(onChooseFolder, modifier = Modifier.padding(padding))
        }
    }
}

/** Without [onChooseFolder] there is only the title. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryBar(onChooseFolder: (() -> Unit)?) {
    TopAppBar(
        title = { Text(stringResource(R.string.my_comics)) },
        actions = {
            if (onChooseFolder != null) {
                IconButton(onClick = onChooseFolder) {
                    Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.choose_folder))
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

/** The comics, or what there is to say instead. Always a list, because only a list can be pulled down to refresh. */
@Composable
private fun ComicGrid(uiState: LibraryUiState, onRetry: () -> Unit, onComicClick: (ComicId) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(COVER_WIDTH),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when {
            uiState.error != null -> wideItem { PekErrorView(uiState.error, onRetry = onRetry) }

            uiState.comics.isNullOrEmpty() -> wideItem { PekEmptyView(stringResource(R.string.no_comics)) }

            else -> items(uiState.comics, key = { it.id.key }) { comic ->
                ComicCard(comic, onClick = { onComicClick(comic.id) })
            }
        }
    }
}

private fun LazyGridScope.wideItem(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) {
    content()
}

@Composable
private fun NoFolder(onChooseFolder: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PekEmptyView(stringResource(R.string.no_folder))
        PekButton(stringResource(R.string.choose_folder), onClick = onChooseFolder)
    }
}

@Preview
@Composable
internal fun LibraryPreview() = PekTheme {
    val comics = listOf(
        LibraryItem(ComicId("1"), "Space Duck 01", ReadingProgress(page = 23, pageCount = 24)),
        LibraryItem(ComicId("2"), "Space Duck 02", ReadingProgress(page = 6, pageCount = 24)),
        LibraryItem(ComicId("3"), "Space Duck 03 and the very long way home"),
        LibraryItem(ComicId("4"), "Space Duck 04"),
    )
    LibraryContent(LibraryUiState(comics, isLoading = false), {}, {}, {}, {})
}

@Preview
@Composable
internal fun NoFolderPreview() = PekTheme {
    LibraryContent(LibraryUiState(isLoading = false), {}, {}, {}, {})
}
