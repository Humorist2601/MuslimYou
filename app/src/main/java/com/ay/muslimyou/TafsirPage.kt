package com.ay.muslimyou

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private class TBlock(val kind: Int, val text: String) // 0 body, 1 heading, 2 Arabic quotation, 3 the ayah as the text gives it (muted)

private fun isArabicOnly(t: String): Boolean {
    var ar = 0; var la = 0
    for (c in t) {
        if (c in '؀'..'ۿ' || c in 'ݐ'..'ݿ' || c in 'ﭐ'..'﷿' || c in 'ﹰ'..'﻿') ar++
        else if (c in 'A'..'Z' || c in 'a'..'z') la++
    }
    return ar > 0 && la == 0
}

/** The text cut into what the page shows differently: headings, Arabic quotations, and plain paragraphs (long ones in pieces). */
private fun tafsirBlocks(text: String, urdu: Boolean): List<TBlock> {
    val out = ArrayList<TBlock>()
    text.split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { i, t ->
        when {
            !urdu && isArabicOnly(t) -> out += TBlock(2, t)
            !urdu && i > 0 && t.length <= 70 && !t.contains('\n') && t.last() !in ".,:;)?!\"”’" -> out += TBlock(1, t)
            !urdu && i == 0 && Regex("\\(\\d+\\)").containsMatchIn(t) -> out += TBlock(3, t)
            else -> chunkText(t).forEach { out += TBlock(0, it) }
        }
    }
    return out
}

/** A very long paragraph cut at sentence ends into pieces of about 900 characters, so that the list lays out one piece at a time. */
private fun chunkText(t: String, max: Int = 900): List<String> {
    if (t.length <= max) return listOf(t)
    val out = ArrayList<String>()
    var i = 0
    while (i < t.length) {
        var end = minOf(i + max, t.length)
        if (end < t.length) {
            var k = end
            while (k > i + max / 2 && t[k - 1] != '۔' && t[k - 1] != '.' && t[k - 1] != '؟' && t[k - 1] != '?') k--
            end = if (k > i + max / 2) k else {
                val sp = t.lastIndexOf(' ', end)
                if (sp > i) sp + 1 else end
            }
        }
        out += t.substring(i, end).trim()
        i = end
    }
    return out.filter { it.isNotEmpty() }
}

/**
 * The tafseer of an ayah as a page of its own (Ibn Kathir, in Urdu or English): the ayah on top, one explanation (it can cover several ayahs),
 * headings and Arabic quotations set apart, and a bar to go to the previous or next explanation. [surah] and [ayah] count from 0.
 * [onMoved] is told where you are, so that the reader can follow when you go back (the host handles back, with the progressive gesture).
 */
