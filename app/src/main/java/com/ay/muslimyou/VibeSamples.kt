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
class VibeSample(val name: String, val feel: String, val make: () -> VibrationEffect)

/** One haptic primitive: which, how strong (0 to 1), and the pause before it in ms. */
private class Hit1(val id: Int, val scale: Float, val pause: Int = 0)

@RequiresApi(31)
private fun comp(vararg parts: Hit1): VibrationEffect {
    val c = VibrationEffect.startComposition()
    for (h in parts) c.addPrimitive(h.id, h.scale, h.pause)
    return c.compose()
}

/** A smooth curve: each point is strength (0 to 1), sharpness (0 to 1) and the ms taken to reach it. It must end at strength 0. */
@RequiresApi(36)
private fun curve(vararg points: Triple<Float, Float, Long>): VibrationEffect {
    val b = VibrationEffect.BasicEnvelopeBuilder().setInitialSharpness(points.first().second)
    for ((strength, sharpness, ms) in points) b.addControlPoint(strength, sharpness, ms)
    return b.build()
}

private fun pt(strength: Float, sharpness: Float, ms: Long) = Triple(strength, sharpness, ms)

@RequiresApi(36)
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
        VibeSample("Swell", "One slow rise, quick fade") { comp(Hit1(rise, 1f), Hit1(fall, 0.8f)) },
        VibeSample("Two swells", "Short, then longer") { curve(pt(1f, 0.4f, 250), pt(0f, 0.3f, 130), pt(0f, 0.3f, 220), pt(1f, 0.5f, 450), pt(1f, 0.5f, 200), pt(0f, 0.2f, 220)) },
        VibeSample("Spring", "Soft thud and two rebounds") { comp(Hit1(thud, 1f), Hit1(thud, 0.6f, 90), Hit1(thud, 0.3f, 70)) },
        VibeSample("Rise and land", "Climbs, ends on a click") { comp(Hit1(rise, 0.9f), Hit1(click, 1f, 60)) },
        VibeSample("Heartbeat", "Two rounded beats") { comp(Hit1(low, 0.8f), Hit1(thud, 1f, 60), Hit1(low, 0.8f, 450), Hit1(thud, 1f, 60)) },
        VibeSample("Bloom", "Grows gently, then melts away") { curve(pt(0.3f, 0.2f, 250), pt(1f, 0.6f, 350), pt(1f, 0.6f, 100), pt(0f, 0.1f, 600)) },
        VibeSample("Wave", "Two smooth waves") { curve(pt(1f, 0.5f, 300), pt(0.15f, 0.2f, 300), pt(1f, 0.6f, 350), pt(0f, 0.1f, 500)) },
        VibeSample("Glide", "A rolling spin") { comp(Hit1(spin, 0.6f), Hit1(spin, 1f, 40), Hit1(fall, 0.7f)) },
        VibeSample("Settle", "Three thuds, each softer") { comp(Hit1(thud, 1f), Hit1(thud, 0.65f, 200), Hit1(thud, 0.35f, 200)) },
        VibeSample("Breath", "Very slow in and out") { curve(pt(0.8f, 0.2f, 700), pt(0.8f, 0.2f, 100), pt(0f, 0.1f, 800)) },
        VibeSample("Tide", "Three waves, each higher") { curve(pt(0.4f, 0.3f, 220), pt(0.05f, 0.2f, 200), pt(0.7f, 0.4f, 250), pt(0.05f, 0.2f, 200), pt(1f, 0.6f, 350), pt(0f, 0.1f, 450)) },
        VibeSample("Lift", "Two quick rises, one slow") { comp(Hit1(quick, 0.5f), Hit1(quick, 0.75f, 120), Hit1(rise, 1f, 120), Hit1(fall, 0.7f)) },
        VibeSample("Bell", "A strike that rings out") { curve(pt(1f, 0.9f, 25), pt(0.6f, 0.6f, 150), pt(0.3f, 0.3f, 350), pt(0f, 0.1f, 600)) },
        VibeSample("Two bells", "Two soft strikes ringing") { curve(pt(0.8f, 0.7f, 25), pt(0f, 0.2f, 350), pt(0f, 0.2f, 150), pt(1f, 0.8f, 25), pt(0.4f, 0.4f, 300), pt(0f, 0.1f, 500)) },
        VibeSample("Ripple", "Ticks fading outward") { comp(Hit1(click, 1f), Hit1(tick, 0.8f, 80), Hit1(tick, 0.55f, 100), Hit1(low, 0.6f, 120), Hit1(low, 0.3f, 140)) },
        VibeSample("Gather", "Ticks drawing into a thud") { comp(Hit1(low, 0.3f), Hit1(low, 0.5f, 120), Hit1(tick, 0.6f, 90), Hit1(tick, 0.85f, 60), Hit1(thud, 1f, 60)) },
        VibeSample("Purr", "Low and soft, then a lift") { curve(pt(0.5f, 0.05f, 150), pt(0.5f, 0.05f, 500), pt(1f, 0.5f, 300), pt(0f, 0.1f, 250)) },
        VibeSample("Morph", "Soft turns crisp and back") { curve(pt(0.9f, 0f, 300), pt(0.9f, 1f, 450), pt(0.9f, 0f, 450), pt(0f, 0f, 200)) },
        VibeSample("Spin and settle", "A spin, then a thud") { comp(Hit1(spin, 0.9f), Hit1(thud, 0.8f, 180), Hit1(low, 0.6f, 120)) },
        VibeSample("The one you liked", "Three swells, as now") {
            VibrationEffect.createWaveform(longArrayOf(120, 130, 250, 300, 120, 130, 250, 300, 150, 200, 600), intArrayOf(90, 170, 255, 0, 90, 170, 255, 0, 90, 170, 255), -1)
        },
    )
}

/** Plays one sample at the phone's notification strength. */
@RequiresApi(36)
fun playVibe(c: Context, sample: VibeSample) {
    val v = c.getSystemService(Vibrator::class.java) ?: return
    v.cancel()
    v.vibrate(sample.make(), VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
}

val canTryVibes: Boolean get() = Build.VERSION.SDK_INT >= 36
