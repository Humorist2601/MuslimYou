package com.ay.muslimyou

import androidx.activity.compose.BackHandler
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import kotlin.math.abs
import kotlin.math.roundToInt

private val longDate = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy")
private val shortDate = DateTimeFormatter.ofPattern("d MMM yyyy")
private val monthShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val weekLetters = listOf("S", "M", "T", "W", "T", "F", "S")

/** Days on which nobody should fast: all of Ramadan, 1 Shawwal, 10 to 13 Dhul Hijjah. */
private fun fastingAllowed(month: Int, day: Int) = !(month == 9 || (month == 10 && day == 1) || (month == 12 && day in 10..13))

/** What a day is, in plain words; empty when it is an ordinary day. Wording follows what is commonly taught; unchecked by a scholar, see HANDOVER.md. */
private fun dayNotes(month: Int, day: Int, civil: LocalDate): List<String> = buildList {
    if (month == 9) add("Ramadan")
    if (month == 10 && day == 1) add("Eid al-Fitr, fasting is not allowed")
    if (month == 12 && day == 10) add("Eid al-Adha, fasting is not allowed")
    if (month == 12 && day in 11..13) add("Days of tashreeq, fasting is not allowed")
    if (month == 12 && day == 9) add("The day of Arafah, fasting is recommended")
    if (month == 1 && day == 10) add("Ashura, fasting is recommended")
    if (month == 1 && day == 9) add("The 9th of Muharram, fast it with Ashura")
    if (fastingAllowed(month, day) && day in 13..15) add("A white day, fasting is recommended")
    val dow = civil.dayOfWeek
    if (fastingAllowed(month, day) && (dow == DayOfWeek.MONDAY || dow == DayOfWeek.THURSDAY)) add("A sunnah fast day")
    if (dow == DayOfWeek.FRIDAY) add("Jumu'ah")
}

private fun showsFastDot(month: Int, day: Int, civil: LocalDate): Boolean {
    val dow = civil.dayOfWeek
    return (fastingAllowed(month, day) && (dow == DayOfWeek.MONDAY || dow == DayOfWeek.THURSDAY)) ||
        (month == 12 && day == 9) || (month == 1 && day in 9..10)
}

private fun hijri(y: Int, m: Int, d: Int): HijrahDate? = try { HijrahDate.of(y, m, d) } catch (e: Exception) { null }

/**
 * The Hijri calendar. It grows out of the date under the city name ([origin] is that date's place on screen): [t] is 0 when closed and 1 when
 * open, and the card's size, place and corners follow it, so it seems to be the date itself opening. The page behind is dimmed by the caller's scrim.
 * The days are worked out on the phone with the same Hijri shift as the Namaz page.
 */
