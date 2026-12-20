package com.ay.muslimyou

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A thin scroll thumb on the right edge for a page that scrolls. It shows while the page moves and fades out shortly after; nothing is drawn
 * when the page fits. Put it BEFORE `verticalScroll(state)` in the chain, so it is drawn on the fixed frame and not on the moving content.
 * [bottomInset] keeps the thumb clear of the floating bar that covers the bottom of a reader.
 */
fun Modifier.scrollThumb(state: ScrollState, color: Color, topInset: Dp = 6.dp, bottomInset: Dp = 110.dp): Modifier = composed {
    val moving = state.isScrollInProgress
    val alpha by animateFloatAsState(if (moving) 1f else 0f, tween(if (moving) 100 else 600, delayMillis = if (moving) 0 else 700), label = "scrollThumb")
    drawWithContent {
        drawContent()
        val max = state.maxValue
        if (alpha > 0.01f && max in 1 until Int.MAX_VALUE) {
            val top = topInset.toPx(); val track = size.height - top - bottomInset.toPx()
            if (track > 0f) {
                val thumb = (track * size.height / (size.height + max)).coerceIn(36.dp.toPx(), track)
                val y = top + (track - thumb) * state.value / max
                val w = 3.dp.toPx()
                drawRoundRect(color.copy(alpha = 0.4f * alpha), Offset(size.width - w - 3.dp.toPx(), y), Size(w, thumb), CornerRadius(w / 2f))
            }
        }
    }
}
