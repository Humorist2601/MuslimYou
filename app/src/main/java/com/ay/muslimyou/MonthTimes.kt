package com.ay.muslimyou

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter

private val COLUMNS = listOf("Date", "Fajr", "Rise", "Dhuhr", "Asr", "Magh", "Isha")

/** Every day's times for the Hijri month shown in the calendar, inside the calendar's own card, with a button to share it as a picture. */
@Composable
internal fun MonthTimes(p: Pal, s: Settings, ym: Pair<Int, Int>, maxHeight: Dp, onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut); val pri = Color(p.pri)
    val h12 = Prefs.bool("settings", "h12", false)
    val (y, m) = ym
    val days = remember(s, ym, h12) {
        val clock = DateTimeFormatter.ofPattern(if (h12) "h:mm" else "HH:mm")
        val date = DateTimeFormatter.ofPattern("EEE d MMM")
        val zone = ZoneId.systemDefault()
        (1..HijrahDate.of(y, m, 1).lengthOfMonth()).map { day ->
            val civil = LocalDate.from(HijrahDate.of(y, m, day)).minusDays(s.hijriShift.toLong())
            val t = Schedule.dayFor(s, civil, zone)
            civil to (listOf(civil.format(date)) + listOf(t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha).map { it.format(clock) })
        }
    }
    val title = "${hijriMonths[m - 1]} $y"
    val today = LocalDate.now()
    Column(Modifier.fillMaxWidth().heightIn(max = maxHeight).padding(horizontal = 12.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.08f)).semantics { contentDescription = "Back to the calendar" }.pressClick(0.9f, onClick = onBack), contentAlignment = Alignment.Center) { androidx.compose.foundation.Canvas(Modifier.size(16.dp)) { drawChevronLeft(pri) } }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Txt(title, 20, 700, on)
                Txt("Prayer times · ${s.placeName}", 12, 400, mut)
            }
            Box(Modifier.size(44.dp))
        }
        TimesRow(COLUMNS, pri, Modifier.padding(top = 10.dp))
        val list = rememberLazyListState(days.indexOfFirst { it.first == today }.minus(3).coerceAtLeast(0))
        LazyColumn(Modifier.weight(1f, fill = false), state = list) {
            items(days.size) { i ->
                val (civil, row) = days[i]
                val now = civil == today
                TimesRow(row, if (now) p.heroOn() else on, Modifier.clip(RoundedCornerShape(16.dp)).background(if (now) p.heroColor() else Color.Transparent))
            }
        }
        Txt(
            "Share as picture", 14, 700, on,
            Modifier.padding(top = 10.dp).fillMaxWidth().clip(CircleShape).background(on.copy(alpha = 0.08f))
                .pressClick { ShareCard.shareTable(context, title, "Prayer times · ${s.placeName}", COLUMNS, days.map { it.second }) }
                .padding(vertical = 12.dp),
            TextAlign.Center,
        )
    }
}

@Composable
private fun TimesRow(cells: List<String>, color: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        cells.forEachIndexed { i, c -> Txt(c, 12, if (i == 0) 700 else 500, color, Modifier.weight(if (i == 0) 1.7f else 1f), TextAlign.Center) }
    }
}
