package com.ay.muslimyou

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The real moon's age in days (0 is new moon). */
private fun realMoonAge(): Float {
    val days = (System.currentTimeMillis() - 947182440000L) / 86400000.0
    return (((days % 29.530588853) + 29.530588853) % 29.530588853).toFloat()
}

// The last picture drawn. The Namaz page is left behind (and dropped) when you are three pages away on the Dua tab, so a new Sky on the way
// back starts from this instead of from nothing, which showed as an empty sky for a moment.
private var lastImage: ImageBitmap? = null
private var lastTop: Color? = null

// One renderer for the whole app: a new one on every return to the Namaz page allocated about 28 MB on the main thread and restarted the clouds and mist from their first positions, which showed as a jump.
private var shared: SkyRenderer? = null

/**
 * The sky for a moment of the day. [minute] is the sky clock (sunrise 420, sunset 1020), stretched to the real prayer times.
 * The scene is anchored to the bottom, and any extra height (the status bar) is just more sky.
 */
@Composable
fun Sky(minute: Float, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val inset = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    val context = LocalContext.current.applicationContext
    val renderer = remember { shared ?: SkyRenderer(context).also { shared = it } }
    val minuteNow by rememberUpdatedState(minute)
    val frames = remember { mutableMapOf<android.graphics.Bitmap, ImageBitmap>() }
    var image by remember { mutableStateOf(lastImage) }
    var top by remember { mutableStateOf(lastTop ?: Color(0xFF0B1030)) }

    // About 24 pictures a second, drawn off the main thread; stops by itself while the app is not on screen.
    val active = LocalPageActive.current
    val mode = Prefs.int("settings", "sky", 0) // 0 full, 1 battery saver (about 9 a second), 2 still (a new picture when the minute changes)
    LaunchedEffect(renderer, active, mode) {
        if (!active) return@LaunchedEffect
        var last = 0L
        var lastMinute = -1
        while (true) {
            if (mode == 2) {
                val m = minuteNow.toInt()
                if (m == lastMinute && image != null) { kotlinx.coroutines.delay(1000); continue }
                lastMinute = m
            }
            val now = withFrameNanos { it }
            if (mode != 2 && now - last < (if (mode == 1) 110_000_000L else 38_000_000L)) continue
            last = now
            val age = if (SkyTest.moonAge >= 0f) SkyTest.moonAge else realMoonAge()
            val bm = withContext(Dispatchers.Default) { synchronized(renderer) { renderer.render(minuteNow, System.nanoTime() / 1e9, age) } }
            image = frames.getOrPut(bm) { bm.asImageBitmap() }
            top = Color(renderer.topColor)
            lastImage = image; lastTop = top
        }
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val sceneHeight = maxWidth * 430f / 412f
        Box(Modifier.fillMaxWidth().height(sceneHeight + inset)) {
            Canvas(Modifier.fillMaxSize()) {
                val img = image ?: return@Canvas
                val w = size.width.toInt()
                val sceneH = (size.width * SkyRenderer.H / SkyRenderer.W).toInt()
                val extra = (size.height.toInt() - sceneH).coerceAtLeast(0)
                if (extra > 0) {
                    // more sky above the picture: the colour of its top edge
                    drawRect(top, Offset(0f, 0f), Size(size.width, extra + 2f))
                }
                drawImage(
                    img, srcOffset = IntOffset(0, 0), srcSize = IntSize(SkyRenderer.W, SkyRenderer.H),
                    dstOffset = IntOffset(0, extra), dstSize = IntSize(w, sceneH),
                )
                if (extra > 0) {
                    // melt the picture's top edge into the status-bar colour so no step shows between them
                    val fade = sceneH * 0.12f
                    drawRect(
                        Brush.verticalGradient(listOf(top, top.copy(alpha = 0f)), startY = extra.toFloat(), endY = extra + fade),
                        Offset(0f, extra.toFloat()), Size(size.width, fade),
                    )
                }
            }
            content()
        }
    }
}
