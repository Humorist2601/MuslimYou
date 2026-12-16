package com.ay.muslimyou

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private fun hPrefs(c: Context) = c.getSharedPreferences("hadith", Context.MODE_PRIVATE)
private data class HOpen(val id: String, val index: Int)

/** What you stopped at: the collection and the hadith's place in it ("bukhari:24"), or null. */
private fun lastRead(c: Context): HOpen? = hPrefs(c).getString("last", null)?.split(":")?.let { if (it.size == 2) it[1].toIntOrNull()?.let { n -> HOpen(it[0], n) } else null }

private fun savedKeys(c: Context): Set<String> = hPrefs(c).getStringSet("bm", emptySet()) ?: emptySet()

/**
 * The Hadith tab of the home rail: its home (search, where you stopped, the eight collections, the hadith of the day) and a reader that opens
 * from it with one hadith a page. Going back works as everywhere (ReaderHost.kt).
 */
@Composable
fun HadithPage(p: Pal, bottomPad: Int = 0, onReader: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(HadithData.isLoaded) }
    LaunchedEffect(Unit) { if (!ready) { withContext(Dispatchers.Default) { HadithData.load(context) }; ready = true } }
    var open by remember { mutableStateOf<HOpen?>(null) }
    var tick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    ReaderHost(
        base = p, readerOpen = open != null, onBarHidden = onReader, onBackStart = { tick++ }, onClosed = { open = null },
        home = { HadithHome(p, ready, tick, bottomPad) { open = it } },
        reader = { open?.let { o -> androidx.compose.runtime.key(o) { HadithReader(p, o.id, o.index) { id, i -> open = HOpen(id, i) } } } },
    )
}

@Composable
private fun HadithHome(p: Pal, ready: Boolean, tick: Int, bottomPad: Int, onOpen: (HOpen) -> Unit) {
    val context = LocalContext.current
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    LightStatusBar(bg.luminance() > 0.5f)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val open: (HOpen) -> Unit = { keyboard?.hide(); focus.clearFocus(); onOpen(it) }
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<HHit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    val last = remember(tick, ready) { lastRead(context) }
    val q = query.trim()
    val goto = remember(q, ready) { if (ready) HadithData.parseGoto(q) else null }
    LaunchedEffect(q, ready) {
        hits = emptyList()
        if (!ready || q.length < 3 || goto != null) { searching = false; return@LaunchedEffect }
        searching = true
        kotlinx.coroutines.delay(350)
        hits = HadithData.search(context, q)
        searching = false
    }
    Box(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll).statusBarsPadding().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt("Hadith", 34, 700, on, Modifier.weight(1f))
                Text("الحديث", style = TextStyle(color = mut, fontSize = 24.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
            }
            ChipSearch(query, { query = it }, "Go to Bukhari 1, or search a word", p) {
                goto?.let { (c, n) -> HadithData.find(context, c, n)?.let { i -> open(HOpen(c.id, i)) } }
            }
            if (q.isNotEmpty()) {
                val g = goto
                if (g != null) {
                    val idx = HadithData.find(context, g.first, g.second)
                    if (idx != null) HadithRow(p, "Go to ${g.first.name} ${g.second}", "Opens that hadith") { open(HOpen(g.first.id, idx)) }
                    else Txt("${g.first.name} has no hadith ${g.second}", 14, 500, mut, Modifier.padding(8.dp, 16.dp))
                } else if (q.length < 3) {
                    Txt("Type three letters or more to search the English", 14, 500, mut, Modifier.padding(8.dp, 16.dp))
                } else if (hits.isEmpty()) {
                    Txt(if (searching) "Searching…" else "No hadith has \"$q\"", 14, 500, mut, Modifier.padding(8.dp, 16.dp))
                } else {
                    hits.forEach { h -> HadithRow(p, h.c.name + " " + (HadithData.get(context, h.c, h.index)?.number ?: ""), h.snippet) { open(HOpen(h.c.id, h.index)) } }
                    if (hits.size >= 40) Txt("Showing the first 40. Add a word to narrow it.", 12, 500, mut, Modifier.padding(8.dp, 10.dp))
                }
            } else if (!ready) {
                Box(Modifier.height(200.dp))
            } else {
                val lc = last?.let { HadithData.byId(it.id) }
                if (last != null && lc != null) ContinueCard(p, lc, last.index) { open(last) }
                Txt("Collections", 18, 700, on, Modifier.padding(start = 8.dp, top = 18.dp, bottom = 6.dp))
                HadithData.collections.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { c -> CollectionTile(p, c, Modifier.weight(1f)) { open(HOpen(c.id, 0)) } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Box(Modifier.height(18.dp))
                HadithCard(Daily.hadith(context, LocalDate.now()), p)
            }
            Box(Modifier.height((bottomPad + 24).dp))
        }
        // the title scrolls with the page, so the strip at the top takes the long press
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().height(72.dp).longPressToTop { scope.launch { scroll.animateScrollTo(0) } })
    }
}

