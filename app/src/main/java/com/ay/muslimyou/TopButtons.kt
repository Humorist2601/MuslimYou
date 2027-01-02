package com.ay.muslimyou

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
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

/** A compass whose circle is finished by three prayer beads: the one button for the Qibla and the tasbih. */
fun DrawScope.drawQiblaTasbihIcon(color: Color) {
    val u = size.width / 24f
    val c = Offset(12f * u, 11.6f * u)
    fun on(deg: Float, r: Float = 9.4f) = Offset(c.x + r * u * cos(deg * PI / 180).toFloat(), c.y + r * u * sin(deg * PI / 180).toFloat())
    // the ring, open at the bottom
    drawArc(color, 140f, 260f, false, Offset(c.x - 9.4f * u, c.y - 9.4f * u), Size(18.8f * u, 18.8f * u), style = Stroke(2f * u, cap = StrokeCap.Round))
    for (d in listOf(116f, 90f, 64f)) drawCircle(color, 1.65f * u, on(d))
    // the needle, pointing up and to the right, with a hole at its pivot
    val needle = Path().apply {
        fillType = PathFillType.EvenOdd
        val tip = on(-45f, 5.4f); val side = on(45f, 2.3f); val tail = on(135f, 5.4f); val other = on(225f, 2.3f)
        moveTo(tip.x, tip.y); lineTo(side.x, side.y); lineTo(tail.x, tail.y); lineTo(other.x, other.y); close()
        addOval(Rect(c, 1.1f * u))
    }
    drawPath(needle, color)
}
