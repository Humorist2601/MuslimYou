package com.ay.muslimyou

import android.content.Context
import android.content.Intent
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

private val ScheherazadeNew = FontFamily(Font(R.font.scheherazade_new))

private val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
private fun arabicNumber(n: Int) = n.toString().map { arabicDigits[it - '0'] }.joinToString("")

@Composable
private fun Arabic(text: String, size: Int, color: Color, modifier: Modifier = Modifier) = Text(
    text,
    modifier,
    style = TextStyle(
        color = color, fontSize = size.sp, lineHeight = (size * 1.9f).sp, fontFamily = ScheherazadeNew,
        fontWeight = FontWeight.Normal, textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
    ),
)

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

@Composable
private fun ShareButton(color: Color, text: String) {
    val context = LocalContext.current
    Box(
        Modifier.size(40.dp).clip(CircleShape).semantics { contentDescription = "Share" }.clickable { share(context, text) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val w = size.width
            val a = Offset(w * 0.22f, w * 0.5f)
            val b = Offset(w * 0.78f, w * 0.2f)
            val c = Offset(w * 0.78f, w * 0.8f)
            val stroke = 1.6.dp.toPx()
            drawLine(color, a, b, stroke, StrokeCap.Round)
            drawLine(color, a, c, stroke, StrokeCap.Round)
            listOf(a, b, c).forEach { drawCircle(color, 2.6.dp.toPx(), it) }
        }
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
            ShareButton(on, "${v.arabic}\n\n${v.english}\n\nSurah ${v.surahName}, ${v.surah}:${v.ayah}")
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
            ShareButton(Color(p.pri), "${h.arabic}\n\n${h.english}\n\n${h.source}")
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
private fun SlowPattern(left: Boolean, color: Color, modifier: Modifier) {
    val turn by androidx.compose.animation.core.rememberInfiniteTransition(label = "pattern").animateFloat(
        0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(120_000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "turn",
    )
    Canvas(modifier) {
        val r = 76.dp.toPx()
        val c = Offset(if (left) 23.dp.toPx() else size.width - 23.dp.toPx(), size.height - 22.dp.toPx())
        val st = Stroke(1.2.dp.toPx(), join = StrokeJoin.Round)
        fun poly(n: Int, rad: Float, startDeg: Float): Path = Path().apply {
            for (i in 0 until n) {
                val a = Math.toRadians((startDeg + 360.0 * i / n))
                val x = c.x + rad * Math.cos(a).toFloat(); val y = c.y + rad * Math.sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        androidx.compose.ui.graphics.drawscope.rotate(if (left) -turn else turn, c) {
            drawPath(poly(4, r, 0f), color, style = st)
            drawPath(poly(4, r, 45f), color, style = st)
            drawPath(poly(8, r * 0.5f, 22.5f), color, style = st)
            drawCircle(color, r * 0.5f, c, style = st)
        }
    }
}