@Composable
private fun HadithRow(p: Pal, title: String, sub: String, onClick: () -> Unit) {
    val on = Color(p.on)
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(22.dp)).background(Color(p.card)).clickable { onClick() }.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Txt(title, 15, 700, Color(p.pri))
        Txt(sub, 14, 400, on, Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun ContinueCard(p: Pal, c: HCollection, index: Int, onClick: () -> Unit) {
    val context = LocalContext.current
    val onPri = Color(p.onPri)
    val item by produceState<HItem?>(null, c, index) { value = withContext(Dispatchers.IO) { HadithData.get(context, c, index) } }
    val sec = c.secs[HadithData.secOf(c, index)]
    Box(Modifier.padding(top = 4.dp).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Color(p.pri)).clickable { onClick() }) {
        Column(Modifier.padding(24.dp)) {
            Txt("Continue reading", 13, 600, onPri.copy(alpha = 0.8f))
            Txt(c.name, 28, 700, onPri, Modifier.padding(top = 2.dp))
            Txt("${sec.name} · Hadith ${item?.number ?: ""}", 14, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
            Text(
                item?.ar ?: "", Modifier.padding(top = 16.dp).fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = onPri.copy(alpha = 0.92f), fontSize = 20.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl),
            )
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(onPri.copy(alpha = 0.22f))) {
                    Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth((index + 1f) / c.count).height(6.dp).clip(CircleShape).background(onPri))
                }
                Box(Modifier.padding(start = 18.dp).size(52.dp).clip(CircleShape).background(onPri), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(24.dp)) { drawChevronRight(Color(p.pri)) }
                }
            }
            Txt("${index + 1} of ${"%,d".format(c.count)} hadith", 12, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun CollectionTile(p: Pal, c: HCollection, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(26.dp)).background(Color(p.card)).clickable { onClick() }.padding(horizontal = 18.dp, vertical = 18.dp)) {
        Txt(c.name, 16, 700, Color(p.on), Modifier.height(44.dp))
        Txt("%,d hadith".format(c.count), 13, 500, Color(p.mut), Modifier.padding(top = 6.dp))
    }
}

/** English "Narrated X:" at the start, split from the text. */
private val NARRATOR = Regex("""^\s*((?:It was )?[Nn]arrated\b[^:\n]{1,140}):\s*""")

