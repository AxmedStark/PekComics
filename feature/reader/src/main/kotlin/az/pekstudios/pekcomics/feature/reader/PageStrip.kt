package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import az.pekstudios.pekcomics.core.model.Comic
import az.pekstudios.pekcomics.core.model.ComicPage

/** One screen before and after what the user sees is loaded too. */
private val neighbours = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 1f)

/** All pages of a webtoon below each other, as wide as the screen. */
@Composable
internal fun PageStrip(
    comic: Comic,
    startPage: Int,
    onPageChange: (Int) -> Unit,
    onPageShown: (Int) -> Unit,
    onClick: () -> Unit,
) {
    // Not saved: a place inside a page means nothing before the page is loaded again.
    val strip = remember { PageStripState(startPage) }
    ReportPage({ strip.page }, onPageChange)
    ReportPage({ strip.page.takeUnless { strip.list.isScrollInProgress } }, onPageShown)

    LazyColumn(
        state = strip.list,
        modifier = Modifier.fillMaxSize().onSizeChanged { strip.screen = it }.nestedScroll(strip.moves),
        cacheWindow = neighbours,
    ) {
        if (strip.screen.height == 0) return@LazyColumn
        items(comic.pageCount, key = { it }) { index ->
            var picture by remember { mutableStateOf(Size.Zero) }
            // A picture from the memory is there at once, in the middle of the layout of the list.
            LaunchedEffect(picture) {
                if (!picture.isEmpty()) strip.onLoaded(index, picture)
            }
            PagePicture(
                page = ComicPage(comic.id, index),
                detail = 1,
                onPictureSize = { picture = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(with(LocalDensity.current) { strip.heightOf(index).toDp() })
                    .showOrHideBars(onClick)
                    .onTap(onClick),
            )
        }
    }
}

@Composable
private fun Modifier.onTap(onTap: () -> Unit): Modifier {
    val currentOnTap by rememberUpdatedState(onTap)
    return pointerInput(Unit) { detectTapGestures { currentOnTap() } }
}
