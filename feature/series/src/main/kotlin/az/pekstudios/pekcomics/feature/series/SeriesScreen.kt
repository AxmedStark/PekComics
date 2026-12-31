package az.pekstudios.pekcomics.feature.series

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.Issue
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesDetails
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.ui.SeriesCover
import az.pekstudios.pekcomics.core.ui.label
import az.pekstudios.pekcomics.core.ui.releaseText
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekBackButton
import az.pekstudios.platform.ui.component.PekButton
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.component.toUserMessage
import az.pekstudios.platform.ui.theme.PekTheme
import java.time.LocalDate

/** What a series is about, and when its issues come out. */
@Composable
fun SeriesScreen(seriesId: SeriesId, onBackClick: () -> Unit, viewModel: SeriesViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(seriesId) {
        viewModel.open(seriesId)
    }

    SeriesContent(uiState, onBackClick, onRetry = viewModel::retry, onFollow = viewModel::toggleFollow)
}

@Composable
internal fun SeriesContent(
    uiState: SeriesUiState,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onFollow: () -> Unit,
) {
    Scaffold(
        topBar = { SeriesBar(onBackClick) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            when {
                uiState.error != null -> item { PekErrorView(uiState.error, onRetry = onRetry) }
                uiState.details == null -> item { PekLoadingView() }
                else -> details(uiState.details, uiState, onFollow)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeriesBar(onBackClick: () -> Unit) = TopAppBar(
    title = {},
    navigationIcon = { PekBackButton(onBackClick) },
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
)

private fun LazyListScope.details(details: SeriesDetails, uiState: SeriesUiState, onFollow: () -> Unit) {
    item { Header(details.series) }
    item { FollowButton(uiState, onFollow) }
    if (details.about != null) {
        item {
            Text(
                text = details.about.orEmpty(),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
    issues(R.string.coming, uiState.coming)
    issues(R.string.out_now, uiState.out)
    if (uiState.coming.isEmpty() && uiState.out.isEmpty()) {
        item { PekEmptyView(stringResource(R.string.no_issues)) }
    }
}

@Composable
private fun Header(series: Series) = Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = series.title,
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.headlineMedium,
        )
        listOfNotNull(series.publisher, series.startYear?.toString()).forEach {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
    SeriesCover(series.title, series.cover, modifier = Modifier.size(110.dp, 160.dp))
}

@Composable
private fun FollowButton(uiState: SeriesUiState, onFollow: () -> Unit) = Column {
    PekButton(
        text = stringResource(if (uiState.isFollowed) R.string.unfollow else R.string.follow),
        onClick = onFollow,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        isQuiet = uiState.isFollowed,
    )
    if (uiState.followError != null) {
        Text(
            text = uiState.followError.toUserMessage(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun LazyListScope.issues(@StringRes title: Int, issues: List<Issue>) {
    if (issues.isEmpty()) return
    item {
        Text(
            text = stringResource(title),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
        )
    }
    items(issues) { IssueRow(it) }
}

@Composable
private fun IssueRow(issue: Issue) = Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
) {
    Text(
        text = issue.label(),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.weight(1f),
    )
    Text(
        text = issue.releaseText(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private val previewDetails = SeriesDetails(
    series = Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics", startYear = 2019),
    about = "A duck finds an old rocket behind the bakery and flies to the moon, where somebody already waits.",
)

@Preview
@Composable
internal fun SeriesPreview() = PekTheme {
    val state = SeriesUiState(
        details = previewDetails,
        coming = listOf(Issue("4", "The Way Home", LocalDate.of(2027, 2, 11)), Issue("Annual 1")),
        out = listOf(
            Issue("3", "Somebody Waits", LocalDate.of(2027, 1, 14)),
            Issue("2", "The Moon", LocalDate.of(2026, 12, 17)),
            Issue("1", releaseDate = LocalDate.of(2026, 11, 19)),
        ),
    )
    SeriesContent(state, {}, {}, {})
}

@Preview
@Composable
internal fun FollowedSeriesPreview() = PekTheme {
    SeriesContent(
        SeriesUiState(details = previewDetails, isFollowed = true, followError = DataError.Network),
        {},
        {},
        {},
    )
}
