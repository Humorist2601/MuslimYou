package com.ay.muslimyou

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import java.time.DayOfWeek
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField

private val clock24 = DateTimeFormatter.ofPattern("HH:mm")
private val clock12 = DateTimeFormatter.ofPattern("h:mm")
private val clock get() = if (Prefs.bool("settings", "h12", false)) clock12 else clock24
internal val hijriMonths = listOf(
    "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Awwal", "Jumada al-Thani",
    "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhul Qadah", "Dhul Hijjah",
)

fun hijriDate(date: LocalDate, shift: Int): String {
    val h = HijrahDate.from(date.plusDays(shift.toLong()))
    return "${h.get(ChronoField.DAY_OF_MONTH)} ${hijriMonths[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)}"
}

@Composable
fun HomeScreen(s: Settings, phoneIsDark: Boolean, onOpenQibla: () -> Unit = {}, onOpenTasbih: () -> Unit = {}, onOpenSettings: () -> Unit) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    val pageActive = LocalPageActive.current
    LaunchedEffect(pageActive) {
        if (pageActive) now = ZonedDateTime.now()
        while (pageActive) {
            delay(1000 - System.currentTimeMillis() % 1000)
            now = ZonedDateTime.now()
        }
    }
    val m = Schedule.moment(s, now)
    // Ramadan (Hijri month 9) and Fridays get tags on their cells; the switches in Settings pretend for testing
    val ramadan = FastTest.ramadan || HijrahDate.from(now.toLocalDate().plusDays(s.hijriShift.toLong())).get(ChronoField.MONTH_OF_YEAR) == 9
    val friday = FastTest.friday || now.dayOfWeek == DayOfWeek.FRIDAY
    // After Isha the five cells count to tomorrow's prayers, so the Jumu'ah cell goes by tomorrow; the Friday card ends at Maghrib, as Friday does.
    val jumuahCell = FastTest.friday || now.toLocalDate().plusDays(if (now.isBefore(m.day.isha)) 0L else 1L).dayOfWeek == DayOfWeek.FRIDAY
    val fridayCard = FastTest.friday || (friday && now.isBefore(m.day.maghrib))
    // Colours follow the time of day; with "phone's light or dark" they keep the phone's mode but still change with the day.
    val skyMin = if (SkyTest.on) SkyTest.minute else Schedule.skyMinute(m.day, now)
    val p = palAt(skyMin, s.forcedDark(phoneIsDark))
    // Sky test: a day can play by itself, a few seconds long.
    LaunchedEffect(SkyTest.on, SkyTest.playing, SkyTest.daySeconds) {
        if (SkyTest.on && SkyTest.playing) {
            var last = withFrameNanos { it }
            while (true) {
                val t = withFrameNanos { it }
                SkyTest.minute = (SkyTest.minute + (t - last) / 1e9f * 1440f / SkyTest.daySeconds) % 1440f
                last = t
            }
        }
    }
    val white = Color.White

    val context = LocalContext.current
    val scroll = rememberScrollState()
    val homeScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(ToTop.tick) { if (ToTop.tick > 0 && ToTop.page == 0) scroll.smoothToTop() }
    val statusTop = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    // How far the page has scrolled, 0 to 1: the big countdown fades up and a compact header takes over.
    val collapsePx = with(LocalDensity.current) { 170.dp.toPx() }
    // The countdown holds still until the sunrise pill / prayer card rises up to touch it, then morphs as the page keeps scrolling.
    var countdownBottom by remember { mutableStateOf(0f) }
    var sheetTop by remember { mutableStateOf(0f) }
    // where the card's top edge is on screen: its rounded corners flatten as it meets the compact header, so no sky shows in the corners under it
    var cardTop by remember { mutableStateOf(Float.MAX_VALUE / 4) }
    val gapPx = with(LocalDensity.current) { 6.dp.toPx() }
    val startPx = (sheetTop - countdownBottom - gapPx).coerceAtLeast(0f)
    val ff = ((scroll.value - startPx) / collapsePx).coerceIn(0f, 1f)
    val barBottomPx = with(LocalDensity.current) { (statusTop + 60.dp).toPx() }
    val cornerPx = with(LocalDensity.current) { 28.dp.toPx() }
    val gapToBar = (cardTop - barBottomPx).coerceAtLeast(0f)
    val cardCorner = with(LocalDensity.current) { gapToBar.coerceAtMost(cornerPx).toDp() }
    // the sunrise chip fades before it reaches the header, so it never shows through behind the countdown
    val chipFade = (gapToBar / with(LocalDensity.current) { 44.dp.toPx() }).coerceIn(0f, 1f)
    // StatusIcons needs to know when the plain header has covered the sky.
    val pastSky = ff > 0.5f
    SideEffect { StatusIcons.homePastSky = pastSky }
    var detail by remember { mutableStateOf<TimeDetail?>(null) }
    val detailProg = remember { androidx.compose.animation.core.Animatable(0f) }
    // the Hijri calendar grows out of the date under the city name
    var calOpen by remember { mutableStateOf(false) }
    var dateRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val calT by androidx.compose.animation.core.animateFloatAsState(
        if (calOpen) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 380f), label = "calendar",
    )
    // the page behind blurs as the calendar opens, as it does for a time's meaning
    val blurRadius = (14f * maxOf(detailProg.value, calT.coerceIn(0f, 1f))).dp
    val calHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(p.bg))) {
    val skyHeight = maxWidth * 430f / 412f + statusTop
    // everything on the page; it blurs while a time's meaning is open
    Box(Modifier.fillMaxSize().then(if (blurRadius > 0.1.dp) Modifier.blur(blurRadius) else Modifier)) {
    // The sky stays where it is; the cards below slide up over it.
    Sky(skyMin) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
                    .graphicsLayer { alpha = (1f - scroll.value / collapsePx).coerceIn(0f, 1f) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(102.dp, 44.dp)) // the buttons are drawn on top, further down; both sides are as wide as the joined pair, so the city stays centred
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(s.placeName, 16, 700, white, shadow = true)
                    // the date opens the calendar (the tap is caught by the button drawn on top, further down); it is hidden while the calendar, which grows out of it, is open
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).onGloballyPositioned { if (!calOpen && calT < 0.02f) dateRect = it.boundsInRoot() }
                            .padding(horizontal = 10.dp, vertical = 2.dp).graphicsLayer { alpha = if (calT > 0.02f) 0f else 1f },
                    ) { Txt(hijriDate(now.toLocalDate(), s.hijriShift), 12, 400, white, shadow = true) }
                }
                Box(Modifier.size(102.dp, 44.dp))
            }
    }

    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        Box(Modifier.fillMaxWidth().height(skyHeight - 24.dp), contentAlignment = Alignment.BottomCenter) {
            // sunrise stays in view, just above the prayer card
            Chips(
                listOf(
                    TimeChip(0, "Sunrise", m.day.sunrise.format(clock), Color(0xFFF1D9A8), m.day.sunrise.toInstant().toEpochMilli()),
                ),
                Modifier.padding(bottom = 8.dp).graphicsLayer { alpha = chipFade }.onGloballyPositioned { sheetTop = it.boundsInRoot().top + scroll.value },
            )
        }
        // Prayer card, over the sky's lower edge
        Column(
            Modifier.fillMaxWidth()
                .onGloballyPositioned { cardTop = it.boundsInRoot().top }
                // at least as tall as the screen below the top bar, so the page can always scroll until this sheet touches the bar, however short the verse and hadith are
                .heightIn(min = this@BoxWithConstraints.maxHeight - with(LocalDensity.current) { barBottomPx.toDp() })
                .clip(RoundedCornerShape(topStart = cardCorner, topEnd = cardCorner)).background(Color(p.bg))
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp).navigationBarsPadding(),
        ) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(p.card)).padding(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Prayer.entries.forEachIndexed { i, pr ->
                        val isNext = pr == m.nextPrayer && pr != m.current
                        val isNow = pr == m.current
                        val past = !isNow && m.at(pr).isBefore(now) && now.isBefore(m.day.isha)
                        val shape = RoundedCornerShape(
                            topStart = if (i == 0) 22.dp else 6.dp, bottomStart = if (i == 0) 22.dp else 6.dp,
                            topEnd = if (i == 4) 22.dp else 6.dp, bottomEnd = if (i == 4) 22.dp else 6.dp,
                        )
                        // Friday's Jumu'ah cell takes the reminder card's colour, except while it is the current or the next prayer
                        val jumuah = jumuahCell && pr == Prayer.Dhuhr
                        val fg = if (isNext) p.heroOn() else Color(if (isNow) p.onCont else if (jumuah) p.onRem else if (past) p.mut else p.on)
                        // Ramadan and Friday rename and tint the cells they concern: Sehri (Fajr), Jumu'ah (Dhuhr), Iftar (Maghrib)
                        val special: Triple<String, Color, Int>? = when {
                            ramadan && pr == Prayer.Fajr -> Triple("Sehri", Color(0xFFC9B8FF), 0)
                            jumuahCell && pr == Prayer.Dhuhr -> Triple("Jumu'ah", Color(p.rem), 1)
                            ramadan && pr == Prayer.Maghrib -> Triple("Iftar", Color(0xFFFFB48A), 2)
                            else -> null
                        }
                        val tint = special?.second ?: Color(p.pri)
                        val cellColor = if (isNext) p.heroColor() else if (isNow) Color(p.cont) else if (jumuah) Color(p.rem) else tint.copy(alpha = if (past) 0.07f else if (special != null) 0.24f else 0.16f).compositeOver(Color(p.card))
                        Column(
                            Modifier.weight(1f).clip(shape)
                                .background(cellColor)
                                .padding(top = 12.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (special?.third == 1) MosqueIcon(fg, 20.dp) else PrayerIcon(pr, fg)
                            Txt(special?.first ?: pr.label, 12, 600, fg)
                            Txt(m.at(pr).format(clock), 16, 800, fg)
                            val sub = when {
                                isNext -> "Next"
                                isNow -> "Now"
                                past -> "Passed"
                                else -> {
                                    // the next time it comes round, which may be tomorrow
                                    val t0 = m.at(pr)
                                    val mins = Schedule.minutesLeft(now, if (t0.isBefore(now)) t0.plusDays(1) else t0)
                                    if (mins >= 60) "${mins / 60} h ${mins % 60} m" else "$mins m"
                                }
                            }
                            Txt(sub, 12, 700, fg, Modifier.heightIn(min = 16.dp))
                        }
                    }
                }
                MoreTimes(
                    "More times",
                    Schedule.extras(s, now).map { Triple(it.label, it.at.format(clock), it.red) }, p,
                ) { detail = it }
            }
            // the reminder cards sit together like one list: a thin gap, big corners at the ends of the group, small ones where two cards meet
            val fasts = remember(now.toLocalDate(), now.hour * 60 + now.minute, s, FastTest.fast, FastTest.white) { fastReminders(now.toLocalDateTime(), s.hijriShift, m.day.maghrib.toLocalTime()) }
            val timed = remember(now.toLocalDate(), now.hour * 60 + now.minute, s, FastTest.force.toMap()) { timedCards(s, now, m.day) }
            val group = buildList<@Composable (androidx.compose.ui.graphics.Shape, Boolean) -> Unit> {
                if (fridayCard && Prefs.bool("settings", "cardFriday", true)) add { sh, pat -> FridayCard(p, sh, pat) }
                if (fasts.isNotEmpty() && Prefs.bool("settings", "cardFast", true)) add { sh, pat -> key(fasts.map { it.title }) { ReminderCard(p, "Fasting reminder", fasts, sh, pat) } }
                for (c in timed) if (Prefs.bool("settings", c.pref, true)) add { sh, pat -> key(c.pref, c.reminders[0].title) { ReminderCard(p, c.label, c.reminders, sh, pat) } }
            }
            if (group.isNotEmpty()) Box(Modifier.height(12.dp))
            group.forEachIndexed { i, card ->
                if (i > 0) Box(Modifier.height(3.dp))
                val big = 28.dp; val small = 6.dp
                card(RoundedCornerShape(topStart = if (i == 0) big else small, topEnd = if (i == 0) big else small, bottomStart = if (i == group.lastIndex) big else small, bottomEnd = if (i == group.lastIndex) big else small), i == 0)
            }
            if (Prefs.bool("settings", "cardVerse", true)) Box(Modifier.height(12.dp))
            val verseCtx = LocalContext.current
            val verseOfDay by androidx.compose.runtime.produceState<Verse?>(null, now.toLocalDate()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Daily.verse(verseCtx, now.toLocalDate()) } }
            if (Prefs.bool("settings", "cardVerse", true)) verseOfDay?.let { v ->
                VerseCard(v, p) {
                    val idx = QuranData.surahs[v.surah - 1].start + v.ayah - 1
                    QuranOpen.pendingAyah = idx; QuranOpen.pendingVerse = true; QuranOpen.pending = QuranData.pageOfAyah(idx)
                }
            }
            if (Prefs.bool("settings", "cardHadith", true)) Box(Modifier.height(12.dp))
            if (Prefs.bool("settings", "cardHadith", true)) Daily.hadith(LocalContext.current, now.toLocalDate()).let { h -> HadithCard(h, p) { HadithOpen.pending = h.source } }
            // Ramadan: zakat, always the last card on the page
            if (ramadan && Prefs.bool("settings", "cardZakat", true)) {
                Box(Modifier.height(12.dp))
                ReminderCard(p, "Zakat reminder", listOf(Reminder("Work out your zakat", "Many pay it in Ramadan. See what is due on your savings.", open = "Open", action = { SettingsOpen.request = "zakat" })), plain = true)
            }
            Box(Modifier.height(104.dp))
        }
    }
    // The compact header's background appears as the page scrolls; the countdown itself morphs into it.
    if (ff > 0f) {
        Box(Modifier.fillMaxWidth().height(statusTop + 60.dp).graphicsLayer { alpha = ff }.background(Color(p.bg)).longPressToTop { homeScope.launch { scroll.smoothToTop() } })
    }
    val left = Schedule.minutesLeft(now, m.nextAt)
    val chip = m.makruhUntil?.let { "Makruh time until ${it.format(clock)}" }
    CountdownMorph(
        "${when {
            ramadan && m.nextName == "Fajr" -> "Sehri ends"
            ramadan && m.nextName == "Maghrib" -> "Iftar"
            friday && m.nextName == "Dhuhr" -> "Jumu'ah"
            else -> m.nextName
        }} in", left, chip,
        ff, lerp(white, Color(p.on), FastOutSlowInEasing.transform(ff)), statusTop,
        Modifier.onSizeChanged { countdownBottom = it.height.toFloat() },
        lift = (scroll.value - startPx).coerceAtLeast(0f),
    )
    // as in Brief You: Settings alone on the left, the tasbih and the Qibla joined into one pill on the right
    val buttonBack = lerp(Color.Black.copy(alpha = 0.28f), Color(p.card), ff)
    val buttonFore = lerp(white, Color(p.on), ff)
    Box(
        Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp).size(44.dp).clip(CircleShape).background(buttonBack)
            .semantics { contentDescription = "Settings" }.clickable(onClick = onOpenSettings),
        contentAlignment = Alignment.Center,
    ) { Canvas(Modifier.size(24.dp)) { drawMIcon(MIcon.SETTINGS, buttonFore) } }
    JoinedButtons(
        listOf(JoinedButton("Tasbih", { drawTasbihIcon(it) }, onOpenTasbih), JoinedButton("Qibla", { drawMIcon(MIcon.EXPLORE, it) }, onOpenQibla)),
        buttonBack, buttonFore, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 16.dp, top = 8.dp),
    )
    // the date's own tap: the scrolling column covers the header, so, like the two buttons above, it is drawn on top of it
    dateRect?.let { r ->
        if (scroll.value < 60 && !calOpen) Box(
            Modifier.align(Alignment.TopStart).offset { androidx.compose.ui.unit.IntOffset(r.left.roundToInt(), r.top.roundToInt()) }
                .size(with(LocalDensity.current) { r.width.toDp() }, with(LocalDensity.current) { r.height.toDp() })
                .clip(RoundedCornerShape(50)).semantics { contentDescription = "Hijri calendar" }
                .clickable { calHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); calOpen = true },
        )
    }
    if (SkyTest.on) SkyTestBar(p, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 80.dp))
    }
    TimeDetailOverlay(detail, p, detailProg) { detail = null }
    HijriCalendar(p, s, calOpen, calT, dateRect) { calOpen = false }
    }
}

@Composable
private fun Spacer4() = Box(Modifier.height(8.dp))
