package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** Compose cannot lay out anything much longer than this, and a file can say that a page is. */
private const val LONGEST_PAGE = 200_000

/** Where the user is in a strip of pages, and how long each page is. */
internal class PageStripState(private val startPage: Int) {

    val list = LazyListState(firstVisibleItemIndex = startPage)

    var screen by mutableStateOf(IntSize.Zero)

    /** Height for a width of 1, of the pages that were loaded. */
    private val shapes = mutableStateMapOf<Int, Float>()

    /** Opening a comic does not move the user on, even when many short pages fit on the screen. */
    private var hasMoved by mutableStateOf(false)
    private var isGoingUp = false

    /** Sees how the user moves. The list itself forgets that at its end. */
    val moves = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (consumed.y != 0f) {
                hasMoved = true
                isGoingUp = consumed.y > 0
            }
            return Offset.Zero
        }
    }

    /** The page in the middle of the screen. At the end it is the last one, however short that is. */
    val page: Int
        get() {
            val layout = list.layoutInfo
            val middle = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            return when {
                !hasMoved -> startPage
                !list.canScrollForward -> layout.totalItemsCount - 1
                else -> layout.visibleItemsInfo.lastOrNull { it.offset <= middle }?.index ?: startPage
            }
        }

    /** As high as the screen until the page is loaded, or all pages would be loaded at once. */
    fun heightOf(index: Int): Int {
        val shape = shapes[index] ?: return screen.height
        return (screen.width * shape).coerceIn(1f, LONGEST_PAGE.toFloat()).roundToInt()
    }

    /** Not to be called while the list is laid out, because its position is not known then. */
    fun onLoaded(index: Int, picture: Size) {
        val before = heightOf(index)
        shapes[index] = picture.height / picture.width
        val growth = heightOf(index) - before

        // The list holds on to the top of this page. A user who came from below reads what follows it.
        val isEnteredFromBelow = isGoingUp && index == list.firstVisibleItemIndex
        if (isEnteredFromBelow && growth != 0) {
            list.requestScrollToItem(index, list.firstVisibleItemScrollOffset + growth)
        }
    }
}
