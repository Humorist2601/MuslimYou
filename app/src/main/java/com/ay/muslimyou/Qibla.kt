package com.ay.muslimyou

import android.content.Context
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
private fun rememberHeading(lat: Double, lng: Double): Pair<Float, Boolean>? {
    val ctx = LocalContext.current
    val sm = remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) } ?: return null
    var heading by remember { mutableFloatStateOf(0f) }
    var reliable by remember { mutableStateOf(true) }
    val declination = remember(lat, lng) {
        GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
    }
    DisposableEffect(sensor, declination) {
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
fun QiblaSheet(s: Settings, p: Pal, onClose: () -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val bearing = remember(s.lat, s.lng) { Qibla.bearing(s.lat, s.lng) }
    val km = remember(s.lat, s.lng) { Qibla.distanceKm(s.lat, s.lng) }
    val hr = rememberHeading(s.lat, s.lng)
    val heading = hr?.first ?: 0f
    val off = ((bearing - heading + 540.0) % 360.0) - 180.0 // how far to turn, -180..180
    val aligned = hr != null && abs(off) < 4.0
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(aligned) { if (aligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    val good = Color(0xFF7FE0A8)
    val accent = if (aligned) good else Color(p.pri)

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(p.bg), contentColor = on,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Txt("Qibla", 22, 600, on, Modifier.fillMaxWidth())
            Box(Modifier.height(16.dp))
            Dial(heading, bearing.toFloat(), accent, p, Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f))
            Box(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Txt("${bearing.roundToInt()}", 54, 800, on)
                Txt("° ${Qibla.name(bearing)}", 20, 600, on, Modifier.padding(start = 4.dp, bottom = 9.dp))
            }
            Txt("Makkah is ${"%,d".format(km.roundToInt())} km from ${s.placeName}", 15, 500, mut)
            Box(Modifier.height(12.dp))
            when {
                hr == null -> Txt("This phone has no compass sensor. Use the bearing above with a compass.", 14, 500, mut, align = TextAlign.Center)
                aligned -> Box(Modifier.clip(RoundedCornerShape(50)).background(good.copy(alpha = 0.16f)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Txt("You are facing the Qibla", 14, 700, good)
                }
                else -> Txt("Turn until the Kaaba marker is at the top", 15, 500, mut, align = TextAlign.Center)
            }
            Box(Modifier.height(18.dp))
            Txt(
                if (hr != null && !hr.second) "The compass needs calibrating. Wave the phone in a figure of 8, away from metal and magnets."
                else "Hold the phone flat. If the dial drifts, wave the phone in a figure of 8 to calibrate it. Metal and magnets nearby throw it off.",
                13, 400, mut,
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(p.card)).padding(horizontal = 16.dp, vertical = 12.dp),
            )
            Box(Modifier.height(24.dp))
        }
    }
}

/** The dial turns against the phone so north stays north; the Kaaba marker sits at the Qibla bearing on it. */
@Composable
private fun Dial(heading: Float, bearing: Float, accent: Color, p: Pal, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val white = Color.White
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2
        drawCircle(Color(p.card), r, c)
        drawCircle(Color(p.pri).copy(alpha = 0.12f), r * 0.74f, c, style = Stroke(1.5.dp.toPx()))
        rotate(-heading, c) {
            for (i in 0 until 36) {
                val major = i % 9 == 0
                val len = if (i % 3 == 0) r * 0.18f else r * 0.1f
                rotate(i * 10f, c) {
                    drawLine(
                        Color(p.on).copy(alpha = if (major) 0.55f else 0.22f),
                        Offset(c.x, c.y - r + 6.dp.toPx()), Offset(c.x, c.y - r + 6.dp.toPx() + len),
                        (if (major) 2.dp else 1.4.dp).toPx(), StrokeCap.Round,
                    )
                }
            }
            listOf("N" to 0f, "E" to 90f, "S" to 180f, "W" to 270f).forEach { (t, a) ->
                rotate(a, c) {
                    val style = TextStyle(color = if (t == "N") Color(p.on) else Color(p.mut), fontSize = (if (t == "N") 17 else 14).sp, fontWeight = FontWeight.W700)
                    val m = measurer.measure(t, style)
                    drawText(m, topLeft = Offset(c.x - m.size.width / 2f, c.y - r * 0.8f))
                }
            }
            rotate(bearing, c) {
                drawLine(accent, Offset(c.x, c.y), Offset(c.x, c.y - r * 0.62f), 3.dp.toPx(), StrokeCap.Round,
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 9.dp.toPx())))
                val k = Offset(c.x, c.y - r * 0.74f); val h = 14.dp.toPx()
                drawRoundRect(accent, Offset(k.x - h, k.y - h), Size(h * 2, h * 2), CornerRadius(6.dp.toPx()))
                drawRoundRect(Color(p.bg), Offset(k.x - h * 0.57f, k.y - h * 0.57f), Size(h * 1.14f, h * 1.14f), CornerRadius(2.dp.toPx()))
                drawRect(accent, Offset(k.x - h * 0.57f, k.y - h * 0.28f), Size(h * 1.14f, 2.5.dp.toPx()))
            }
        }
        // fixed pointer: where the top of the phone points
        val t = Path().apply {
            moveTo(c.x, c.y - r + 2.dp.toPx()); lineTo(c.x + 8.dp.toPx(), c.y - r + 16.dp.toPx()); lineTo(c.x - 8.dp.toPx(), c.y - r + 16.dp.toPx()); close()
        }
        drawPath(t, white)
        drawCircle(accent, 6.dp.toPx(), c)
    }
}
