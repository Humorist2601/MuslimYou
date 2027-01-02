package com.ay.muslimyou

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * The countdown, which really changes shape as the page scrolls: [f] goes from 0 (big, over the sky, "Fajr in" above
 * "7 h 34 m") to 1 (one small line in the compact header). The words shrink and slide into place; the chip fades out.
 */
@Composable
fun CountdownMorph(
    label: String, minutesLeft: Long, chip: String?,
    f: Float, color: Color, statusTop: Dp, modifier: Modifier = Modifier,
    lift: Float = 0f, // px the page has scrolled since the sunrise chip touched the countdown: the Makruh chip is pushed up by it, never overlapped
) {
    val e = FastOutSlowInEasing.transform(f.coerceIn(0f, 1f))
    val onSky = e < 0.5f
    Layout(
        content = {
            Txt(label, mix(18f, 14f, e).roundToInt(), 600, color, shadow = onSky)
            val numberColor = color.copy(alpha = color.alpha * mix(0.8f, 1f, e)) // a little see-through over the sky, solid in the header
            // one rolling line at every size: it rolls the same over the sky, while the page scrolls and in the header
            RollingTime(minutesLeft, digitSize = mix(72f, 16f, e), unitSize = mix(26f, 12f, e), numberColor, shadow = onSky)
            // only shown for Makruh time; "Now Isha" and the like are already marked in the prayer card
            if (chip != null) Txt(
                chip, 14, 600, Color.White,
                Modifier.clip(RoundedCornerShape(50)).background(Tint.makruh).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val none = Constraints()
        val l = measurables[0].measure(none)
        val n = measurables[1].measure(none)
        val c = measurables.getOrNull(2)?.measure(none)
        val w = constraints.maxWidth
        val topBig = (statusTop + 74.dp).toPx()
        val gap = 6.dp.toPx()
        // big: stacked in the middle
        // equal visible gaps: label baseline to the top of the digits, and the digits' baseline to the chip
        val gapPx = 18.dp.toPx()
        val digitH = 0.70f * 72.sp.toPx()
        val lBase = l[FirstBaseline].toFloat(); val nBase = n[FirstBaseline].toFloat()
        val lyBig = topBig + l.height / 2f
        val numBase = topBig + lBase + gapPx + digitH
        val nyBig = numBase - nBase + n.height / 2f
        val cyBig = numBase + 12.dp.toPx() + (c?.height ?: 0) / 2f
        // small: one line, centred in the compact header
        val yy = (statusTop + 30.dp).toPx()
        val total = l.width + gap + n.width
        val x0 = (w - total) / 2f
        val lxSmall = x0 + l.width / 2f
        val nxSmall = x0 + l.width + gap + n.width / 2f
        val lx = mix(w / 2f, lxSmall, e); val ly = mix(lyBig, yy, e)
        val nx = mix(w / 2f, nxSmall, e); val ny = mix(nyBig, yy, e)
        val height = (if (c != null) cyBig + c.height / 2f else numBase + 12.dp.toPx()).roundToInt()
        layout(w, height) {
            l.place((lx - l.width / 2f).roundToInt(), (ly - l.height / 2f).roundToInt())
            n.place((nx - n.width / 2f).roundToInt(), (ny - n.height / 2f).roundToInt())
            val a = (1f - f * 2.5f).coerceIn(0f, 1f)
            if (c != null && a > 0f) {
                c.placeWithLayer((w / 2f - c.width / 2f).roundToInt(), (cyBig - c.height / 2f - lift).roundToInt()) { alpha = a }
            }
        }
    }
}

/**
 * The countdown's numbers, rolling digit by digit like the count on Brief You's hero card. The digits keep their natural widths, so the ink
 * sits in the middle. Places are counted from the right and an empty one has no width.
 */
@Composable
private fun RollingTime(minutesLeft: Long, digitSize: Float, unitSize: Float, color: Color, shadow: Boolean) {
    val last = remember { mutableLongStateOf(minutesLeft) }
    val up = minutesLeft > last.longValue
    SideEffect { last.longValue = minutesLeft }
    val big = TextStyle(color = color, fontSize = digitSize.sp, fontWeight = FontWeight(800), fontFamily = SansWide, shadow = if (shadow) SkyShadow else null)
    val unit = big.copy(fontSize = unitSize.sp, fontWeight = FontWeight(600))
    Row {
        @Composable
        fun digits(value: Long) {
            val text = value.toString().padStart(2, ' ')
            text.forEachIndexed { i, ch -> key(text.length - i) { RollingDigit(ch, up, big, Modifier.alignByBaseline()) } }
        }
        // no-break spaces: ordinary ones at the end of a text take no width
        if (minutesLeft >= 60) {
            digits(minutesLeft / 60)
            BasicText("\u00A0h\u00A0\u00A0", Modifier.alignByBaseline(), style = unit)
        }
        digits(minutesLeft % 60)
        BasicText("\u00A0m", Modifier.alignByBaseline(), style = unit)
    }
}

/** A whole number, rolling digit by digit like the countdown (the tasbih's count). */
@Composable
internal fun RollingCount(value: Int, size: Float, color: Color) {
    val last = remember { mutableLongStateOf(value.toLong()) }
    val up = value > last.longValue
    SideEffect { last.longValue = value.toLong() }
    val style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight(800), fontFamily = SansWide)
    Row {
        val text = value.toString().padStart(4, ' ')
        text.forEachIndexed { i, ch -> key(text.length - i) { RollingDigit(ch, up, style, Modifier.alignByBaseline()) } }
    }
}

/**
 * One place of the countdown. A new digit slides in from above as the old one leaves downwards (the other way when the count goes up), and
 * the place's width glides to the new digit's. Hand-built rather than AnimatedContent, whose size animation would lag behind while the
 * page scrolls and the text is shrinking.
 */
@Composable
private fun RollingDigit(char: Char, up: Boolean, style: TextStyle, modifier: Modifier) {
    var shown by remember { mutableStateOf(char) }
    var old by remember { mutableStateOf(char) }
    var rising by remember { mutableStateOf(up) }
    val time = remember { Animatable(1f) } // 0..1 over 260 ms, for the slide and the fades
    val width = remember { Animatable(1f) } // 0..1 on a spring, from the old digit's width to the new one's
    LaunchedEffect(char) {
        if (char == shown) return@LaunchedEffect
        old = shown; shown = char; rising = up
        time.snapTo(0f); width.snapTo(0f)
        launch { time.animateTo(1f, tween(260, easing = LinearEasing)) }
        width.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
    }
    Layout(
        content = {
            BasicText(shown.toString(), style = style, maxLines = 1, softWrap = false)
            BasicText(old.toString(), style = style, maxLines = 1, softWrap = false)
        },
        modifier = modifier,
    ) { measurables, _ ->
        val (new, was) = measurables.map { it.measure(Constraints()) }
        val newW = if (shown == ' ') 0f else new.width.toFloat()
        val oldW = if (old == ' ') 0f else was.width.toFloat()
        val w = mix(oldW, newW, width.value).roundToInt().coerceAtLeast(0)
        val t = time.value
        val y = FastOutSlowInEasing.transform(t)
        val slide = style.fontSize.toPx() * 0.55f * (if (rising) 1f else -1f)
        layout(w, new.height, mapOf(FirstBaseline to new[FirstBaseline])) {
            new.placeWithLayer((w - new.width) / 2, (slide * (1f - y)).roundToInt()) { alpha = FastOutSlowInEasing.transform(((t * 260f - 60f) / 200f).coerceIn(0f, 1f)) }
            if (t < 1f) was.placeWithLayer((w - was.width) / 2, (-slide * y).roundToInt()) { alpha = 1f - FastOutSlowInEasing.transform((t * 260f / 160f).coerceIn(0f, 1f)) }
        }
    }
}
