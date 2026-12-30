package com.ay.muslimyou

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The explanation of the day's verse, or the lessons of the day's hadith, in a sheet over the blurred page. Only that:
 * the verse or hadith itself stays on the card. One joined box for each item, all on the hadith card's colour.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LessonSheet(p: Pal, title: String, reference: String, items: List<String>, credit: String, onClose: () -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    ModalBottomSheet(onDismissRequest = onClose, shape = SheetShape, sheetState = rememberFullSheetState(), containerColor = Color(p.bg), contentColor = on) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp)) {
                Txt(title, 20, 700, on)
                Txt(reference, 14, 400, mut)
            }
            Column(
                Modifier.fillMaxWidth().weight(1f, fill = false).sheetFade(Color(p.bg)).verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items.forEachIndexed { i, text ->
                    val top = if (i == 0) 24.dp else 6.dp
                    val bottom = if (i == items.lastIndex) 24.dp else 6.dp
                    Txt(
                        text, 16, 400, on,
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(Color(p.card))
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
                Txt(credit, 12, 500, mut, Modifier.padding(start = 8.dp, end = 8.dp, top = 9.dp))
            }
        }
    }
}
