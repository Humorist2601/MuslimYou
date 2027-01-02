package com.ay.muslimyou

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** A tile's corners in dp: 24 at an end of the joined group, 6 where two tiles meet. */
class TileCorners(val topStart: Float, val topEnd: Float, val bottomEnd: Float, val bottomStart: Float) {
    /** The corners on the way to 24 all round, which the tile has once it stands alone beside its explanation. */
    fun shape(alone: Float = 0f): RoundedCornerShape {
        fun at(c: Float) = (c + (24f - c) * alone.coerceIn(0f, 1f)).dp
        return RoundedCornerShape(topStart = at(topStart), topEnd = at(topEnd), bottomEnd = at(bottomEnd), bottomStart = at(bottomStart))
    }
}

/** One of the other times, as tapped: where its tile and the whole grid are on screen, and the corners the tile has there. */
class TimeDetail(val label: String, val time: String, val red: Boolean, val tile: Rect, val grid: Rect, val corners: TileCorners)

/** What each time means, in a short line or two. */
private fun meaning(label: String): Pair<String, String> = when {
    label.startsWith("Tahajjud") -> "Tahajjud" to "Voluntary prayer in the last third of the night, before Fajr. A time many hope their prayers are answered. 2 to 12 rakats."
    label.startsWith("Ishraq") -> "Ishraq" to "Voluntary prayer a little after the sun has fully risen. Two or four rakats."
    label.startsWith("Duha") -> "Duha" to "Voluntary morning prayer, once the sun is well up and until shortly before Zawal. 2 to 8 rakats."
    label.startsWith("Zawal") -> "Zawal" to "The sun is at its highest. Prayer is not offered until it passes. Ends when Dhuhr begins."
    label.startsWith("Awwabin") -> "Awwabin" to "Voluntary prayer between Maghrib and Isha, usually six rakats."
    else -> "Islamic midnight" to "The middle of the night between Maghrib and Fajr. Isha is best prayed before it."
}

/** [lit] 0 at rest to 1 when the tile is open: the same colour, stronger. */
private fun tileTint(red: Boolean, p: Pal, lit: Float = 0f) = if (red) Tint.makruh.copy(alpha = 0.40f + 0.20f * lit) else Color(p.pri).copy(alpha = 0.12f + 0.14f * lit)

/** Each tile pops in a beat after the one before: scales up from 80% with a small springy overshoot while fading in. */
@Composable
private fun Modifier.popIn(delayMs: Long): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L + delayMs)
        a.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 420f))
    }
    return graphicsLayer {
        val v = a.value
        scaleX = 0.8f + 0.2f * v; scaleY = 0.8f + 0.2f * v; alpha = v.coerceIn(0f, 1f)
    }
}

@Composable
private fun TimeTile(label: String, time: String, red: Boolean, p: Pal, shape: RoundedCornerShape, modifier: Modifier = Modifier, lit: Float = 0f) {
    val tint by androidx.compose.animation.animateColorAsState(tileTint(red, p), tween(600), label = "tint") // turning red, or back, at Zawal
    Row(
        modifier.clip(shape).background(Color(p.card)).background(if (lit > 0f) tileTint(red, p, lit) else tint)
            .padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Txt(label, 12, 500, Color(p.mut))
            Txt(time, 16, 800, Color(p.on))
        }
        Box(Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(Color(p.pri).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(12.dp)) {
                val c = Color(p.on); val w = size.width
                drawLine(c, Offset(w * .36f, w * .2f), Offset(w * .68f, w * .5f), 2f * density, StrokeCap.Round)
                drawLine(c, Offset(w * .68f, w * .5f), Offset(w * .36f, w * .8f), 2f * density, StrokeCap.Round)
            }
        }
    }
}

/** Opens the phone's own clock app on its alarms, for anyone who wants an alarm for one of these times. */
@Composable
private fun ClockButton(p: Pal) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(
        Modifier.fillMaxWidth().popIn(420L).padding(top = 3.dp).clip(RoundedCornerShape(50)).background(Color(p.pri).copy(alpha = 0.12f))
            .pressClick {
                // the alarms page first; if a clock does not offer it, the clock app itself
                val pm = context.packageManager
                val tries = listOf(android.content.Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)) +
                    listOf("com.android.deskclock", "com.google.android.deskclock").mapNotNull { pm.getLaunchIntentForPackage(it) }
                val opened = tries.any { intent ->
                    try { context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (e: Exception) { false }
                }
                if (!opened) android.widget.Toast.makeText(context, "No clock app found", android.widget.Toast.LENGTH_SHORT).show()
            }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val c = Color(p.on); val w = size.width; val line = 1.8f * density
            drawCircle(c, w * .44f, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
            drawLine(c, center, Offset(w * .5f, w * .26f), line, StrokeCap.Round)
            drawLine(c, center, Offset(w * .68f, w * .6f), line, StrokeCap.Round)
        }
        Txt("Open clock", 14, 600, Color(p.on), Modifier.padding(start = 8.dp))
    }
}

/**
 * Under the five prayers: a button that opens the other times (Tahajjud, Ishraq, Duha, Zawal, Awwabin, Islamic midnight).
 * [times] are label, clock time and whether prayer is not allowed. Tapping one hands its place on screen to [onOpen].
 */
