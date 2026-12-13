package com.ay.muslimyou

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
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

private val reminders = listOf(
    "Read Surah al-Kahf today" to "A Friday habit many keep. Read it any time on Friday.",
    "Take ghusl and wear fragrance" to "Before leaving for Jumu'ah.",
    "Go early to Jumu'ah" to "The earlier you arrive, the greater the reward.",
    "Send salawat on the Prophet" to "Often on Friday.",
)

/** On Fridays, a card under the prayer times that shows one reminder at a time; swipe for the next. */
@Composable
fun FridayCard(p: Pal) {
    val light = Color(p.card).luminance() > 0.5f
    val bg = Color(0xFF7FE0A8).copy(alpha = if (light) 0.34f else 0.16f).compositeOver(Color(p.card))
    val accent = if (light) Color(0xFF1B7A48) else Color(0xFF7FE0A8)
    val state = rememberPagerState { reminders.size }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(bg)) {
        SlowPattern(false, accent.copy(alpha = 0.22f), Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Txt("Friday reminder", 12, 500, accent, Modifier.padding(horizontal = 20.dp))
            HorizontalPager(state, Modifier.fillMaxWidth().padding(top = 6.dp)) { i ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(78.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Txt(reminders[i].first, 19, 700, Color(p.on))
                    Txt(reminders[i].second, 13, 400, Color(p.mut))
                }
            }
            Row(Modifier.padding(start = 20.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(reminders.size) { i ->
                    val on = state.currentPage == i
                    val c by animateColorAsState(if (on) accent else accent.copy(alpha = 0.35f), label = "dot")
                    Box(Modifier.height(6.dp).width(if (on) 18.dp else 6.dp).clip(RoundedCornerShape(50)).background(c))
                }
            }
        }
    }
}
