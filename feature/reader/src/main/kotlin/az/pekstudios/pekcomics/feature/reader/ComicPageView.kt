package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import az.pekstudios.pekcomics.core.model.ComicPage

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
        modifier = Modifier.fillMaxSize().clipToBounds().pageGestures(zoom, onClick),
        pictureModifier = Modifier.graphicsLayer {
            scaleX = zoom.scale
            scaleY = zoom.scale
            translationX = zoom.offset.x
            translationY = zoom.offset.y
        },
    )
}

/** The zoom comes last, so that it sees a finger first. What it uses is no tap and turns no page. */
@Composable
private fun Modifier.pageGestures(zoom: ZoomState, onClick: () -> Unit): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)
    return this
        .onSizeChanged { zoom.screen = it.toSize() }
        .showOrHideBars(onClick)
        .pointerInput(zoom) {
            detectTapGestures(onDoubleTap = { zoom.toggle(it) }, onTap = { currentOnClick() })
        }
        .pointerInput(zoom) { detectZoom(zoom) }
}
