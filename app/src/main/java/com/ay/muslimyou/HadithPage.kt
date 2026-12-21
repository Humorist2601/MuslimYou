package com.ay.muslimyou

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    // the hadith of the day on the Namaz page asks for its hadith: taken once this page is the one on screen
    val pageActive = LocalPageActive.current
    LaunchedEffect(HadithOpen.pending, pageActive, ready) {
        val src = HadithOpen.pending
        if (src != null && pageActive && ready) {
            HadithOpen.pending = null
            val t = HadithData.parseSource(src)
            val c = t?.let { HadithData.byId(it.first) }
            val i = if (t != null && c != null) withContext(Dispatchers.IO) { HadithData.find(context, c, t.second) } else null
            if (c != null && i != null) open = HOpen(c.id, i)
        }
    }
    ReaderHost(
        base = p, readerOpen = open != null, onBarHidden = onReader, onBackStart = { tick++ }, onClosed = { open = null },
        home = { HadithHome(p, ready, tick, bottomPad) { open = it } },
        reader = { open?.let { o -> androidx.compose.runtime.key(o) { HadithListFirst(p, o.id, o.index) { id, i -> open = HOpen(id, i) } } } },
    )
}

private val ARABIC_NAMES = mapOf(
    "bukhari" to "صحيح البخاري", "muslim" to "صحيح مسلم", "abudawud" to "سنن أبي داود", "tirmidhi" to "جامع الترمذي",
    "nasai" to "سنن النسائي", "ibnmajah" to "سنن ابن ماجه", "malik" to "موطأ مالك", "nawawi" to "الأربعون النووية",
    "riyad" to "رياض الصالحين", "qudsi" to "الأربعون القدسية",
)

