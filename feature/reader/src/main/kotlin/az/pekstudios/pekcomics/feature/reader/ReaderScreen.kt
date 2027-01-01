package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicId
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.pekcomics.core.model.ReadingDirection
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.HideSystemBars
import az.pekstudios.platform.ui.theme.PekTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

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
        onDirectionChosen = viewModel::onDirectionChosen,
    )
}

@Composable
internal fun ReaderContent(
    uiState: ReaderUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onPageShown: (Int) -> Unit,
    onDirectionChosen: (ReadingDirection) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        val comic = uiState.comic
        if (comic != null) {
            ComicPages(comic, uiState, onBackClick, onPageShown, onDirectionChosen)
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
private fun BoxScope.ComicPages(
    comic: Comic,
    uiState: ReaderUiState,
    onBackClick: () -> Unit,
    onPageShown: (Int) -> Unit,
    onDirectionChosen: (ReadingDirection) -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(uiState.startPage) }
    var areBarsShown by rememberSaveable { mutableStateOf(true) }
    val onClick = { areBarsShown = !areBarsShown }

    if (uiState.direction == ReadingDirection.TOP_TO_BOTTOM) {
        PageStrip(comic, page, onPageChange = { page = it }, onPageShown, onClick)
    } else {
        val isManga = uiState.direction == ReadingDirection.RIGHT_TO_LEFT
        PagePager(comic, page, isManga, onPageChange = { page = it }, onPageShown, onClick)
    }

    if (areBarsShown) {
        TitleBar(comic.title, onBackClick) { DirectionMenu(uiState.direction, onDirectionChosen) }
        PageNumber(page + 1, comic.pageCount, modifier = Modifier.align(Alignment.BottomCenter))
    } else {
        HideSystemBars()
    }
}

/** One page after the other, to swipe. */
@Composable
private fun PagePager(
    comic: Comic,
    startPage: Int,
    isManga: Boolean,
    onPageChange: (Int) -> Unit,
    onPageShown: (Int) -> Unit,
    onClick: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = startPage) { comic.pageCount }
    ReportPage({ pagerState.currentPage }, onPageChange)
    ReportPage({ pagerState.settledPage }, onPageShown)

    // The comic decides where its next page is, not the language of the phone.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // The next page is loaded while the user still reads this one.
            beyondViewportPageCount = 1,
            reverseLayout = isManga,
        ) { index ->
            ComicPageView(
                page = ComicPage(comic.id, index),
                isShown = index == pagerState.settledPage,
                onClick = onClick,
            )
        }
    }
}

/** Passes every new [page] on. It is null while the user is on the way to another one. */
@Composable
internal fun ReportPage(page: () -> Int?, onPage: (Int) -> Unit) {
    val currentOnPage by rememberUpdatedState(onPage)
    LaunchedEffect(Unit) {
        snapshotFlow(page).filterNotNull().distinctUntilChanged().collect { currentOnPage(it) }
    }
}

@Preview
@Composable
internal fun ReaderPreview() = PekTheme {
    ReaderContent(
        uiState = ReaderUiState(Comic(ComicId("preview"), title = "Space Duck 01", pageCount = 24), startPage = 6),
        onBackClick = {},
        onRetry = {},
        onPageShown = {},
        onDirectionChosen = {},
    )
}

@Preview
@Composable
internal fun ReaderErrorPreview() = PekTheme {
    ReaderContent(
        uiState = ReaderUiState(error = DataError.File.Damaged),
        onBackClick = {},
        onRetry = {},
        onPageShown = {},
        onDirectionChosen = {},
    )
}
