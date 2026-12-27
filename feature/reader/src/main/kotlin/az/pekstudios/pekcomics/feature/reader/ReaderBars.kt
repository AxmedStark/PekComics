package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pekstudios.pekcomics.core.model.ReadingDirection
import az.pekstudios.platform.ui.component.PekBackButton

/** Over the page, so it has to stay readable on a white one too. */
private const val BAR_ALPHA = 0.8f

@Composable
internal fun TitleBar(title: String, onBackClick: () -> Unit, action: @Composable () -> Unit = {}) {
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
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            color = MaterialTheme.colorScheme.onSurface,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleMedium,
        )
        action()
    }
}

@Composable
internal fun PageNumber(number: Int, pageCount: Int, modifier: Modifier = Modifier) {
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

@Composable
internal fun DirectionMenu(direction: ReadingDirection, onDirectionChosen: (ReadingDirection) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(
                Icons.Default.SwapHoriz,
                contentDescription = stringResource(R.string.reading_direction),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            ReadingDirection.entries.forEach { option ->
                val isChosen = option == direction
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        onDirectionChosen(option)
                        isOpen = false
                    },
                    modifier = Modifier.semantics { selected = isChosen },
                    trailingIcon = { if (isChosen) Icon(Icons.Default.Check, contentDescription = null) },
                )
            }
        }
    }
}

private val ReadingDirection.label: Int
    get() = when (this) {
        ReadingDirection.LEFT_TO_RIGHT -> R.string.left_to_right
        ReadingDirection.RIGHT_TO_LEFT -> R.string.right_to_left
        ReadingDirection.TOP_TO_BOTTOM -> R.string.top_to_bottom
    }
