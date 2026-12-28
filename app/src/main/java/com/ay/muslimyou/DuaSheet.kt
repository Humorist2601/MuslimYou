package com.ay.muslimyou

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
        if (shown.isEmpty()) Txt("No dua here matches \"$query\"", 14, 500, mut, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), TextAlign.Center)
        LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), state = listState, contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 20.dp, bottom = 20.dp)) {
            itemsIndexed(shown, key = { _, v -> v.value.number }) { n, (i, d) ->
                val cur = i == index
                ListRow(
                    p, d.title, if (d.distinct == null) d.english.ifBlank { "Hisnul Muslim" } else null, { onJump(i) },
                    first = n == 0, last = n == shown.lastIndex, current = cur, titleLines = 2, chevron = false,
                    lead = { NumTile(p, i + 1, cur) },
                    trail = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (d.number in saved) Canvas(Modifier.padding(end = 8.dp).size(18.dp)) { drawMIcon(MIcon.BOOKMARK, Tint.bookmark, true) }
                            Text(
                                d.arabic, Modifier.width(78.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = TextStyle(color = on.copy(alpha = 0.75f), fontSize = 16.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Right),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DuaCategoriesTab(p: Pal, current: String, onPick: (DuaGroup) -> Unit) {
    val on = Color(p.on)
    LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 20.dp, bottom = 20.dp)) {
        itemsIndexed(DuaData.groups, key = { _, g -> g.id }) { i, g ->
            val cur = g.name == current
            val c = g.items.size
            ListRow(
                p, g.name, "$c ${if (c == 1) "dua" else "duas"}", { onPick(g) }, first = i == 0, last = i == DuaData.groups.lastIndex, current = cur,
                lead = { IconTile(p, g.icon, cur) },
            )
        }
    }
}

@Composable
private fun DuaSavedTab(p: Pal, saved: Set<String>, onToggle: (String) -> Unit, onOpen: (List<Dua>, Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val list = remember(saved) { DuaData.savedIn(saved) }
    if (list.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(44.dp)) { drawMIcon(MIcon.BOOKMARK, on.copy(alpha = 0.35f)) }
            Txt("Nothing saved yet", 16, 700, on, Modifier.padding(top = 14.dp))
            Txt("Use Save under a dua to keep it here.", 14, 500, mut, Modifier.padding(top = 6.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 20.dp, bottom = 20.dp)) {
        itemsIndexed(list, key = { _, d -> d.number }) { i, d ->
            ListRow(
                p, d.title, d.group, { onOpen(list, i) }, first = i == 0, last = i == list.lastIndex, titleLines = 2, chevron = false,
                lead = { IconTile(p, MIcon.BOOKMARK, tint = Tint.bookmark) },
                trail = { RemoveButton(p, d.title) { onToggle(d.number) } },
            )
        }
    }
}

@Composable
private fun DuaSettingsTab(p: Pal, translit: Boolean, arSize: Int, short: Boolean, onShort: (Boolean) -> Unit, onTranslit: (Boolean) -> Unit, onSize: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    Column(Modifier.fillMaxSize().sheetFade(Color(p.bg)).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Txt("Text size", 16, 600, on)
            // Small, Medium or Large, as in the Hadith sheet (the Arabic is 22, 24 or 32 sp)
            SlideSwitch(p, listOf("Small", "Medium", "Large"), if (arSize <= 22) 0 else if (arSize <= 28) 1 else 2) { onSize(listOf(22, 24, 32)[it]) }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f))) { MoreInSettings(p, "dua", "Transliteration, hide the narration, keep the screen on") }
    }
}
