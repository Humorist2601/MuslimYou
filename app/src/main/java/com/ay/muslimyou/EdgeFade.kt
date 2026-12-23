package com.ay.muslimyou

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val FadePositions = floatArrayOf(0f, 0.15f, 0.3f, 0.45f, 0.6f, 0.75f, 0.88f, 1f)
private val FadeAlphas = floatArrayOf(0f, 0.04f, 0.15f, 0.35f, 0.6f, 0.82f, 0.95f, 1f)

/**
 * The fade of a page into the screen's edges, from Brief You (EdgeFade.kt): an S curve from clear to solid, so there is no visible
 * edge. [solidAtBottom]: the bottom fade (solid at the screen's bottom); otherwise the top one (solid at the screen's top).
 */
fun edgeFadeBrush(color: Color, solidAtBottom: Boolean, height: Float = Float.POSITIVE_INFINITY): Brush {
    val n = FadePositions.size
    val stops = Array(n) { i ->
        if (solidAtBottom) FadePositions[i] to color.copy(alpha = FadeAlphas[i])
        else (1f - FadePositions[n - 1 - i]) to color.copy(alpha = FadeAlphas[n - 1 - i])
    }
    return Brush.verticalGradient(colorStops = stops, startY = 0f, endY = height)
}
