package com.ay.muslimyou

import androidx.compose.animation.core.Animatable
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

/** One steady glide to the top, however far down the list is (animateScrollToItem jumps part of the way for far items, which showed as a stop). */
suspend fun LazyListState.smoothToTop() {
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    val sizes = layoutInfo.visibleItemsInfo.map { it.size }
    val avg = if (sizes.isEmpty()) 200f else sizes.average().toFloat()
    val distance = firstVisibleItemIndex * avg + firstVisibleItemScrollOffset
    var last = 0f
    Animatable(0f).animateTo(distance, tween(tripTime(distance), easing = FastOutSlowInEasing)) {
        dispatchRawDelta(-(value - last)); last = value
    }
    if (firstVisibleItemIndex != 0 || firstVisibleItemScrollOffset != 0) scrollToItem(0)
}

suspend fun ScrollState.smoothToTop() {
    if (value == 0) return
    animateScrollTo(0, tween(tripTime(value.toFloat()), easing = FastOutSlowInEasing))
}
