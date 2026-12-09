package com.ay.muslimyou

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Colours of the scene at one moment: sky top, middle, horizon, far hill, near hill, ground, marble, shade. */
private class Key(val at: Int, val c: IntArray)

private val rows = listOf(
    Key(0, intArrayOf(0x050818, 0x0e1538, 0x222b57, 0x161d42, 0x0e1430, 0x060a1b, 0xc3c9e6, 0x8b93bd)),
    Key(300, intArrayOf(0x0a0f2b, 0x1d2152, 0x463a6e, 0x272654, 0x181a3d, 0x0b0d22, 0xb9bbdc, 0x8286b2)),
    Key(372, intArrayOf(0x232a66, 0x6a4f8e, 0xe58f86, 0x6c5584, 0x443a64, 0x1d1b36, 0xe8c4c6, 0xb08fa6)),
    Key(440, intArrayOf(0x1f5597, 0x5d8fbe, 0xf4bd85, 0x5f7f93, 0x3a6068, 0x143537, 0xfbead6, 0xc9b8ad)),
    Key(560, intArrayOf(0x0f55a8, 0x3484c8, 0xa9d5ee, 0x4c86a0, 0x2b6660, 0x0f3a31, 0xfbf8f0, 0xc4ced6)),
    Key(800, intArrayOf(0x0c4c9a, 0x2f7cc0, 0xa4cfe8, 0x4a8099, 0x2a625b, 0x0f372e, 0xfbf8f0, 0xc2ccd4)),
    Key(935, intArrayOf(0x1d5390, 0x668bab, 0xefca8d, 0x6b7f7c, 0x3f5f4d, 0x17332a, 0xfcedd0, 0xcdb593)),
    Key(1005, intArrayOf(0x322f6e, 0xa2567a, 0xff9a55, 0x8a4f6a, 0x55384f, 0x241a2b, 0xffd0a4, 0xc48376)),
    Key(1050, intArrayOf(0x1c1c52, 0x4b346d, 0xc25f73, 0x47315c, 0x2d2246, 0x140f26, 0xd9a9b4, 0x8f6e96)),
    Key(1130, intArrayOf(0x080d26, 0x171d48, 0x33346a, 0x1f2452, 0x13183a, 0x080b1d, 0xc6cbe8, 0x8c93be)),
    Key(1440, intArrayOf(0x050818, 0x0e1538, 0x222b57, 0x161d42, 0x0e1430, 0x060a1b, 0xc3c9e6, 0x8b93bd)),
)

private class Colours(
    val skyTop: Color, val skyMid: Color, val horizon: Color, val far: Color, val near: Color,
    val ground: Color, val marble: Color, val shade: Color, val door: Color,
)

private fun mixed(t: Float, night: Boolean): Colours {
    var i = 0
    while (i < rows.size - 2 && t >= rows[i + 1].at) i++
    val f = (t - rows[i].at) / (rows[i + 1].at - rows[i].at)
    fun c(j: Int): Color {
        fun ch(shift: Int) = (((rows[i].c[j] shr shift) and 255) * (1 - f) + ((rows[i + 1].c[j] shr shift) and 255) * f).toInt()
        return Color(ch(16), ch(8), ch(0))
    }
    val lit = night || t >= 1040 || t < 372
    return Colours(c(0), c(1), c(2), c(3), c(4), c(5), c(6), c(7), if (lit) Color(0xFFFFCF73) else c(5))
}

/** One full lap of the slow motion takes two minutes; everything below is tied to whole laps so it never jumps. */
private const val LOOP_MS = 120_000
private val TAU = (2.0 * PI).toFloat()

private val gold = Color(0xFFF2C45A)
private fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()

private const val HILL_FAR = "M0 322C30 306 52 318 82 298S140 300 168 312S226 282 262 296S322 318 350 292S394 300 412 288V430H0z"
private const val HILL_NEAR = "M0 356C36 336 70 350 104 338S170 366 214 352S286 330 322 346S384 336 412 342V430H0z"
private const val GROUND = "M0 402H412V430H0zM-7 430V388a13 16 0 0 1 26 0V430zM17 430V396a9 11 0 0 1 18 0V430zM29 430V384a15 19 0 0 1 30 0V430zM60 430V398a8 10 0 0 1 16 0V430zM73 430V392a11 14 0 0 1 22 0V430zM95 430V400a7 9 0 0 1 14 0V430zM304 430V399a8 10 0 0 1 16 0V430zM316 430V390a12 15 0 0 1 24 0V430zM334 430V382a16 20 0 0 1 32 0V430zM363 430V395a9 11 0 0 1 18 0V430zM377 430V387a13 16 0 0 1 26 0V430zM398 430V393a10 12 0 0 1 20 0V430z"

