package com.ay.muslimyou

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.snapshotFlow
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun duaPrefs(c: Context) = c.getSharedPreferences("dua", Context.MODE_PRIVATE)
private fun savedNumbers(c: Context): Set<String> = HashSet(duaPrefs(c).getStringSet("bm", emptySet()) ?: emptySet())
private fun savedDuas(c: Context): List<Dua> = savedNumbers(c).mapNotNull { DuaData.byNumber(it) }.sortedBy { DuaData.all.indexOf(it) }
private fun toggleSaved(c: Context, number: String): Set<String> {
    val s = savedNumbers(c).toMutableSet()
    if (!s.add(number)) s.remove(number)
    duaPrefs(c).edit().putStringSet("bm", s).apply()
    return s
}

/** start -1 means: show the list of duas first (a category, a situation, Saved); 0 or more opens that dua straight away. */
private class DuaOpen(val list: List<Dua>, val title: String, val start: Int)

/** A list page first, then the reader on the dua you tap. Back from the reader returns to the list. */
@Composable
private fun DuaListFirst(p: Pal, o: DuaOpen, onSwitch: (List<Dua>, String, Int) -> Unit) {
    var chosen by remember { mutableStateOf(if (o.start >= 0) o.start else null) }
    // the list is a home and the dua page a reader over it, so going back from the page follows the finger like every other reader
    ReaderHost(
        base = p, readerOpen = chosen != null, onBarHidden = {}, onClosed = { chosen = null },
        home = {
            val context = LocalContext.current
            val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            val saved = remember { savedNumbers(context) }
            Column(Modifier.fillMaxSize().background(Color(p.bg)).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.pressClick(0.9f) { back?.onBackPressed() },
                        contentAlignment = Alignment.Center,
                    ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(Color(p.on)) } }
                }
                DuaListTab(p, o.list, o.title, -1, saved) { chosen = it }
            }
        },
        reader = { chosen?.let { c -> DuaReader(p, o.list, o.title, c, onSwitch) } },
    )
}

/**
 * The Dua tab: its home first (a card for the time of day, the categories, what you saved, a search), and a reader that opens from it with
 * one dua a page. Going back works as in the Quran (ReaderHost.kt).
 */
@Composable
fun DuaSection(p: Pal, bottomPad: Int = 0, onReader: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(DuaData.isLoaded) }
    LaunchedEffect(Unit) { if (!ready) { withContext(Dispatchers.Default) { DuaData.load(context) }; ready = true } }
    var open by remember { mutableStateOf<DuaOpen?>(null) }
    var names by remember { mutableStateOf<NamesKind?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    ReaderHost(
        base = p, readerOpen = open != null || names != null, onBarHidden = onReader, onBackStart = { tick++ }, onClosed = { open = null; names = null },
        home = { DuaHome(p, ready, bottomPad, tick, onNames = { names = it }) { list, title, start -> open = DuaOpen(list, title, start) } },
        reader = { names?.let { k -> androidx.compose.runtime.key(k) { NamesReader(p, k, 0) } } ?: open?.let { o -> androidx.compose.runtime.key(o) { DuaListFirst(p, o) { l, t, i -> open = DuaOpen(l, t, i) } } } },
    )
}

