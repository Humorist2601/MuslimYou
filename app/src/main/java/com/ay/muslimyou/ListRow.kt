package com.ay.muslimyou

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The one row of every list in the app (see DESIGN.md, "Lists"): a joined card (24 dp at the ends of a group, 6 dp between rows, 3 dp gap,
 * 7% fill, 16 dp from the screen edge), a 44 dp tile, a title (16, 600) with a line under it (12, 500), what belongs at the end, and a
 * chevron. [first] and [last] say where the row sits in its group. [current] tints the row you are on.
 */
@Composable
internal fun ListRow(
    p: Pal, title: String, sub: String?, onClick: () -> Unit,
    modifier: Modifier = Modifier, first: Boolean = true, last: Boolean = true, current: Boolean = false,
    titleLines: Int = 1, subLines: Int = 1, subSize: Int = 12, chevron: Boolean = true,
    lead: (@Composable () -> Unit)? = null, trail: (@Composable () -> Unit)? = null,
) {
    val on = Color(p.on); val mut = Color(p.mut)
    val haptic = LocalHapticFeedback.current
    val fill by animateColorAsState(if (current) Color(p.pri).copy(alpha = 0.18f) else on.copy(alpha = 0.07f), tween(200), label = "rowFill")
    val big = 24.dp; val small = 6.dp
    val shape = RoundedCornerShape(
        topStart = if (first) big else small, topEnd = if (first) big else small,
        bottomStart = if (last) big else small, bottomEnd = if (last) big else small,
    )
    Row(
        modifier.padding(horizontal = 16.dp).padding(top = if (first) 0.dp else 3.dp).fillMaxWidth().clip(shape).background(fill)
            .pressClick(0.98f) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (lead != null) { lead(); Box(Modifier.size(14.dp)) }
        Column(Modifier.weight(1f).padding(vertical = if (lead == null && sub == null) 4.dp else 0.dp)) {
            Text(title, maxLines = titleLines, overflow = TextOverflow.Ellipsis, style = TextStyle(color = on, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = Sans))
            if (sub != null) Text(
                sub, Modifier.padding(top = 1.dp), maxLines = subLines, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = mut, fontSize = subSize.sp, fontWeight = FontWeight.Medium, fontFamily = Sans),
            )
        }
        if (trail != null) Box(Modifier.padding(start = 10.dp)) { trail() }
        if (chevron) Canvas(Modifier.padding(start = 8.dp).size(16.dp)) { drawChevronRight(mut) }
    }
}

/** The 44 dp tile at the start of a row, holding a number or an icon. Filled when it is the row you are on. */
@Composable
internal fun RowTile(p: Pal, current: Boolean = false, tint: Color? = null, content: @Composable (Color) -> Unit) {
    val ink = if (current) Color(p.onPri) else tint ?: Color(p.pri)
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(if (current) Color(p.pri) else (tint ?: Color(p.pri)).copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { content(ink) }
}

@Composable
internal fun NumTile(p: Pal, n: Int, current: Boolean = false) = RowTile(p, current) { ink ->
    Text("$n", style = TextStyle(color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = Sans))
}

@Composable
internal fun IconTile(p: Pal, icon: MIcon, current: Boolean = false, tint: Color? = null) = RowTile(p, current, tint) { ink ->
    Canvas(Modifier.size(22.dp)) { drawMIcon(icon, ink, tint != null) }
}

/** The small round cross that takes a row out of a saved list. */
@Composable
internal fun RemoveButton(p: Pal, what: String, onClick: () -> Unit) {
    val on = Color(p.on)
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(on.copy(alpha = 0.1f)).semantics { contentDescription = "Remove $what" }.pressClick(0.9f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(14.dp)) {
            val w = 2.2.dp.toPx()
            drawLine(on, Offset(0f, 0f), Offset(size.width, size.height), w, StrokeCap.Round)
            drawLine(on, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
        }
    }
}
