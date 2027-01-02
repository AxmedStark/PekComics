package az.pekstudios.pekcomics.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun Weeks(selected: Week, onSelect: (Week) -> Unit) =
    PrimaryTabRow(selectedTabIndex = selected.ordinal, containerColor = MaterialTheme.colorScheme.background) {
        Week.entries.forEach { week ->
            Tab(
                selected = week == selected,
                onClick = { onSelect(week) },
                text = { Text(stringResource(if (week == Week.THIS) R.string.this_week else R.string.next_week)) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

@Composable
internal fun Publishers(publishers: List<String>, selected: String?, onSelect: (String?) -> Unit) = LazyRow(
    modifier = Modifier.padding(top = 8.dp),
    contentPadding = PaddingValues(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    items(listOf(null) + publishers) { publisher ->
        FilterChip(
            selected = publisher == selected,
            onClick = { onSelect(publisher) },
            label = { Text(publisher ?: stringResource(R.string.all_publishers)) },
        )
    }
}
