package com.ay.muslimyou

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * A bottom sheet that springs up with a small overshoot and settles, and springs away on close.
 * [prog] runs 0 (closed) to 1 (open) and is owned by the caller, so the page behind can blur along with it.
 * Close by tapping outside, pressing back, or dragging the handle down.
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
    val drag = remember { Animatable(0f) }
    val extra = with(LocalDensity.current) { 48.dp.toPx() } // hidden under the screen edge, shows during the overshoot
    LaunchedEffect(Unit) { prog.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 300f)) }
    fun close() {
        scope.launch {
            prog.animateTo(0f, spring(dampingRatio = 1f, stiffness = 380f))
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
                .graphicsLayer { translationY = (1f - prog.value) * (if (h > 0f) h else 4000f) + extra + drag.value }
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(containerColor)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { },
        ) {
            Box(
                Modifier.fillMaxWidth().pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (drag.value > h * 0.22f) close() else drag.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f))
                            }
                        },
                        onDragCancel = { scope.launch { drag.animateTo(0f) } },
                        onVerticalDrag = { change, dy -> change.consume(); scope.launch { drag.snapTo((drag.value + dy).coerceAtLeast(0f)) } },
                    )
                }.padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.3f)))
            }
            content()
            Box(Modifier.height(48.dp))
        }
    }
}