@Composable
private fun HadithHome(p: Pal, ready: Boolean, tick: Int, bottomPad: Int, onOpen: (HOpen) -> Unit) {
    val context = LocalContext.current
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    LightStatusBar(bg.luminance() > 0.5f)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(ToTop.tick) { if (ToTop.tick > 0 && ToTop.page == 2) scroll.smoothToTop() }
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
    // laid out as the Dua and Quran homes are: a fixed title row that fades into the list, then the list with 20 dp sides
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().zIndex(1f).longPressToTop { scope.launch { scroll.smoothToTop() } }
                    .drawBehind {
                        val fade = 28.dp.toPx()
                        translate(top = size.height) { drawRect(edgeFadeBrush(bg, solidAtBottom = false, height = fade), size = Size(size.width, fade)) }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(12.dp))
                Txt("Hadith", 26, 700, on, Modifier.weight(1f))
                Text("الحديث", Modifier.padding(end = 12.dp), style = TextStyle(color = mut, fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(top = 10.dp)) {
                ChipSearch(query, { query = it }, "Go to Bukhari 1, or search a word", p) {
                    goto?.let { (c, n) -> HadithData.find(context, c, n)?.let { i -> open(HOpen(c.id, i)) } }
                }
                if (q.isNotEmpty()) {
                    val g = goto
                    if (g != null) {
                        val idx = HadithData.find(context, g.first, g.second)
                        if (idx != null) HadithRow(p, "Go to ${g.first.name} ${g.second}", "Opens that hadith") { open(HOpen(g.first.id, idx)) }
                        else Txt("${g.first.name} has no hadith ${g.second}", 16, 500, mut, Modifier.padding(24.dp, 20.dp))
                    } else if (q.length < 3) {
                        Txt("Type three letters or more to search the English", 16, 500, mut, Modifier.padding(24.dp, 20.dp))
                    } else if (hits.isEmpty()) {
                        Txt(if (searching) "Searching…" else "No hadith has \"$q\"", 14, 500, mut, Modifier.padding(24.dp, 20.dp))
                    } else {
                        // the hadith numbers in the titles are read in the background, so a long list never stalls the keyboard
                        val titles by produceState(emptyList<String>(), hits) { value = withContext(Dispatchers.IO) { hits.map { h -> h.c.name + " " + (HadithData.get(context, h.c, h.index)?.number ?: "") } } }
                        hits.forEachIndexed { n, h -> HadithRow(p, titles.getOrNull(n) ?: h.c.name, h.snippet) { open(HOpen(h.c.id, h.index)) } }
                        if (hits.size >= 40) Txt("Showing the first 40. Add a word to narrow it.", 12, 500, mut, Modifier.padding(24.dp, 10.dp))
                    }
                } else if (!ready) {
                    Box(Modifier.height(200.dp))
                } else {
                    val lc = last?.let { HadithData.byId(it.id) }
                    if (last != null && lc != null) ContinueCard(p, lc, last.index) { open(last) }
                    Txt("Collections", 14, 600, mut, Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp))
                    HadithData.collections.chunked(2).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { c -> CollectionTile(p, c, Modifier.weight(1f)) { open(HOpen(c.id, -1)) } }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Box(Modifier.height((bottomPad + 28).dp).navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun HadithRow(p: Pal, title: String, sub: String, onClick: () -> Unit) {
    val on = Color(p.on)
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(on.copy(alpha = 0.07f)).pressClick(0.98f) { onClick() }.padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Txt(title, 16, 600, on)
        Text(sub, Modifier.padding(top = 4.dp), maxLines = 3, overflow = TextOverflow.Ellipsis, style = TextStyle(color = Color(p.mut), fontSize = 14.sp, fontFamily = Sans))
    }
}

/** Where you stopped: the Dua hero card's build (36 dp corners, press squeeze, cookie button), with the progress bar filling from the right. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContinueCard(p: Pal, c: HCollection, index: Int, onClick: () -> Unit) {
    val context = LocalContext.current
    val onPri = Color(p.onPri)
    val item by produceState<HItem?>(null, c, index) { value = withContext(Dispatchers.IO) { HadithData.get(context, c, index) } }
    val sec = c.secs[HadithData.secOf(c, index)]
    val press = rememberPressFeel(rest = 32.dp, held = 16.dp, bumps = 9, squeezeTo = 0.98f)
    Box(
        with(press) { Modifier.padding(horizontal = 16.dp, vertical = 10.dp).squeeze().fillMaxWidth() }
            .clip(RoundedCornerShape(press.corner)).background(Color(p.pri))
            .clickable(interactionSource = press.interaction, indication = null, onClick = onClick),
    ) {
        // the book's own Arabic name, large and faint, as the card's watermark (as the Quran card has the surah's calligraphy)
        Text(
            ARABIC_NAMES[c.id] ?: "", Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 62.dp), maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
            // the card colour mixed with the text colour, not the text colour at 13% alpha: the font's strokes overlap, and see-through they show as dark seams
            style = TextStyle(color = androidx.compose.ui.graphics.lerp(Color(p.pri), onPri, 0.13f), fontSize = 64.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Right),
        )
        Column(Modifier.padding(24.dp)) {
            Txt("Continue reading", 14, 600, onPri.copy(alpha = 0.8f))
            Txt(c.name, 26, 700, onPri, Modifier.padding(top = 2.dp))
            Txt("${sec.name} · Hadith ${item?.number ?: ""}", 14, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
            Text(
                item?.ar ?: "", Modifier.padding(top = 18.dp).fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = onPri, fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl),
            )
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(onPri.copy(alpha = 0.22f))) {
                    Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth((index + 1f) / c.count).height(6.dp).clip(CircleShape).background(onPri))
                }
                Box(
                    Modifier.padding(start = 18.dp).size(56.dp).graphicsLayer { rotationZ = press.turn }
                        .clip(androidx.compose.material3.MaterialShapes.Cookie9Sided.toShape()).background(onPri),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ = -press.turn }) { drawChevronRight(Color(p.pri)) }
                }
            }
            Txt("${index + 1} of ${"%,d".format(c.count)} hadith", 12, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
        }
    }
}

/** The names tiles' build: the Arabic name at the top, the English and the count under it with the round go button. */
@Composable
private fun CollectionTile(p: Pal, c: HCollection, modifier: Modifier, onClick: () -> Unit) {
    val on = Color(p.on)
    val haptic = LocalHapticFeedback.current
    Column(
        modifier.clip(RoundedCornerShape(28.dp)).background(on.copy(alpha = 0.07f))
            .pressClick(0.96f) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }
            .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
    ) {
        Text(
            ARABIC_NAMES[c.id] ?: "", Modifier.fillMaxWidth().heightIn(min = 58.dp), maxLines = 1, overflow = TextOverflow.Visible,
            style = TextStyle(color = on, fontSize = 24.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Right),
        )
        Text(c.name, Modifier.padding(top = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = on, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = Sans))
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("%,d hadith".format(c.count), 12, 500, Color(p.mut), Modifier.weight(1f))
            Box(Modifier.size(28.dp).clip(CircleShape).background(Color(p.pri)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(16.dp)) { drawChevronRight(Color(p.onPri)) }
            }
        }
    }
}

/** English "Narrated X:" at the start, split from the text. */
private val NARRATOR = Regex("""^\s*((?:It was )?[Nn]arrated\b[^:\n]{1,140}):\s*""")

/** A collection opens on its list of books first, then the hadith one a page, like the Duas. [start] >= 0 opens that hadith at once. */
@Composable
private fun HadithListFirst(p: Pal, id: String, start: Int, onSwitch: (String, Int) -> Unit) {
    val c = remember(id) { HadithData.byId(id) } ?: return
    var chosen by remember { mutableStateOf(if (start >= 0) start else null) }
    // the list is a home and the hadith page a reader over it: going back from the page follows the finger
    ReaderHost(
        base = p, readerOpen = chosen != null, onBarHidden = {}, onClosed = { chosen = null },
        home = {
            val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            val on = Color(p.on)
            Column(Modifier.fillMaxSize().background(Color(p.bg)).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.pressClick(0.9f) { back?.onBackPressed() },
                        contentAlignment = Alignment.Center,
                    ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
                }
                HadithBooks(p, c, -1) { chosen = it }
            }
        },
        reader = { chosen?.let { i -> HadithReader(p, id, i, onSwitch) } },
    )
}

