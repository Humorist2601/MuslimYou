package com.ay.muslimyou

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val VERSE_SHEET_ITEMS = listOf(
    BarItem("Ayahs", MIcon.FORMAT_LIST_NUMBERED), BarItem("Surahs", MIcon.GRID_VIEW), BarItem("Saved", MIcon.BOOKMARK), BarItem("Settings", MIcon.TUNE),
)

private fun verseSaved(c: Context): Set<String> = HashSet(quranPrefs(c).getStringSet("vbm", emptySet()) ?: emptySet())
private fun verseToggle(c: Context, key: String): Set<String> {
    val set = verseSaved(c).toMutableSet()
    if (!set.add(key)) set.remove(key)
    quranPrefs(c).edit().putStringSet("vbm", set).apply()
    return set
}

/**
 * The Quran one ayah at a time, laid out like the dua reader: a header, a progress line, one card an ayah (Arabic, Urdu, English, a row that
 * opens the tafseer, and Save / Copy / Share) and a bar of Previous, Go to, Next and the list. [startAyah] counts from the book's start.
 * [onAyah] is told each ayah as it settles (the absolute index) so that "continue reading" can come back here.
 */
@Composable
internal fun VerseReader(p: Pal, startAyah: Int, onAyah: (Int) -> Unit) {
    val context = LocalContext.current
    if (!QuranData.isLoaded) QuranData.load(context)
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) { QuranData.english(context, 0); QuranData.translation(context, 0) }
        ready = true
    }
    var surah by remember { mutableIntStateOf(QuranData.surahOf(startAyah)) }
    var target by remember { mutableIntStateOf((startAyah - QuranData.surahs[surah].start).coerceAtLeast(0)) }
    Box(Modifier.fillMaxSize().background(Color(p.bg))) {
        if (ready) key(surah) { VerseSurah(p, surah, target, onSwitch = { s, a -> surah = s; target = a }, onAyah = onAyah) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VerseSurah(p: Pal, s: Int, start: Int, onSwitch: (Int, Int) -> Unit, onAyah: (Int) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { quranPrefs(context) }
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    val sur = QuranData.surahs[s]
    val n = sur.count
    var arSize by remember { mutableIntStateOf(prefs.getInt("vsize", 28)) }
    var showUrdu by remember { mutableStateOf(prefs.getBoolean("vurdu", true)) }
    var showEnglish by remember { mutableStateOf(prefs.getBoolean("venglish", true)) }
    var saved by remember { mutableStateOf(verseSaved(context)) }
    var sheet by remember { mutableStateOf(false) }
    var tafsir by remember { mutableStateOf<Int?>(null) }
    val pager = rememberPagerState(initialPage = start.coerceIn(0, n - 1)) { n }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onAyah(sur.start + it) } }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
    val atEnd = pager.currentPage >= n - 1
    val hasNextSurah = s < QuranData.surahs.size - 1
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(on.copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.clickable { back?.onBackPressed() },
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Txt(sur.en, 17, 700, on)
                Txt("Ayah ${pager.currentPage + 1} of $n", 12, 500, mut)
            }
            Text(
                String(intArrayOf(sur.glyph, 0xE903), 0, 2), Modifier.padding(end = 12.dp),
                style = TextStyle(color = mut, fontSize = 24.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl),
            )
        }
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(on.copy(alpha = 0.12f))) {
            Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth((pager.currentPage + 1f) / n).height(3.dp).clip(CircleShape).background(Color(p.pri)))
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 12.dp, reverseLayout = true) { i ->
                val key = "${s + 1}:${i + 1}"
                VerseCard(p, s, i, arSize, showUrdu, showEnglish, key in saved, onSave = { saved = verseToggle(context, key) }, onTafsir = { tafsir = i })
            }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(170.dp).drawBehind { drawRect(edgeFadeBrush(bg, solidAtBottom = true)) })
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).width(290.dp)
                    .clip(RoundedCornerShape(36.dp)).background(androidx.compose.ui.graphics.lerp(bg, on, 0.12f)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuaRound(p, null, if (atEnd) "Next surah" else "Next ayah", !atEnd || hasNextSurah, true, true) {
                    if (!atEnd) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } else onSwitch(s + 1, 0)
                }
                Row(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(on.copy(alpha = 0.1f))
                        .semantics { contentDescription = "Go to an ayah or a surah" }.clickable { sheet = true },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) { Txt("${s + 1}:${pager.currentPage + 1}", 17, 700, on) }
                DuaRound(p, null, "Previous ayah", pager.currentPage > 0, false, true) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
                DuaRound(p, MIcon.FORMAT_LIST_NUMBERED, "Ayahs, surahs and settings", true, false) { sheet = true }
            }
        }
    }
    if (sheet) VerseSheet(
        p, s, pager.currentPage, arSize, showUrdu, showEnglish, saved,
        onToggleSaved = { saved = verseToggle(context, it) },
        onOpenSaved = { t, a -> sheet = false; if (t == s) scope.launch { pager.scrollToPage(a) } else onSwitch(t, a) },
        onAyah = { i -> sheet = false; scope.launch { pager.scrollToPage(i) } },
        onSurah = { t -> sheet = false; onSwitch(t, 0) },
        onSize = { arSize = it; prefs.edit().putInt("vsize", it).apply() },
        onUrdu = { showUrdu = it; prefs.edit().putBoolean("vurdu", it).apply() },
        onEnglish = { showEnglish = it; prefs.edit().putBoolean("venglish", it).apply() },
        onClose = { sheet = false },
    )
    tafsir?.let { TafsirSheet(p, s, it, onClose = { tafsir = null }) }
}

