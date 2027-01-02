package com.ay.muslimyou

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The text of a search box: one line that fades out at the left and right edge while more of it is hidden that way, instead of being cut.
 * It fades the letters themselves, so it suits any box colour.
 */
@Composable
internal fun FadingField(
    value: String, onValue: (String) -> Unit, p: Pal, modifier: Modifier = Modifier, size: Int = 16,
    keyboard: KeyboardOptions = KeyboardOptions.Default, onGo: (() -> Unit)? = null,
) {
    val state = rememberTextFieldState(value)
    val scroll = rememberScrollState()
    val send by rememberUpdatedState(onValue)
    // what the box last reported: only a change that came from elsewhere (the clear button) is written back into it, so fast typing is never undone
    var sent by remember { mutableStateOf(value) }
    LaunchedEffect(value) { if (value != sent) { sent = value; state.setTextAndPlaceCursorAtEnd(value) } }
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.collect { if (it != sent) { sent = it; send(it) } } }
    BasicTextField(
        state, modifier.sideFades(scroll), lineLimits = TextFieldLineLimits.SingleLine, scrollState = scroll,
        textStyle = TextStyle(color = Color(p.on), fontSize = size.sp, fontFamily = Sans), cursorBrush = SolidColor(Color(p.pri)),
        keyboardOptions = keyboard, onKeyboardAction = { standard -> if (onGo != null) onGo() else standard() },
    )
}

private fun Modifier.sideFades(state: ScrollState, width: Dp = 20.dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val w = width.toPx()
        val before = (state.value / w).coerceIn(0f, 1f)
        val after = if (state.maxValue == Int.MAX_VALUE) 0f else ((state.maxValue - state.value) / w).coerceIn(0f, 1f)
        // the same S-curve as the app's other fades; [a] eases it in over the first 20 dp of scrolling
        fun stops(a: Float) = floatArrayOf(1f, 0.84f, 0.5f, 0.16f, 0f).mapIndexed { i, v -> i / 4f to Color.Black.copy(alpha = 1f - v * a) }
        if (before > 0f) drawRect(Brush.horizontalGradient(*stops(before).toTypedArray(), startX = 0f, endX = w), size = Size(w, size.height), blendMode = BlendMode.DstIn)
        if (after > 0f) drawRect(
            Brush.horizontalGradient(*stops(after).toTypedArray(), startX = size.width, endX = size.width - w),
            topLeft = Offset(size.width - w, 0f), size = Size(w, size.height), blendMode = BlendMode.DstIn,
        )
    }
