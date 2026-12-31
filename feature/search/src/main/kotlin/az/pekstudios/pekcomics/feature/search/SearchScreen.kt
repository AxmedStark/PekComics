package az.pekstudios.pekcomics.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekcomics.core.model.Series
import az.pekstudios.pekcomics.core.model.SeriesId
import az.pekstudios.pekcomics.core.ui.SeriesCard
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekEmptyView
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import az.pekstudios.platform.ui.theme.PekTheme

/** One next to the other on a tablet. */
private val SERIES_WIDTH = 320.dp

/** Finds comics and manga of all publishers. */
@Composable
fun SearchScreen(onSeriesClick: (SeriesId) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val followed by viewModel.followed.collectAsStateWithLifecycle()

    SearchContent(
        query = query,
        uiState = uiState,
        followed = followed,
        onQueryChange = viewModel::onQueryChange,
        onRetry = viewModel::retry,
        onSeriesClick = onSeriesClick,
    )
}

@Composable
internal fun SearchContent(
    query: String,
    uiState: SearchUiState,
    followed: Set<SeriesId>,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onSeriesClick: (SeriesId) -> Unit,
) {
    // Or the keyboard would lie over the last results.
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        SearchField(query, onQueryChange, modifier = Modifier.padding(16.dp))

        when (uiState) {
            SearchUiState.Idle -> PekEmptyView(stringResource(R.string.search_start))
            SearchUiState.Loading -> PekLoadingView()
            is SearchUiState.Empty -> PekEmptyView(stringResource(R.string.search_empty, uiState.query))
            is SearchUiState.Error -> PekErrorView(uiState.error, onRetry = onRetry)
            is SearchUiState.Success -> Results(uiState.series, followed, onSeriesClick)
        }
    }
}

@Composable
private fun Results(series: List<Series>, followed: Set<SeriesId>, onSeriesClick: (SeriesId) -> Unit) =
    LazyVerticalGrid(
        columns = GridCells.Adaptive(SERIES_WIDTH),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(series, key = { it.id.key }) {
            SeriesCard(it, isFollowed = it.id in followed, onClick = { onSeriesClick(it.id) })
        }
    }

@Preview
@Composable
internal fun SearchPreview() = PekTheme {
    val series = listOf(
        Series(SeriesId("1"), "Space Duck", publisher = "Sample Comics", startYear = 2019),
        Series(SeriesId("2"), "Space Duck: The Moon Years", publisher = "Sample Comics", startYear = 2024),
    )
    Surface { SearchContent("space duck", SearchUiState.Success(series), followed = setOf(SeriesId("1")), {}, {}, {}) }
}

@Preview
@Composable
internal fun SearchStartPreview() = PekTheme {
    Surface { SearchContent("", SearchUiState.Idle, emptySet(), {}, {}, {}) }
}

@Preview
@Composable
internal fun SearchErrorPreview() = PekTheme {
    Surface { SearchContent("space duck", SearchUiState.Error(DataError.Network), emptySet(), {}, {}, {}) }
}