@Composable
private fun DuaHome(p: Pal, ready: Boolean, bottomPad: Int, tick: Int, onNames: (NamesKind) -> Unit, onOpen: (List<Dua>, String, Int) -> Unit) {
    val context = LocalContext.current
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    LightStatusBar(bg.luminance() > 0.5f)
    // opening a dua from the search must also close the keyboard, or its Back press would close the reader
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val onOpenRaw = onOpen
    val onOpen: (List<Dua>, String, Int) -> Unit = { l, t, i -> keyboard?.hide(); focus.clearFocus(); onOpenRaw(l, t, i) }
    val homeList = androidx.compose.foundation.lazy.rememberLazyListState()
    val homeScope = androidx.compose.runtime.rememberCoroutineScope()
    // the adhkar reminder on the Namaz page asks for the morning and evening adhkar
    // wait until this page has arrived: clearing the request earlier would cancel the scroll to it half way
    val pageActive = LocalPageActive.current
    androidx.compose.runtime.LaunchedEffect(AdhkarOpen.pending, ready, pageActive) {
        if (AdhkarOpen.pending && ready && pageActive) { AdhkarOpen.pending = false; DuaData.groups.firstOrNull { it.id == "morning" }?.let { onOpen(it.items, it.name, -1) } }
    }
    androidx.compose.runtime.LaunchedEffect(ToTop.tick) { if (ToTop.tick > 0 && ToTop.page == 3) homeList.smoothToTop() }
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().zIndex(1f).longPressToTop { homeScope.launch { homeList.smoothToTop() } }
                    .drawBehind {
                        val fade = 28.dp.toPx()
                        translate(top = size.height) { drawRect(edgeFadeBrush(bg, solidAtBottom = false, height = fade), size = Size(size.width, fade)) }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(12.dp))
                Txt("Dua", 26, 700, on, Modifier.weight(1f))
                Text("الدعاء", Modifier.padding(end = 12.dp), style = TextStyle(color = mut, fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
            }
            if (!ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Txt("Opening the duas…", 16, 500, mut) }
                return@Column
            }
            var query by remember { mutableStateOf("") }
            val q = query.trim()
            val results = remember(q) { if (q.isEmpty()) emptyList() else DuaData.search(q) }
            val found = remember(q) { if (q.isEmpty()) emptyList() else DuaData.searchSituations(q) }
            val saved = remember(tick) { savedDuas(context) }
            val pick = remember { heroPick() }
            val openDua = { d: Dua ->
                val g = DuaData.groups.first { it.name == d.group }
                onOpen(g.items, g.name, g.items.indexOf(d).coerceAtLeast(0))
            }
            LazyColumn(
                Modifier.fillMaxSize(), state = homeList,
                contentPadding = PaddingValues(top = 10.dp, bottom = (28 + bottomPad).dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            ) {
                item(key = "search") { ChipSearch(query, { query = it }, "Search a dua or a situation", p) { results.firstOrNull()?.let(openDua) } }
                if (q.isEmpty()) {
                    item(key = "hero") { DuaHero(p, pick) { onOpen(pick.items, pick.openTitle, -1) } }
                    if (saved.isNotEmpty()) item(key = "saved") {
                        DuaRow(p, MIcon.BOOKMARK, "Saved duas", "${saved.size}", true, true, Modifier.padding(top = 10.dp)) { onOpen(saved, "Saved duas", -1) }
                    }
                    item(key = "names") { NamesTiles(p, onNames) }
                    item(key = "feel") {
                        Txt("How are you feeling?", 14, 600, mut, Modifier.padding(start = 24.dp, top = 18.dp, bottom = 8.dp))
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(DuaData.situations, key = { it.id }) { s -> SituationChip(p, s) { onOpen(s.items, s.name, -1) } }
                        }
                    }
                    DuaData.shelves.forEach { shelf ->
                        item(key = "h-" + shelf.title) { Txt(shelf.title, 14, 600, mut, Modifier.padding(start = 24.dp, top = 18.dp, bottom = 6.dp)) }
                        itemsIndexed(shelf.entries, key = { _, e -> shelf.title + e.name }) { i, e ->
                            DuaRow(p, e.icon, e.name, "${e.items.size}", i == 0, i == shelf.entries.lastIndex) { onOpen(e.items, e.name, -1) }
                        }
                    }
                } else {
                    if (found.isNotEmpty()) {
                        item(key = "sh") { Txt("Situations", 14, 600, mut, Modifier.padding(start = 24.dp, top = 14.dp, bottom = 6.dp)) }
                        itemsIndexed(found, key = { _, s -> "s-" + s.id }) { i, s ->
                            DuaRow(p, s.icon, s.name, "${s.items.size} duas", i == 0, i == found.lastIndex) { onOpen(s.items, s.name, -1) }
                        }
                        if (results.isNotEmpty()) item(key = "dh") { Txt("Duas", 14, 600, mut, Modifier.padding(start = 24.dp, top = 18.dp, bottom = 6.dp)) }
                    }
                    if (results.isEmpty() && found.isEmpty()) item(key = "none") { Txt("No dua matches \"$q\"", 15, 500, mut, Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) }
                    items(results, key = { it.number }) { d ->
                        Column(
                            Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(on.copy(alpha = 0.07f)).pressClick(0.98f) { openDua(d) }.padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            Txt(d.title, 16, 600, on)
                            Text(
                                d.english.ifBlank { d.chapter }, Modifier.padding(top = 4.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = TextStyle(color = mut, fontSize = 13.sp, fontFamily = Sans),
                            )
                            Txt(d.group, 12, 500, Color(p.pri), Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

/** One situation on the home's row: a small tile with an icon, the name and how many duas. */
@Composable
private fun SituationChip(p: Pal, s: DuaSituation, onClick: () -> Unit) {
    val on = Color(p.on)
    val haptic = LocalHapticFeedback.current
    Column(
        Modifier.width(104.dp).height(86.dp).clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f))
            .pressClick(0.96f) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Canvas(Modifier.size(22.dp)) { drawMIcon(s.icon, Color(p.pri)) }
        Column {
            Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = on, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontFamily = Sans))
            Txt("${s.items.size} duas", 12, 500, Color(p.mut))
        }
    }
}

/** What the card shows: the title, the line under it, the duas it opens and the title of that list. */
private class HeroPick(val title: String, val items: List<Dua>, val openTitle: String, val source: String = "from the Hisn al-Muslim")

/** The duas that suit this hour: morning adhkar until midday, those after the prayer in the early afternoon, evening adhkar until dusk, then those for the night. */
private fun heroPick(): HeroPick {
    val hour = LocalDateTime.now().hour
    val morning = DuaData.groups.first { it.id == "morning" }
    fun chapter(group: String, ch: String) = DuaData.groups.first { it.id == group }.items.filter { it.chapter.contains(ch, true) }
    return when {
        hour in 4..10 -> HeroPick("Morning adhkar", morning.items, morning.name)
        hour in 11..14 -> chapter("prayer", "After salam").let { if (it.isEmpty()) HeroPick("Morning and evening adhkar", morning.items, morning.name) else HeroPick("After the prayer", it, "After the prayer") }
        hour in 15..19 -> HeroPick("Evening adhkar", morning.items, morning.name)
        else -> chapter("sleep", "Before sleeping").let { if (it.isEmpty()) HeroPick("Evening adhkar", morning.items, morning.name) else HeroPick("Before you sleep", it, "Before sleeping") }
    }
}

/** The card for this hour, with the cookie button, pressed like the Quran's. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DuaHero(p: Pal, pick: HeroPick, onOpen: () -> Unit) {
    val onPri = Color(p.onPri)
    val title = pick.title
    val group = pick
    val press = rememberPressFeel(rest = 32.dp, held = 16.dp, bumps = 9, squeezeTo = 0.98f)
    Box(
        with(press) { Modifier.padding(horizontal = 20.dp, vertical = 10.dp).squeeze().fillMaxWidth() }
            .clip(RoundedCornerShape(press.corner))
            .background(Color(p.pri))
            .clickable(interactionSource = press.interaction, indication = null, onClick = onOpen),
    ) {
        Column(Modifier.padding(24.dp)) {
            Txt("For this time of day", 14, 600, onPri.copy(alpha = 0.8f))
            Txt(title, 26, 700, onPri, Modifier.padding(top = 2.dp))
            Txt("${group.items.size} duas, from the Hisn al-Muslim", 14, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    group.items.first().arabic, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(color = onPri, fontSize = 21.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl),
                )
                Box(
                    Modifier.padding(start = 18.dp).size(56.dp).graphicsLayer { rotationZ = press.turn }
                        .clip(MaterialShapes.Cookie9Sided.toShape()).background(onPri),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ = -press.turn }) { drawChevronRight(Color(p.pri)) }
                }
            }
        }
    }
}

internal fun DrawScope.drawChevronRight(c: Color) {
    drawLine(c, Offset(size.width * 0.34f, size.height * 0.2f), Offset(size.width * 0.66f, size.height * 0.5f), 2.5.dp.toPx(), StrokeCap.Round)
    drawLine(c, Offset(size.width * 0.66f, size.height * 0.5f), Offset(size.width * 0.34f, size.height * 0.8f), 2.5.dp.toPx(), StrokeCap.Round)
}

internal fun DrawScope.drawChevronLeft(c: Color) {
    drawLine(c, Offset(size.width * 0.62f, size.height * 0.2f), Offset(size.width * 0.3f, size.height * 0.5f), 2.dp.toPx(), StrokeCap.Round)
    drawLine(c, Offset(size.width * 0.3f, size.height * 0.5f), Offset(size.width * 0.62f, size.height * 0.8f), 2.dp.toPx(), StrokeCap.Round)
}

/** One line of a connected list: a round icon, a name and how many; the group's ends are rounder than its middle (24 and 6 dp). */
@Composable
private fun DuaRow(p: Pal, icon: MIcon, name: String, count: String, first: Boolean, last: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val on = Color(p.on)
    val haptic = LocalHapticFeedback.current
    val big = 24.dp; val small = 6.dp
    val shape = RoundedCornerShape(
        topStart = if (first) big else small, topEnd = if (first) big else small,
        bottomStart = if (last) big else small, bottomEnd = if (last) big else small,
    )
    Row(
        modifier.padding(horizontal = 20.dp).padding(top = if (first) 0.dp else 3.dp).fillMaxWidth().clip(shape)
            .background(on.copy(alpha = 0.07f)).clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(on.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(22.dp)) { drawMIcon(icon, Color(p.pri)) }
        }
        Txt(name, 16, 600, on, Modifier.padding(start = 14.dp).weight(1f))
        Txt(count, 14, 500, Color(p.mut), Modifier.padding(start = 8.dp))
    }
}

/** One category (or the saved ones) read a dua a page: swipe, or use Previous and Next; a counter for repeating. */
@Composable
private fun DuaReader(p: Pal, list: List<Dua>, title: String, start: Int, onSwitch: (List<Dua>, String, Int) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { duaPrefs(context) }
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    val translit = Prefs.bool("dua", "translit", true)
    var arSize by remember { mutableIntStateOf(prefs.getInt("size", 24)) }
    val short = Prefs.bool("dua", "short", true)
    val keepOn = Prefs.bool("dua", "keepon", false)
    val dview = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(keepOn) { dview.keepScreenOn = keepOn; onDispose { dview.keepScreenOn = false } }
    var sheet by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(savedNumbers(context)) }
    val pager = rememberPagerState(initialPage = start.coerceIn(0, (list.size - 1).coerceAtLeast(0))) { list.size }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val counts = remember { mutableStateMapOf<String, Int>() }
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val current = list.getOrNull(pager.currentPage)
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.pressClick(0.9f) { back?.onBackPressed() },
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Txt(title, 20, 600, on)
                Txt("${pager.currentPage + 1} of ${list.size}", 12, 500, mut)
            }
        }
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(on.copy(alpha = 0.12f))) {
            Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth((pager.currentPage + 1f) / list.size.coerceAtLeast(1)).height(3.dp).clip(CircleShape).background(Color(p.pri)))
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 12.dp) { i ->
                val d = list[i]
                DuaCard(p, d, translit, arSize, short, d.number in saved, onSave = { saved = toggleSaved(context, d.number) })
            }
            // the card runs to the bottom and fades under the controls
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(170.dp).drawBehind { drawRect(edgeFadeBrush(bg, solidAtBottom = true)) })
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).width(290.dp)
                    .clip(RoundedCornerShape(32.dp)).background(androidx.compose.ui.graphics.lerp(bg, on, 0.12f)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuaRound(p, null, "Previous dua", pager.currentPage > 0, false) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
                val n = current?.number ?: ""
                Box(Modifier.weight(1f)) {
                    DuaCounter(p, counts[n] ?: 0, onTap = { counts[n] = (counts[n] ?: 0) + 1 },
                        onReset = { counts[n] = 0 })
                }
                DuaRound(p, null, "Next dua", pager.currentPage < list.size - 1, true) { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
                DuaRound(p, MIcon.FORMAT_LIST_NUMBERED, "Duas, categories, saved and settings", true, false) { sheet = true }
            }
        }
    }
    if (sheet) DuaSheet(
        p, list, title, pager.currentPage, saved, translit, arSize, short, { Prefs.setBool("dua", "short", it) },
        onTranslit = { Prefs.setBool("dua", "translit", it) },
        onSize = { arSize = it; prefs.edit().putInt("size", it).apply() },
        onToggleSaved = { saved = toggleSaved(context, it) },
        onJump = { i -> sheet = false; scope.launch { pager.scrollToPage(i) } },
        onSwitch = { l, t, i -> sheet = false; onSwitch(l, t, i) },
        onClose = { sheet = false },
    )
}


