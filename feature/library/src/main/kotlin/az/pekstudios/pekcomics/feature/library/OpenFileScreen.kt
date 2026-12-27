package az.pekstudios.pekcomics.feature.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

/** Between a chosen file and the reader. [address] is where another app has the file. */
@Composable
fun OpenFileScreen(
    address: String,
    onOpened: (ComicId) -> Unit,
    onBackClick: () -> Unit,
    viewModel: OpenFileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(address) {
        viewModel.open(address)
    }
    LaunchedEffect(uiState.comicId) {
        uiState.comicId?.let(onOpened)
    }

    OpenFileContent(uiState, onBackClick, onRetry = viewModel::retry)
}

@Composable
internal fun OpenFileContent(uiState: OpenFileUiState, onBackClick: () -> Unit, onRetry: () -> Unit) {
    Scaffold(
        topBar = { OpenFileBar(onBackClick) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (uiState.error != null) {
                PekErrorView(uiState.error, onRetry = onRetry)
            } else {
                PekLoadingView()
                PekEmptyView(stringResource(R.string.copying))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpenFileBar(onBackClick: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.open_comic)) },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Preview
@Composable
internal fun OpenFilePreview() = PekTheme {
    OpenFileContent(OpenFileUiState(), {}, {})
}

@Preview
@Composable
internal fun OpenFileErrorPreview() = PekTheme {
    OpenFileContent(OpenFileUiState(error = DataError.File.Unsupported), {}, {})
}