@Composable
internal fun TafsirPage(p: Pal, surah: Int, ayah: Int, onMoved: (Int, Int) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { quranPrefs(context) }
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    var s by remember { mutableIntStateOf(surah) }
    var a by remember { mutableIntStateOf(ayah) }
    var lang by remember { mutableIntStateOf(prefs.getInt("tafsirLang2", 0)) } // 0 English, 1 Urdu
    var size by remember { mutableIntStateOf(prefs.getInt("tafsirSize", 18)) }
    var spacing by remember { mutableIntStateOf(prefs.getInt("tafsirSpacing", 1)) } // 0 tight, 1 easy, 2 wide
    val showAyah = Prefs.bool("quran", "tafsirAyah", true)
    var panel by remember { mutableStateOf(false) }
    val code = if (lang == 0) Tafsir.ENGLISH else Tafsir.URDU
    val urdu = lang == 1
    val sur = QuranData.surahs[s]
    // the tafseer file is read in the background, so turning to the next ayah never freezes the page
    val loaded by androidx.compose.runtime.produceState<Pair<IntRange, String?>?>(null, s, a, lang) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { (Tafsir.range(context, code, s + 1, a + 1) ?: ((a + 1)..(a + 1))) to Tafsir.get(context, code, s + 1, a + 1) }
    }
    val range = loaded?.first ?: ((a + 1)..(a + 1))
    val text = loaded?.second
    val blocks = remember(text, lang) { text?.let { tafsirBlocks(it, urdu) } ?: emptyList() }
    val listState = rememberLazyListState()
    val tafScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(s, a, lang) { listState.scrollToItem(0) }
    val frac by remember { derivedStateOf { val total = listState.layoutInfo.totalItemsCount; if (total == 0) 0f else (((listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1f) / total).coerceIn(0.02f, 1f) } }
    val rangeText = if (range.first == range.last) "Ayah ${range.first}" else "Ayahs ${range.first}–${range.last}"
    val canPrev = range.first > 1 || s > 0
    val canNext = range.last < sur.count || s < QuranData.surahs.size - 1
    fun goNext() { if (range.last < sur.count) a = range.last else if (s < QuranData.surahs.size - 1) { s++; a = 0 } }
    fun goPrev() {
        if (range.first > 1) a = (Tafsir.range(context, code, s + 1, range.first - 1)?.first ?: (range.first - 1)) - 1
        else if (s > 0) {
            val ps = s - 1; val n = QuranData.surahs[ps].count
            a = (Tafsir.range(context, code, ps + 1, n)?.first ?: n) - 1; s = ps
        }
    }
    LaunchedEffect(s, a) { onMoved(s, a) }
    val back = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val bodySize = if (urdu) size + 4 else size
    val lh = bodySize * (if (urdu) listOf(2.0f, 2.25f, 2.55f) else listOf(1.45f, 1.62f, 1.85f))[spacing.coerceIn(0, 2)]
    val shareText = "${sur.en} ${s + 1}:${if (range.first == range.last) "${range.first}" else "${range.first}-${range.last}"} · " +
        (if (urdu) "Tafseer Ibn Kathir (Urdu)" else "Tafsir Ibn Kathir (abridged)") + "\n\n" + (text ?: "")
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().longPressToTop { tafScope.launch { listState.smoothToTop() } }.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.pressClick(0.9f) { back?.onBackPressed() },
                    contentAlignment = Alignment.Center,
                ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Txt("Tafseer", 20, 600, on)
                    Txt("${sur.en} · $rangeText", 12, 500, mut)
                }
            }
            Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(on.copy(alpha = 0.12f))) {
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(frac).height(3.dp).clip(CircleShape).background(Color(p.pri)))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(Modifier.fillMaxSize().listTopFade(listState, bg), state = listState, contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 150.dp)) {
                    item(key = "switch") {
                        SlideSwitch(p, listOf("English", "Urdu"), lang) { lang = it; prefs.edit().putInt("tafsirLang2", it).apply() }
                    }
                    if (showAyah) item(key = "ayah") {
                        val arabic = remember(s, range) { (range.first..minOf(range.last, range.first + 2)).mapNotNull { QuranData.ayahText(s + 1, it) }.joinToString("  ") }
                        Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Txt("${sur.en} ${s + 1}:${range.first}${if (range.last > range.first) "–${range.last}" else ""}", 12, 600, mut)
                            Text(
                                arabic + if (range.last > range.first + 2) " …" else "", Modifier.fillMaxWidth().padding(top = 4.dp),
                                style = TextStyle(color = on, fontSize = 24.sp, lineHeight = 46.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center),
                            )
                        }
                    }
                    if (range.last > range.first) item(key = "chip") {
                        Row(
                            Modifier.padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(Color(p.pri).copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Canvas(Modifier.size(16.dp)) { drawMIcon(MIcon.MENU_BOOK, Color(p.pri)) }
                            Txt("One explanation covers ayahs ${range.first} to ${range.last}", 12, 600, Color(p.pri))
                        }
                    }
                    item(key = "source") {
                        Txt(if (urdu) "Tafseer Ibn Kathir (Urdu)" else "Tafsir Ibn Kathir (abridged)", 12, 600, mut, Modifier.padding(top = 16.dp, bottom = 6.dp))
                    }
                    if (blocks.isEmpty() && loaded != null) item(key = "none") { Txt("There is no tafseer for this ayah.", 16, 500, mut, Modifier.fillMaxWidth().padding(top = 24.dp), TextAlign.Center) }
                    items(blocks.size, key = { "b$it$lang$s$a" }) { i ->
                        val b = blocks[i]
                        when (b.kind) {
                            1 -> Text(b.text, Modifier.padding(top = 18.dp, bottom = 4.dp), style = TextStyle(color = on, fontSize = (bodySize + 2).sp, fontWeight = FontWeight.Bold, fontFamily = Sans, lineHeight = ((bodySize + 2) * 1.3f).sp))
                            2 -> Box(Modifier.padding(vertical = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(p.pri).copy(alpha = 0.1f))) {
                                Box(Modifier.matchParentSizeBar(Color(p.pri)))
                                Text(
                                    b.text, Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                                    style = TextStyle(color = on, fontSize = 23.sp, lineHeight = 44.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center),
                                )
                            }
                            3 -> Text(b.text, Modifier.padding(bottom = 6.dp), style = TextStyle(color = mut, fontSize = (bodySize - 3).sp, lineHeight = ((bodySize - 3) * 1.5f).sp, fontFamily = Sans, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                            else -> if (urdu) Text(
                                b.text, Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                style = TextStyle(color = on.copy(alpha = 0.96f), fontSize = bodySize.sp, lineHeight = lh.sp, fontFamily = UrduNastaliq, textDirection = TextDirection.Rtl, textAlign = TextAlign.Right),
                            ) else Text(
                                b.text, Modifier.padding(bottom = 12.dp),
                                style = TextStyle(color = on.copy(alpha = 0.94f), fontSize = bodySize.sp, lineHeight = lh.sp, fontFamily = Sans),
                            )
                        }
                    }
                }
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(170.dp).drawBehind { drawRect(edgeFadeBrush(bg, solidAtBottom = true)) })
                Row(
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).width(290.dp)
                        .clip(RoundedCornerShape(32.dp)).background(androidx.compose.ui.graphics.lerp(bg, on, 0.12f)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DuaRound(p, null, "Next explanation", canNext, true, true) { goNext() }
                    Row(
                        Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.1f))
                            .semantics { contentDescription = "Go to an ayah or a surah" }.pressClick { panel = true },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "${s + 1}:${if (range.first == range.last) "${range.first}" else "${range.first}–${range.last}"}", maxLines = 1, softWrap = false,
                            style = TextStyle(color = on, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = Sans),
                        )
                    }
                    DuaRound(p, null, "Previous explanation", canPrev, false, true) { goPrev() }
                    DuaRound(p, MIcon.FORMAT_LIST_NUMBERED, "Ayahs, surahs and settings", true, false) { panel = true }
                }
            }
        }
        if (panel) TafsirSheet(
            p, s, range, size, spacing, showAyah,
            onAyah = { i -> a = i; panel = false },
            onSurah = { i -> s = i; a = 0; panel = false },
            onSize = { size = it; prefs.edit().putInt("tafsirSize", it).apply() },
            onSpacing = { spacing = it; prefs.edit().putInt("tafsirSpacing", it).apply() },
            onShowAyah = { Prefs.setBool("quran", "tafsirAyah", it) },
            shareText = shareText, onClose = { panel = false },
        )
    }
}

