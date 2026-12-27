package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekBackButton
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

/** Over the page, so it has to stay readable on a white one too. */
private const val BAR_ALPHA = 0.8f

@Composable
fun ReaderScreen(comicId: ComicId, onBackClick: () -> Unit, viewModel: ReaderViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(comicId) {
        viewModel.open(comicId)
    }

    ReaderContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onRetry = viewModel::retry,
        onPageShown = viewModel::onPageShown,
    )
}

@Composable
internal fun ReaderContent(
    uiState: ReaderUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onPageShown: (Int) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        val comic = uiState.comic
        if (comic != null) {
            ComicPages(comic, uiState.startPage, onBackClick, onPageShown)
            return@Box
        }

        if (uiState.error != null) {
            PekErrorView(uiState.error, modifier = Modifier.align(Alignment.Center), onRetry = onRetry)
        } else {
            PekLoadingView(modifier = Modifier.align(Alignment.Center))
        }
        TitleBar(title = "", onBackClick = onBackClick)
    }
}

@Composable
private fun BoxScope.ComicPages(comic: Comic, startPage: Int, onBackClick: () -> Unit, onPageShown: (Int) -> Unit) {
    val pagerState = rememberPagerState(initialPage = startPage) { comic.pageCount }
    var areBarsShown by rememberSaveable { mutableStateOf(true) }
    ReportPages(pagerState, onPageShown)

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        // The next page is loaded while the user still reads this one.
        beyondViewportPageCount = 1,
    ) { index ->
        ComicPageView(
            page = ComicPage(comic.id, index),
            isShown = index == pagerState.settledPage,
            onClick = { areBarsShown = !areBarsShown },
        )
    }

    if (areBarsShown) {
        TitleBar(comic.title, onBackClick)
        PageNumber(pagerState.currentPage + 1, comic.pageCount, modifier = Modifier.align(Alignment.BottomCenter))
    } else {
        HideSystemBars()
    }
}

/** Only the pages where the user stops, not the ones that fly by. */
@Composable
private fun ReportPages(pagerState: PagerState, onPageShown: (Int) -> Unit) {
    val currentOnPageShown by rememberUpdatedState(onPageShown)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { currentOnPageShown(it) }
    }
}

@Composable
private fun TitleBar(title: String, onBackClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = BAR_ALPHA))
            .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PekBackButton(onClick = onBackClick)
        Text(
            text = title,
            modifier = Modifier.padding(end = 16.dp),
            color = MaterialTheme.colorScheme.onSurface,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun PageNumber(number: Int, pageCount: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.page_of, number, pageCount),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = BAR_ALPHA))
            .navigationBarsPadding()
            .padding(12.dp),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Preview
@Composable
internal fun ReaderPreview() = PekTheme {
    ReaderContent(
        uiState = ReaderUiState(Comic(ComicId("preview"), title = "Space Duck 01", pageCount = 24), startPage = 6),
        onBackClick = {},
        onRetry = {},
        onPageShown = {},
    )
}

@Preview
@Composable
internal fun ReaderErrorPreview() = PekTheme {
    ReaderContent(ReaderUiState(error = DataError.File.Damaged), onBackClick = {}, onRetry = {}, onPageShown = {})
}
