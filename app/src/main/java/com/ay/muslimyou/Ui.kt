package com.ay.muslimyou

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@Composable
fun Txt(
    text: String,
    size: Int,
    weight: Int = 400,
    color: Color,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
    shadow: Boolean = false,
    wide: Boolean = false,
) = Text(
    text,
    modifier,
    style = TextStyle(
        color = color, fontSize = size.sp, fontWeight = FontWeight(weight), fontFamily = if (wide) SansWide else Sans,
        textAlign = align ?: TextAlign.Unspecified, fontFeatureSettings = "tnum",
        shadow = if (shadow) SkyShadow else null,
    ),
)

internal val SkyShadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 3f), 14f)

@Composable
fun Txt(text: AnnotatedString, size: Int, weight: Int = 400, color: Color, modifier: Modifier = Modifier, align: TextAlign? = null, shadow: Boolean = false, wide: Boolean = false) = Text(
    text,
    modifier,
    style = TextStyle(
        color = color, fontSize = size.sp, fontWeight = FontWeight(weight), fontFamily = if (wide) SansWide else Sans,
        textAlign = align ?: TextAlign.Unspecified, fontFeatureSettings = "tnum",
        shadow = if (shadow) SkyShadow else null,
    ),
)

/** The settings button: three sliders. */
@Composable
fun SettingsIcon(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val stroke = 2.dp.toPx()
        listOf(0.2f to 0.35f, 0.5f to 0.7f, 0.8f to 0.3f).forEach { (y, knob) ->
            drawLine(color, Offset(0f, w * y), Offset(w, w * y), stroke, StrokeCap.Round)
            drawCircle(color, 3.2.dp.toPx(), Offset(w * knob, w * y))
        }
    }
}

@Composable
fun Choice(label: String, selected: Boolean, color: Color, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CircleShape).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (selected) accent else color.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Box(Modifier.size(12.dp).clip(CircleShape).background(accent)) }
        Txt(label, 16, if (selected) 700 else 400, color)
    }
}

@Composable
fun Stepper(label: String, value: String, color: Color, accent: Color, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(label, 16, 400, color, Modifier.weight(1f))
        StepButton("−", accent, color, onMinus)
        Txt(value, 16, 700, color, Modifier.padding(horizontal = 12.dp).widthIn(min = 56.dp), TextAlign.Center)
        StepButton("+", accent, color, onPlus)
    }
}

@Composable
private fun StepButton(sign: String, accent: Color, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)).semantics { contentDescription = if (sign == "+") "More" else "Less" }.pressClick(0.9f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Txt(sign, 20, 700, color) }
}

/** The app's own switch, in the page's colours (the system one shows Android's default purple). Tapping the row around it is the caller's job. */
@Composable
fun AppSwitch(p: Pal, checked: Boolean) {
    val track by androidx.compose.animation.animateColorAsState(if (checked) p.heroColor() else Color(p.on).copy(alpha = 0.2f), androidx.compose.animation.core.tween(200), label = "track")
    val knob by androidx.compose.animation.core.animateDpAsState(if (checked) 22.dp else 2.dp, androidx.compose.animation.core.tween(200), label = "knob")
    androidx.compose.foundation.layout.Box(Modifier.width(48.dp).height(28.dp).clip(CircleShape).background(track)) {
        androidx.compose.foundation.layout.Box(Modifier.offset(x = knob, y = 2.dp).size(24.dp).clip(CircleShape).background(if (checked) p.heroOn() else Color.White.copy(alpha = 0.92f)))
    }
}

/** A number in Arabic-Indic digits (٠١٢٣٤٥٦٧٨٩): the one place every ayah and surah number is turned into Arabic. */
fun arabicNumber(n: Int): String = n.toString().map { "٠١٢٣٤٥٦٧٨٩"[it - '0'] }.joinToString("")

/** A small label over a card or a section: tracked capitals in the accent colour, as in Brief You. */
@Composable
fun CapLabel(text: String, color: Color, modifier: Modifier = Modifier) = Text(
    text.uppercase(),
    modifier,
    style = TextStyle(color = color, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Sans, letterSpacing = 0.12.em),
)
