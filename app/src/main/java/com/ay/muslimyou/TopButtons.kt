package com.ay.muslimyou

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One button of a [JoinedButtons] pill. */
class JoinedButton(val label: String, val icon: DrawScope.(Color) -> Unit, val onClick: () -> Unit)

/**
 * Buttons joined into one pill, as in Brief You's top bar: round at the outer ends, slightly round where they meet, a hair's gap between.
 * The pressed one widens and the others give way, so the pill keeps its length.
 */
@Composable
fun JoinedButtons(buttons: List<JoinedButton>, back: Color, fore: Color, modifier: Modifier = Modifier) {
    val interactions = remember(buttons.size) { List(buttons.size) { MutableInteractionSource() } }
    val pressed = interactions.map { it.collectIsPressedAsState().value }.indexOf(true)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        buttons.forEachIndexed { i, b ->
            val width by animateDpAsState(
                when {
                    pressed < 0 || buttons.size == 1 -> 50.dp
                    i == pressed -> 62.dp
                    else -> 50.dp - 12.dp / (buttons.size - 1)
                },
                spring(dampingRatio = 0.6f, stiffness = 800f), label = "joined",
            )
            val start = if (i == 0) 22.dp else 6.dp
            val end = if (i == buttons.lastIndex) 22.dp else 6.dp
            Box(
                Modifier.size(width, 44.dp).clip(RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)).background(back)
                    .semantics { contentDescription = b.label }
                    .clickable(interactionSource = interactions[i], indication = LocalIndication.current, role = Role.Button, onClick = b.onClick),
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(24.dp)) { b.icon(this, fore) } }
        }
    }
}

/** A small string of prayer beads with its tassel: the tasbih button. */
fun DrawScope.drawTasbihIcon(color: Color) {
    val u = size.width / 24f
    val n = 10
    for (i in 1 until n) {
        val a = PI / 2 + 2 * PI * i / n
        drawCircle(color, 1.75f * u, Offset((12f + 7f * cos(a).toFloat()) * u, (9.6f + 7f * sin(a).toFloat()) * u))
    }
    drawCircle(color, 2.3f * u, Offset(12f * u, 16.8f * u))
    drawLine(color, Offset(12f * u, 18.6f * u), Offset(12f * u, 22.3f * u), 1.9f * u, StrokeCap.Round)
}
