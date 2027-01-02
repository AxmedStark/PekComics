package az.pekstudios.pekcomics.feature.following

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.model.SeriesIssue
import az.pekstudios.pekcomics.core.ui.SeriesCard
import az.pekstudios.pekcomics.core.ui.label
import az.pekstudios.pekcomics.core.ui.releaseText
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

/** One next to the other on a tablet. */
private val SERIES_WIDTH = 320.dp

private val lists = listOf(R.string.coming_issues, R.string.followed_series)

/** The series the user follows, and what comes out next of them. */
@Composable
fun FollowingScreen(onSeriesClick: (SeriesId) -> Unit, viewModel: FollowingViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FollowingContent(uiState, onRetry = viewModel::retry, onSeriesClick = onSeriesClick)
}

@Composable
internal fun FollowingContent(uiState: FollowingUiState, onRetry: () -> Unit, onSeriesClick: (SeriesId) -> Unit) {
    val pager = rememberPagerState { lists.size }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = pager.currentPage, containerColor = MaterialTheme.colorScheme.background) {
            lists.forEachIndexed { index, title ->
                Tab(
                    selected = pager.currentPage == index,
                    onClick = { scope.launch { pager.animateScrollToPage(index) } },
                    text = { Text(stringResource(title)) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalPager(pager, modifier = Modifier.fillMaxSize()) { page ->
            LazyVerticalGrid(
                columns = GridCells.Adaptive(SERIES_WIDTH),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Above the list, because it says why some of it is missing.
                if (uiState.error != null) wideItem { PekErrorView(uiState.error, onRetry = onRetry) }
                when {
                    uiState.isLoading -> wideItem { PekLoadingView() }

                    uiState.series.isEmpty() -> if (uiState.error == null) empty(R.string.nothing_followed)

                    page == 0 -> coming(uiState, onSeriesClick)

                    else -> items(uiState.series, key = { it.id.key }) {
                        SeriesCard(it, onClick = { onSeriesClick(it.id) })
                    }
                }
            }
        }
    }
}

private fun LazyGridScope.coming(uiState: FollowingUiState, onSeriesClick: (SeriesId) -> Unit) {
    if (uiState.coming.isEmpty()) empty(R.string.nothing_coming)
    items(uiState.coming) { (series, issue) ->
        SeriesCard(
            series = series,
            note = stringResource(R.string.issue_on, issue.label(), issue.releaseText()),
            onClick = { onSeriesClick(series.id) },
        )
    }
}

private fun LazyGridScope.empty(message: Int) = wideItem { PekEmptyView(stringResource(message)) }

private fun LazyGridScope.wideItem(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) {
    content()
}

private val duck = Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics", startYear = 2019)
private val frog = Series(SeriesId("2"), "Moon Frog", publisher = "Sample Comics", startYear = 2022)

@Preview
@Composable
internal fun FollowingPreview() = PekTheme {
    val coming = listOf(
        SeriesIssue(frog, Issue("8", releaseDate = LocalDate.of(2027, 1, 7))),
        SeriesIssue(duck, Issue("4", "The Way Home", LocalDate.of(2027, 1, 14))),
        SeriesIssue(duck, Issue("5")),
    )
    Surface { FollowingContent(FollowingUiState(coming = coming, series = listOf(frog, duck)), {}, {}) }
}

@Preview
@Composable
internal fun NothingFollowedPreview() = PekTheme { Surface { FollowingContent(FollowingUiState(), {}, {}) } }