@Composable
fun MoreTimes(title: String, times: List<Triple<String, String, Boolean>>, p: Pal, onOpen: (TimeDetail) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val chev by androidx.compose.animation.core.animateFloatAsState(
        if (open) 180f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow), label = "chev",
    )
    val rects = remember { mutableMapOf<String, Rect>() }
    var grid by remember { mutableStateOf(Rect.Zero) }
    Column(Modifier.fillMaxWidth()) {
        // Closed: all four corners 22dp, like the outer corners of the prayer cells. Open: eases to 12dp.
        val foot by androidx.compose.animation.core.animateDpAsState(if (open) 12.dp else 22.dp, tween(260), label = "foot")
        val src = remember { MutableInteractionSource() }
        val pressed by src.collectIsPressedAsState()
        val hold by androidx.compose.animation.animateColorAsState(
            if (pressed) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0f),
            androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 120f), label = "hold",
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 3.dp)
                .clip(RoundedCornerShape(topStart = foot, topEnd = foot, bottomStart = foot, bottomEnd = foot))
                .semantics { contentDescription = if (open) "Hide other times" else "Show other times" }
                .background(hold)
                .clickable(src, null) { open = !open }.padding(top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Txt(title, 14, 400, Color(p.mut))
            Canvas(Modifier.padding(start = 6.dp).size(14.dp).rotate(chev)) {
                val c = Color(p.mut)
                val w = size.width
                drawLine(c, Offset(w * .2f, w * .38f), Offset(w * .5f, w * .66f), 1.8f * density, StrokeCap.Round)
                drawLine(c, Offset(w * .5f, w * .66f), Offset(w * .8f, w * .38f), 1.8f * density, StrokeCap.Round)
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            open,
            enter = androidx.compose.animation.expandVertically(
                androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
            ) + androidx.compose.animation.fadeIn(tween(160)),
            exit = androidx.compose.animation.shrinkVertically(tween(260, easing = FastOutSlowInEasing)) + androidx.compose.animation.fadeOut(tween(160)),
        ) {
            Column(
                Modifier.padding(horizontal = 2.dp, vertical = 4.dp).onGloballyPositioned { grid = it.boundsInRoot() },
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                // one joined group, like the prayer boxes above: big corners at its four ends, small ones where two tiles meet
                val rows = (times.size + 1) / 2
                times.chunked(2).forEachIndexed { row, pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        pair.forEachIndexed { col, (label, time, red) ->
                            val corners = TileCorners(
                                topStart = if (row == 0 && col == 0) 24f else 6f, topEnd = if (row == 0 && col == 1) 24f else 6f,
                                bottomEnd = if (row == rows - 1 && col == 1) 24f else 6f, bottomStart = if (row == rows - 1 && col == 0) 24f else 6f,
                            )
                            TimeTile(
                                label, time, red, p, corners.shape(),
                                // no ripple: the tile itself lifts off and lights up, and a ripple would be cut short as it does
                                Modifier.weight(1f).popIn(row * 140L + col * 40L).onGloballyPositioned { rects[label] = it.boundsInRoot() }
                                    .clickable(remember { MutableInteractionSource() }, null) { onOpen(TimeDetail(label, time, red, rects[label] ?: Rect.Zero, Rect(grid.left, grid.top, grid.right, rects.values.maxOf { it.bottom }), corners)) },
                            )
                        }
                        if (pair.size == 1) Box(Modifier.weight(1f))
                    }
                }
                ClockButton(p)
            }
        }
    }
}

/**
 * Over everything when a time is tapped: the page behind blurs and dims, the tile slides to the left of the grid's middle at its
 * own size, and a box opens to its right saying what the time means. Tap anywhere or press back to close.
 */
@Composable
fun TimeDetailOverlay(d: TimeDetail?, p: Pal, prog: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, onClose: () -> Unit) {
    var shown by remember { mutableStateOf<TimeDetail?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(d) {
        if (d != null) {
            shown = d
            prog.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    val sd = shown ?: return
    fun close() {
        scope.launch {
            prog.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            shown = null
            onClose()
        }
    }
    BackHandler { close() }
    val e = prog.value
    val density = LocalDensity.current
    val gap = with(density) { 8.dp.toPx() }
    val targetX = sd.grid.left
    val targetY = sd.tile.top // stays in its own row
    val x = sd.tile.left + (targetX - sd.tile.left) * e
    val y = sd.tile.top + (targetY - sd.tile.top) * e
    val boxX = targetX + sd.tile.width + gap
    val boxW = (sd.grid.right - boxX).coerceAtLeast(with(density) { 120.dp.toPx() })
    val (title, text) = meaning(sd.label)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f * e))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { close() },
    ) {
        // Top row: box hangs down from the tile. Middle row: centred on the tile. Bottom row: sits up from the tile's bottom edge.
        val edge = with(density) { 12.dp.toPx() }
        val vAlign = when {
            sd.tile.top - sd.grid.top < edge -> Alignment.Top
            sd.grid.bottom - sd.tile.bottom < edge -> Alignment.Bottom
            else -> Alignment.CenterVertically
        }
        Box(
            Modifier.offset { IntOffset(boxX.roundToInt(), sd.tile.top.roundToInt()) }
                .width(with(density) { boxW.toDp() }).height(with(density) { sd.tile.height.toDp() }),
        ) {
            Column(
                Modifier.fillMaxWidth().wrapContentHeight(vAlign, unbounded = true)
                    .graphicsLayer { alpha = e; scaleX = e; transformOrigin = TransformOrigin(0f, if (vAlign == Alignment.Top) 0f else if (vAlign == Alignment.Bottom) 1f else 0.5f) }
                    .clip(RoundedCornerShape(24.dp)).background(Color(p.card)).background(tileTint(false, p)).padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Txt(title, 16, 700, Color(p.on))
                Txt(text, 12, 400, Color(p.mut))
                Txt("Tap anywhere to close", 12, 500, Color(p.mut).copy(alpha = 0.7f))
            }
        }
        TimeTile(
            sd.label, sd.time, sd.red, p, sd.corners.shape(e),
            Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .width(with(density) { sd.tile.width.toDp() }).heightIn(min = with(density) { sd.tile.height.toDp() }),
            lit = e,
        )
    }
}
