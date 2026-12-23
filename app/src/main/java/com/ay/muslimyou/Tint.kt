package com.ay.muslimyou

import androidx.compose.ui.graphics.Color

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

/** What can be tapped or is selected: Material's primary, and what is written on it. */
fun Pal.heroColor(): Color = Color(pri)
fun Pal.heroOn(): Color = Color(onPri)
