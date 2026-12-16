package com.ay.muslimyou

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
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
