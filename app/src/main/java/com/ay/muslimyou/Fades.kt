package com.ay.muslimyou

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Fades for the edges of a list that only show while there is more to scroll to, so a list that fits (or sits at its start) keeps its first
 * and last lines clear. They fade in over one fade-height of scrolling, so nothing pops. The same S-curve as everywhere else (EdgeFade.kt).
 */

private fun DrawScope.top(color: Color, h: Float, a: Float) {
    if (a > 0f) drawRect(edgeFadeBrush(color, solidAtBottom = false, height = h), size = Size(size.width, h), alpha = a)
}

private fun DrawScope.bottom(color: Color, h: Float, a: Float) {
    if (a > 0f) translate(top = size.height - h) { drawRect(edgeFadeBrush(color, solidAtBottom = true, height = h), size = Size(size.width, h), alpha = a) }
}

/** A fade under the top edge once the page has scrolled (the readers: the header above stays put). */
internal fun Modifier.scrollTopFade(state: ScrollState, color: Color, height: Dp = 28.dp): Modifier = drawWithContent {
    drawContent()
    val h = height.toPx()
    top(color, h, (state.value / h).coerceIn(0f, 1f))
}

/** Fades at the top and bottom of a scrolling column, each only while there is more that way. */
internal fun Modifier.scrollFades(state: ScrollState, color: Color, height: Dp = 24.dp): Modifier = drawWithContent {
    drawContent()
    val h = height.toPx()
    top(color, h, (state.value / h).coerceIn(0f, 1f))
    bottom(color, h, ((state.maxValue - state.value) / h).coerceIn(0f, 1f))
}

private fun LazyListState.before(h: Float): Float = if (firstVisibleItemIndex > 0) 1f else (firstVisibleItemScrollOffset / h).coerceIn(0f, 1f)

private fun LazyListState.after(h: Float): Float {
    val info = layoutInfo
    val last = info.visibleItemsInfo.lastOrNull() ?: return 0f
    if (last.index < info.totalItemsCount - 1) return 1f
    return (((last.offset + last.size) - (info.viewportEndOffset - info.afterContentPadding)) / h).coerceIn(0f, 1f)
}

/** A fade under the top edge of a lazy list once it has scrolled. */
internal fun Modifier.listTopFade(state: LazyListState, color: Color, height: Dp = 28.dp): Modifier = drawWithContent {
    drawContent()
    val h = height.toPx()
    top(color, h, state.before(h))
}

/** Fades at the top and bottom of a lazy list, each only while there is more that way. */
internal fun Modifier.listFades(state: LazyListState, color: Color, height: Dp = 24.dp): Modifier = drawWithContent {
    drawContent()
    val h = height.toPx()
    top(color, h, state.before(h))
    bottom(color, h, state.after(h))
}

/** Fades at the left and right of a sideways row of chips or cards, each only while there is more that way. */
internal fun Modifier.rowFades(state: LazyListState, color: Color, width: Dp = 20.dp): Modifier = drawWithContent {
    drawContent()
    val w = width.toPx()
    val stops = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
    val alphas = floatArrayOf(1f, 0.84f, 0.5f, 0.16f, 0f)
    val left = state.before(w)
    val right = state.after(w)
    if (left > 0f) drawRect(Brush.horizontalGradient(*Array(5) { stops[it] to color.copy(alpha = alphas[it]) }, startX = 0f, endX = w), size = Size(w, size.height), alpha = left)
    if (right > 0f) translate(left = size.width - w) {
        drawRect(Brush.horizontalGradient(*Array(5) { stops[it] to color.copy(alpha = alphas[4 - it]) }, startX = 0f, endX = w), size = Size(w, size.height), alpha = right)
    }
}