@Composable
internal fun HijriCalendar(p: Pal, settings: Settings, open: Boolean, t: Float, origin: Rect?, onClose: () -> Unit) {
    val shift = settings.hijriShift
    if (t <= 0.001f && !open) return
    BackHandler(enabled = open) { onClose() }
    val d = LocalDensity.current
    val topPx = WindowInsets.statusBars.getTop(d).toFloat()
    val today = remember(shift, open) { HijrahDate.from(LocalDate.now().plusDays(shift.toLong())) }
    val todayY = today.get(ChronoField.YEAR); val todayM = today.get(ChronoField.MONTH_OF_YEAR); val todayD = today.get(ChronoField.DAY_OF_MONTH)
    var ym by remember(open) { mutableStateOf(todayY to todayM) }
    var sel by remember(open) { mutableIntStateOf(todayD) }
    var table by remember(open) { mutableStateOf(false) }   // the month's prayer times, in place of the calendar
    var contentH by remember { mutableIntStateOf(0) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    fun tick() = haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
    fun go(by: Int) {
        var y = ym.first; var m = ym.second + by
        if (m > 12) { m = 1; y++ } else if (m < 1) { m = 12; y-- }
        if (y in 1350..1590) { ym = y to m; sel = 1; tick() }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val targetW = maxWidth - 24.dp
        val maxH = maxHeight - 72.dp
        val targetH = if (contentH > 0) minOf(with(d) { contentH.toDp() }, maxH) else minOf(540.dp, maxH)
        val wT = with(d) { targetW.toPx() }; val hT = with(d) { targetH.toPx() }
        val xT = with(d) { 12.dp.toPx() }; val yT = topPx + with(d) { 52.dp.toPx() }
        val o = origin ?: Rect(wT / 2f - 60f, topPx + 60f, wT / 2f + 60f, topPx + 100f)
        val e = t
        // the date first widens into a bar, then the bar drops open: width and place lead, height follows a little behind
        val eh = ((e - 0.14f) / 0.86f).coerceIn(0f, 1.03f)
        val w = lerp(o.width, wT, e).coerceAtLeast(1f); val h = lerp(o.height, hT, eh).coerceAtLeast(1f)
        val x = lerp(o.left, xT, e); val y = lerp(o.top, yT, e)
        val corner = lerp(o.height / 2f, with(d) { 32.dp.toPx() }, eh.coerceIn(0f, 1f))
        val shape = RoundedCornerShape(corner)
        // a dim over the page; a tap on it closes
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f * e.coerceIn(0f, 1f))).pointerInput(open) { detectTapGestures { onClose() } })
        Box(
            Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .size(with(d) { w.toDp() }, with(d) { h.toDp() })
                .shadow(14.dp * e.coerceIn(0f, 1f), shape).clip(shape).background(Color(p.card).copy(alpha = (e / 0.3f).coerceIn(0f, 1f)))
                .pointerInput(open) {
                    var dx = 0f; var dy = 0f
                    detectDragGestures(
                        onDragStart = { dx = 0f; dy = 0f },
                        onDrag = { c, a -> c.consume(); dx += a.x; dy += a.y },
                        onDragEnd = {
                            when {
                                abs(dy) > abs(dx) && dy > 120f -> onClose()
                                !table && abs(dx) > abs(dy) && dx < -100f -> go(1)
                                !table && abs(dx) > abs(dy) && dx > 100f -> go(-1)
                            }
                        },
                    )
                },
        ) {
            val contentAlpha = ((e - 0.78f) / 0.2f).coerceIn(0f, 1f)   // once the card is wide enough that nothing is cut off
            Box(Modifier.align(Alignment.TopCenter).wrapContentHeight(Alignment.Top, unbounded = true).requiredWidth(targetW).onSizeChanged { contentH = it.height }.graphicsLayer {
                alpha = contentAlpha
                translationY = -with(d) { 18.dp.toPx() } * (1f - contentAlpha)   // settles down into place as it appears
                scaleX = 0.96f + 0.04f * contentAlpha; scaleY = scaleX
            }) {
                AnimatedContent(table, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) }, label = "view") { times ->
                    if (times) MonthTimes(p, settings, ym, minOf(560.dp, maxH - 96.dp)) { table = false }
                    else CalendarBody(p, shift, ym, todayY to todayM, todayD, sel, { sel = it }, { go(-1) }, { go(1) }, { if (ym != todayY to todayM) { ym = todayY to todayM; tick() }; sel = todayD }, { table = true; tick() })
                }
            }
        }
    }
}

/** A month slides in whole as the old one slides out beside it, so the card is never blank and the two never overlap. */
private val monthSpec: AnimatedContentTransitionScope<Pair<Int, Int>>.() -> ContentTransform = {
    val s = if (targetState.first * 12 + targetState.second > initialState.first * 12 + initialState.second) 1 else -1
    slideInHorizontally(tween(280)) { it * s } togetherWith slideOutHorizontally(tween(280)) { -it * s }
}

