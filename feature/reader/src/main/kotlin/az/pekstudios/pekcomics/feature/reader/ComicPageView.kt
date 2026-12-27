package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.toSize
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import coil.size.Dimension

/** A page is loaded this much wider than the screen, to stay sharp when it is zoomed in. */
private const val ZOOM_DETAIL = 2

/** One page, as large as the screen allows. Two fingers or a double tap zoom in. */
@Composable
internal fun ComicPageView(page: ComicPage, isShown: Boolean, onClick: () -> Unit) {
    val zoom = remember { ZoomState() }
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }

    LaunchedEffect(isShown) {
        if (!isShown) zoom.reset()
    }

    Box(
        modifier = Modifier.fillMaxSize().clipToBounds().pageGestures(zoom, onClick),
        contentAlignment = Alignment.Center,
    ) {
        // Coil only tries again when the picture is a new one for it.
        key(attempt) {
            AsyncImage(
                model = requestOf(page),
                contentDescription = stringResource(R.string.page, page.index + 1),
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom.scale
                    scaleY = zoom.scale
                    translationX = zoom.offset.x
                    translationY = zoom.offset.y
                },
                onState = {
                    state = it
                    zoom.page = it.pictureSize()
                },
                contentScale = ContentScale.Fit,
            )
        }
        when (val current = state) {
            is AsyncImagePainter.State.Error -> PekErrorView(current.dataError(), onRetry = { attempt++ })
            is AsyncImagePainter.State.Success -> Unit
            else -> PekLoadingView()
        }
    }
}

/** The zoom comes last, so that it sees a finger first. What it uses is no tap and turns no page. */
@Composable
private fun Modifier.pageGestures(zoom: ZoomState, onClick: () -> Unit): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)
    val label = stringResource(R.string.show_or_hide_bars)
    return this
        .onSizeChanged { zoom.screen = it.toSize() }
        // For a screen reader, which does not tap.
        .semantics {
            onClick(label) {
                currentOnClick()
                true
            }
        }
        .pointerInput(zoom) {
            detectTapGestures(onDoubleTap = { zoom.toggle(it) }, onTap = { currentOnClick() })
        }
        .pointerInput(zoom) { detectZoom(zoom) }
}

@Composable
private fun requestOf(page: ComicPage): ImageRequest {
    val context = LocalContext.current
    val width = LocalWindowInfo.current.containerSize.width.coerceAtLeast(1)
    return remember(page, width) {
        ImageRequest.Builder(context).data(page).size(Dimension(width * ZOOM_DETAIL), Dimension.Undefined).build()
    }
}

private fun AsyncImagePainter.State.pictureSize(): Size {
    val size = (this as? AsyncImagePainter.State.Success)?.painter?.intrinsicSize
    return size?.takeIf { it.isSpecified } ?: Size.Zero
}

private fun AsyncImagePainter.State.Error.dataError(): DataError {
    val problem = result.throwable
    return if (problem is ComicPageException) problem.error else DataError.Unknown(problem)
}