/** The books of a collection as the Dua list shows its duas: title and count, a search box, a number circle, the range, and the book's size on the right. */
@Composable
private fun HadithBooks(p: Pal, c: HCollection, current: Int, onPick: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = remember(c, q) { c.secs.withIndex().filter { (_, s) -> q.isEmpty() || s.name.lowercase().contains(q) } }
    val ls = rememberLazyListState(initialFirstVisibleItemIndex = (current - 2).coerceAtLeast(0))
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
            Txt(c.name, 16, 700, on, Modifier.weight(1f))
            Txt("${c.secs.size} books · ${"%,d".format(c.count)} hadith", 12, 500, mut)
        }
        ChipSearch(query, { query = it }, "Search the books", p, compact = true) { shown.firstOrNull()?.let { onPick(it.value.start) } }
        if (shown.isEmpty()) Txt("No book here matches \"$query\"", 14, 500, mut, Modifier.padding(horizontal = 24.dp, vertical = 20.dp))
        LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), state = ls, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 20.dp)) {
            items(shown, key = { it.index }) { (k, s) ->
                val cur = k == current
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (cur) Color(p.pri).copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onPick(s.start) }.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(if (cur) Color(p.pri) else on.copy(alpha = 0.09f)), contentAlignment = Alignment.Center) {
                        Txt("${k + 1}", 14, 700, if (cur) Color(p.onPri) else on.copy(alpha = 0.8f))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(s.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = TextStyle(color = on, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = Sans))
                        Text("Hadith ${s.first}–${s.last}", maxLines = 1, style = TextStyle(color = mut, fontSize = 12.sp, fontFamily = Sans))
                    }
                    Text("${s.count}", Modifier.padding(start = 10.dp), style = TextStyle(color = on.copy(alpha = 0.75f), fontSize = 14.sp, fontFamily = Sans, textAlign = TextAlign.Right))
                }
            }
        }
    }
}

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
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { prefs.edit().putString("last", "$id:$it").apply() } }
    val keepOn = Prefs.bool("hadith", "keepon", false)
    val hview = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(keepOn) { hview.keepScreenOn = keepOn; onDispose { hview.keepScreenOn = false } }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
    fun toggle(k: String) {
        saved = if (k in saved) saved - k else saved + k
        prefs.edit().putStringSet("bm", saved).apply()
    }
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.pressClick(0.9f) { back?.onBackPressed() },
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Txt(c.name, 20, 600, on)
                Txt("${page + 1} of ${"%,d".format(c.count)}", 12, 500, mut)
            }
        }
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(on.copy(alpha = 0.12f))) {
            Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth((page + 1f) / c.count).height(3.dp).clip(CircleShape).background(Color(p.pri)))
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 12.dp, reverseLayout = true, beyondViewportPageCount = 0) { i ->
                val item by produceState<HItem?>(null, c, i) { value = withContext(Dispatchers.IO) { HadithData.get(context, c, i) } }
                HadithPageCard(p, c, HadithData.secOf(c, i).let { c.secs[it].name }, item, "$id:$i" in saved, onSave = { toggle("$id:$i") })
            }
            // the card runs to the bottom and fades under the controls
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(170.dp).drawBehind { drawRect(edgeFadeBrush(bg, solidAtBottom = true)) })
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).width(290.dp)
                    .clip(RoundedCornerShape(32.dp)).background(androidx.compose.ui.graphics.lerp(bg, on, 0.12f)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuaRound(p, null, "Previous hadith", page > 0, false) { scope.launch { pager.animateScrollToPage(page - 1) } }
                val cur by produceState<HItem?>(null, c, page) { value = withContext(Dispatchers.IO) { HadithData.get(context, c, page) } }
                Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.1f)).clickable { sheet = true }, contentAlignment = Alignment.Center) {
                    Txt("No. ${cur?.number ?: ""}", 16, 700, on)
                }
                DuaRound(p, null, "Next hadith", page < c.count - 1, true) { scope.launch { pager.animateScrollToPage(page + 1) } }
                DuaRound(p, MIcon.FORMAT_LIST_NUMBERED, "Books, go to a number and saved", true, false) { sheet = true }
            }
        }
    }
    if (sheet) HadithSheet(p, c, page, saved, onJump = { i -> sheet = false; scope.launch { pager.scrollToPage(i) } }, onOpen = { cid, i -> sheet = false; onSwitch(cid, i) }, onClose = { sheet = false })
}

