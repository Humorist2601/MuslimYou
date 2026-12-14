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