@Composable
private fun HadithReader(p: Pal, id: String, start: Int, onSwitch: (String, Int) -> Unit) {
    val context = LocalContext.current
    val c = remember(id) { HadithData.byId(id) } ?: return
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    LightStatusBar(bg.luminance() > 0.5f)
    val prefs = remember { hPrefs(context) }
    var saved by remember { mutableStateOf(savedKeys(context)) }
    val pager = rememberPagerState(initialPage = start.coerceIn(0, c.count - 1)) { c.count }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var sheet by remember { mutableStateOf(false) }
    val page = pager.currentPage
    val sec = c.secs[HadithData.secOf(c, page)]
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { prefs.edit().putString("last", "$id:$it").apply() }
    }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
    val key = "$id:$page"
    val isSaved = key in saved
    fun toggle(k: String) {
        saved = if (k in saved) saved - k else saved + k
        prefs.edit().putStringSet("bm", saved).apply()
    }
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(on.copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.clickable { back?.onBackPressed() },
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Txt(c.name, 17, 700, on, Modifier.fillMaxWidth())
                Txt(sec.name, 12, 500, mut, Modifier.fillMaxWidth())
            }
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(if (isSaved) Color(p.pri) else on.copy(alpha = 0.1f))
                    .semantics { contentDescription = if (isSaved) "Remove from saved" else "Save" }.clickable { toggle(key) },
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(20.dp)) { drawMIcon(MIcon.BOOKMARK, if (isSaved) Color(p.onPri) else on, filled = isSaved) } }
        }
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(on.copy(alpha = 0.12f))) {
            Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth((page + 1f) / c.count).height(3.dp).clip(CircleShape).background(Color(p.pri)))
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 12.dp, reverseLayout = true, beyondViewportPageCount = 0) { i ->
                val item by produceState<HItem?>(null, c, i) { value = withContext(Dispatchers.IO) { HadithData.get(context, c, i) } }
                HadithPageCard(p, c, i, item, "$id:$i" in saved, onSave = { toggle("$id:$i") })
            }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(90.dp).androidxFade(bg))
            Box(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp).clip(RoundedCornerShape(50))
                    .background(androidx.compose.ui.graphics.lerp(bg, on, 0.12f)).clickable { sheet = true }.padding(horizontal = 20.dp, vertical = 12.dp),
            ) { Txt("Hadith ${"%,d".format(page + 1)} of ${"%,d".format(c.count)} · tap to go to", 14, 600, on) }
        }
    }
    if (sheet) HadithSheet(p, c, page, saved, onJump = { i -> sheet = false; scope.launch { pager.scrollToPage(i) } }, onOpen = { cid, i -> sheet = false; onSwitch(cid, i) }, onClose = { sheet = false })
}

private fun Modifier.androidxFade(bg: Color): Modifier = this.then(Modifier.background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(bg.copy(alpha = 0f), bg))))

@Composable
private fun HadithPageCard(p: Pal, c: HCollection, index: Int, item: HItem?, saved: Boolean, onSave: () -> Unit) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(p.card)).padding(20.dp)) {
            if (item == null) { Box(Modifier.height(240.dp)); return@Column }
            val m = NARRATOR.find(item.en)
            val narrator = m?.groupValues?.get(1)?.replace(Regex("^(It was )?[Nn]arrated( by)?\\s*"), "")?.trim()
            val english = if (m != null) item.en.substring(m.range.last + 1).trim() else item.en.trim()
            val ref = "${c.name} ${item.number}"
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HChip(p, "Hadith ${item.number}", false)
                if (item.grade.isNotBlank()) HChip(p, item.grade.replaceFirstChar { it.uppercase() }, true)
            }
            Text(
                item.ar, Modifier.padding(top = 18.dp).fillMaxWidth(),
                style = TextStyle(color = on, fontSize = 22.sp, lineHeight = 42.sp, fontFamily = IndoPak, textAlign = TextAlign.Right, textDirection = TextDirection.Rtl),
            )
            Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(1.dp).background(on.copy(alpha = 0.12f)))
            if (!narrator.isNullOrBlank()) Txt("Narrated by $narrator", 13, 600, mut, Modifier.padding(bottom = 6.dp))
            Txt(english, 16, 400, on, Modifier.fillMaxWidth())
            Txt(ref, 13, 600, Color(p.pri), Modifier.padding(top = 14.dp))
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DuaAction(p, if (saved) "Saved" else "Save", saved, { c2 -> drawMIcon(MIcon.BOOKMARK, c2, filled = saved) }, onSave)
                DuaAction(p, "Copy", false, { c2 -> drawMIcon(MIcon.CONTENT_COPY, c2) }, {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Hadith", shareText(item, ref, english, narrator)))
                    android.widget.Toast.makeText(context, "Copied", android.widget.Toast.LENGTH_SHORT).show()
                })
                DuaAction(p, "Share", false, { c2 -> drawMIcon(MIcon.SHARE, c2) }, {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(item, ref, english, narrator))
                    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                })
            }
        }
        Box(Modifier.height(130.dp))
    }
}

private fun shareText(item: HItem, ref: String, english: String, narrator: String?): String =
    item.ar + "\n\n" + (if (!narrator.isNullOrBlank()) "Narrated by $narrator\n" else "") + english + "\n\n" + ref

@Composable
private fun HChip(p: Pal, text: String, accent: Boolean) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (accent) Color(p.pri).copy(alpha = 0.18f) else Color(p.on).copy(alpha = 0.09f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Txt(text, 13, 700, if (accent) Color(p.pri) else Color(p.on))
    }
}

