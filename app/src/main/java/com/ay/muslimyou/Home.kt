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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField

private val clock = DateTimeFormatter.ofPattern("HH:mm")
private val hijriMonths = listOf(
    "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Awwal", "Jumada al-Thani",
    "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhul Qadah", "Dhul Hijjah",
)

fun hijriDate(date: LocalDate, shift: Int): String {
    val h = HijrahDate.from(date.plusDays(shift.toLong()))
    return "${h.get(ChronoField.DAY_OF_MONTH)} ${hijriMonths[h.get(ChronoField.MONTH_OF_YEAR) - 1]} ${h.get(ChronoField.YEAR)}"
}

@Composable
fun HomeScreen(s: Settings, phoneIsDark: Boolean, onOpenSettings: () -> Unit) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000 - System.currentTimeMillis() % 1000)
            now = ZonedDateTime.now()
        }
    }
    val m = Schedule.moment(s, now)
    val p = if (s.followSky) (if (SkyTest.on) SkyTest.phase() else m.phase) else if (phoneIsDark) Phase.Night else Phase.Morning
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
    val statusTop = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    // How far the page has scrolled, 0 to 1: the big countdown fades up and a compact header takes over.
    val collapsePx = with(LocalDensity.current) { 170.dp.toPx() }
    val ff = (scroll.value / collapsePx).coerceIn(0f, 1f)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(p.bg))) {
    val skyHeight = maxWidth * 430f / 412f + statusTop
    // The sky stays where it is; the cards below slide up over it.
    Sky(if (SkyTest.on) SkyTest.minute else Schedule.skyMinute(m.day, now)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
                    .graphicsLayer { alpha = (1f - scroll.value / collapsePx).coerceIn(0f, 1f) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp)) // the settings button is drawn on top, further down
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(s.placeName, 15, 700, white, shadow = true)
                    Txt(hijriDate(now.toLocalDate(), s.hijriShift), 12, 400, white, shadow = true)
                }
                Box(Modifier.size(44.dp)) // keeps the city centred; the calendar button comes later
            }
            Column(
                Modifier.fillMaxWidth().statusBarsPadding().padding(top = 76.dp)
                    .graphicsLayer {
                        val k = (scroll.value / collapsePx).coerceIn(0f, 1f)
                        alpha = (1f - k * 1.5f).coerceIn(0f, 1f)
                        scaleX = 1f - .3f * k; scaleY = 1f - .3f * k
                        translationY = -k * 70.dp.toPx()
                        transformOrigin = TransformOrigin(.5f, 0f)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val left = Schedule.minutesLeft(now, m.nextAt)
                Txt("${m.nextName} in", 20, 600, white, shadow = true)
                val small = SpanStyle(fontSize = 28.sp, fontWeight = FontWeight(600))
                Txt(
                    buildAnnotatedString {
                        if (left >= 60) {
                            append("${left / 60}")
                            withStyle(small) { append(" h  ") }
                        }
                        append("${left % 60}")
                        withStyle(small) { append(" min") }
                    },
                    76, 800, white, shadow = true,
                )
                Spacer4()
                val chip = when {
                    m.makruhUntil != null -> "Makruh time until ${m.makruhUntil.format(clock)}"
                    m.current == Prayer.Fajr -> "Now Fajr, until sunrise"
                    m.current == null -> "Good morning"
                    else -> "Now ${m.current.label}"
                }
                Txt(
                    chip, 13, 600, white,
                    Modifier.clip(RoundedCornerShape(50))
                        .background(if (m.makruhUntil != null) Color(0xFF9C2F1F) else Color.Black.copy(alpha = 0.34f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
    }

    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        Box(Modifier.height(skyHeight - 24.dp))
        // Prayer card, over the sky's lower edge
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color(p.bg))
                .padding(12.dp).navigationBarsPadding(),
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
                        val fg = Color(if (isNext) p.onPri else if (isNow) p.onCont else if (past) p.mut else p.on)
                        Column(
                            Modifier.weight(1f).clip(shape)
                                .background(if (isNext) Color(p.pri) else if (isNow) Color(p.cont) else Color.Transparent)
                                .padding(top = 12.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Txt(pr.label, 12, 600, fg)
                            Txt(m.at(pr).format(clock), 17, 800, fg)
                            Txt(if (isNext) "Next" else if (isNow) "Now" else "", 11, 700, fg, Modifier.heightIn(min = 16.dp))
                        }
                    }
                }
                Txt(
                    "Sunrise at ${m.day.sunrise.format(clock)}", 13, 400, Color(p.mut),
                    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), TextAlign.Center,
                )
            }
            Box(Modifier.height(12.dp))
            VerseCard(Daily.verse(LocalContext.current, now.toLocalDate()), p)
            Box(Modifier.height(12.dp))
            HadithCard(Daily.hadith(LocalContext.current, now.toLocalDate()), p)
            Box(Modifier.height(104.dp))
        }
    }
    // The compact header: appears as the big countdown fades away.
    if (ff > 0f) {
        val left = Schedule.minutesLeft(now, m.nextAt)
        Box(
            Modifier.fillMaxWidth().height(statusTop + 60.dp).graphicsLayer { alpha = ff }.background(Color(p.bg)),
        )
        Box(
            Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).graphicsLayer { alpha = ff },
            contentAlignment = Alignment.Center,
        ) {
            Txt(
                "${m.nextName} in " + (if (left >= 60) "${left / 60} h " else "") + "${left % 60} min",
                17, 700, Color(p.on),
            )
        }
    }
    Box(
        Modifier.statusBarsPadding().padding(start = 16.dp, top = 8.dp).size(44.dp)
            .clip(CircleShape).background(lerp(Color.Black.copy(alpha = 0.28f), Color(p.card), ff))
            .semantics { contentDescription = "Settings" }.clickable(onClick = onOpenSettings),
        contentAlignment = Alignment.Center,
    ) { SettingsIcon(lerp(white, Color(p.on), ff)) }
    if (SkyTest.on) SkyTestBar(p, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 80.dp))
    FloatingBar(
        p, Tab.Home,
        { tab -> if (tab != Tab.Home) Toast.makeText(context, "${tab.label} is coming soon", Toast.LENGTH_SHORT).show() },
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp),
    )
    }
}

@Composable
private fun Spacer4() = Box(Modifier.height(8.dp))
