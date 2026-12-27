package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import az.pekstudios.pekcomics.core.domain.ComicPageException
import az.pekstudios.pekcomics.core.model.ComicPage
import az.pekstudios.platform.common.DataError
import az.pekstudios.platform.ui.component.PekErrorView
import az.pekstudios.platform.ui.component.PekLoadingView
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import coil.size.Dimension

/** One page, as large as the screen allows. */
@Composable
internal fun ComicPageView(page: ComicPage, onClick: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }

    Box(
        modifier = Modifier.fillMaxSize().clickable(
            interactionSource = null,
            indication = null,
            onClickLabel = stringResource(R.string.show_or_hide_bars),
            onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) {
        // Coil only tries again when the picture is a new one for it.
        key(attempt) {
            AsyncImage(
                model = requestOf(page),
                contentDescription = stringResource(R.string.page, page.index + 1),
                modifier = Modifier.fillMaxSize(),
                onState = { state = it },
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

@Composable
private fun requestOf(page: ComicPage): ImageRequest {
    val context = LocalContext.current
    val width = LocalWindowInfo.current.containerSize.width.coerceAtLeast(1)
    return remember(page, width) {
        ImageRequest.Builder(context).data(page).size(Dimension(width), Dimension.Undefined).build()
    }
}

private fun AsyncImagePainter.State.Error.dataError(): DataError {
    val problem = result.throwable
    return if (problem is ComicPageException) problem.error else DataError.Unknown(problem)
}
