package com.ay.muslimyou

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * How far a sheet that follows the finger is open, 0 (gone) to 1 (open). The reader's swipe-up moves it with [dragBy] as the finger
 * moves and [settle] finishes it when the finger lifts; a tap opens it with [animateTo]. [progress] is read inside layer and draw
 * blocks only, so a drag does not recompose the page.
 */
class SheetFollow(private val scope: CoroutineScope) {
    var progress by mutableFloatStateOf(0f); private set
    /** The sheet's height in pixels (set by the sheet once it is laid out; before that the page's guess). */
    var height by mutableFloatStateOf(1600f)
    private var job: Job? = null

    fun snapTo(v: Float) { job?.cancel(); progress = v.coerceIn(0f, 1f) }
    /** [dy] is the finger's movement in pixels, down positive. */
    fun dragBy(dy: Float) { job?.cancel(); progress = (progress - dy / height).coerceIn(0f, 1f) }
    fun animateTo(target: Float, ms: Int = 300, after: () -> Unit = {}) {
        job?.cancel()
        job = scope.launch {
            animate(progress, target, animationSpec = tween(ms, easing = FastOutSlowInEasing)) { v, _ -> progress = v }
            after()
        }
    }
    /** The finger lifted at [velocityY] px/s (down positive): a flick decides, else the nearer end. */
    fun settle(velocityY: Float, onClosed: () -> Unit, flick: Float = 700f) {
        val target = when { velocityY < -flick -> 1f; velocityY > flick -> 0f; progress > .5f -> 1f; else -> 0f }
        animateTo(target, 260) { if (target == 0f) onClosed() }
    }
}

/**
 * A bottom sheet drawn in the window (not a dialog) so that it can follow a finger that started outside it: the page's swipe up.
 * It is 66% of the height, has the dim behind it, can be pulled down by its handle or by a list at its top, and a tap on the dim closes it.
 * The page's blur is the page's own job (it reads [SheetFollow.progress] in a graphics layer).
 */
@Composable
fun FollowSheet(f: SheetFollow, p: Pal, onClosed: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val close = { f.animateTo(0f, 240) { onClosed() } }
    BackHandler { close() }
    val nested = remember(f) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                return if (dy < 0f && f.progress < 1f && source == NestedScrollSource.UserInput) { f.dragBy(dy); Offset(0f, dy) } else Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                return if (dy > 0f && source == NestedScrollSource.UserInput) { f.dragBy(dy); Offset(0f, dy) } else Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                // a list's own flick never closes the sheet; only a sheet that has been pulled part way settles, and a hard flick is needed to close it
                if (f.progress < 1f) { f.settle(available.y, onClosed, flick = 1800f); return available }
                return Velocity.Zero
            }
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // a list that ran out at its top with a fast flick must not close the sheet
                if (f.progress < 1f) { f.settle(available.y, onClosed, flick = 1800f); return available }
                return Velocity.Zero
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = 0.32f * f.progress) }
                .pointerInput(Unit) { detectTapGestures { close() } },
        )
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.68f)
                .onSizeChanged { f.height = it.height.toFloat() }
                .graphicsLayer { translationY = size.height * (1f - f.progress) }
                .clip(SheetShape).background(Color(p.bg))
                .nestedScroll(nested),
        ) {
            // the handle strip takes the pull-down; the rest of the sheet only closes through a list scrolled to its top
            Box(
                Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp).height(40.dp)
                    .draggable(rememberDraggableState { f.dragBy(it) }, Orientation.Vertical, onDragStopped = { v -> f.settle(v, onClosed) }),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(32.dp).height(4.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.3f)))
            }
            content()
        }
    }
}
