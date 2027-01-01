package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.ui.zoom.ZoomState
import az.pekstudios.platform.ui.zoom.zoomGestures
import az.pekstudios.platform.ui.zoom.zoomedBy

/** A page is loaded this much wider than the screen, to stay sharp when it is zoomed in. */
private const val ZOOM_DETAIL = 2

/** One page, as large as the screen allows. Two fingers or a double tap zoom in. */
@Composable
internal fun ComicPageView(page: ComicPage, isShown: Boolean, onClick: () -> Unit) {
    val zoom = remember { ZoomState() }

    LaunchedEffect(isShown) {
        if (!isShown) zoom.reset()
    }

    PagePicture(
        page = page,
        detail = ZOOM_DETAIL,
        onPictureSize = { zoom.page = it },
        modifier = Modifier.fillMaxSize().clipToBounds().showOrHideBars(onClick).zoomGestures(zoom, onClick),
        pictureModifier = Modifier.zoomedBy(zoom),
    )
}
