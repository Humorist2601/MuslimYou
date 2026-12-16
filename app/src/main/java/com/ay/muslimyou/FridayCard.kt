package com.ay.muslimyou

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** [surah] is the index in QuranData.surahs of a surah the reminder can open (null for the others). */
internal class Reminder(val title: String, val note: String, val surah: Int? = null, val open: String = "")

// The wording is plain and the practices are the commonly taught Friday sunnahs; unchecked by a scholar, see HANDOVER.md.
private val reminders = listOf(
    Reminder("Read Surah al-Kahf today", "A Friday habit many keep. Read it any time on Friday.", 17, "Open"),
    Reminder("Take ghusl and wear fragrance", "Before leaving for Jumu'ah."),
    Reminder("Go early to Jumu'ah", "The earlier you arrive, the greater the reward."),
    Reminder("Send salawat on the Prophet", "Often on Friday."),
)

/** On Fridays, a card under the prayer times that shows one reminder at a time; swipe for the next. */
@Composable
fun FridayCard(p: Pal) = ReminderCard(p, "Friday reminder", reminders)

/** The card itself: a label, then one reminder at a time to swipe through. A reminder with a surah has an Open button. */
@Composable
internal fun ReminderCard(p: Pal, label: String, reminders: List<Reminder>) {
    val light = Color(p.card).luminance() > 0.5f
    val bg = Color(0xFF7FE0A8).copy(alpha = if (light) 0.34f else 0.16f).compositeOver(Color(p.card))
    val accent = if (light) Color(0xFF1B7A48) else Color(0xFF7FE0A8)
    val state = rememberPagerState { reminders.size }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(bg)) {
        SlowPattern(false, accent.copy(alpha = 0.22f), Modifier.matchParentSize(), top = true)
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Txt(label, 12, 500, accent, Modifier.padding(horizontal = 20.dp))
            HorizontalPager(state, Modifier.fillMaxWidth().padding(top = 4.dp)) { i ->
                val r = reminders[i]
                val page = r.surah?.let { QuranData.surahs.getOrNull(it)?.page }
                // the whole reminder opens its surah, not only the small Open button
                Row(
                    Modifier.fillMaxWidth().then(if (page != null) Modifier.clickable { QuranOpen.pendingAyah = r.surah?.let { QuranData.surahs[it].start }; QuranOpen.pending = page } else Modifier)
                        .padding(horizontal = 20.dp).height(70.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Txt(r.title, 19, 700, Color(p.on))
                        Txt(r.note, 13, 400, Color(p.mut))
                    }
                    if (page != null) {
                        Box(
                            Modifier.padding(start = 10.dp, top = 2.dp).clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.22f))
                                .clickable { QuranOpen.pendingAyah = r.surah?.let { QuranData.surahs[it].start }; QuranOpen.pending = page }.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) { Txt(r.open, 13, 700, accent) }
                    }
                }
            }
            Row(Modifier.padding(start = 20.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(reminders.size) { i ->
                    val on = state.currentPage == i
                    val c by animateColorAsState(if (on) accent else accent.copy(alpha = 0.35f), label = "dot")
                    Box(Modifier.height(6.dp).width(if (on) 18.dp else 6.dp).clip(RoundedCornerShape(50)).background(c))
                }
            }
        }
    }
}