@Composable
private fun HadithPageCard(p: Pal, c: HCollection, section: String, item: HItem?, saved: Boolean, onSave: () -> Unit) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    val scroll = androidx.compose.foundation.rememberScrollState()
    // as in the dua reader: the title sits on the page, then a separate card for each thing to read
    Column(
        Modifier.fillMaxSize().scrollThumb(scroll, on).verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (item == null) return@Column
        val m = NARRATOR.find(item.en)
        val narrator = m?.groupValues?.get(1)?.replace(Regex("^(It was )?[Nn]arrated( by)?\\s*"), "")?.trim()
        val english = if (m != null) item.en.substring(m.range.last + 1).trim() else item.en.trim()
        val ref = "${c.name} ${item.number}"
        val lang = Prefs.int("hadith", "lang", 2) // 0 Arabic, 1 English, 2 both
        val grow = floatArrayOf(0.9f, 1f, 1.15f)[Prefs.int("hadith", "size", 1).coerceIn(0, 2)]
        Row(Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("Hadith ${item.number}", 20, 700, on, Modifier.weight(1f))
            if (item.grade.isNotBlank() && Prefs.bool("hadith", "grade", true)) HChip(p, item.grade.replaceFirstChar { it.uppercase() }, true)
        }
        Txt(section, 14, 500, mut, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 2.dp))
        // Save, Copy and Share go at the foot of the last card
        val actions: @Composable () -> Unit = {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DuaAction(p, if (saved) "Saved" else "Save", saved, { c2 -> drawMIcon(MIcon.BOOKMARK, c2, saved) }, onSave)
                DuaAction(p, "Copy", false, { c2 -> drawMIcon(MIcon.CONTENT_COPY, c2) }, {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Hadith", shareText(item, ref, english, narrator)))
                    android.widget.Toast.makeText(context, "Copied", android.widget.Toast.LENGTH_SHORT).show()
                })
                // as in the Quran: tap shares the text, hold shares it as a picture
                DuaAction(p, "Share", false, { c2 -> drawMIcon(MIcon.SHARE, c2) }, {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(item, ref, english, narrator))
                    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }, {
                    val body = (if (!narrator.isNullOrBlank()) "Narrated by $narrator. " else "") + english
                    val short = if (body.length > 650) body.take(650).trimEnd() + "\u2026" else body
                    ShareCard.share(context, if (item.ar.length <= 380) item.ar else "", listOf(ShareCard.Part(short, false)), ref, null)
                })
            }
        }
        val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 22.dp, vertical = 20.dp)
        if (lang != 1) Column(card) {
            Text(
                item.ar, Modifier.fillMaxWidth().padding(bottom = 4.dp),
                style = TextStyle(color = on, fontSize = (22 * grow).sp, lineHeight = (42 * grow).sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center),
            )
            if (lang == 0) { Txt(ref, 14, 700, mut, Modifier.padding(top = 10.dp)); actions() }
        }
        if (lang != 0) Column(card) {
            if (!narrator.isNullOrBlank()) Text("Narrated by $narrator", Modifier.padding(bottom = 10.dp), style = TextStyle(color = mut, fontSize = (14 * grow).sp, lineHeight = (21 * grow).sp, fontFamily = Sans, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
            Text(english, Modifier.padding(bottom = 10.dp), style = TextStyle(color = on.copy(alpha = 0.92f), fontSize = (16 * grow).sp, lineHeight = (24 * grow).sp, fontFamily = Sans))
            Txt(ref, 14, 700, mut)
            actions()
        }
    }
}

