package com.ay.muslimyou

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Direction and distance from a place to the Kaaba, worked out from the two positions. */
object Qibla {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262

    /** Degrees clockwise from true north. */
    fun bearing(lat: Double, lng: Double): Double {
        val a = Math.toRadians(lat); val b = Math.toRadians(KAABA_LAT)
        val d = Math.toRadians(KAABA_LNG - lng)
        val deg = Math.toDegrees(atan2(sin(d) * cos(b), cos(a) * sin(b) - sin(a) * cos(b) * cos(d)))
        return (deg + 360.0) % 360.0
    }

    fun distanceKm(lat: Double, lng: Double): Double {
        val a = Math.toRadians(lat); val b = Math.toRadians(KAABA_LAT)
        val dLat = b - a; val dLng = Math.toRadians(KAABA_LNG - lng)
        val h = sin(dLat / 2) * sin(dLat / 2) + cos(a) * cos(b) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * 6371.0 * Math.asin(sqrt(h))
    }

    private val points = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
    fun name(deg: Double) = points[((deg / 22.5).roundToInt()) % 16]
}

/** The phone's heading from true north, in degrees, smoothed. Null when the phone has no compass sensor. */
@Composable
private fun rememberHeading(lat: Double, lng: Double, enabled: Boolean = true): Pair<Float, Boolean>? {
    val ctx = LocalContext.current
    val sm = remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) } ?: return null
    var heading by remember { mutableFloatStateOf(0f) }
    var reliable by remember { mutableStateOf(true) }
    val declination = remember(lat, lng) {
        GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    DisposableEffect(sensor, declination, enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        var sx = 0.0; var sy = 0.0; var first = true
        val matrix = FloatArray(9); val orient = FloatArray(3)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matrix, e.values)
                SensorManager.getOrientation(matrix, orient)
                val az = Math.toRadians((Math.toDegrees(orient[0].toDouble()) + declination + 360.0) % 360.0)
                // smooth on the circle so 359 to 1 does not swing the long way round
                if (first) { sx = cos(az); sy = sin(az); first = false }
                else { sx += 0.12 * (cos(az) - sx); sy += 0.12 * (sin(az) - sy) }
                heading = ((Math.toDegrees(atan2(sy, sx)) + 360.0) % 360.0).toFloat()
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) { reliable = accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM }
        }
        sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(l) }
    }
    return heading to reliable
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaSheet(s: Settings, p: Pal, prog: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, onClose: () -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val light = Color(p.bg).luminance() > 0.5f
    val bearing = remember(s.lat, s.lng) { Qibla.bearing(s.lat, s.lng) }
    val km = remember(s.lat, s.lng) { Qibla.distanceKm(s.lat, s.lng) }
    // the compass starts once the sheet has nearly settled, so opening the sheet is not competing with it
    val settled by remember { androidx.compose.runtime.derivedStateOf { prog.value > 0.9f } }
    val hr = rememberHeading(s.lat, s.lng, settled)
    val heading = hr?.first ?: 0f
    val off = ((bearing - heading + 540.0) % 360.0) - 180.0 // how far to turn: negative is left, positive is right
    // enters at 4 degrees, leaves at 7, so it does not flicker at the edge
    var aligned by remember { mutableStateOf(false) }
    LaunchedEffect(off, hr == null) { aligned = hr != null && (if (aligned) abs(off) < 7.0 else abs(off) < 4.0) }
    val near = hr != null && !aligned && abs(off) < 12.0
    val view = LocalView.current
    // a firm confirm when you arrive, a soft one when you drift off
    LaunchedEffect(aligned) {
        if (aligned) view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    }
    // a tick each time the number of degrees crosses a step; the steps get finer as you close in, so it quickens
    val deg = abs(off)
    val step = when { deg < 8 -> 1.0; deg < 20 -> 2.0; deg < 45 -> 5.0; else -> 15.0 }
    val bucket = if (hr == null || aligned) -1 else (deg / step).toInt() * 1000 + step.toInt()
    LaunchedEffect(bucket) {
        if (bucket >= 0) view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK)
    }

    val go by animateFloatAsState(if (aligned) 1f else 0f, tween(500), label = "go")
    val warm by animateFloatAsState(if (near) 1f else 0f, tween(400), label = "warm")
    val green = if (light) Color(0xFF1B7A48) else Color(0xFF7FE0A8)
    val gold = if (light) Color(0xFFB07A00) else Color(0xFFF1D9A8)
    val accent = lerp(lerp(Color(p.pri), gold, warm), green, go)
    val flood = if (light) Color(0xFFD3F2E0) else Color(0xFF0B2A22)
    val sheetBg = lerp(Color(p.bg), flood, go)
    val wobble by animateFloatAsState(if (aligned) 0f else if (near) 0.012f else 0.034f, tween(600), label = "wobble")

    SpringSheet(prog, sheetBg, onClose) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Txt("Qibla", 22, 600, on, Modifier.weight(1f))
                Txt(s.placeName, 13, 600, mut)
            }
            Box(Modifier.widthIn(max = 390.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                Dial(heading, bearing.toFloat(), accent, go, wobble, p, Modifier.fillMaxSize())
                MosqueIcon(accent, 28.dp)
            }
            // one fixed-height block so the sheet never changes size as the state changes
            Column(Modifier.fillMaxWidth().height(124.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                when {
                    hr == null -> {
                        Txt("${bearing.roundToInt()}° ${Qibla.name(bearing)}", 44, 800, on)
                        Txt("This phone has no compass sensor. Use this bearing with a compass.", 14, 500, mut, align = TextAlign.Center)
                    }
                    aligned -> {
                        Txt("Facing the Qibla", 36, 800, accent, align = TextAlign.Center)
                        Txt("Stay as you are to pray", 16, 600, accent)
                    }
                    else -> {
                        GlideNumber(abs(off).toFloat(), 64, on)
                        Txt(if (near) "a little more" else if (off < 0) "turn left" else "turn right", 17, 600, accent)
                    }
                }
            }
            Txt("Qibla ${bearing.roundToInt()}° ${Qibla.name(bearing)}  ·  ${"%,d".format(km.roundToInt())} km to Makkah", 14, 500, mut)
            Box(Modifier.height(10.dp))
            Txt(
                if (hr != null && !hr.second) "The compass needs calibrating. Wave the phone in a figure of 8, away from metal and magnets."
                else "Hold the phone flat",
                12, 400, mut.copy(alpha = 0.8f), align = TextAlign.Center,
            )
            Box(Modifier.height(28.dp))
        }
    }
}

