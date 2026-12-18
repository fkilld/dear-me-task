package dev.personal.dearme.ui.screens

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.personal.dearme.domain.Reorder
import dev.personal.dearme.domain.TodayRow

/**
 * Drag and drop state for the Today list. The dragged card is drawn under the finger (its top is where it started
 * plus how far the finger moved), and the rows are reordered whenever its centre passes the middle of a neighbour.
 */
class TodayDragState(private val list: LazyListState) {
    /** Rows shown in the list; changed live while dragging. */
    var rows by mutableStateOf<List<TodayRow>>(emptyList())

    /** Key of the habit being dragged, or null. */
    var draggingKey by mutableStateOf<Any?>(null)
        private set

    /** True once the dragged habit has changed place during the current drag. */
    var moved = false
        private set

    private var startTop = 0f
    private var delta by mutableFloatStateOf(0f)

    private fun infoOf(key: Any?): LazyListItemInfo? = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    fun start(key: Any) {
        val info = infoOf(key) ?: return
        startTop = info.offset.toFloat()
        delta = 0f
        moved = false
        draggingKey = key
    }

    /** How far to shift the dragged card from its laid-out place so it stays under the finger. */
    fun translationOf(key: Any): Float {
        if (key != draggingKey) return 0f
        val info = infoOf(key) ?: return 0f
        return startTop + delta - info.offset
    }

    fun dragBy(dy: Float) {
        if (draggingKey == null) return
        delta += dy
        swapIfNeeded()
    }

    /** Ends the drag; returns whether the habit changed place. */
    fun finish(): Boolean {
        val result = moved
        draggingKey = null
        delta = 0f
        return result
    }

    /** Scroll when the dragged card is near the top or bottom edge; returns the pixels to scroll this frame. */
    fun autoScrollSpeed(edgePx: Float, maxSpeedPx: Float): Float {
        val info = infoOf(draggingKey) ?: return 0f
        val top = startTop + delta
        val bottom = top + info.size
        val start = list.layoutInfo.viewportStartOffset.toFloat()
        val end = list.layoutInfo.viewportEndOffset.toFloat()
        return when {
            bottom > end - edgePx -> ((bottom - (end - edgePx)) / edgePx).coerceIn(0f, 1f) * maxSpeedPx
            top < start + edgePx -> -((start + edgePx - top) / edgePx).coerceIn(0f, 1f) * maxSpeedPx
            else -> 0f
        }
    }

    suspend fun scrollAndSwap(px: Float) {
        if (px == 0f) return
        list.scrollBy(px)
        swapIfNeeded()
    }

    private fun swapIfNeeded() {
        val key = draggingKey ?: return
        val dragged = infoOf(key) ?: return
        val centre = startTop + delta + dragged.size / 2f
        val keys = rows.map { it.key }.toSet()
        val target = list.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key != key && it.key in keys && it.size > 0 && centre >= it.offset && centre < it.offset + it.size
        } ?: return
        val from = rows.indexOfFirst { it.key == key }
        val to = rows.indexOfFirst { it.key == target.key }
        val middle = target.offset + target.size / 2f
        val passed = (to > from && centre > middle) || (to < from && centre < middle)
        if (!passed) return
        val next = Reorder.move(rows, from, to)
        if (next !== rows) {
            rows = next
            moved = true
        }
    }
}
