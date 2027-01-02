package com.ay.muslimyou

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

/** The width the object sheets were designed at, and their height above the gesture bar. */
internal const val OBJECT_SHEET_W = 412f
private val ObjectSheetHeight = 504.dp

/**
 * The sheet of a thing you use rather than read: the tasbih and the Qibla. One object, one big number, and joined chips at the foot, on the app's
 * plain page colour. The screen stays on while it is open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObjectSheet(p: Pal, onClose: () -> Unit, top: @Composable () -> Unit, content: @Composable BoxScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        shape = SheetShape,
        sheetState = rememberFullSheetState(),
        containerColor = Color(p.bg), contentColor = Color(p.on),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = null, // drawn below, closer to the edge
    ) {
        val view = LocalView.current
        DisposableEffect(view) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
        val nav = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
        // scrolls only where the screen is shorter than the sheet (a phone on its side)
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(ObjectSheetHeight + SWITCH_ROOM + nav)) {
                Box(Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(32.dp, 4.dp).clip(RoundedCornerShape(50)).background(Color(p.mut).copy(alpha = 0.55f)))
                Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 26.dp)) { top() }
                // the object below the switch, laid out as if the sheet began there
                Box(Modifier.fillMaxWidth().padding(top = SWITCH_ROOM).height(ObjectSheetHeight + nav), content = content)
            }
        }
    }
}

private val SWITCH_ROOM = 60.dp

/** One of the joined chips at the foot of an [ObjectSheet]. [filled] is how much of it is filled with the accent, 0..1. */
class FillChip(val label: String, val sub: String, val filled: Float)

/** Joined chips. The accent fills each from the left, and the words on it change colour where it reaches them. */
@Composable
fun FillChips(chips: List<FillChip>, p: Pal, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        chips.forEachIndexed { i, chip ->
            val start = if (i == 0) 24.dp else 6.dp
            val end = if (i == chips.lastIndex) 24.dp else 6.dp
            val filled by animateFloatAsState(chip.filled.coerceIn(0f, 1f), tween(260), label = "chip")
            Box(
                Modifier.weight(1f).height(64.dp)
                    .clip(RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end))
                    .background(Color(p.card)),
            ) {
                ChipWords(chip, Color(p.on), Modifier)
                ChipWords(
                    chip, Color(p.onPri),
                    Modifier.drawWithContent { if (filled > 0f) clipRect(right = size.width * filled) { this@drawWithContent.drawContent() } }.background(Color(p.pri)),
                )
            }
        }
    }
}

@Composable
private fun ChipWords(chip: FillChip, color: Color, modifier: Modifier) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Txt(chip.label, 14, 700, color)
        Txt(chip.sub, 12, 600, color.copy(alpha = 0.8f))
    }
}

/** Whether this moment's page is a light one. */
internal val Pal.isLight get() = Color(bg).luminance() > 0.5f

/** A bead in the accent: one soft light from the upper left, no gloss. Also the Kaaba's bead on the Qibla dial. */
internal fun beadBrush(p: Pal, center: Offset, radius: Float) = Color(p.pri).let { c ->
    Brush.radialGradient(
        0f to lerp(c, Color.White, if (p.isLight) 0.45f else 0.7f), 0.55f to lerp(c, Color.White, 0.12f), 1f to lerp(c, Color.Black, 0.14f),
        center = Offset(center.x - 0.24f * radius, center.y - 0.4f * radius), radius = 1.7f * radius,
    )
}
