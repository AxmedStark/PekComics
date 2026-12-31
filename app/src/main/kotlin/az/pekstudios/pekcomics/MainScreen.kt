package az.pekstudios.pekcomics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** [library] and the [others]. Without those there is nothing to choose, so there is no bar either. */
@Composable
internal fun MainScreen(others: List<AppTab>, library: @Composable () -> Unit) {
    if (others.isEmpty()) {
        library()
        return
    }
    val tabs = listOf(AppTab(R.string.tab_comics, Icons.AutoMirrored.Filled.LibraryBooks, library)) + others
    var selected by rememberSaveable { mutableIntStateOf(0) }
    // Keeps how far each tab was scrolled.
    val savedTabs = rememberSaveableStateHolder()

    BackHandler(enabled = selected != 0) { selected = 0 }

    Scaffold(
        bottomBar = { BottomBar(tabs, selected, onSelect = { selected = it }) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        // Consumed, or a tab with its own Scaffold would leave place for the status bar again.
        Box(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            savedTabs.SaveableStateProvider(selected) { tabs[selected].content() }
        }
    }
}

@Composable
private fun BottomBar(tabs: List<AppTab>, selected: Int, onSelect: (Int) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
        tabs.forEachIndexed { index, tab ->
            NavigationBarItem(
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.title)) },
                selected = selected == index,
                onClick = { onSelect(index) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.background,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
