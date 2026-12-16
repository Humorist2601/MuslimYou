package com.ay.muslimyou

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** One small chip above the prayer card: its icon and word in [color], then the time. [kind] 0 sunrise, 1 Sehri, 2 Iftar, 3 Jumu'ah. */
class TimeChip(val kind: Int, val word: String, val time: String, val color: Color, val at: Long)

/** Sunrise, and on the right days Sehri, Iftar and Jumu'ah: all the same chip, in time order, wrapping onto a second line if they must. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(chips: List<TimeChip>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        chips.forEach { c ->
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.36f)).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (c.kind) {
                    0 -> SunriseIcon(c.color)
                    1 -> SehriIcon(c.color)
                    2 -> IftarIcon(c.color)
                    else -> MosqueIcon(c.color)
                }
                Txt(c.word, 14, 600, c.color)
                Txt(c.time, 14, 800, Color.White)
            }
        }
    }
}
