package com.ay.muslimyou

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object StatusIcons {
    /** Whether the Namaz page has scrolled far enough for its plain header to cover the sky. */
    var homePastSky by mutableStateOf(false)
}

/** Dark status bar icons on any light page; light ones over the sky. An open reader sets its own (its page colour can differ). */
@Composable
fun StatusIcons(p: Pal, onSky: Boolean, readerOpen: Boolean) {
    val view = LocalView.current
    val dark = Color(p.bg).luminance() > 0.5f && !(onSky && !StatusIcons.homePastSky)
    SideEffect {
        if (!readerOpen) (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = dark }
    }
}
