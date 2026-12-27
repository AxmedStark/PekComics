package az.pekstudios.pekcomics.feature.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * Two fingers zoom, one finger moves a page that is zoomed in. A finger that
 * can't move the page any further is left to the pager, which turns the page.
 */
internal suspend fun PointerInputScope.detectZoom(zoom: ZoomState) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false)
    var distance = Offset.Zero
    var isOurs = false
    do {
        val event = awaitPointerEvent()
        distance += event.calculatePan()
        val isDrag = distance.getDistance() > viewConfiguration.touchSlop
        val isAlone = event.changes.size == 1

        // Decided once: a finger that reaches the edge does not suddenly turn the page.
        val isForPager = !isOurs && isDrag && isAlone && !zoom.canMove(distance)
        val isTaken = isForPager || event.changes.any { it.isConsumed }
        isOurs = isOurs || (!isTaken && (isDrag || !isAlone))
        if (isOurs) zoom.follow(event)
    } while (!isTaken && event.changes.any { it.pressed })
}

private fun ZoomState.follow(event: PointerEvent) {
    val middle = event.calculateCentroid(useCurrent = false)
    if (middle != Offset.Unspecified) zoomBy(event.calculateZoom(), middle)
    moveBy(event.calculatePan())
    event.changes.forEach { it.consume() }
}