/**
 * The dial turns against the phone so north stays north. Its edge is a scalloped "cookie" that wobbles while you turn,
 * calms as you get close, and becomes a smooth circle with a green ring when you face the Qibla.
 */
@Composable
private fun Dial(heading: Float, bearing: Float, accent: Color, go: Float, wobble: Float, p: Pal, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val u = size.minDimension / 390f
        val c = center
        val rr = 138f * u
        fun pt(a: Double, r: Float) = Offset(c.x + r * sin(a).toFloat(), c.y - r * cos(a).toFloat())
        fun poly(n: Int, r: Float, startDeg: Float) = Path().apply {
            for (i in 0 until n) {
                val q = pt(Math.toRadians(startDeg + 360.0 * i / n), r)
                if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y)
            }
            close()
        }
        if (go > 0f) {
            drawCircle(accent.copy(alpha = 0.16f * go), rr + 6 * u, c, style = Stroke(14 * u))
            drawCircle(accent.copy(alpha = go), rr + 6 * u, c, style = Stroke(3 * u))
        }
        rotate(-heading, c) {
            for (i in 0 until 36) {
                val major = i % 9 == 0
                rotate(i * 10f, c) {
                    drawLine(
                        Color(p.on).copy(alpha = if (major) 0.5f else 0.2f),
                        Offset(c.x, c.y - rr - 20 * u), Offset(c.x, c.y - rr - (if (i % 3 == 0) 30 else 25) * u),
                        (if (major) 2f else 1.2f) * u, StrokeCap.Round,
                    )
                }
            }
            val cookie = Path().apply {
                val steps = 180
                for (i in 0 until steps) {
                    val a = 2 * Math.PI * i / steps
                    val q = pt(a, rr * (1f + wobble * cos(12 * a).toFloat()))
                    if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y)
                }
                close()
            }
            drawPath(cookie, Color(p.card))
            drawPath(cookie, accent.copy(alpha = 0.35f), style = Stroke(1.5f * u, join = StrokeJoin.Round))
            val st = Stroke(1.3f * u, join = StrokeJoin.Round)
            val sc = accent.copy(alpha = 0.28f + 0.22f * go)
            drawPath(poly(4, rr * 0.8f, 0f), sc, style = st)
            drawPath(poly(4, rr * 0.8f, 45f), sc, style = st)
            drawPath(poly(8, rr * 0.4f, 22.5f), sc, style = st)
            drawCircle(sc, rr * 0.4f, c, style = st)
            drawCircle(sc.copy(alpha = sc.alpha * 0.5f), rr * 0.8f, c, style = st)
            val n = measurer.measure("N", TextStyle(color = Color(p.on), fontSize = 16.sp, fontWeight = FontWeight.W800))
            drawText(n, topLeft = Offset(c.x - n.size.width / 2f, c.y - (rr - 22 * u) - n.size.height / 2f))
            // Kaaba marker on the rim at the Qibla bearing
            rotate(bearing, c) {
                val k = Offset(c.x, c.y - (rr - 4 * u))
                drawCircle(accent.copy(alpha = 0.18f), 25 * u, k)
                drawRoundRect(accent, Offset(k.x - 15 * u, k.y - 15 * u), Size(30 * u, 30 * u), CornerRadius(7 * u))
                drawRoundRect(Color(p.bg), Offset(k.x - 9 * u, k.y - 9 * u), Size(18 * u, 18 * u), CornerRadius(2.5f * u))
                drawRect(accent, Offset(k.x - 9 * u, k.y - 4.5f * u), Size(18 * u, 2.6f * u))
            }
        }
        // fixed pointer: where the top of the phone points
        val t = Path().apply {
            moveTo(c.x, c.y - rr - 36 * u); lineTo(c.x + 9 * u, c.y - rr - 21 * u); lineTo(c.x - 9 * u, c.y - rr - 21 * u); close()
        }
        drawPath(t, Color(p.on))
        // centre disc, the mosque icon is drawn over it
        drawCircle(Color(p.bg), 46 * u, c)
        drawCircle(accent.copy(alpha = 0.5f), 46 * u, c, style = Stroke(1.5f * u))
    }
}

/**
 * The degrees left to turn. The number glides to each new reading on a soft spring instead of jumping, and swells a little
 * as you close in, so it settles into place as you reach the Qibla. Digits are the same width, so nothing wobbles sideways.
 */
@Composable
private fun GlideNumber(degrees: Float, size: Int, color: Color) {
    val shown by animateFloatAsState(degrees, spring(dampingRatio = 1f, stiffness = 170f), label = "glide")
    val swell by animateFloatAsState(1f + 0.10f * (1f - (degrees / 30f).coerceIn(0f, 1f)), spring(dampingRatio = 0.6f, stiffness = 200f), label = "swell")
    androidx.compose.material3.Text(
        "${shown.roundToInt()}°",
        Modifier.graphicsLayer { scaleX = swell; scaleY = swell },
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight(800), fontFamily = Sans, fontFeatureSettings = "tnum"),
    )
}
