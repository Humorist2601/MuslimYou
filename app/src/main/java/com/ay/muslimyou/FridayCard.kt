package com.ay.muslimyou

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private val items = listOf(
    "ghusl" to ("Ghusl and fragrance" to "Before leaving for the mosque"),
    "kahf" to ("Read Surah al-Kahf" to "Any time on Friday"),
    "early" to ("Go early to Jumu'ah" to "The earlier, the greater the reward"),
    "salawat" to ("Send salawat on the Prophet" to "Often on Friday"),
)

/** On Fridays, a separate card under the prayer times with a few things to remember. Ticks are kept on the phone and start over each Friday. */
@Composable
fun FridayCard(p: Pal, date: LocalDate) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("friday", Context.MODE_PRIVATE) }
    var done by remember(date) {
        mutableStateOf(if (prefs.getString("date", null) == date.toString()) prefs.getStringSet("done", emptySet()).orEmpty().toSet() else emptySet())
    }
    val bg = Color(0xFF7FE0A8).copy(alpha = if (Color(p.card).luminance() > 0.5f) 0.34f else 0.16f).compositeOver(Color(p.card))
    val accent = if (Color(p.card).luminance() > 0.5f) Color(0xFF1B7A48) else Color(0xFF7FE0A8)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(bg).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("Friday", 15, 700, Color(p.on), Modifier.weight(1f))
            Txt("Tap to tick, starts over next Friday", 11, 400, Color(p.mut))
        }
        items.forEach { (id, text) ->
            val on = id in done
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(p.on).copy(alpha = 0.07f))
                    .clickable {
                        done = if (on) done - id else done + id
                        prefs.edit().putString("date", date.toString()).putStringSet("done", done).apply()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).then(if (on) Modifier.background(accent) else Modifier.border(2.dp, accent, CircleShape)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (on) Canvas(Modifier.size(12.dp)) {
                        val w = size.width; val c = Color(0xFF06301A)
                        drawLine(c, Offset(w * .12f, w * .54f), Offset(w * .4f, w * .8f), 2.2f * density, StrokeCap.Round)
                        drawLine(c, Offset(w * .4f, w * .8f), Offset(w * .88f, w * .22f), 2.2f * density, StrokeCap.Round)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Txt(text.first, 14, 600, Color(p.on))
                    Txt(text.second, 12, 400, Color(p.mut))
                }
            }
        }
    }
}
