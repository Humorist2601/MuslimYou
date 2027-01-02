package com.ay.muslimyou

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/**
 * One page of a reminder card. [surah] is the index in QuranData.surahs of a surah the reminder can open; [action] is anything else it can do
 * (the adhkar reminder opens the Dua page). A reminder with either has an Open button, and the whole page can be tapped too.
 */
internal class Reminder(val title: String, val note: String, val surah: Int? = null, val open: String = "", val action: (() -> Unit)? = null)

private fun Reminder.opener(): (() -> Unit)? {
    if (action != null) return action
    val s = surah?.let { QuranData.surahs.getOrNull(it) } ?: return null
    return { QuranOpen.pendingAyah = s.start; QuranOpen.pending = s.page }
}

// The wording is plain and the practices are the commonly taught Friday sunnahs; unchecked by a scholar, see HANDOVER.md.
private val reminders = listOf(
    Reminder("Read Surah al-Kahf today", "A Friday habit many keep. Read it any time on Friday.", 17, "Open"),
    Reminder("Get ready for Jumu'ah", "Take ghusl, wear fragrance and go early. The earlier you arrive, the greater the reward."),
    Reminder("Send salawat on the Prophet", "Often on Friday."),
    Reminder("The hour of acceptance", "A dua is answered in one hour of Friday. Many look for it after Asr."),
)

/** The first page of the Friday card, which the Friday notification sends. */
internal fun fridayFirst() = reminders[0]

/** On Fridays, a card under the prayer times that shows one reminder at a time; swipe for the next. */
@Composable
fun FridayCard(p: Pal, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp), pattern: Boolean = true) = ReminderCard(p, "Friday reminder", reminders, shape, pattern)

/** One page of a card. [live] is false for the invisible copies that only measure the height. */
@Composable
private fun ReminderPage(r: Reminder, accent: Color, live: Boolean, modifier: Modifier) {
    val go = r.opener()
    Row(
        // the whole reminder opens what it points to, not only the small Open button
        modifier.fillMaxWidth().then(if (live && go != null) Modifier.clickable { go() } else Modifier).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Txt(r.title, 20, 700, accent)
            Txt(r.note, 14, 400, accent)
        }
        if (go != null) {
            Box(
                Modifier.padding(start = 10.dp, top = 2.dp).clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.22f))
                    .then(if (live) Modifier.pressClick(0.95f) { go() } else Modifier).padding(horizontal = 14.dp, vertical = 8.dp),
            ) { Txt(r.open, 14, 700, accent) }
        }
    }
}

/** The card itself: a label, then one reminder at a time to swipe through. Every page is as tall as the tallest, so nothing jumps. */
@Composable
internal fun ReminderCard(p: Pal, label: String, reminders: List<Reminder>, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp), pattern: Boolean = true, plain: Boolean = false) {
    // [plain] is the hadith card's look: the card colour, with the label and marks in the accent
    val bg = Color(if (plain) p.card else p.rem)
    val accent = Color(if (plain) p.pri else p.onRem)
    val text = if (plain) Color(p.on) else accent
    val state = rememberPagerState { reminders.size }
    Box(Modifier.fillMaxWidth().clip(shape).background(bg)) {
        // in a joined group only the first card has the turning pattern, so the group has one design at its top right
        if (pattern) SlowPattern(false, accent.copy(alpha = 0.22f), Modifier.matchParentSize(), top = true)
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            CapLabel(label, accent, Modifier.padding(horizontal = 20.dp))
            Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                // invisible copies of every page, stacked, make the box as tall as the tallest page; the pager fills that
                reminders.forEach { r -> ReminderPage(r, text, false, Modifier.heightIn(min = 70.dp).graphicsLayer { alpha = 0f }.clearAndSetSemantics { }) }
                HorizontalPager(state, Modifier.matchParentSize()) { i -> ReminderPage(reminders[i], text, true, Modifier.fillMaxSize()) }
            }
            Row(Modifier.padding(start = 20.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (reminders.size > 1) repeat(reminders.size) { i ->
                    val on = state.currentPage == i
                    val c by animateColorAsState(if (on) accent else accent.copy(alpha = 0.35f), label = "dot")
                    Box(Modifier.height(6.dp).width(if (on) 18.dp else 6.dp).clip(RoundedCornerShape(50)).background(c))
                }
            }
        }
    }
}
