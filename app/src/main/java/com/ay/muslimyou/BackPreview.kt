package com.ay.muslimyou

import android.graphics.Path
import android.view.animation.PathInterpolator
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

/*
 * The shapes of the predictive back gesture, taken from Brief You's BackPreview.kt, which follows stock Android's own back animation
 * between screens (AOSP's cross-activity animation). The screen you leave shrinks to 90%, slides to the right when you swipe from the
 * left edge, follows the finger up and down, and has rounded corners; the screen behind sits 96 dp to the left, shrinks along with it,
 * is dimmed a little and then grows back to full size when you let go, while the screen you leave slides 96 dp further and fades out.
 */

/** The system's back gesture curve (Material: don't use linear progress). */
val BackGestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

/** Android's emphasized curve, the exact path the system uses after you let go. */
val BackEmphasizedEasing: Easing =
    PathInterpolator(
        Path().apply {
            moveTo(0f, 0f)
            cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
            cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
        },
    ).let { interpolator -> Easing { interpolator.getInterpolation(it) } }

fun backDecelerate(x: Float): Float = 1f - (1f - x) * (1f - x)

const val BACK_MAX_SCALE_LOSS = 0.1f
const val BACK_COMMIT_MS = 450
const val BACK_CANCEL_MS = 300
const val BACK_LEAVING_FADE = 0.2f
const val BACK_SCRIM_DARK = 0.35f
const val BACK_SCRIM_LIGHT = 0.12f

/** Where a screen is during the gesture: its scale about its centre, its offsets in px, and its opacity. */
class BackPlace(val scale: Float, val x: Float, val y: Float, val alpha: Float = 1f)

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** The phases of one back gesture. */
const val BACK_IDLE = 0
const val BACK_DRAG = 1
const val BACK_COMMIT = 2
const val BACK_CANCEL = 3

/**
 * Where the two screens are before you let go, for a gesture at [raw] progress (BackPreview.kt in Brief You, preCommit): the progress goes
 * through the system's curve; the screen you leave shrinks to 90% and, from the left edge, slides until 8 dp from the edge; both follow the
 * finger up and down (at most half a screen of travel, slowing, never closer than 8 dp to the edge). The screen behind sits 96 dp left.
 */
fun backPre(raw: Float, behind: Boolean, w: Float, h: Float, margin: Float, offset: Float, rawDy: Float, fromRight: Boolean): BackPlace {
    val p = BackGestureEasing.transform(raw.coerceIn(0f, 1f))
    val scale = lerp(1f, 1f - BACK_MAX_SCALE_LOSS, p)
    val ratio = minOf(h / 2f, kotlin.math.abs(rawDy)) / (h / 2f)
    val room = maxOf(0f, (h - h * scale) / 2f - margin)
    val y = room * backDecelerate(ratio) * (if (rawDy < 0f) -1f else 1f)
    return if (behind) BackPlace(scale, -offset, y)
    else BackPlace(scale, (if (fromRight) 0f else (w * BACK_MAX_SCALE_LOSS / 2f - margin)) * p, y)
}

/**
 * Where a screen is right now. [raw] is the gesture's raw progress (animated back to 0 when cancelled), [releasedAt] the raw progress
 * when you let go, [settle] the linear 0..1 of the 450 ms after you let go and it goes back. The screen you leave goes back to full size
 * while its left edge moves a further 96 dp right, fading out within the first fifth of the time; the screen behind grows back to full size.
 */
fun backPlace(
    phase: Int, behind: Boolean, raw: Float, releasedAt: Float, settle: Float, dy: Float, fromRight: Boolean,
    w: Float, h: Float, margin: Float, offset: Float,
): BackPlace = when (phase) {
    BACK_DRAG -> backPre(raw, behind, w, h, margin, offset, dy, fromRight)
    BACK_CANCEL -> {
        val follow = if (releasedAt > 0f) (raw / releasedAt).coerceIn(0f, 1f) else 0f
        backPre(raw, behind, w, h, margin, offset, dy * follow, fromRight)
    }
    BACK_COMMIT -> {
        val t = BackEmphasizedEasing.transform(settle)
        val from = backPre(releasedAt, behind, w, h, margin, offset, dy, fromRight)
        if (behind) BackPlace(lerp(from.scale, 1f, t), lerp(from.x, 0f, t), lerp(from.y, 0f, t))
        else {
            val left = w * (1f - from.scale) / 2f + from.x
            BackPlace(lerp(from.scale, 1f, t), lerp(from.x, left + offset, t), lerp(from.y, 0f, t), maxOf(1f - settle / BACK_LEAVING_FADE, 0f))
        }
    }
    else -> BackPlace(1f, 0f, 0f)
}

/** How strong the dim is: all of it until you let go, then it fades away with the rest. */
fun backDim(phase: Int, settle: Float, dark: Boolean): Float {
    val full = if (dark) BACK_SCRIM_DARK else BACK_SCRIM_LIGHT
    return when (phase) {
        BACK_DRAG, BACK_CANCEL -> full
        BACK_COMMIT -> full * (1f - BackEmphasizedEasing.transform(settle))
        else -> 0f
    }
}
