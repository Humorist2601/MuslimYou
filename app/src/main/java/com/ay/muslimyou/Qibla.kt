package com.ay.muslimyou

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.spring
import androidx.compose.ui.platform.LocalView
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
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

/** The Qibla: a compass whose whole dial fills with the accent, and shows a tick, when you face it. */
@Composable
fun QiblaSheet(s: Settings, p: Pal, onClose: () -> Unit) {
    val bearing = remember(s.lat, s.lng) { Qibla.bearing(s.lat, s.lng) }
    val km = remember(s.lat, s.lng) { Qibla.distanceKm(s.lat, s.lng) }
    val hr = rememberHeading(s.lat, s.lng)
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
    val wobble by animateFloatAsState(if (aligned) 0f else if (near) 0.01f else 0.026f, tween(600), label = "wobble")

    ObjectSheet(p, onClose) {
        Dial(heading, bearing.toFloat(), off.toFloat(), p, go, wobble, hr != null, Modifier.matchParentSize())
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 22.dp, top = 26.dp).height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("Qibla", 20, 600, Color(p.on), Modifier.weight(1f))
            Txt(s.placeName, 14, 600, Color(p.mut))
        }
        // in the middle of the dial
        val ink = lerp(Color(p.on), Color(p.onPri), go)
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = (DIAL_Y - 62f).dp).height(124.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Crossfade(aligned, animationSpec = tween(300), label = "middle") { facing ->
                Box(Modifier.height(80.dp).widthIn(min = 120.dp), contentAlignment = Alignment.Center) {
                    if (facing) Canvas(Modifier.size(60.dp)) {
                        val w = size.width
                        val tick = Path().apply { moveTo(w * 0.14f, w * 0.53f); lineTo(w * 0.39f, w * 0.77f); lineTo(w * 0.86f, w * 0.27f) }
                        drawPath(tick, ink, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    } else {
                        val left = if (hr == null) bearing.toFloat() else abs(off).toFloat()
                        GlideNumber(left, if (left.roundToInt() >= 100) 48 else 64, ink) // three digits would reach the letters
                    }
                }
            }
            Txt(
                when {
                    hr == null -> "from north"
                    aligned -> "Facing the Qibla"
                    near -> "a little more"
                    off < 0 -> "turn left"
                    else -> "turn right"
                },
                16, 600, ink,
            )
        }
        // only when there is something to say
        if (hr == null || !hr.second) Txt(
            if (hr == null) "This phone has no compass sensor. Use this bearing with a compass." else "The compass needs calibrating. Wave the phone in a figure of 8, away from metal.",
            12, 600, Color(p.mut), Modifier.align(Alignment.TopCenter).padding(top = 392.dp, start = 48.dp, end = 48.dp), align = TextAlign.Center,
        )
        val fill = if (aligned) 1f else 0f
        FillChips(
            listOf(FillChip("${bearing.roundToInt()}° ${Qibla.name(bearing)}", "Qibla", fill), FillChip("${"%,d".format(km.roundToInt())} km", "to Makkah", fill)),
            p, Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** The dial's middle, in dp from the top of the sheet, and its radius. */
private const val DIAL_Y = 246f
private const val DIAL_R = 134f

/**
 * The dial turns against the phone, so north stays north. It is a scalloped "cookie" in the card colour that calms as you get close and becomes a
 * smooth disc in the accent when you face the Qibla ([go] 0 to 1). The dot at the top is where the phone points, the Kaaba rides on the edge, and
 * the line between them is the way still to turn. What is written on the dial makes room for the Kaaba as it passes.
 */
@Composable
private fun Dial(heading: Float, bearing: Float, off: Float, p: Pal, go: Float, wobble: Float, turning: Boolean, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val u = density
        val c = Offset(size.width / 2f, DIAL_Y * u)
        val rr = DIAL_R * u
        val accent = Color(p.pri); val bg = Color(p.bg)
        val ink = lerp(Color(p.on), Color(p.onPri), go)
        fun pt(deg: Float, r: Float): Offset {
            val a = Math.toRadians(deg.toDouble())
            return Offset(c.x + r * sin(a).toFloat(), c.y - r * cos(a).toFloat())
        }
        val cookie = Path().apply {
            for (i in 0 until 180) {
                val q = pt(i * 2f - heading, rr * (1f + wobble * cos(Math.toRadians(24.0 * i)).toFloat()))
                if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y)
            }
            close()
        }
        drawPath(cookie, lerp(lerp(Color(p.card), Color(p.cont), 0.35f), accent, go)) // a little above the card colour, so the shape shows on a dark page
        // degrees on the dial between a direction and the Kaaba
        fun fromKaaba(deg: Float): Float = abs(((deg - bearing + 540f) % 360f + 360f) % 360f - 180f)
        for (i in 0 until 72) {
            if (i % 18 == 0) continue // the letters stand there
            val clear = ((fromKaaba(i * 5f) - 10f) / 4f).coerceIn(0f, 1f)
            if (clear <= 0f) continue
            val big = i % 6 == 0
            val a = i * 5f - heading
            drawLine(
                ink.copy(alpha = (if (big) 0.7f else 0.28f) * clear), pt(a, rr - 17 * u), pt(a, rr - (if (big) 28 else 23) * u),
                (if (big) 2.4f else 1.6f) * u, StrokeCap.Round,
            )
        }
        listOf("N", "E", "S", "W").forEachIndexed { i, l ->
            val north = i == 0
            val t = measurer.measure(l, TextStyle(color = ink.copy(alpha = if (north) 1f else 0.65f), fontSize = 16.sp, fontWeight = FontWeight(if (north) 800 else 600), fontFamily = Sans))
            val inward = 25f + 13f * ((24f - fromKaaba(i * 90f)) / 8f).coerceIn(0f, 1f)
            val q = pt(i * 90f - heading, rr - inward * u)
            drawText(t, topLeft = Offset(q.x - t.size.width / 2f, q.y - t.size.height / 2f))
        }
        val edge = rr + u
        if (turning && go < 1f) {
            drawArc(
                accent.copy(alpha = 1f - go), startAngle = -90f, sweepAngle = off, useCenter = false,
                topLeft = Offset(c.x - edge, c.y - edge), size = Size(edge * 2, edge * 2), style = Stroke(7 * u, cap = StrokeCap.Round),
            )
            // where the top of the phone points
            val top = pt(0f, edge)
            drawCircle(bg.copy(alpha = 1f - go), 13.5f * u, top)
            drawCircle(Color(p.on).copy(alpha = 1f - go), 8.5f * u, top)
        }
        // the Kaaba, upright on its bead, cut out of the dial's edge
        val k = pt(bearing - heading, edge)
        drawCircle(bg, 28 * u, k)
        drawCircle(beadBrush(p, k, 23 * u), 23 * u, k)
        val gold = Color(0xFFE6B94F)
        drawRoundRect(Color(0xFF15141B), Offset(k.x - 10 * u, k.y - 10 * u), Size(20 * u, 20 * u), CornerRadius(3.5f * u))
        drawRect(gold, Offset(k.x - 10 * u, k.y - 5 * u), Size(20 * u, 3.4f * u))
        drawRect(gold, Offset(k.x + 2.5f * u, k.y + 2.5f * u), Size(4.5f * u, 7.5f * u))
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
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight(800), fontFamily = SansWide, fontFeatureSettings = "tnum", letterSpacing = (-2).sp),
    )
}
