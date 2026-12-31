package az.pekstudios.pekcomics.feature.free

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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.FreeEpisode
import az.pekstudios.pekcomics.core.model.FreeLanguage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekBackButton
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

private const val AUTHOR_PAGE = "https://www.peppercarrot.com"
private const val LICENSE_PAGE = "https://creativecommons.org/licenses/by/4.0/"

/** One next to the other on a tablet. */
private val EPISODE_WIDTH = 320.dp

/** The episodes of Pepper&Carrot. One that is downloaded is read like every other comic. */
@Composable
fun FreeComicsScreen(
    onComicClick: (ComicId) -> Unit,
    onBackClick: () -> Unit,
    viewModel: FreeComicsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.comicToRead) {
        uiState.comicToRead?.let {
            viewModel.onReaderOpened()
            onComicClick(it)
        }
    }

    FreeComicsContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetry = viewModel::retry,
        onLanguageClick = viewModel::chooseLanguage,
        onDownload = viewModel::download,
        onRead = viewModel::read,
    )
}

@Composable
internal fun FreeComicsContent(
    uiState: FreeComicsUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onLanguageClick: (String) -> Unit,
    onDownload: (FreeEpisode) -> Unit,
    onRead: (ComicId) -> Unit,
) {
    Scaffold(
        topBar = { FreeComicsBar(onBackClick) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(EPISODE_WIDTH),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            wideItem {
                Column {
                    Credit()
                    if (uiState.languages.isNotEmpty()) LanguageMenu(uiState, onLanguageClick)
                }
            }
            when {
                uiState.error != null -> wideItem { PekErrorView(uiState.error, onRetry = onRetry) }
                uiState.episodes == null -> wideItem { PekLoadingView() }
                uiState.episodes.isEmpty() -> wideItem { PekEmptyView(stringResource(R.string.no_episodes)) }
                else -> items(uiState.episodes, key = { it.id.key }) { EpisodeCard(it, uiState, onDownload, onRead) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FreeComicsBar(onBackClick: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.pepper_carrot)) },
        navigationIcon = { PekBackButton(onBackClick) },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

/** The license asks for the name of the author and for a link to the license. */
@Composable
private fun Credit() {
    val link = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary))
    Text(
        text = buildAnnotatedString {
            append(stringResource(R.string.free_comic_by))
            append(' ')
            withLink(LinkAnnotation.Url(AUTHOR_PAGE, link)) { append(stringResource(R.string.david_revoy)) }
            append(" · ")
            withLink(LinkAnnotation.Url(LICENSE_PAGE, link)) { append(stringResource(R.string.cc_by)) }
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun LazyGridScope.wideItem(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) {
    content()
}

private val previewEpisodes = listOf(
    FreeEpisode("ep01", "en", "Episode 1: The Potion of Flight", pageCount = 5, cover = "1"),
    FreeEpisode("ep02", "en", "Episode 2: Rainbow Potions", pageCount = 8, cover = "2"),
    FreeEpisode("ep03", "en", "Episode 3: The Secret Ingredients", pageCount = 10, cover = "3"),
    FreeEpisode("ep04", "en", "Episode 4: Stroke of Genius", pageCount = 9, cover = "4"),
)

@Preview
@Composable
internal fun FreeComicsPreview() = PekTheme {
    val state = FreeComicsUiState(
        languages = listOf(FreeLanguage("en", "English")),
        episodes = previewEpisodes,
        downloaded = mapOf(previewEpisodes[0].id to ComicId("1")),
        download = FreeDownload(previewEpisodes[1].id, pagesDone = 3),
        failedDownload = FailedDownload(previewEpisodes[2].id, DataError.Network),
    )
    FreeComicsContent(state, {}, {}, {}, {}, {})
}

@Preview
@Composable
internal fun FreeComicsErrorPreview() = PekTheme {
    FreeComicsContent(FreeComicsUiState(error = DataError.Network), {}, {}, {}, {}, {})
}
