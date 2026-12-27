package az.pekstudios.pekcomics.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ReadingProgress
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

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
        onRemoveCopy = viewModel::removeCopy,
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
    onRemoveCopy: (ComicId) -> Unit,
) {
    var keyToRemove by rememberSaveable { mutableStateOf<String?>(null) }
    val grid = @Composable { modifier: Modifier ->
        ComicGrid(uiState, onChooseFolder, onRetry, onComicClick, onRemove = { keyToRemove = it.key }, modifier)
    }

    Scaffold(
        topBar = { LibraryBar(onChooseFolder = onChooseFolder.takeIf { uiState.hasFolder }) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        when {
            uiState.hasFolder -> PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                grid(Modifier)
            }

            uiState.copies.isNotEmpty() -> grid(Modifier.padding(padding))

            uiState.isLoading -> PekLoadingView(modifier = Modifier.padding(padding))

            else -> NoFolder(onChooseFolder, modifier = Modifier.fillMaxSize().padding(padding))
        }
    }

    uiState.copies.find { it.id.key == keyToRemove }?.let { copy ->
        RemoveCopyDialog(copy, onRemove = { onRemoveCopy(copy.id) }, onClose = { keyToRemove = null })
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

@Composable
internal fun NoFolder(onChooseFolder: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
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
    LibraryContent(LibraryUiState(comics, isLoading = false), {}, {}, {}, {}, {})
}

@Preview
@Composable
internal fun NoFolderPreview() = PekTheme {
    LibraryContent(LibraryUiState(isLoading = false), {}, {}, {}, {}, {})
}

@Preview
@Composable
internal fun CopiesPreview() = PekTheme {
    val copies = listOf(
        LibraryItem(ComicId("5"), "Moon Frog 01", ReadingProgress(page = 6, pageCount = 24)),
        LibraryItem(ComicId("6"), "Moon Frog 02"),
    )
    val comics = listOf(LibraryItem(ComicId("1"), "Space Duck 01", ReadingProgress(page = 23, pageCount = 24)))
    LibraryContent(LibraryUiState(comics, copies, isLoading = false), {}, {}, {}, {}, {})
}

@Preview
@Composable
internal fun RemoveCopyPreview() = PekTheme {
    RemoveCopyDialog(LibraryItem(ComicId("5"), "Moon Frog 01"), onRemove = {}, onClose = {})
}
