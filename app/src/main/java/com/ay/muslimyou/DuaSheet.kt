package com.ay.muslimyou

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.width

private val DUA_SHEET_ITEMS = listOf(
    BarItem("Duas", MIcon.FORMAT_LIST_NUMBERED), BarItem("Categories", MIcon.GRID_VIEW),
    BarItem("Saved", MIcon.BOOKMARK), BarItem("Settings", MIcon.TUNE),
)

/**
 * The sheet of the dua reader, built like the Quran's: one bar at the bottom, four places: the duas of this category (a list to jump
 * in), the categories, the saved duas and the reader's settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DuaSheet(
    p: Pal, list: List<Dua>, title: String, index: Int, saved: Set<String>, translit: Boolean, arSize: Int, short: Boolean, onShort: (Boolean) -> Unit,
    onTranslit: (Boolean) -> Unit, onSize: (Int) -> Unit, onToggleSaved: (String) -> Unit,
    onJump: (Int) -> Unit, onSwitch: (List<Dua>, String, Int) -> Unit, onClose: () -> Unit,
) {
    val on = Color(p.on)
    var tab by remember { mutableStateOf(0) }
    ModalBottomSheet(
        onDismissRequest = onClose, shape = SheetShape, sheetState = rememberFullSheetState(),
        containerColor = Color(p.bg), contentColor = on,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.66f).navigationBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> DuaListTab(p, list, title, index, saved, onJump)
                    1 -> DuaCategoriesTab(p, title) { g -> onSwitch(g.items, g.name, 0) }
                    2 -> DuaSavedTab(p, saved, onToggleSaved) { l, i -> onSwitch(l, "Saved duas", i) }
                    else -> DuaSettingsTab(p, translit, arSize, short, onShort, onTranslit, onSize)
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                PillBar(p, DUA_SHEET_ITEMS, tab, null, onSelect = { tab = it })
            }
        }
    }
}

@Composable
internal fun DuaListTab(p: Pal, list: List<Dua>, title: String, index: Int, saved: Set<String>, onJump: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = remember(list, q) {
        list.withIndex().filter { (_, d) -> q.isEmpty() || (d.title + " " + d.haystack).lowercase().contains(q) }
    }
    val savedHere = list.count { it.number in saved }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (index - 2).coerceAtLeast(0))
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
            Txt(title, 16, 700, on, Modifier.weight(1f))
            Txt(if (savedHere > 0) "${list.size} duas · $savedHere saved" else "${list.size} duas", 12, 500, mut)
        }
        ChipSearch(query, { query = it }, "Search this list", p, compact = true) { shown.firstOrNull()?.let { onJump(it.index) } }
        if (shown.isEmpty()) Txt("No dua here matches \"$query\"", 14, 500, mut, Modifier.padding(horizontal = 24.dp, vertical = 20.dp))
        LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), state = listState, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 20.dp)) {
            items(shown, key = { it.value.number }) { (i, d) ->
                val cur = i == index
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (cur) Color(p.pri).copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onJump(i) }.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(if (cur) Color(p.pri) else on.copy(alpha = 0.09f)), contentAlignment = Alignment.Center) {
                        Txt("${i + 1}", 13, 700, if (cur) Color(p.onPri) else on.copy(alpha = 0.8f))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        androidx.compose.material3.Text(
                            d.title, maxLines = if (d.distinct != null) 2 else 1, overflow = TextOverflow.Ellipsis,
                            style = androidx.compose.ui.text.TextStyle(color = on, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontFamily = Sans),
                        )
                        // a dua with a title of its own (from its first words) needs no second line saying the same
                        if (d.distinct == null) androidx.compose.material3.Text(
                            d.english.ifBlank { "Hisn al-Muslim ${d.number}" }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = androidx.compose.ui.text.TextStyle(color = mut, fontSize = 12.sp, fontFamily = Sans),
                        )
                    }
                    androidx.compose.material3.Text(
                        d.arabic, Modifier.padding(start = 10.dp).width(78.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = androidx.compose.ui.text.TextStyle(
                            color = on.copy(alpha = 0.75f), fontSize = 16.sp, fontFamily = IndoPak,
                            textDirection = androidx.compose.ui.text.style.TextDirection.Rtl, textAlign = androidx.compose.ui.text.style.TextAlign.Right,
                        ),
                    )
                    if (d.number in saved) Canvas(Modifier.padding(start = 8.dp).size(18.dp)) { drawMIcon(MIcon.BOOKMARK, Color(0xFFFF9800), true) }
                }
            }
        }
    }
}

@Composable
private fun DuaCategoriesTab(p: Pal, current: String, onPick: (DuaGroup) -> Unit) {
    val on = Color(p.on)
    LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        itemsIndexed(DuaData.groups, key = { _, g -> g.id }) { i, g ->
            val cur = g.name == current
            val big = 24.dp; val small = 6.dp
            val last = i == DuaData.groups.lastIndex
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = if (i == 0) big else small, topEnd = if (i == 0) big else small, bottomStart = if (last) big else small, bottomEnd = if (last) big else small))
                    .background(if (cur) Color(p.pri) else on.copy(alpha = 0.07f)).clickable { onPick(g) }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(22.dp)) { drawMIcon(g.icon, if (cur) Color(p.onPri) else Color(p.pri)) }
                Txt(g.name, 16, 600, if (cur) Color(p.onPri) else on, Modifier.padding(start = 14.dp).weight(1f))
                Txt("${g.items.size}", 14, 500, if (cur) Color(p.onPri).copy(alpha = 0.8f) else Color(p.mut))
            }
        }
    }
}

@Composable
private fun DuaSavedTab(p: Pal, saved: Set<String>, onToggle: (String) -> Unit, onOpen: (List<Dua>, Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val list = remember(saved) { saved.mapNotNull { DuaData.byNumber(it) }.sortedBy { DuaData.all.indexOf(it) } }
    if (list.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(44.dp)) { drawMIcon(MIcon.BOOKMARK, on.copy(alpha = 0.35f)) }
            Txt("Nothing saved yet", 17, 700, on, Modifier.padding(top = 14.dp))
            Txt("Use Save under a dua to keep it here.", 14, 500, mut, Modifier.padding(top = 6.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(list, key = { _, d -> d.number }) { i, d ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).clickable { onOpen(list, i) }
                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(20.dp)) { drawMIcon(MIcon.BOOKMARK, Color(0xFFFF9800), true) }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Txt(d.title, 16, 700, on)
                    Txt(d.group, 12, 500, mut)
                }
                Txt("Remove", 13, 600, Color(p.pri), Modifier.clip(RoundedCornerShape(50)).clickable { onToggle(d.number) }.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun DuaSettingsTab(p: Pal, translit: Boolean, arSize: Int, short: Boolean, onShort: (Boolean) -> Unit, onTranslit: (Boolean) -> Unit, onSize: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    Column(Modifier.fillMaxSize().sheetFade(Color(p.bg)).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).clickable { onTranslit(!translit) }.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("Transliteration", 16, 600, on)
                Txt("The dua in Latin letters, under the Arabic", 12, 500, mut)
            }
            androidx.compose.material3.Switch(translit, onTranslit)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).clickable { onShort(!short) }.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("Hide the narration", 16, 600, on)
                Txt("Leave out lines such as \"Jabir said:\" and show the dua itself", 12, 500, mut)
            }
            androidx.compose.material3.Switch(short, onShort)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("Arabic size", 16, 600, on)
                Txt("$arSize", 12, 500, mut)
            }
            Txt("A−", 15, 700, on, Modifier.clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).clickable { onSize((arSize - 2).coerceAtLeast(22)) }.padding(horizontal = 18.dp, vertical = 10.dp))
            Txt("A+", 15, 700, on, Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).clickable { onSize((arSize + 2).coerceAtMost(44)) }.padding(horizontal = 18.dp, vertical = 10.dp))
        }
    }
}