@Composable
private fun CalendarBody(
    p: Pal, shift: Int, ym: Pair<Int, Int>, today: Pair<Int, Int>, todayD: Int, sel: Int,
    onSelect: (Int) -> Unit, onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit, onTimes: () -> Unit,
) {
    val on = Color(p.on); val mut = Color(p.mut); val pri = Color(p.pri); val onPri = p.heroOn(); val fill = p.heroColor()
    fun civil(y: Int, m: Int, day: Int): LocalDate = LocalDate.from(HijrahDate.of(y, m, day)).minusDays(shift.toLong())
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.08f)).semantics { contentDescription = "Previous month" }.pressClick(0.9f, onClick = onPrev), contentAlignment = Alignment.Center) { androidx.compose.foundation.Canvas(Modifier.size(16.dp)) { drawChevronLeft(pri) } }
            AnimatedContent(ym, Modifier.weight(1f).clipToBounds(), transitionSpec = monthSpec, contentAlignment = Alignment.Center, label = "title") { (y, m) ->
                val len = hijri(y, m, 1)?.lengthOfMonth() ?: 29
                val a = if (hijri(y, m, 1) != null) civil(y, m, 1) else LocalDate.now()
                val b = if (hijri(y, m, 1) != null) civil(y, m, len) else LocalDate.now()
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt("${hijriMonths[m - 1]} $y", 20, 700, on)
                    Txt("${a.format(shortDate).let { if (a.year == b.year) it.substringBeforeLast(' ') else it }} – ${b.format(shortDate)}", 12, 400, mut)
                }
            }
            Box(Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.08f)).semantics { contentDescription = "Next month" }.pressClick(0.9f, onClick = onNext), contentAlignment = Alignment.Center) { androidx.compose.foundation.Canvas(Modifier.size(16.dp)) { drawChevronRight(pri) } }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            weekLetters.forEachIndexed { i, l -> Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) { Txt(l, 12, if (i == 5) 700 else 500, if (i == 5) pri else mut) } }
        }
        AnimatedContent(ym, Modifier.fillMaxWidth().clipToBounds(), transitionSpec = monthSpec, label = "month") { (y, m) ->
            val first = hijri(y, m, 1)
            val length = first?.lengthOfMonth() ?: 29
            val lead = if (first != null) civil(y, m, 1).dayOfWeek.value % 7 else 0   // Sunday first
            val isThisMonth = y == today.first && m == today.second
            Column(Modifier.fillMaxWidth()) {
                // only as many weeks as the month needs, so there is no empty row under it
                for (r in 0 until (lead + length + 6) / 7) {
                    Row(Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val day = r * 7 + c - lead + 1
                            if (day < 1 || day > length) { Box(Modifier.weight(1f).height(46.dp)); continue }
                            val cv = civil(y, m, day)
                            val isToday = isThisMonth && day == todayD
                            val white = fastingAllowed(m, day) && day in 13..15
                            val dot = showsFastDot(m, day, cv)
                            Box(
                                Modifier.weight(1f).height(46.dp).padding(1.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(when { isToday -> fill; white -> pri.copy(alpha = 0.2f); c == 5 -> pri.copy(alpha = 0.08f); else -> Color.Transparent })
                                    .then(if (day == sel && !isToday) Modifier.border(1.5.dp, pri, RoundedCornerShape(16.dp)) else Modifier)
                                    .pressClick(0.96f) { onSelect(day) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Txt("$day", 14, 600, if (isToday) onPri else on)
                                    Txt(if (cv.dayOfMonth == 1) monthShort[cv.monthValue - 1] else "${cv.dayOfMonth}", 12, 400, if (isToday) onPri.copy(alpha = 0.75f) else mut)
                                }
                                if (dot) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(4.dp).clip(CircleShape).background(if (isToday) onPri else pri))
                            }
                        }
                    }
                }
            }
        }
        // the legend: the three marks are the same size, one dot and two tiles
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(5.dp).clip(CircleShape).background(pri)) }; Txt("Fast", 12, 400, mut, Modifier.padding(start = 5.dp)) }
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(pri.copy(alpha = 0.3f))); Txt("White days", 12, 400, mut, Modifier.padding(start = 5.dp)) }
            Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(pri.copy(alpha = 0.12f))); Txt("Friday", 12, 400, mut, Modifier.padding(start = 5.dp)) }
            if (shift != 0) Txt("Shift ${if (shift > 0) "+" else ""}$shift ${if (abs(shift) == 1) "day" else "days"}", 12, 400, mut, Modifier.weight(1f), TextAlign.End)
        }
        // the day you touched; it changes with a short slide and fade
        AnimatedContent(
            Triple(ym.first, ym.second, sel), Modifier.fillMaxWidth().padding(top = 10.dp),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) }, label = "day",
        ) { (y, m, d) ->
            val first = hijri(y, m, 1)
            val length = first?.lengthOfMonth() ?: 29
            val dd = d.coerceIn(1, length)
            val selCivil = if (first != null) civil(y, m, dd) else LocalDate.now()
            val notes = dayNotes(m, dd, selCivil)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Txt(selCivil.format(longDate), 14, 700, on)
                Txt("$dd ${hijriMonths[m - 1]} $y" + if (notes.isEmpty()) "" else " · " + notes.joinToString(" · "), 12, 400, mut, Modifier.padding(top = 2.dp))
            }
        }
        // a joined pair; Today is in the accent only when it has somewhere to take you
        val here = ym == today && sel == todayD
        val todayBack by androidx.compose.animation.animateColorAsState(if (here) on.copy(alpha = 0.08f) else fill, tween(220), label = "today")
        val todayInk by androidx.compose.animation.animateColorAsState(if (here) mut else onPri, tween(220), label = "todayInk")
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Txt("Today", 14, 700, todayInk, Modifier.weight(1f).clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp)).background(todayBack).pressClick(0.96f, enabled = !here, onClick = onToday).padding(vertical = 12.dp), TextAlign.Center)
            Txt("Prayer times", 14, 700, on, Modifier.weight(1f).clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp)).background(on.copy(alpha = 0.08f)).pressClick(0.96f, onClick = onTimes).padding(vertical = 12.dp), TextAlign.Center)
        }
    }
}
