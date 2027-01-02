package com.ay.muslimyou

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * A home page with a reader that opens over it, and goes back the way Quran's reader does (the progressive back gesture of Brief You, see
 * BackPreview.kt): opening slips the home 96 dp left and dims it while the reader grows in from the right; going back follows the finger,
 * the reader shrinking away over the home. [onBackStart] runs the moment you let go, [onClosed] when the reader has gone (clear what it
 * showed there), and [onBarHidden] tells the app's bar to leave while the reader is up and to come back as the home grows back.
 * (QuranSection has its own copy of this, with the extras of its page; this is the plain one for the other readers.)
 */
@Composable
fun ReaderHost(
    base: Pal, readerOpen: Boolean, onBarHidden: (Boolean) -> Unit, onBackStart: () -> Unit = {}, onClosed: () -> Unit,
    home: @Composable () -> Unit, reader: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var phase by remember { mutableIntStateOf(BACK_IDLE) }
    val raw = remember { Animatable(0f) }
    val settle = remember { Animatable(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    var fromRight by remember { mutableStateOf(false) }
    var releasedAt by remember { mutableFloatStateOf(0f) }
    val dark = Color(base.bg).luminance() < 0.5f
    val density = LocalDensity.current
    val view = LocalView.current
    val marginPx = with(density) { 8.dp.toPx() }
    val offsetPx = with(density) { 96.dp.toPx() }
    val cornerPx = remember(view) {
        (if (android.os.Build.VERSION.SDK_INT >= 31) view.rootWindowInsets?.getRoundedCorner(android.view.RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() else null)
            ?.takeIf { it > 0f } ?: with(density) { 28.dp.toPx() }
    }
    val cornerDp = with(density) { cornerPx.toDp() }
    val open = remember { Animatable(0f) }

    // composed only while the reader is open, so this handler is the newest one and wins over any older one (a reader under a sheet, a page behind)
    // off while this reader is already leaving, so a quick second swipe goes to the screen under it, not back to the one just let go
    if (readerOpen) PredictiveBackHandler(enabled = phase != BACK_COMMIT) { events ->
        phase = BACK_DRAG
        var startY = -1f
        try {
            events.collect { e ->
                raw.snapTo(e.progress)
                fromRight = e.swipeEdge == BackEventCompat.EDGE_RIGHT
                if (startY < 0f) startY = e.touchY
                dy = e.touchY - startY
            }
            releasedAt = raw.value
            settle.snapTo(0f)
            onBackStart()
            phase = BACK_COMMIT
            settle.animateTo(1f, tween(BACK_COMMIT_MS, easing = LinearEasing))
            // closing removes this very handler, so the tidy-up must not be cut short
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                open.snapTo(0f)
                onClosed()
                phase = BACK_IDLE; raw.snapTo(0f); dy = 0f; settle.snapTo(0f)
            }
        } catch (e: CancellationException) {
            releasedAt = raw.value
            phase = BACK_CANCEL
            scope.launch { raw.animateTo(0f, tween(BACK_CANCEL_MS, easing = FastOutSlowInEasing)); dy = 0f; phase = BACK_IDLE }
        }
    }
    // derived, so that the animation after you let go does not recompose this whole host on every frame
    val barHidden by remember(readerOpen) { derivedStateOf { readerOpen && !(phase == BACK_COMMIT && settle.value >= 0.6f) } }
    LaunchedEffect(barHidden) { onBarHidden(barHidden) }
    LaunchedEffect(readerOpen) {
        if (readerOpen) { open.snapTo(0f); open.animateTo(1f, tween(BACK_COMMIT_MS, easing = BackEmphasizedEasing)) } else open.snapTo(0f)
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(Color(base.bg))
            val a = if (phase == BACK_IDLE) (if (readerOpen) (if (dark) BACK_SCRIM_DARK else BACK_SCRIM_LIGHT) * open.value else 0f) else backDim(phase, settle.value, dark)
            if (a > 0f) drawRect(Color.Black, alpha = a)
        },
    ) {
        Box(
            Modifier.fillMaxSize()
                // a covered page is not there for screen readers, nor for the scrolling screenshot, which would otherwise scroll it instead of the page on top
                .then(if (readerOpen) Modifier.clearAndSetSemantics {} else Modifier)
                .graphicsLayer {
                    if (phase != BACK_IDLE) {
                        val pl = backPlace(phase, true, raw.value, releasedAt, settle.value, dy, fromRight, size.width, size.height, marginPx, offsetPx)
                        scaleX = pl.scale; scaleY = pl.scale; translationX = pl.x; translationY = pl.y
                        shape = RoundedCornerShape(cornerDp); clip = true
                    } else if (readerOpen && open.value > 0f) {
                        translationX = -offsetPx * open.value
                        shape = RoundedCornerShape(cornerDp); clip = true
                    }
                }
                .drawWithContent {
                    drawContent()
                    val a = if (phase == BACK_IDLE) (if (readerOpen) (if (dark) BACK_SCRIM_DARK else BACK_SCRIM_LIGHT) * open.value else 0f) else backDim(phase, settle.value, dark)
                    if (a > 0f) drawRect(Color.Black, alpha = a)
                },
        ) { home() }
        if (readerOpen) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    if (phase != BACK_IDLE) {
                        val pl = backPlace(phase, false, raw.value, releasedAt, settle.value, dy, fromRight, size.width, size.height, marginPx, offsetPx)
                        scaleX = pl.scale; scaleY = pl.scale; translationX = pl.x; translationY = pl.y; alpha = pl.alpha
                        shape = RoundedCornerShape(cornerDp); clip = true
                    } else if (open.value < 1f) {
                        val o = open.value
                        val sc = 0.92f + 0.08f * o
                        scaleX = sc; scaleY = sc; translationX = offsetPx * (1f - o); alpha = minOf(1f, o / 0.25f)
                        shape = RoundedCornerShape(cornerDp); clip = true
                    }
                },
            ) { reader() }
        }
    }
}
