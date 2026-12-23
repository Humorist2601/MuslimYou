package com.ay.muslimyou

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import kotlin.math.ln
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The animated splash, drawn over the app right after the system splash hands over (the same idea as Brief You's).
 * It starts on the frame the system splash shows (the icon's front square, alone, in the splash colours), then in about 1.4 s:
 * the square turns 45 degrees into the star's diamond while the second square fades in behind it; the dark centre and the crescent pop in;
 * then the diamond becomes a window: the star's marks fade, the diamond grows past the screen edges, and through it you see the app,
 * which is already live underneath. The colours (background, diamond, back square) are the app's live palette.
 * Everything is one Canvas in an offscreen layer (the window clears pixels), so each frame is one draw pass.
 */
private val SystemSplashIconSize = 288.dp
private val Ease = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
internal val STAR = run {
    val c = Offset(60f, 49.5f)
    val pts = (0 until 10).map { i -> val a = -Math.PI / 2 + i * Math.PI / 5; val r = if (i % 2 == 0) 3.2 else 3.2 * 0.42; Offset((c.x + r * Math.cos(a)).toFloat(), (c.y + r * Math.sin(a)).toFloat()) }
    androidx.compose.ui.graphics.Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close() }
}
internal const val CRESCENT = "M59.65,57.77A7.5,7.5 0 1 1 52.56,48.00A6.15,6.15 0 1 0 59.65,57.77Z"

@Composable
fun SplashOverlay(p: Pal, onFinished: () -> Unit) {
    val context = LocalContext.current
    // the system splash now shows only its background (its icon is see-through), so the square is drawn here from the start in the live colour and
    // there is no second square of another colour; the background slides from the system's to the live palette
    val sysBg = remember { Color(context.getColor(R.color.splash_background)) }
    val slide = remember { Animatable(0f) }
    val appear = remember { Animatable(0f) }
    // the live sky, the same as the hero cards
    val sky = p.heroBrush()
    val disk = androidx.compose.ui.graphics.lerp(Color(p.skyMid), Color.Black, 0.45f)
    val front = Color.White
    val back = Color.White.copy(alpha = 0.22f)
    val finished by rememberUpdatedState(onFinished)
    val iconPx = with(LocalDensity.current) { SystemSplashIconSize.toPx() }
    val crescent = remember { PathParser().parsePathString(CRESCENT).toPath() }

    val turn = remember { Animatable(0f) }
    val rose = remember { Animatable(0f) }
    val disc = remember { Animatable(0f) }
    val moon = remember { Animatable(0f) }
    val spark = remember { Animatable(0f) }
    val twist = remember { Animatable(40f) }
    val grow = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // with animations switched off in the system settings, go straight to the app
        val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        if (scale == 0f) { finished(); return@LaunchedEffect }
        coroutineScope {
            launch { slide.animateTo(1f, tween(420, easing = Ease)) }
            launch { appear.animateTo(1f, tween(140)) }
            launch { turn.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
            launch { rose.animateTo(1f, tween(250)) }
            launch { delay(450); disc.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
            launch { delay(650); moon.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
            launch {
                // the small star pops in beside the crescent with a little twist, then settles
                delay(800)
                launch { twist.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
                spark.animateTo(1.3f, tween(120))
                spark.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f))
            }
            delay(1000)
            grow.animateTo(1f, tween(500, easing = Ease))
        }
        finished()
    }

    Canvas(
        Modifier.fillMaxSize().clearAndSetSemantics {}
            // the app underneath is already live; keep stray taps from reaching it blind
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val u = iconPx / 108f
        val g = grow.value
        val content = (1f - g / 0.3f).coerceIn(0f, 1f)
        val fill = (1f - g / 0.5f).coerceIn(0f, 1f)
        // how far the diamond grows: until its sides pass every corner of the screen
        val endScale = ((size.width + size.height) / 2f) * 1.4143f / (42f * u) * 1.05f
        val k = exp(ln(endScale) * g)
        val pivot = Offset(54f, 54f)
        drawRect(sysBg)
        drawRect(sky, alpha = slide.value.coerceIn(0f, 1f))
        withTransform({
            translate(center.x - 54f * u, center.y - 54f * u)
            scale(u, u, pivot = Offset.Zero)
        }) {
            if (rose.value > 0f && content > 0f) drawRoundRect(back, Offset(33f, 33f), Size(42f, 42f), CornerRadius(6.5f), alpha = rose.value * content)
            withTransform({ rotate(45f * turn.value, pivot = pivot); scale(k, k, pivot = pivot) }) {
                val radius = (6.5f + 6f * g) / k
                if (g > 0f) drawRoundRect(Color.Black, Offset(33f, 33f), Size(42f, 42f), CornerRadius(radius), blendMode = BlendMode.Clear)
                if (fill > 0f) drawRoundRect(front, Offset(33f, 33f), Size(42f, 42f), CornerRadius(radius), alpha = fill * appear.value)
            }
            if (content > 0f && disc.value > 0f) {
                withTransform({ scale(disc.value, disc.value, pivot = pivot) }) { drawCircle(disk, 14.5f, pivot, alpha = content) }
            }
            if (content > 0f && moon.value > 0f) {
                withTransform({ val s = 0.6f + 0.4f * moon.value.coerceAtMost(1.2f); scale(s, s, pivot = pivot) }) { drawPath(crescent, front, alpha = content * moon.value.coerceIn(0f, 1f)) }
            }
            if (content > 0f && spark.value > 0f) {
                val c = Offset(60f, 49.5f)
                withTransform({ scale(spark.value, spark.value, pivot = c); rotate(twist.value, pivot = c) }) { drawPath(STAR, Color(0xFFFFB47E), alpha = content * spark.value.coerceIn(0f, 1f)) }
            }
        }
    }
}
