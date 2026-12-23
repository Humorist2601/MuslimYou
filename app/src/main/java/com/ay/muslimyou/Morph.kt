package com.ay.muslimyou

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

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
    val small = SpanStyle(fontSize = mix(26f, 12f, e).sp, fontWeight = FontWeight(600))
    Layout(
        content = {
            Txt(label, mix(18f, 14f, e).roundToInt(), 600, color, shadow = onSky)
            Txt(
                buildAnnotatedString {
                    if (minutesLeft >= 60) {
                        append("${minutesLeft / 60}")
                        withStyle(small) { append(" h  ") }
                    }
                    append("${minutesLeft % 60}")
                    withStyle(small) { append(" m") }
                },
                mix(72f, 16f, e).roundToInt(), 800, color.copy(alpha = color.alpha * mix(0.8f, 1f, e)), shadow = onSky, wide = true, // a little see-through over the sky, solid in the header
            )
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
