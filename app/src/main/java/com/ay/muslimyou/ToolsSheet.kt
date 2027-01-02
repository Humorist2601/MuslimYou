package com.ay.muslimyou

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

/** The Qibla and the tasbih in one sheet. It opens on the Qibla; the switch at the top slides to the other. */
@Composable
fun QiblaTasbihSheet(s: Settings, p: Pal, onClose: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    ObjectSheet(p, onClose, top = {
        SlideSwitch(p, listOf("Qibla", "Tasbih"), tab) { tab = it }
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