private val TAFSIR_SHEET_ITEMS = listOf(BarItem("Ayahs", MIcon.FORMAT_LIST_NUMBERED), BarItem("Surahs", MIcon.GRID_VIEW), BarItem("Settings", MIcon.TUNE))

/** Ayahs of this surah, all surahs, and the page's settings, behind one bar as in the verse reader. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TafsirSheet(
    p: Pal, s: Int, range: IntRange, size: Int, spacing: Int, showAyah: Boolean, onAyah: (Int) -> Unit, onSurah: (Int) -> Unit,
    onSize: (Int) -> Unit, onSpacing: (Int) -> Unit, onShowAyah: (Boolean) -> Unit, shareText: String, onClose: () -> Unit,
) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    var tab by remember { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest = onClose, shape = SheetShape, sheetState = rememberFullSheetState(), containerColor = Color(p.bg), contentColor = on) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.66f).navigationBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> {
                        val n = QuranData.surahs[s].count
                        Column(Modifier.fillMaxSize()) {
                            Txt("${QuranData.surahs[s].en} · $n ayahs", 16, 700, on, Modifier.padding(start = 24.dp, top = 4.dp, bottom = 10.dp))
                            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                                androidx.compose.foundation.lazy.grid.GridCells.Adaptive(54.dp), Modifier.fillMaxSize().sheetFade(Color(p.bg)),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items((0 until n).toList()) { i ->
                                    val here = (i + 1) in range
                                    Box(
                                        Modifier.height(46.dp).clip(RoundedCornerShape(16.dp)).background(if (here) p.heroColor() else on.copy(alpha = 0.08f)).clickable { onAyah(i) },
                                        contentAlignment = Alignment.Center,
                                    ) { Txt("${i + 1}", 16, 600, if (here) p.heroOn() else on) }
                                }
                            }
                        }
                    }
                    1 -> LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((0 until QuranData.surahs.size).toList()) { i ->
                            val sr = QuranData.surahs[i]
                            val here = i == s
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (here) on.copy(alpha = 0.14f) else on.copy(alpha = 0.06f)).clickable { onSurah(i) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Txt("${i + 1}", 14, 600, mut, Modifier.width(34.dp))
                                Column(Modifier.weight(1f)) {
                                    Txt(sr.en, 16, 600, on)
                                    Txt("${sr.count} ayahs", 12, 500, mut)
                                }
                                Text(
                                    String(intArrayOf(sr.glyph, 0xE903), 0, 2),
                                    style = TextStyle(color = mut, fontSize = 20.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl),
                                )
                            }
                        }
                    }
                    else -> Column(
                        Modifier.fillMaxSize().sheetFade(Color(p.bg)).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TafsirSettings(p, size, spacing, showAyah, onSize, onSpacing, onShowAyah, shareText)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                PillBar(p, TAFSIR_SHEET_ITEMS, tab, null, onSelect = { tab = it })
            }
        }
    }
}

@Composable
private fun TafsirSettings(
    p: Pal, size: Int, spacing: Int, showAyah: Boolean, onSize: (Int) -> Unit, onSpacing: (Int) -> Unit, onShowAyah: (Boolean) -> Unit, shareText: String,
) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Txt("Text size", 16, 600, on)
            Txt("$size", 12, 500, mut)
        }
        Txt("A−", 16, 700, on, Modifier.clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).pressClick(0.95f) { onSize((size - 2).coerceAtLeast(14)) }.padding(horizontal = 18.dp, vertical = 10.dp))
        Txt("A+", 16, 700, on, Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).pressClick(0.95f) { onSize((size + 2).coerceAtMost(30)) }.padding(horizontal = 18.dp, vertical = 10.dp))
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Txt("Line spacing", 16, 600, on)
        SlideSwitch(p, listOf("Tight", "Easy", "Wide"), spacing) { onSpacing(it) }
    }
    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DuaAction(p, "Copy", false, { c -> drawMIcon(MIcon.CONTENT_COPY, c) }, {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Tafseer", shareText))
            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
        })
        DuaAction(p, "Share", false, { c -> drawMIcon(MIcon.SHARE, c) }, {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
            context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }, {
            // hold: the same words as a picture (the first part, so it stays readable)
            val head = shareText.substringBefore("\n\n"); val body = shareText.substringAfter("\n\n", "").trim()
            val short = if (body.length > 700) body.take(700).trimEnd() + "\u2026" else body
            val urdu = body.any { it in '\u0600'..'\u06FF' }
            ShareCard.share(context, "", listOf(ShareCard.Part(short, urdu)), head, null)
        })
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f))) { MoreInSettings(p, "quran", "Show the ayah above, translation, text size") }
}

/** A 4 dp accent bar down the left edge of a quotation. */
private fun Modifier.matchParentSizeBar(c: Color): Modifier = this.then(Modifier.width(4.dp).fillMaxHeight().background(c))
