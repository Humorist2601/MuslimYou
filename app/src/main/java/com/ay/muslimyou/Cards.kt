package com.ay.muslimyou

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.pointerInput

private val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
private fun arabicNumber(n: Int) = n.toString().map { arabicDigits[it - '0'] }.joinToString("")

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

/** The verse of the day, on the sky's "container" colour. */
@Composable
fun VerseCard(v: Verse, p: Pal) {
    val on = Color(p.onCont)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(p.cont))) {
    SlowPattern(false, on.copy(alpha = 0.2f), Modifier.matchParentSize())
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("Verse of the day", 15, 700, on, Modifier.weight(1f))
            val context = LocalContext.current
            ShareButton(on, "${v.arabic}\n\n${v.english}\n\nSurah ${v.surahName}, ${v.surah}:${v.ayah}") {
                ShareCard.share(
                    context, v.arabic, listOf(ShareCard.Part(v.english, false)), "Surah ${v.surahName} · ${v.surah}:${v.ayah}",
                    if (QuranData.isLoaded) QuranData.surahs.getOrNull(v.surah - 1)?.glyph else null,
                )
            }
        }
        Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(8.dp))
            Arabic("${v.arabic} ﴿${arabicNumber(v.ayah)}﴾", 26, on, Modifier.fillMaxWidth())
            Box(Modifier.height(10.dp))
            Txt(v.english, 16, 400, on, Modifier.fillMaxWidth(), TextAlign.Center)
            Box(Modifier.height(8.dp))
            Txt("Surah ${v.surahName}, ${v.surah}:${v.ayah}", 13, 400, on.copy(alpha = 0.8f), Modifier.fillMaxWidth(), TextAlign.Center)
        }
    }
    }
}

/** The hadith of the day, on the plain card colour. */
@Composable
fun HadithCard(h: Hadith, p: Pal) {
    val on = Color(p.on)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(p.card))) {
    SlowPattern(true, Color(p.pri).copy(alpha = 0.2f), Modifier.matchParentSize())
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("Hadith of the day", 15, 700, Color(p.pri), Modifier.weight(1f))
            val context = LocalContext.current
            ShareButton(Color(p.pri), "${h.arabic}\n\n${h.english}\n\n${h.source}") {
                ShareCard.share(context, h.arabic, listOf(ShareCard.Part(h.english, false)), h.source, null)
            }
        }
        Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(8.dp))
            Arabic(h.arabic, 22, on, Modifier.fillMaxWidth())
            Box(Modifier.height(10.dp))
            Txt(h.english, 15, 400, on, Modifier.fillMaxWidth(), TextAlign.Start)
            Box(Modifier.height(8.dp))
            Txt(h.source, 13, 400, Color(p.mut), Modifier.fillMaxWidth(), TextAlign.Center)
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
    val turn by rememberInfiniteTransition(label = "pattern").animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(120_000, easing = LinearEasing)),
        label = "turn",
    )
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
        rotate(if (left) -turn else turn, c) {
            drawPath(poly(4, r, 0f), color, style = st)
            drawPath(poly(4, r, 45f), color, style = st)
            drawPath(poly(8, r * 0.5f, 22.5f), color, style = st)
            drawCircle(color, r * 0.5f, c, style = st)
        }
    }
}

enum class Tab(val label: String) { Home("Namaz"), Quran("Quran"), Hadith("Hadith"), Qibla("Qibla") }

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

/** The floating bar: Namaz, Quran and Hadith. The chosen one is an accent pill with its name and follows the swipe between the pages. */
val BAR_TABS = listOf(Tab.Home, Tab.Quran, Tab.Hadith)

@Composable
fun FloatingBar(p: Pal, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(CircleShape).background(Color(p.card)).border(1.dp, Color(p.on).copy(alpha = 0.08f), CircleShape).padding(6.dp)
            .animateContentSize(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BAR_TABS.forEachIndexed { i, tab ->
            val selected = i == selectedIndex
            val fill by animateColorAsState(if (selected) Color(p.pri) else Color.Transparent, label = "tabFill")
            Row(
                Modifier.height(48.dp).clip(CircleShape)
                    .background(fill)
                    .semantics { contentDescription = tab.label }
                    .clickable { onSelect(i) }
                    .padding(horizontal = if (selected) 18.dp else 16.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TabIcon(tab, Color(if (selected) p.onPri else p.on))
                if (selected) Txt(tab.label, 15, 700, Color(p.onPri))
            }
        }
    }
}