private class Star(val at: Offset, val r: Float, val a: Float)

private val stars = List(56) { i ->
    Star(Offset(((i * 97 + 23) % 412).toFloat(), ((i * 61 + 11) % 250 + 8).toFloat()), 0.7f + (i % 4) * 0.35f, 0.35f + (i % 5) * 0.15f)
}

private fun DrawScope.poly(pts: FloatArray, color: Color, alpha: Float = 1f) {
    val p = Path()
    p.moveTo(pts[0], pts[1])
    var i = 2
    while (i < pts.size) {
        p.lineTo(pts[i], pts[i + 1])
        i += 2
    }
    p.close()
    drawPath(p, color, alpha)
}

private fun DrawScope.circ(x: Float, y: Float, r: Float, color: Color) = drawCircle(color, r, Offset(x, y))

private fun DrawScope.rrect(x: Float, y: Float, w: Float, h: Float, rx: Float, color: Color) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(rx, rx))

private fun DrawScope.line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float, color: Color) =
    drawLine(color, Offset(x1, y1), Offset(x2, y2), w)

/** Faisal Mosque, Islamabad: four minarets and the tent-shaped hall. */
private fun DrawScope.faisalMosque(c: Colours) {
    withTransform({
        translate(206f, 400f)
        scale(1.14f, 1.14f, Offset.Zero)
        translate(-206f, -398f)
    }) {
        poly(floatArrayOf(155f,398f,156.35f,298f,158f,282f,159.65f,298f,161f,398f),c.marble)
        poly(floatArrayOf(158f,282f,159.65f,298f,161f,398f,158f,398f),c.shade)
        rrect(154f,316f,8f,3f,1.5f,c.marble)
        circ(158f,279f,2f,gold)
        poly(floatArrayOf(251f,398f,252.35f,298f,254f,282f,255.65f,298f,257f,398f),c.marble)
        poly(floatArrayOf(254f,282f,255.65f,298f,257f,398f,254f,398f),c.shade)
        rrect(250f,316f,8f,3f,1.5f,c.marble)
        circ(254f,279f,2f,gold)
        poly(floatArrayOf(146f,362f,122f,398f,170f,398f),c.marble)
        poly(floatArrayOf(266f,362f,242f,398f,290f,398f),c.shade)
        poly(floatArrayOf(206f,298f,146f,362f,166f,398f,206f,350f),c.marble)
        poly(floatArrayOf(206f,298f,266f,362f,246f,398f,206f,350f),c.shade)
        poly(floatArrayOf(206f,298f,188f,348f,166f,398f,206f,350f),c.shade,0.45f)
        poly(floatArrayOf(206f,350f,166f,398f,246f,398f),c.marble)
        poly(floatArrayOf(206f,350f,188f,398f,224f,398f),c.door)
        line(206f,298f,206f,289f,2f,gold)
        circ(206f,286f,3f,gold)
        poly(floatArrayOf(124f,398f,125.8f,270f,128f,254f,130.2f,270f,132f,398f),c.marble)
        poly(floatArrayOf(128f,254f,130.2f,270f,132f,398f,128f,398f),c.shade)
        rrect(123f,288f,10f,3f,1.5f,c.marble)
        circ(128f,251f,2f,gold)
        poly(floatArrayOf(280f,398f,281.8f,270f,284f,254f,286.2f,270f,288f,398f),c.marble)
        poly(floatArrayOf(284f,254f,286.2f,270f,288f,398f,284f,398f),c.shade)
        rrect(279f,288f,10f,3f,1.5f,c.marble)
        circ(284f,251f,2f,gold)
        rrect(112f,390f,188f,10f,0f,c.marble)
    }
}

/** Where the sun or moon is on its arc (412 x 430 scene units). */
private fun arcPoint(p: Float): Offset {
    val u = 1 - p
    return Offset(
        u * u * u * 26 + 3 * u * u * p * 70 + 3 * u * p * p * 342 + p * p * p * 386,
        u * u * u * 336 + 3 * u * u * p * 206 + 3 * u * p * p * 206 + p * p * p * 336,
    )
}

/**
 * The sky for a moment of the day. [minute] is the mock-up's clock (sunrise 420, sunset 1020), stretched to the real prayer times.
 * The scene is anchored to the bottom, and any extra height (the status bar) is just more sky.
 */