/** A round 52 dp button of the bar: Previous (chevron left) and Next (chevron right, accent) have no icon argument; dimmed at the ends. */
@Composable
internal fun DuaRound(p: Pal, icon: MIcon?, label: String, enabled: Boolean, primary: Boolean, flip: Boolean = false, onClick: () -> Unit) {
    val on = Color(p.on)
    val haptic = LocalHapticFeedback.current
    val fg = if (primary) Color(p.onPri) else on
    Box(
        Modifier.size(52.dp).graphicsLayer { alpha = if (enabled) 1f else 0.35f }.clip(CircleShape)
            .background(if (primary) Color(p.pri) else on.copy(alpha = 0.1f))
            .semantics { contentDescription = label }.pressClick(0.9f, enabled) { if (icon != null) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Canvas(Modifier.size(24.dp)) { drawMIcon(icon, fg) }
        else Canvas(Modifier.size(24.dp)) { if (primary != flip) drawChevronRight(fg) else drawChevronLeft(fg) }
    }
}

/** Tap to count up; hold to start again. A slim pill that squeezes as it is pressed. */
@Composable
internal fun DuaCounter(p: Pal, count: Int, onTap: () -> Unit, onReset: () -> Unit) {
    val on = Color(p.on)
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "counter")
    Row(
        Modifier.fillMaxWidth().height(52.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(24.dp))
            .background(on.copy(alpha = 0.1f))
            .semantics { contentDescription = "Counter, $count. Tap to count, hold to reset" }
            .pointerInput(count) {
                detectTapGestures(
                    onPress = { pressed = true; haptic.performHapticFeedback(HapticFeedbackType.ContextClick); tryAwaitRelease(); pressed = false },
                    onTap = { onTap(); if ((count + 1) % 33 == 0) haptic.performHapticFeedback(HapticFeedbackType.Confirm) },
                    onLongPress = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onReset() },
                )
            },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Txt("$count", 20, 800, on)
        if (count == 0) Txt("tap", 14, 500, Color(p.mut), Modifier.padding(start = 8.dp))
    }
}