private fun verseShare(context: Context, s: Int, a: Int, urdu: Boolean, english: Boolean): String {
    val abs = QuranData.surahs[s].start + a
    return buildString {
        append(QuranData.ayahText(s + 1, a + 1) ?: "")
        if (urdu) QuranData.translation(context, abs)?.let { append("\n\n").append(it) }
        if (english) QuranData.english(context, abs)?.let { append("\n\n").append(it) }
        append("\n\n— ${QuranData.surahs[s].en} ${s + 1}:${a + 1}")
    }
}

/** One ayah: its Arabic, the Urdu and English translations, a row that opens the tafseer, and what to do with it. */
@Composable
private fun VerseCard(p: Pal, s: Int, a: Int, arSize: Int, showUrdu: Boolean, showEnglish: Boolean, saved: Boolean, onSave: () -> Unit, onTafsir: () -> Unit) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    val abs = QuranData.surahs[s].start + a
    val arabic = remember(s, a) { QuranData.ayahText(s + 1, a + 1) ?: "" }
    val urdu = remember(abs) { QuranData.translation(context, abs) }
    val english = remember(abs) { QuranData.english(context, abs) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(on.copy(alpha = 0.07f)).verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 130.dp),
    ) {
        Txt("${QuranData.surahs[s].en} ${s + 1}:${a + 1}", 13, 600, mut)
        Text(
            arabic, Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp),
            style = TextStyle(color = on, fontSize = arSize.sp, lineHeight = (arSize * 1.9f).sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center),
        )
        if (showUrdu && urdu != null) {
            Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(on.copy(alpha = 0.1f)))
            Text(
                urdu, Modifier.fillMaxWidth(),
                style = TextStyle(color = on, fontSize = 20.sp, lineHeight = 40.sp, fontFamily = UrduNastaliq, textDirection = TextDirection.Rtl, textAlign = TextAlign.Right),
            )
        }
        if (showEnglish && english != null) {
            Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(on.copy(alpha = 0.1f)))
            Text(english, style = TextStyle(color = on.copy(alpha = 0.92f), fontSize = 17.sp, lineHeight = 25.sp, fontFamily = Sans))
        }
        Row(
            Modifier.padding(top = 20.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(on.copy(alpha = 0.09f)).clickable(onClick = onTafsir)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Txt("Tafseer", 16, 700, on)
                Txt("Ibn Kathir, in Urdu and English", 12, 500, mut)
            }
            Canvas(Modifier.size(20.dp)) { drawChevronRight(on) }
        }
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuaAction(p, if (saved) "Saved" else "Save", saved, { c -> drawMIcon(MIcon.BOOKMARK, c, saved) }, onSave)
            DuaAction(p, "Copy", false, { c -> drawMIcon(MIcon.CONTENT_COPY, c) }, {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Ayah", verseShare(context, s, a, showUrdu, showEnglish)))
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
            })
            DuaAction(p, "Share", false, { c -> drawMIcon(MIcon.SHARE, c) }, {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, verseShare(context, s, a, showUrdu, showEnglish))
                context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }, {
                val parts = buildList {
                    if (showUrdu && urdu != null) add(ShareCard.Part(urdu, true))
                    if (showEnglish && english != null) add(ShareCard.Part(english, false))
                }
                ShareCard.share(context, arabic, parts, "${QuranData.surahs[s].en} · ${s + 1}:${a + 1}", QuranData.surahs[s].glyph)
            })
        }
    }
}

