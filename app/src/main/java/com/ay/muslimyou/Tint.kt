package com.ay.muslimyou

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Colours that mean one thing wherever they appear and do not follow the sky: the bookmark, an error, makruh time, a half-on state, and the
 * app's own purple for notifications (the colour of the app icon, ic_launcher_foreground). Each is written here once.
 */
object Tint {
    /** The saved bookmark, in every list and reader. */
    val bookmark = Color(0xFFFF9800)
    /** A switch or circle that is partly on. */
    val partial = Color(0xFFFFB74D)
    /** Makruh time: the red chip and the red tile. */
    val makruh = Color(0xFF9C2F1F)
    /** An error or a warning, for a light page or a dark one. */
    fun error(light: Boolean) = if (light) Color(0xFFB3261E) else Color(0xFFFF8A80)
    /** Text and icons that sit on [error]. */
    fun onError(light: Boolean) = if (light) Color.White else Color(0xFF410002)
    /** The accent of a notification: the app icon's purple. */
    val appPurple = 0xFF7859CC.toInt()
}

/** Brief You's hero look: the soft container tone with a diagonal gradient (toward the page at night, toward the primary by day). */
fun Pal.heroBrush(): androidx.compose.ui.graphics.Brush {
    val c = heroColor()
    val night = Color(bg).luminance() < 0.5f
    val end = if (night) androidx.compose.ui.graphics.lerp(c, Color(bg), 0.35f) else androidx.compose.ui.graphics.lerp(c, Color(pri), 0.22f)
    return androidx.compose.ui.graphics.Brush.linearGradient(listOf(c, end), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset(1400f, 1400f))
}

/** The hero card's and the nav pill's container tone, and the colour of what is written on it. */
fun Pal.heroColor(): Color = Color(cont)
fun Pal.heroOn(): Color = Color(onCont)
