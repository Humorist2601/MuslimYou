package com.ay.muslimyou

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Small line icons on a 24 by 24 grid: the sun at each part of the prayer day. */
private val paths: Map<Prayer, String> = mapOf(
    Prayer.Fajr to "M3 18h18M6 18a6 6 0 0 1 12 0M12 5v4M9.5 7.5L12 5l2.5 2.5",
    Prayer.Dhuhr to "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2",
    Prayer.Asr to "M5 13a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M9 4v2M2 13h2M4 8l1.5 1.5M14 8l-1.5 1.5M14 20h8M16 16h6",
    Prayer.Maghrib to "M3 18h18M6 18a6 6 0 0 1 12 0M12 4v4M9.5 5.5L12 8l2.5-2.5",
    Prayer.Isha to "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5zM17 3v3M15.5 4.5h3",
)

@Composable
fun PrayerIcon(prayer: Prayer, color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) =
    LineIcon(paths.getValue(prayer), color, size, modifier)

/** The sun on the horizon, for sunrise. */
@Composable
fun SunriseIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) =
    LineIcon("M3 18h18M6 18a6 6 0 0 1 12 0M12 7V4M5 11l-2-1M19 11l2-1M7.5 8.5L6 7M16.5 8.5L18 7", color, size, modifier)

/** Moon and star, for Sehri. */
@Composable
fun SehriIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) = PrayerIcon(Prayer.Isha, color, size, modifier)

/** The sun going down, for Iftar. */
@Composable
fun IftarIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) = PrayerIcon(Prayer.Maghrib, color, size, modifier)

/** A mosque, for Jumu'ah. */
@Composable
fun MosqueIcon(color: Color, size: Dp = 18.dp, modifier: Modifier = Modifier) =
    LineIcon("M5 20V13a7 7 0 0 1 14 0v7M3 20h18M12 3v3M10 12v8M14 12v8", color, size, modifier)

@Composable
private fun LineIcon(data: String, color: Color, size: Dp, modifier: Modifier) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, color, style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** The Qibla button: a compass. */
@Composable
fun QiblaIcon(color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) =
    LineIcon("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0M15.5 8.5l-2 5-5 2 2-5z", color, size, modifier)
