package com.ay.muslimyou

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** The Qibla and the tasbih in one sheet. It opens on the Qibla; the switch at the top slides to the other. */
@Composable
fun QiblaTasbihSheet(s: Settings, p: Pal, onClose: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    ObjectSheet(p, onClose, top = {
        SlideSwitch("Qibla", "Tasbih", tab, p) { if (it != tab) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); tab = it } }
    }) {
        // no swipe between the two: a sideways pull already moves the tasbih's beads
        AnimatedContent(
            tab, Modifier.matchParentSize(),
            transitionSpec = {
                val way = if (targetState > initialState) 1 else -1
                val move = spring<IntOffset>(dampingRatio = 0.85f, stiffness = 380f)
                (slideInHorizontally(move) { way * it / 3 } + fadeIn(tween(220, 60))) togetherWith (slideOutHorizontally(move) { -way * it / 3 } + fadeOut(tween(120)))
            },
            label = "tool",
        ) { t -> Box(Modifier.fillMaxSize()) { if (t == 0) QiblaPage(s, p) else TasbihPage(p) } }
    }
}

/** Two joined halves with the accent gliding to the one chosen: round at the outer ends, slightly round where they meet. */
@Composable
private fun SlideSwitch(first: String, second: String, chosen: Int, p: Pal, onChoose: (Int) -> Unit) {
    val at by animateFloatAsState(chosen.toFloat(), spring(dampingRatio = 0.75f, stiffness = 420f), label = "switch")
    fun half(t: Float) = (6f + 16f * (1f - t.coerceIn(0f, 1f))).dp to (6f + 16f * t.coerceIn(0f, 1f)).dp
    fun shape(t: Float) = half(t).let { (l, r) -> RoundedCornerShape(topStart = l, bottomStart = l, topEnd = r, bottomEnd = r) }
    BoxWithConstraints(Modifier.fillMaxWidth().height(44.dp)) {
        val w = (maxWidth - 3.dp) / 2
        Box(Modifier.width(w).fillMaxHeight().clip(shape(0f)).background(Color(p.card)))
        Box(Modifier.offset(x = w + 3.dp).width(w).fillMaxHeight().clip(shape(1f)).background(Color(p.card)))
        Box(Modifier.offset(x = (w + 3.dp) * at).width(w).fillMaxHeight().clip(shape(at)).background(Color(p.pri)))
        Row {
            listOf(first, second).forEachIndexed { i, label ->
                if (i == 1) Box(Modifier.width(3.dp))
                Box(
                    Modifier.width(w).fillMaxHeight().clip(shape(i.toFloat())).selectable(selected = chosen == i, role = Role.Tab) { onChoose(i) },
                    contentAlignment = Alignment.Center,
                ) { Txt(label, 14, 700, lerp(Color(p.on), Color(p.onPri), 1f - kotlin.math.abs(at - i).coerceIn(0f, 1f))) }
            }
        }
    }
}
