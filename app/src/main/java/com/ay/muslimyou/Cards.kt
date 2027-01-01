package com.ay.muslimyou

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.pointerInput


@Composable
private fun Arabic(text: String, size: Int, color: Color, modifier: Modifier = Modifier) = Text(
    text,
    modifier,
    style = TextStyle(
        color = color, fontSize = size.sp, lineHeight = (size * 1.9f).sp, fontFamily = IndoPak,
        fontWeight = FontWeight.Normal, textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
    ),
)

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Touch to share the words; hold to share the verse as a picture. */
@Composable
private fun ShareButton(color: Color, text: String, onHold: () -> Unit) {
    val context = LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(
        Modifier.size(40.dp).clip(CircleShape).semantics { contentDescription = "Share. Hold for a picture." }
            .pointerInput(text) {
                detectTapGestures(
                    onTap = { share(context, text) },
                    onLongPress = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onHold() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) { drawMIcon(MIcon.SHARE, color) }
    }
}

/** The bulb beside Share: opens the explanation or the lessons. */
@Composable
private fun LessonButton(color: Color, label: String, onOpen: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).semantics { contentDescription = label }.clickable(onClick = onOpen),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) { drawMIcon(MIcon.LIGHTBULB, color) }
    }
}

/** The verse of the day, on the sky's "container" colour. */
@Composable
fun VerseCard(v: Verse, p: Pal, onOpen: () -> Unit = {}) {
    val on = Color(p.onSec)
    // the hero card's press feel: it squeezes and its corners tighten while held; a press opens the verse
    val press = rememberPressFeel(rest = 28.dp, held = 18.dp, squeezeTo = 0.98f)
    Box(with(press) { Modifier.squeeze().fillMaxWidth() }.clip(RoundedCornerShape(press.corner)).background(Color(p.sec)).clickable(interactionSource = press.interaction, indication = null) { onOpen() }) {
    SlowPattern(true, on.copy(alpha = 0.2f), Modifier.matchParentSize())
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CapLabel("Verse of the day", on, Modifier.weight(1f))
            var explain by remember { mutableStateOf(false) }
            LessonButton(on, "Explanation") { explain = true }
            if (explain) LessonSheet(
                p, "Explanation", "Surah ${v.surahName}, ${v.ref}", v.explanation,
                "Al-Mukhtasar in interpreting the Noble Quran, Tafsir Center for Quranic Studies.",
            ) { explain = false }
            val context = LocalContext.current
            val arabic = "${v.arabic} \uFD3F${arabicNumber(v.to)}\uFD3E"   // with the last ayah's number, for the card and for sharing
            ShareButton(on, "$arabic\n\n${v.english}\n\nSurah ${v.surahName}, ${v.ref}") {
                ShareCard.share(
                    context, arabic, listOf(ShareCard.Part(v.english, false)), "Surah ${v.surahName} · ${v.ref}",
                    if (QuranData.isLoaded) QuranData.surahs.getOrNull(v.surah - 1)?.glyph else null,
                )
            }
        }
        Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(8.dp))
            Arabic("${v.arabic} \uFD3F${arabicNumber(v.to)}\uFD3E", 26, on, Modifier.fillMaxWidth())
            Box(Modifier.height(10.dp))
            Txt(v.english, 16, 400, on, Modifier.fillMaxWidth(), TextAlign.Center)
            Box(Modifier.height(8.dp))
            Txt("Surah ${v.surahName}, ${v.ref}", 14, 400, on.copy(alpha = 0.8f), Modifier.fillMaxWidth(), TextAlign.Center)
        }
    }
    }
}

/** The hadith of the day, on the plain card colour. */
@Composable
fun HadithCard(h: Hadith, p: Pal, onOpen: () -> Unit = {}) {
    val on = Color(p.on)
    val press = rememberPressFeel(rest = 28.dp, held = 18.dp, squeezeTo = 0.98f)
    Box(with(press) { Modifier.squeeze().fillMaxWidth() }.clip(RoundedCornerShape(press.corner)).background(Color(p.card)).clickable(interactionSource = press.interaction, indication = null) { onOpen() }) {
    SlowPattern(false, Color(p.pri).copy(alpha = 0.2f), Modifier.matchParentSize())
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CapLabel("Hadith of the day", Color(p.pri), Modifier.weight(1f))
            val title = if (h.points) "Lessons" else "Explanation"
            var learn by remember { mutableStateOf(false) }
            LessonButton(Color(p.pri), title) { learn = true }
            if (learn) LessonSheet(p, title, h.source, h.lessons, "From HadeethEnc.com, unchanged. Retrieved 30 December 2026.") { learn = false }
            val context = LocalContext.current
            ShareButton(Color(p.pri), "${h.arabic}\n\n${h.english}\n\n${h.source}") {
                ShareCard.share(context, h.arabic, listOf(ShareCard.Part(h.english, false)), h.source, null)
            }
        }
        Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(8.dp))
            Arabic(h.arabic, 22, on, Modifier.fillMaxWidth())
            Box(Modifier.height(10.dp))
            Txt(h.english, 16, 400, on, Modifier.fillMaxWidth(), TextAlign.Center)
            Box(Modifier.height(8.dp))
            Txt(h.source, 14, 400, Color(p.mut), Modifier.fillMaxWidth(), TextAlign.Center)
        }
    }
    }
}

