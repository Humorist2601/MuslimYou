package com.ay.muslimyou

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi

/**
 * Temporary: sample vibrations to choose the prayer-time one from (Settings, App settings, Try vibrations).
 * Remove this file, its page and the VIBRATE permission once one is chosen.
 */
class VibeSample(val name: String, val feel: String, val primitives: IntArray = IntArray(0), val make: () -> VibrationEffect)

/** One haptic primitive: which, how strong (0 to 1), and the pause before it in ms. */
private class Hit1(val id: Int, val scale: Float, val pause: Int = 0)

/** A sample built from the phone's own haptic primitives; [playVibe] checks the phone has them. */
@RequiresApi(31)
private fun comp(name: String, feel: String, vararg parts: Hit1) = VibeSample(name, feel, parts.map { it.id }.toIntArray()) {
    val c = VibrationEffect.startComposition()
    for (h in parts) c.addPrimitive(h.id, h.scale, h.pause)
    c.compose()
}

/**
 * A smooth curve: each point is a strength (0 to 1) and the ms taken to reach it, starting from rest. Drawn as short steps of
 * changing strength (the Android 16 envelope effects did not play on the phone).
 */
private fun curve(name: String, feel: String, vararg points: Pair<Float, Int>) = VibeSample(name, feel) {
    val times = ArrayList<Long>()
    val levels = ArrayList<Int>()
    var from = 0f
    for ((to, ms) in points) {
        val steps = (ms / 20).coerceAtLeast(1)
        for (i in 1..steps) {
            val x = i / steps.toFloat()
            val eased = x * x * (3 - 2 * x)
            times += (ms / steps).toLong()
            levels += ((from + (to - from) * eased) * 255).toInt().coerceIn(0, 255)
        }
        from = to
    }
    VibrationEffect.createWaveform(times.toLongArray(), levels.toIntArray(), -1)
}

@RequiresApi(33)
fun vibeSamples(): List<VibeSample> {
    val rise = VibrationEffect.Composition.PRIMITIVE_SLOW_RISE
    val quick = VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
    val fall = VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
    val thud = VibrationEffect.Composition.PRIMITIVE_THUD
    val spin = VibrationEffect.Composition.PRIMITIVE_SPIN
    val click = VibrationEffect.Composition.PRIMITIVE_CLICK
    val tick = VibrationEffect.Composition.PRIMITIVE_TICK
    val low = VibrationEffect.Composition.PRIMITIVE_LOW_TICK
    return listOf(
        comp("Swell", "One slow rise, quick fade", Hit1(rise, 1f), Hit1(fall, 0.8f)),
        curve("Two swells", "Short, then longer", 1f to 250, 0f to 130, 0f to 220, 1f to 450, 1f to 200, 0f to 220),
        comp("Spring", "Soft thud and two rebounds", Hit1(thud, 1f), Hit1(thud, 0.6f, 90), Hit1(thud, 0.3f, 70)),
        comp("Rise and land", "Climbs, ends on a click", Hit1(rise, 0.9f), Hit1(click, 1f, 60)),
        comp("Heartbeat", "Two rounded beats", Hit1(low, 0.8f), Hit1(thud, 1f, 60), Hit1(low, 0.8f, 450), Hit1(thud, 1f, 60)),
        curve("Bloom", "Grows gently, then melts away", 0.3f to 250, 1f to 350, 1f to 100, 0f to 600),
        curve("Wave", "Two smooth waves", 1f to 300, 0.15f to 300, 1f to 350, 0f to 500),
        comp("Glide", "A rolling spin", Hit1(spin, 0.6f), Hit1(spin, 1f, 40), Hit1(fall, 0.7f)),
        comp("Settle", "Three thuds, each softer", Hit1(thud, 1f), Hit1(thud, 0.65f, 200), Hit1(thud, 0.35f, 200)),
        curve("Breath", "Very slow in and out", 0.8f to 700, 0.8f to 100, 0f to 800),
        curve("Tide", "Three waves, each higher", 0.4f to 220, 0.05f to 200, 0.7f to 250, 0.05f to 200, 1f to 350, 0f to 450),
        comp("Lift", "Two quick rises, one slow", Hit1(quick, 0.5f), Hit1(quick, 0.75f, 120), Hit1(rise, 1f, 120), Hit1(fall, 0.7f)),
        curve("Bell", "A strike that rings out", 1f to 40, 0.6f to 160, 0.3f to 340, 0f to 600),
        curve("Two bells", "Two soft strikes ringing", 0.8f to 40, 0f to 340, 0f to 140, 1f to 40, 0.4f to 300, 0f to 500),
        comp("Ripple", "Ticks fading outward", Hit1(click, 1f), Hit1(tick, 0.8f, 80), Hit1(tick, 0.55f, 100), Hit1(low, 0.6f, 120), Hit1(low, 0.3f, 140)),
        comp("Gather", "Ticks drawing into a thud", Hit1(low, 0.3f), Hit1(low, 0.5f, 120), Hit1(tick, 0.6f, 90), Hit1(tick, 0.85f, 60), Hit1(thud, 1f, 60)),
        curve("Purr", "Low and soft, then a lift", 0.45f to 150, 0.45f to 500, 1f to 300, 0f to 250),
        curve("Surge", "Quick up, long way down", 1f to 160, 0.5f to 250, 0.65f to 180, 0f to 650),
        comp("Spin and settle", "A spin, then a thud", Hit1(spin, 0.9f), Hit1(thud, 0.8f, 180), Hit1(low, 0.6f, 120)),
        VibeSample("The one you liked", "Three swells, as now") {
            VibrationEffect.createWaveform(longArrayOf(120, 130, 250, 300, 120, 130, 250, 300, 150, 200, 600), intArrayOf(90, 170, 255, 0, 90, 170, 255, 0, 90, 170, 255), -1)
        },
        curve("Tide and land, smooth", "Three waves, each higher, then a tap", 0.4f to 220, 0.05f to 200, 0.7f to 250, 0.05f to 200, 1f to 420, 0f to 40, 0f to 60, 1f to 20, 1f to 20, 0f to 20),
        comp("Tide and land, crisp", "Three rises, each stronger, then a click", Hit1(rise, 0.4f), Hit1(rise, 0.7f, 150), Hit1(rise, 1f, 150), Hit1(click, 1f, 60)),
    )
}

/** Plays one sample at the phone's notification strength. */
@RequiresApi(33)
fun playVibe(c: Context, sample: VibeSample) {
    val v = c.getSystemService(Vibrator::class.java) ?: return
    v.cancel()
    if (sample.primitives.isNotEmpty() && !v.areAllPrimitivesSupported(*sample.primitives)) {
        android.widget.Toast.makeText(c, "This phone cannot play this one", android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    v.vibrate(sample.make(), VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
}

val canTryVibes: Boolean get() = Build.VERSION.SDK_INT >= 33
