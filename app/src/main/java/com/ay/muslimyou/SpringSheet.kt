package com.ay.muslimyou

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * A bottom sheet that springs up, settles with only a hint of overshoot, and springs away on close.
 * [prog] runs 0 (closed) to 1 (open) and is owned by the caller, so the page behind can blur along with it.
 * Close by tapping outside, pressing back, or dragging the handle down. The sheet, the dimming and the blur all follow the finger
 * while dragging, and a flick carries its speed into the spring.
 */
@Composable
fun SpringSheet(
    prog: Animatable<Float, AnimationVector1D>,
    containerColor: Color,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    var h by remember { mutableFloatStateOf(0f) }
    val extra = with(LocalDensity.current) { 48.dp.toPx() } // hidden under the screen edge, shows during the tiny overshoot
    val openSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 380f, visibilityThreshold = 0.0005f)
    LaunchedEffect(Unit) {
        // let the first frame of the sheet's content draw before it starts moving, so the start does not stutter
        withFrameNanos { }
        prog.animateTo(1f, openSpring)
    }
    fun close(velocity: Float = 0f) {
        scope.launch {
            prog.animateTo(0f, spring(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.002f), initialVelocity = velocity)
            onClose()
        }
    }
    BackHandler { close() }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f * prog.value.coerceIn(0f, 1f)))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { close() },
    ) {
        Column(
            Modifier.align(Alignment.BottomCenter).statusBarsPadding().fillMaxWidth()
                .onSizeChanged { h = it.height.toFloat() }
                .graphicsLayer { translationY = (1f - prog.value) * (if (h > 0f) h else 4000f) + extra }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(containerColor)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { },
        ) {
            Box(
                Modifier.fillMaxWidth().draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { dy -> if (h > 0f) scope.launch { prog.snapTo((prog.value - dy / h).coerceIn(0f, 1.02f)) } },
                    onDragStopped = { v ->
                        // v is px/s, downwards positive; the progress runs the other way, in sheet-heights per second
                        val pv = if (h > 0f) -v / h else 0f
                        if (prog.value < 0.78f || pv < -1.6f) close(pv) else scope.launch { prog.animateTo(1f, openSpring, initialVelocity = pv) }
                    },
                ).padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.3f)))
            }
            // the content eases in a little behind the sheet: it fades up and rises into place as the sheet settles
            Column(
                Modifier.weight(1f, fill = false).graphicsLayer {
                    val t = ((prog.value - 0.3f) / 0.6f).coerceIn(0f, 1f)
                    alpha = t
                    translationY = (1f - t) * 28.dp.toPx()
                },
            ) { content() }
            Box(Modifier.height(48.dp))
        }
    }
}
