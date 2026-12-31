package az.pekstudios.pekcomics.feature.free

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource

/** Waits for a running download, because that one would not be on the screen any more. */
@Composable
internal fun LanguageMenu(uiState: FreeComicsUiState, onLanguageClick: (String) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val name = uiState.languages.find { it.code == uiState.language }?.name ?: uiState.language

    Box {
        TextButton(onClick = { isOpen = true }, enabled = uiState.download == null) {
            Text(stringResource(R.string.language, name))
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            uiState.languages.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.name) },
                    onClick = {
                        isOpen = false
                        onLanguageClick(language.code)
                    },
                )
            }
        }
    }
}