@Composable
fun Sky(minute: Float, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val inset = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val sceneHeight = maxWidth * 430f / 412f
        Box(Modifier.fillMaxWidth().height(sceneHeight + inset)) {
            val farHill = remember { svgPath(HILL_FAR) }
            val nearHill = remember { svgPath(HILL_NEAR) }
            val ground = remember { svgPath(GROUND) }
            val arcLine = remember { svgPath("M26 336C70 206 342 206 386 336") }
            val clock = rememberInfiniteTransition(label = "sky")
            val loop by clock.animateFloat(0f, 1f, infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing), RepeatMode.Restart), label = "lap")
            Canvas(Modifier.fillMaxSize()) {
                val w = loop * TAU
                val t = ((minute % 1440f) + 1440f) % 1440f
                val night = t < 300 || t >= 1130
                val c = mixed(t, night)
                val sc = size.width / 412f
                val dy = size.height - 430f * sc

                drawRect(Brush.verticalGradient(0f to c.skyTop, 0.42f to c.skyMid, 0.8f to c.horizon, 1f to c.horizon))

                val starOp = if (night) 1f else if (t < 400) (400 - t) / 100f else if (t >= 1040) (t - 1040) / 90f else 0f
                if (starOp > 0f) {
                    withTransform({ scale(sc, sc, Offset.Zero) }) {
                        stars.forEachIndexed { i, s ->
                            val soft = 0.7f + 0.3f * (0.5f + 0.5f * sin(w * (20 + i % 5) + i * 1.7f))
                            drawCircle(Color.White.copy(alpha = (s.a * starOp * soft).coerceIn(0f, 1f)), s.r, s.at)
                        }
                    }
                }

                withTransform({
                    translate(0f, dy)
                    scale(sc, sc, Offset.Zero)
                }) {
                    val day = t >= 420 && t < 1020
                    val p = if (day) (t - 420) / 600f else ((t - 1020 + 1440) % 1440) / 840f
                    val low = if (day) max(0f, 1 - min(p, 1 - p) * 4) else 0f
                    val at = arcPoint(p)

                    val glow = if (day) Color(255, 184, 105).copy(alpha = (0.14f + low * 0.6f).coerceIn(0f, 1f)) else Color(160, 170, 255).copy(alpha = 0.2f)
                    val breath = 1f + 0.03f * sin(w * 15f)
                    drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), at, 93f * breath), 150f * breath, at)

                    drawPath(
                        arcLine, Color.White.copy(alpha = 0.3f),
                        style = Stroke(1.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 8f))),
                    )

                    if (day) {
                        drawCircle(Brush.radialGradient(listOf(Color(255, 214, 120).copy(alpha = 0.5f), Color.Transparent), at, 53f), 53f, at)
                        drawCircle(if (low > 0.5f) Color(0xFFFFB257) else Color(0xFFFFE08A), 17f, at)
                    } else {
                        val moon = Path.combine(
                            PathOperation.Difference,
                            Path().apply { addOval(Rect(at, 17f)) },
                            Path().apply { addOval(Rect(Offset(at.x + 7.5f, at.y - 6.8f), 12.5f)) },
                        )
                        drawPath(moon, Color(0xFFF4F2E6))
                    }

                    val cloudOp = if (day) 0.24f else 0.06f
                    drawRoundRect(Color.White.copy(alpha = cloudOp), Offset((t * 0.45f + loop * 540f) % 540f - 120f, 204f), Size(110f, 16f), CornerRadius(12f))
                    drawRoundRect(Color.White.copy(alpha = cloudOp), Offset((t * 0.75f + 250f + loop * 500f) % 500f - 80f, 236f), Size(70f, 11f), CornerRadius(9f))

                    val dawn = t >= 345 && t < 480
                    val dusk = t >= 950 && t < 1045
                    if (dawn || dusk) {
                        val bx = if (dawn) (t - 345) * 3.5f - 60f else (t - 950) * 5f - 60f
                        withTransform({ translate(bx, 222f) }) {
                            listOf(0f to 10f, 26f to 0f, 46f to 18f, 20f to 26f).forEach { (x, y) ->
                                drawPath(
                                    svgPath("M$x $y" + "q5-5 9 0q4-5 9 0"), Color(0xFF1D1D33).copy(alpha = 0.8f),
                                    style = Stroke(1.6f, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }

                    drawPath(farHill, c.far)
                    drawPath(nearHill, c.near)
                    faisalMosque(c)
                    drawPath(ground, c.ground)

                    if (night) {
                        listOf(40f to 390f, 66f to 396f, 104f to 388f, 310f to 392f, 346f to 386f, 382f to 395f).forEach { (x, y) ->
                            drawCircle(Color(0xFFFFD98A).copy(alpha = 0.9f), 1.5f, Offset(x, y))
                        }
                    }
                }
            }
            content()
        }
    }
}
