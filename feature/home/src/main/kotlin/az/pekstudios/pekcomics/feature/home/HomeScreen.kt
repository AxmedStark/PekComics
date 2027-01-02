package az.pekstudios.pekcomics.feature.home

import android.text.format.DateFormat
import androidx.annotation.StringRes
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** One next to the other on a tablet. */
private val SERIES_WIDTH = 320.dp

/** What comes out this week and next week, of all publishers or of one. */
@Composable
fun HomeScreen(onSeriesClick: (SeriesId) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        uiState,
        HomeActions(
            onWeek = viewModel::showWeek,
            onPublisher = viewModel::showPublisher,
            onSeries = onSeriesClick,
            onRetry = viewModel::retry,
        ),
    )
}

@Composable
internal fun HomeContent(uiState: HomeUiState, actions: HomeActions) {
    Column(modifier = Modifier.fillMaxSize()) {
        Weeks(uiState.week, actions.onWeek)
        // One publisher is no choice.
        if (uiState.publishers.size > 1) Publishers(uiState.publishers, uiState.publisher, actions.onPublisher)
        // Another list starts at its top.
        key(uiState.week, uiState.publisher) { Releases(uiState, actions) }
    }
}

@Composable
private fun Releases(uiState: HomeUiState, actions: HomeActions) = LazyVerticalGrid(
    columns = GridCells.Adaptive(SERIES_WIDTH),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    // Above the list, because it says why the list may be old.
    if (uiState.error != null) wideItem { PekErrorView(uiState.error, onRetry = actions.onRetry) }
    when {
        uiState.isLoading -> wideItem { PekLoadingView() }
        uiState.days.isNotEmpty() -> uiState.days.forEach { day(it, uiState.followed, actions.onSeries) }
        uiState.error == null -> wideItem { PekEmptyView(nothingNew(uiState.week, uiState.publisher)) }
    }
}

private fun LazyGridScope.day(day: Day, followed: Set<SeriesId>, onSeriesClick: (SeriesId) -> Unit) {
    wideItem {
        Text(
            if (day.isToday) stringResource(R.string.today) else day.date.dayText(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 4.dp).semantics { heading() },
        )
    }
    items(day.issues) { (series, issue) ->
        SeriesCard(
            series = series,
            note = series.publisher?.let { stringResource(R.string.issue_from, issue.label(), it) } ?: issue.label(),
            isFollowed = series.id in followed,
            onClick = { onSeriesClick(series.id) },
        )
    }
}

private fun LazyGridScope.wideItem(content: @Composable () -> Unit) = item(span = { GridItemSpan(maxLineSpan) }) {
    content()
}

/** "Thursday, January 7", in the order of the user's language. */
@Composable
private fun LocalDate.dayText(): String {
    val locale = LocalConfiguration.current.locales[0]
    return format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd"), locale))
}

@Composable
private fun nothingNew(week: Week, publisher: String?): String {
    @StringRes val all = if (week == Week.THIS) R.string.nothing_new else R.string.nothing_next

    @StringRes val one = if (week == Week.THIS) R.string.nothing_new_from else R.string.nothing_next_from
    return if (publisher == null) stringResource(all) else stringResource(one, publisher)
}

private val duck = Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics")
private val samurai = Series(SeriesId("2"), "Ramen Samurai", publisher = "Sample Manga")
private val lighthouse = Series(SeriesId("3"), "The Lighthouse at the End of the Tram Line", publisher = "Sample Press")

@Preview
@Composable
internal fun HomePreview() = PekTheme {
    val wednesday = LocalDate.of(2027, 1, 6)
    val state = HomeUiState(
        publishers = listOf("Sample Comics", "Sample Manga", "Sample Press"),
        days = listOf(
            Day(
                wednesday,
                isToday = true,
                listOf(SeriesIssue(samurai, Issue("31")), SeriesIssue(duck, Issue("4", "The Way Home"))),
            ),
            Day(wednesday.plusDays(1), isToday = false, listOf(SeriesIssue(lighthouse, Issue("Annual 1")))),
        ),
        followed = setOf(duck.id),
    )
    Surface { HomeContent(state, HomeActions()) }
}

@Preview
@Composable
internal fun NothingNewPreview() = PekTheme {
    val state = HomeUiState(
        week = Week.NEXT,
        publishers = listOf("Sample Comics", "Sample Press"),
        publisher = "Sample Press",
    )
    Surface { HomeContent(state, HomeActions()) }
}
