package com.ay.muslimyou

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback

/** A long press on a page's top bar takes the page back to its top (with a small tick). Taps pass through to buttons inside the bar. */
fun Modifier.longPressToTop(onTop: () -> Unit): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val action by rememberUpdatedState(onTop)
    pointerInput(Unit) { detectTapGestures(onLongPress = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); action() }) }
}

/** Tapping the bottom bar's icon for the page you are already on asks that page to go back to its top; each home page listens for its own number. */
object ToTop {
    var tick by mutableIntStateOf(0)
    var page = -1
    fun ask(i: Int) { page = i; tick++ }
}

private fun tripTime(distance: Float) = (300 + distance / 20f).coerceIn(350f, 700f).toInt()

/**
 * One steady glide to the top, however far down the list is. Far items are not measured, so their heights are guessed; the guess is
 * redone every frame from what is on screen and the scroll is corrected towards the eased path, so nothing is left to snap at the end.
 */
suspend fun LazyListState.smoothToTop() {
    fun left(): Float {
        val sizes = layoutInfo.visibleItemsInfo.map { it.size }
        val avg = if (sizes.isEmpty()) 200f else sizes.average().toFloat()
        return firstVisibleItemIndex * avg + firstVisibleItemScrollOffset
    }
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    val start = left()
    val duration = tripTime(start) * 1_000_000L
    val t0 = androidx.compose.runtime.withFrameNanos { it }
    var extra = 0
    while (true) {
        val now = androidx.compose.runtime.withFrameNanos { it }
        val p = ((now - t0).toFloat() / duration).coerceIn(0f, 1f)
        val wanted = start * (1f - FastOutSlowInEasing.transform(p))
        val here = left()
        if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
        val step = if (p >= 1f) { extra++; here * 0.4f } else here - wanted
        if (step > 0f) dispatchRawDelta(-step)
        if (extra > 12) break
    }
    scrollToItem(0)
}

suspend fun ScrollState.smoothToTop() {
    if (value == 0) return
    animateScrollTo(0, tween(tripTime(value.toFloat()), easing = FastOutSlowInEasing))
}