/** One dua: its chapter, the Arabic, the transliteration, the English and notes as printed, where it comes from, and what to do with it. */
@Composable
private fun DuaCard(p: Pal, d: Dua, translit: Boolean, arSize: Int, short: Boolean, saved: Boolean, onSave: () -> Unit) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(on.copy(alpha = 0.07f)).verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 130.dp),
    ) {
        Txt(d.title, 20, 700, on)
        if (d.title != d.chapter) Txt(d.chapter, 14, 500, mut, Modifier.padding(top = 2.dp))
        Text(
            if (short) d.arabicShort else d.arabic, Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
            style = TextStyle(color = on, fontSize = arSize.sp, lineHeight = (arSize * 1.9f).sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center),
        )
        Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(on.copy(alpha = 0.1f)))
        (if (short) d.blocksShort else d.blocks).forEach { b ->
            when (b.kind) {
                't' -> if (translit) Text(b.text, Modifier.padding(bottom = 10.dp), style = TextStyle(color = mut, fontSize = 15.sp, lineHeight = 22.sp, fontFamily = Sans, fontStyle = FontStyle.Italic))
                'n' -> Text(b.text, Modifier.padding(bottom = 10.dp), style = TextStyle(color = mut, fontSize = 13.sp, lineHeight = 19.sp, fontFamily = Sans, fontStyle = FontStyle.Italic))
                else -> Text(b.text, Modifier.padding(bottom = 10.dp), style = TextStyle(color = on.copy(alpha = 0.92f), fontSize = 17.sp, lineHeight = 25.sp, fontFamily = Sans))
            }
        }
        Txt("Hisn al-Muslim ${d.number}", 14, 700, mut, Modifier.padding(top = 6.dp))
        if (d.reference.isNotBlank()) Text(d.reference, Modifier.padding(top = 2.dp), style = TextStyle(color = mut, fontSize = 12.5.sp, lineHeight = 18.sp, fontFamily = Sans))
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuaAction(p, if (saved) "Saved" else "Save", saved, { c -> drawMIcon(MIcon.BOOKMARK, c, saved) }, onSave)
            DuaAction(p, "Copy", false, { c -> drawMIcon(MIcon.CONTENT_COPY, c) }, {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Dua", DuaData.shareText(d, translit, short)))
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
            })
            // as in the Quran: tap shares the text, hold shares it as a picture
            DuaAction(p, "Share", false, { c -> drawMIcon(MIcon.SHARE, c) }, {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, DuaData.shareText(d, translit, short))
                context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }, {
                val parts = listOf(ShareCard.Part(d.english.ifBlank { d.chapter }, false))
                ShareCard.share(context, if (short) d.arabicShort else d.arabic, parts, "${d.title} · Hisn al-Muslim ${d.number}", null)
            })
        }
    }
}

@Composable
internal fun DuaAction(p: Pal, label: String, active: Boolean, icon: DrawScope.(Color) -> Unit, onClick: () -> Unit, onHold: (() -> Unit)? = null) {
    val on = Color(p.on)
    val haptic = LocalHapticFeedback.current
    val fg = if (active) Color(p.onPri) else on
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (active) Color(p.pri) else on.copy(alpha = 0.09f))
            .pointerInput(onHold != null) {
                detectTapGestures(
                    onTap = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() },
                    onLongPress = { if (onHold != null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onHold() } },
                )
            }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(Modifier.size(18.dp)) { icon(this, fg) }
        Txt(label, 14, 600, fg)
    }
}