/** Ayahs of this surah, all surahs, and the reader's settings, behind one bar like the dua sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VerseSheet(
    p: Pal, s: Int, current: Int, arSize: Int, showUrdu: Boolean, showEnglish: Boolean, saved: Set<String>,
    onToggleSaved: (String) -> Unit, onOpenSaved: (Int, Int) -> Unit,
    onAyah: (Int) -> Unit, onSurah: (Int) -> Unit, onSize: (Int) -> Unit, onUrdu: (Boolean) -> Unit, onEnglish: (Boolean) -> Unit, onClose: () -> Unit,
) {
    val on = Color(p.on); val mut = Color(p.mut)
    var tab by remember { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest = onClose, shape = SheetShape, sheetState = rememberFullSheetState(), containerColor = Color(p.bg), contentColor = on) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.66f).navigationBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> {
                        val n = QuranData.surahs[s].count
                        Column(Modifier.fillMaxSize()) {
                            Txt("${QuranData.surahs[s].en} · $n ayahs", 15, 700, on, Modifier.padding(start = 24.dp, top = 4.dp, bottom = 10.dp))
                            LazyVerticalGrid(
                                GridCells.Adaptive(54.dp), Modifier.fillMaxSize().sheetFade(Color(p.bg)),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items((0 until n).toList()) { i ->
                                    val here = i == current
                                    Box(
                                        Modifier.height(46.dp).clip(RoundedCornerShape(16.dp)).background(if (here) Color(p.pri) else on.copy(alpha = 0.08f)).clickable { onAyah(i) },
                                        contentAlignment = Alignment.Center,
                                    ) { Txt("${i + 1}", 15, 600, if (here) Color(p.onPri) else on) }
                                }
                            }
                        }
                    }
                    1 -> LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((0 until QuranData.surahs.size).toList()) { i ->
                            val sr = QuranData.surahs[i]
                            val here = i == s
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (here) on.copy(alpha = 0.14f) else on.copy(alpha = 0.06f)).clickable { onSurah(i) }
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
                    2 -> {
                        val marks = saved.mapNotNull { k ->
                            val v = k.split(':').mapNotNull { it.toIntOrNull() }
                            if (v.size == 2 && v[0] in 1..114) (v[0] - 1) to (v[1] - 1) else null
                        }.sortedWith(compareBy({ it.first }, { it.second }))
                        if (marks.isEmpty()) Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                            Txt("Tap Save under an ayah and it is kept here.", 15, 500, mut, align = TextAlign.Center)
                        } else LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(marks) { (sr, ay) ->
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(on.copy(alpha = 0.06f)).clickable { onOpenSaved(sr, ay) }.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Txt(QuranData.surahs[sr].en, 16, 600, on)
                                        Txt("Ayah ${ay + 1}", 12, 500, mut)
                                    }
                                    Box(
                                        Modifier.size(44.dp).clip(CircleShape).semantics { contentDescription = "Remove from saved" }.clickable { onToggleSaved("${sr + 1}:${ay + 1}") },
                                        contentAlignment = Alignment.Center,
                                    ) { Canvas(Modifier.size(22.dp)) { drawMIcon(MIcon.BOOKMARK, Color(0xFFFF9800), true) } }
                                }
                            }
                        }
                    }
                    else -> Column(
                        Modifier.fillMaxSize().sheetFade(Color(p.bg)).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VerseToggle(p, "Urdu translation", "Under the Arabic", showUrdu, onUrdu)
                        VerseToggle(p, "English translation", "Saheeh International", showEnglish, onEnglish)
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Txt("Arabic size", 16, 600, on)
                                Txt("$arSize", 12, 500, mut)
                            }
                            Txt("A−", 15, 700, on, Modifier.clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).clickable { onSize((arSize - 2).coerceAtLeast(22)) }.padding(horizontal = 18.dp, vertical = 10.dp))
                            Txt("A+", 15, 700, on, Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).clickable { onSize((arSize + 2).coerceAtMost(48)) }.padding(horizontal = 18.dp, vertical = 10.dp))
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                PillBar(p, VERSE_SHEET_ITEMS, tab, null, onSelect = { tab = it })
            }
        }
    }
}

@Composable
private fun VerseToggle(p: Pal, title: String, note: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val on = Color(p.on)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).clickable { onChange(!value) }.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Txt(title, 16, 600, on)
            Txt(note, 12, 500, Color(p.mut))
        }
        Switch(value, onChange)
    }
}

/** The tafseer of one ayah in a sheet: Urdu or English (Ibn Kathir), with a text size, and where the text comes from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TafsirSheet(p: Pal, s: Int, a: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { quranPrefs(context) }
    val on = Color(p.on); val mut = Color(p.mut)
    var lang by remember { mutableIntStateOf(prefs.getInt("tafsirLang", 0)) } // 0 Urdu, 1 English
    var size by remember { mutableIntStateOf(prefs.getInt("tafsirSize", 18)) }
    val urdu = remember(s, a) { Tafsir.get(context, Tafsir.URDU, s + 1, a + 1) }
    val english = remember(s, a) { Tafsir.get(context, Tafsir.ENGLISH, s + 1, a + 1) }
    val text = if (lang == 0) urdu else english
    val paragraphs = remember(text) { (text ?: "").split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }.flatMap { chunkText(it) } }
    val listState = rememberLazyListState()
    LaunchedEffect(lang) { listState.scrollToItem(0) }
    ModalBottomSheet(onDismissRequest = onClose, shape = SheetShape, sheetState = rememberFullSheetState(), containerColor = Color(p.bg), contentColor = on) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt("Tafseer", 20, 700, on)
                    Txt("${QuranData.surahs[s].en} ${s + 1}:${a + 1}", 13, 500, mut)
                }
                Txt("A−", 15, 700, on, Modifier.clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).clickable { size = (size - 2).coerceAtLeast(14); prefs.edit().putInt("tafsirSize", size).apply() }.padding(horizontal = 16.dp, vertical = 9.dp))
                Txt("A+", 15, 700, on, Modifier.padding(start = 8.dp).clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.09f)).clickable { size = (size + 2).coerceAtMost(30); prefs.edit().putInt("tafsirSize", size).apply() }.padding(horizontal = 16.dp, vertical = 9.dp))
            }
            SlideSwitch(p, listOf("Urdu", "English"), lang, Modifier.padding(horizontal = 24.dp)) { lang = it; prefs.edit().putInt("tafsirLang", it).apply() }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (paragraphs.isEmpty()) {
                    Txt("There is no tafseer for this ayah.", 15, 500, mut, Modifier.align(Alignment.Center))
                } else LazyColumn(
                    Modifier.fillMaxSize().sheetFade(Color(p.bg)), state = listState,
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(paragraphs) { para ->
                        if (lang == 0) Text(
                            para, Modifier.fillMaxWidth(),
                            style = TextStyle(color = on, fontSize = size.sp, lineHeight = (size * 2.1f).sp, fontFamily = UrduNastaliq, textDirection = TextDirection.Rtl, textAlign = TextAlign.Right),
                        ) else Text(para, style = TextStyle(color = on.copy(alpha = 0.92f), fontSize = size.sp, lineHeight = (size * 1.5f).sp, fontFamily = Sans))
                    }
                    item {
                        Txt(
                            if (lang == 0) "Tafseer Ibn Kathir (Urdu)" else "Tafsir Ibn Kathir (abridged)",
                            12, 600, mut, Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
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

/** A pill with two or more choices: the accent slides to the one you tap and the labels change colour with it. */
@Composable
internal fun SlideSwitch(p: Pal, labels: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val on = Color(p.on)
    BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(on.copy(alpha = 0.08f)).padding(4.dp)) {
        val w = maxWidth / labels.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "switch")
        Box(Modifier.offset(x = x).width(w).height(40.dp).clip(RoundedCornerShape(50)).background(Color(p.pri)))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, label ->
                val c by animateColorAsState(if (i == selected) Color(p.onPri) else on, label = "switchText")
                Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(50)).clickable { onSelect(i) }, contentAlignment = Alignment.Center) { Txt(label, 14, 600, c) }
            }
        }
    }
}