private fun shareText(item: HItem, ref: String, english: String, narrator: String?): String =
    item.ar + "\n\n" + (if (!narrator.isNullOrBlank()) "Narrated by $narrator\n" else "") + english + "\n\n" + ref

@Composable
private fun HChip(p: Pal, text: String, accent: Boolean) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (accent) Color(p.pri).copy(alpha = 0.18f) else Color(p.on).copy(alpha = 0.09f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Txt(text, 14, 700, if (accent) Color(p.pri) else Color(p.on))
    }
}

private val HADITH_SHEET_ITEMS = listOf(BarItem("Books", MIcon.FORMAT_LIST_NUMBERED), BarItem("Number", MIcon.SEARCH), BarItem("Saved", MIcon.BOOKMARK), BarItem("Settings", MIcon.TUNE))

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
                    0 -> HadithBooks(p, c, HadithData.secOf(c, page), onJump)
                    1 -> {
                        var num by remember { mutableStateOf("") }
                        var bad by remember { mutableStateOf(false) }
                        val go = {
                            val i = HadithData.find(context, c, num)
                            if (i == null) { bad = true } else { onJump(i) }
                        }
                        Column(Modifier.fillMaxSize().padding(24.dp)) {
                            Txt("Go to a hadith number in ${c.name}", 16, 600, on)
                            Box(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.08f)).padding(horizontal = 26.dp, vertical = 16.dp)) {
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
                            if (bad) Txt("${c.name} has no hadith $num", 14, 500, mut, Modifier.padding(top = 10.dp))
                            Box(Modifier.padding(top = 16.dp).clip(RoundedCornerShape(50)).background(Color(p.pri)).clickable { go() }.padding(horizontal = 26.dp, vertical = 13.dp)) {
                                Txt("Go", 16, 700, Color(p.onPri))
                            }
                        }
                    }
                    3 -> Column(
                        Modifier.fillMaxSize().sheetFade(Color(p.bg)).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Txt("Text size", 16, 600, on)
                            SlideSwitch(p, listOf("Small", "Medium", "Large"), Prefs.int("hadith", "size", 1).coerceIn(0, 2)) { Prefs.setInt("hadith", "size", it) }
                        }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Txt("Language", 16, 600, on)
                            SlideSwitch(p, listOf("Arabic", "English", "Both"), Prefs.int("hadith", "lang", 2).coerceIn(0, 2)) { Prefs.setInt("hadith", "lang", it) }
                        }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f))) { MoreInSettings(p, "hadith", "Show the grade, keep the screen on, clear saved") }
                    }
                    else -> {
                        val list = remember(saved) {
                            saved.mapNotNull { k -> k.split(":").let { if (it.size == 2) HadithData.byId(it[0])?.let { cc -> it[1].toIntOrNull()?.let { n -> cc to n } } else null } }
                                .sortedWith(compareBy({ HadithData.collections.indexOf(it.first) }, { it.second }))
                        }
                        if (list.isEmpty()) Txt("Nothing saved yet. Tap the bookmark on a hadith.", 14, 500, mut, Modifier.padding(24.dp))
                        LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(12.dp, 20.dp, 12.dp, 20.dp)) {
                            itemsIndexed(list) { _, (cc, n) ->
                                val it2 by produceState<HItem?>(null, cc, n) { value = withContext(Dispatchers.IO) { HadithData.get(context, cc, n) } }
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable { onOpen(cc.id, n) }.padding(horizontal = 12.dp, vertical = 10.dp)) {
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
