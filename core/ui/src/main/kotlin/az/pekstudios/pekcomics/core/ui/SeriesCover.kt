package az.pekstudios.pekcomics.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import az.pekstudios.platform.ui.component.Poster

/** The cover, or the first letter of the title if there is none. [modifier] gives the size. */
@Composable
fun SeriesCover(title: String, url: String?, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Poster(url = url, modifier = Modifier.fillMaxSize())
        if (url == null) {
            Text(
                text = title.take(1).uppercase(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.headlineMedium,
            )
        }
    }
}