private val HADITH_SHEET_ITEMS = listOf(BarItem("Books", MIcon.FORMAT_LIST_NUMBERED), BarItem("Number", MIcon.SEARCH), BarItem("Saved", MIcon.BOOKMARK))

/** Where to go: the books of this collection, a number, and what you saved. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HadithSheet(p: Pal, c: HCollection, page: Int, saved: Set<String>, onJump: (Int) -> Unit, onOpen: (String, Int) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    var tab by remember { mutableStateOf(0) }
    ModalBottomSheet(onDismissRequest = onClose, shape = SheetShape, sheetState = rememberFullSheetState(), containerColor = Color(p.bg), contentColor = on) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.66f).navigationBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> {
                        val cur = HadithData.secOf(c, page)
                        val ls = rememberLazyListState(initialFirstVisibleItemIndex = (cur - 2).coerceAtLeast(0))
                        LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), state = ls, contentPadding = PaddingValues(12.dp, 20.dp, 12.dp, 20.dp)) {
                            itemsIndexed(c.secs) { k, s ->
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (k == cur) Color(p.pri).copy(alpha = 0.16f) else Color.Transparent)
                                        .clickable { onJump(s.start) }.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Txt(s.name, 15, 600, on)
                                        Txt("Hadith ${s.first}–${s.last}", 12, 500, mut)
                                    }
                                    Txt("${s.count}", 13, 500, mut)
                                }
                            }
                        }
                    }
                    1 -> {
                        var num by remember { mutableStateOf("") }
                        var bad by remember { mutableStateOf(false) }
                        val go = {
                            val i = HadithData.find(context, c, num)
                            if (i == null) { bad = true } else { onJump(i) }
                        }
                        Column(Modifier.fillMaxSize().padding(24.dp)) {
                            Txt("Go to a hadith number in ${c.name}", 15, 600, on)
                            Box(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(on.copy(alpha = 0.08f)).padding(horizontal = 18.dp, vertical = 16.dp)) {
                                BasicTextField(
                                    num, { num = it.filter { ch -> ch.isDigit() || ch == '.' }; bad = false }, singleLine = true,
                                    textStyle = TextStyle(color = on, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                                    cursorBrush = SolidColor(Color(p.pri)),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = androidx.compose.ui.text.input.ImeAction.Go),
                                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { go() }),
                                    modifier = Modifier.fillMaxWidth(),
                                    decorationBox = { inner -> if (num.isEmpty()) Txt("1 to ${c.secs.last().last}", 20, 600, mut); inner() },
                                )
                            }
                            if (bad) Txt("${c.name} has no hadith $num", 13, 500, mut, Modifier.padding(top = 10.dp))
                            Box(Modifier.padding(top = 16.dp).clip(RoundedCornerShape(50)).background(Color(p.pri)).clickable { go() }.padding(horizontal = 26.dp, vertical = 13.dp)) {
                                Txt("Go", 15, 700, Color(p.onPri))
                            }
                        }
                    }
                    else -> {
                        val list = remember(saved) {
                            saved.mapNotNull { k -> k.split(":").let { if (it.size == 2) HadithData.byId(it[0])?.let { cc -> it[1].toIntOrNull()?.let { n -> cc to n } } else null } }
                                .sortedWith(compareBy({ HadithData.collections.indexOf(it.first) }, { it.second }))
                        }
                        if (list.isEmpty()) Txt("Nothing saved yet. Tap the bookmark on a hadith.", 14, 500, mut, Modifier.padding(24.dp))
                        LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(12.dp, 20.dp, 12.dp, 20.dp)) {
                            itemsIndexed(list) { _, (cc, n) ->
                                val it2 = remember(cc, n) { HadithData.get(context, cc, n) }
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable { onOpen(cc.id, n) }.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Txt("${cc.name} ${it2?.number ?: ""}", 14, 700, Color(p.pri))
                                    Txt((it2?.en ?: "").replace(NARRATOR, ""), 14, 400, on, Modifier.padding(top = 2.dp).fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                PillBar(p, HADITH_SHEET_ITEMS, tab, null, onSelect = { tab = it })
            }
        }
    }
}
