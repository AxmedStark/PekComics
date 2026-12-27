package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import coil.size.Dimension

/**
 * The picture of a page, or the reason why there is none.
 *
 * @param detail how much wider than the screen the picture is loaded
 * @param onPictureSize gets [Size.Zero] for as long as there is no picture
 */
@Composable
internal fun PagePicture(
    page: ComicPage,
    detail: Int,
    onPictureSize: (Size) -> Unit,
    modifier: Modifier = Modifier,
    pictureModifier: Modifier = Modifier,
) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Coil only tries again when the picture is a new one for it.
        key(attempt) {
            AsyncImage(
                model = requestOf(page, detail),
                contentDescription = stringResource(R.string.page, page.index + 1),
                modifier = Modifier.fillMaxSize().then(pictureModifier),
                onState = {
                    state = it
                    onPictureSize(it.pictureSize())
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

/** For a screen reader, which does not tap. */
@Composable
internal fun Modifier.showOrHideBars(onClick: () -> Unit): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)
    val label = stringResource(R.string.show_or_hide_bars)
    return semantics {
        onClick(label) {
            currentOnClick()
            true
        }
    }
}

@Composable
private fun requestOf(page: ComicPage, detail: Int): ImageRequest {
    val context = LocalContext.current
    val width = LocalWindowInfo.current.containerSize.width.coerceAtLeast(1)
    return remember(page, width, detail) {
        ImageRequest.Builder(context).data(page).size(Dimension(width * detail), Dimension.Undefined).build()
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