/**
 * A faint line pattern turning slowly in a bottom corner of a card, cut off by the card's edge: an eight-pointed star
 * (two squares) in circles. The verse card has it bottom right, the hadith card bottom left and turning the other way.
 */
@Composable
internal fun SlowPattern(left: Boolean, color: Color, modifier: Modifier, top: Boolean = false) {
    // The angle is kept while the page is not on screen or is being swiped, and carries on from there; it never goes back to zero.
    val active = LocalPageActive.current
    val turn = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        if (active) {
            var last = withFrameNanos { it }
            while (true) {
                val t = withFrameNanos { it }
                turn.floatValue = (turn.floatValue + (t - last) / 1e9f * 3f) % 360f   // 360 degrees in 120 s
                last = t
            }
        }
    }
    Canvas(modifier) {
        val r = 76.dp.toPx()
        val c = Offset(if (left) 23.dp.toPx() else size.width - 23.dp.toPx(), if (top) 22.dp.toPx() else size.height - 22.dp.toPx())
        val st = Stroke(1.2.dp.toPx(), join = StrokeJoin.Round)
        fun poly(n: Int, rad: Float, startDeg: Float): Path = Path().apply {
            for (i in 0 until n) {
                val a = Math.toRadians((startDeg + 360.0 * i / n))
                val x = c.x + rad * Math.cos(a).toFloat(); val y = c.y + rad * Math.sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val angle = turn.floatValue
        rotate(if (left) -angle else angle, c) {
            drawPath(poly(4, r, 0f), color, style = st)
            drawPath(poly(4, r, 45f), color, style = st)
            drawPath(poly(8, r * 0.5f, 22.5f), color, style = st)
            drawCircle(color, r * 0.5f, c, style = st)
        }
    }
}

enum class Tab(val label: String) { Home("Namaz"), Quran("Quran"), Hadith("Hadith"), Dua("Dua"), Qibla("Qibla") }

@Composable
private fun TabIcon(tab: Tab, color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val s = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            Tab.Home -> drawPath(
                Path().apply {
                    moveTo(w * 0.15f, w * 0.48f); lineTo(w * 0.5f, w * 0.18f); lineTo(w * 0.85f, w * 0.48f)
                    lineTo(w * 0.85f, w * 0.84f); lineTo(w * 0.62f, w * 0.84f); lineTo(w * 0.62f, w * 0.6f)
                    lineTo(w * 0.38f, w * 0.6f); lineTo(w * 0.38f, w * 0.84f); lineTo(w * 0.15f, w * 0.84f); close()
                },
                color, style = s,
            )
            Tab.Quran -> {
                drawPath(
                    Path().apply {
                        moveTo(w * 0.5f, w * 0.26f)
                        cubicTo(w * 0.38f, w * 0.18f, w * 0.22f, w * 0.16f, w * 0.1f, w * 0.2f)
                        lineTo(w * 0.1f, w * 0.8f)
                        cubicTo(w * 0.22f, w * 0.76f, w * 0.38f, w * 0.78f, w * 0.5f, w * 0.86f)
                        cubicTo(w * 0.62f, w * 0.78f, w * 0.78f, w * 0.76f, w * 0.9f, w * 0.8f)
                        lineTo(w * 0.9f, w * 0.2f)
                        cubicTo(w * 0.78f, w * 0.16f, w * 0.62f, w * 0.18f, w * 0.5f, w * 0.26f)
                        close()
                    },
                    color, style = s,
                )
                drawLine(color, Offset(w * 0.5f, w * 0.26f), Offset(w * 0.5f, w * 0.86f), s.width)
            }
            Tab.Hadith -> {
                listOf(0.2f, 0.56f).forEach { x ->
                    drawPath(
                        Path().apply {
                            moveTo(w * (x + 0.24f), w * 0.22f)
                            cubicTo(w * (x + 0.1f), w * 0.3f, w * x, w * 0.4f, w * x, w * 0.56f)
                            lineTo(w * (x + 0.24f), w * 0.56f); lineTo(w * (x + 0.24f), w * 0.78f)
                            lineTo(w * x, w * 0.78f)
                        },
                        color, style = s,
                    )
                }
            }
            Tab.Dua -> {}
            Tab.Qibla -> {
                drawCircle(color, w * 0.4f, Offset(w / 2, w / 2), style = s)
                drawPath(
                    Path().apply {
                        moveTo(w * 0.66f, w * 0.34f); lineTo(w * 0.57f, w * 0.57f); lineTo(w * 0.34f, w * 0.66f); lineTo(w * 0.43f, w * 0.43f); close()
                    },
                    color, style = s,
                )
            }
        }
    }
}
