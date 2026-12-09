package com.ay.muslimyou

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * For testing the sky: set the time of day by hand, or let a whole day play in a few seconds.
 * Not saved; it is off every time the app starts.
 */
object SkyTest {
    var on by mutableStateOf(false)
    /** The sky clock (0 to 1440): sunrise 420, noon 720, sunset 1020. */
    var minute by mutableFloatStateOf(720f)
    var playing by mutableStateOf(false)
    var daySeconds by mutableIntStateOf(60)
    /** Moon age in days, or -1 for the real moon. */
    var moonAge by mutableFloatStateOf(-1f)

    val lengths = listOf(10, 20, 30, 60, 120, 300, 600)

    fun label(): String {
        val m = ((minute.toInt() % 1440) + 1440) % 1440
        return "%02d:%02d".format(m / 60, m % 60)
    }

    fun phase(): Phase = when {
        minute < 332f || minute >= 1108f -> Phase.Night
        minute < 420f -> Phase.Fajr
        minute < 922f -> Phase.Morning
        minute < 1020f -> Phase.Afternoon
        else -> Phase.Dusk
    }
}

/** The small control bar shown over Home while the sky test is on. */
@Composable
fun SkyTestBar(p: Phase, modifier: Modifier = Modifier) {
    val on = Color(p.on)
    val accent = Color(p.pri)
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(24.dp))
            .background(Color(p.card).copy(alpha = 0.95f)).padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(accent).clickable { SkyTest.playing = !SkyTest.playing },
                contentAlignment = Alignment.Center,
            ) { Txt(if (SkyTest.playing) "II" else "Play", if (SkyTest.playing) 15 else 11, 800, Color(p.onPri)) }
            Slider(
                value = SkyTest.minute,
                onValueChange = { SkyTest.minute = it },
                valueRange = 0f..1439f,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(
                    thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = accent.copy(alpha = 0.25f),
                ),
            )
            Txt(SkyTest.label(), 15, 700, on)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Dawn" to 332f, "Sunrise" to 420f, "Noon" to 720f, "Sunset" to 1010f, "Night" to 1230f).forEach { (name, at) ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.18f))
                        .clickable { SkyTest.minute = at }.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) { Txt(name, 12, 600, on) }
            }
        }
        SkyDebug.error?.let { Txt(it, 11, 400, on) }
        Stepper(
            "A day lasts", "${SkyTest.daySeconds} s", on, accent,
            { SkyTest.daySeconds = SkyTest.lengths.getOrElse(SkyTest.lengths.indexOf(SkyTest.daySeconds) - 1) { SkyTest.lengths.first() } },
            { SkyTest.daySeconds = SkyTest.lengths.getOrElse(SkyTest.lengths.indexOf(SkyTest.daySeconds) + 1) { SkyTest.lengths.last() } },
        )
        Stepper(
            "Moon", if (SkyTest.moonAge < 0f) "Real" else "${SkyTest.moonAge.toInt()} d", on, accent,
            { SkyTest.moonAge = if (SkyTest.moonAge < 0f) 29f else if (SkyTest.moonAge <= 0f) -1f else SkyTest.moonAge - 1f },
            { SkyTest.moonAge = if (SkyTest.moonAge < 0f) 0f else if (SkyTest.moonAge >= 29f) -1f else SkyTest.moonAge + 1f },
        )
    }
}
