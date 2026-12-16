package com.ay.muslimyou

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TABS = listOf("Ayah", "Surahs", "Paras", "Saved", "Settings")
private fun qnorm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

/**
 * The sheet of the reader. One bar at the bottom, five places: the touched ayah, the surahs, the paras, the saved pages and the
 * reader's settings. The bar is part of the sheet, so a page is never covered by it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuranSheet(
    p: Pal, startTab: Int, ayah: Int?, page: Int, bookmarks: Set<Int>, opts: QOpts,
    onOpts: (QOpts) -> Unit, onClearRecent: () -> Unit,
    onToggleBookmark: (Int) -> Unit, onGo: (Int) -> Unit, onClose: () -> Unit, onTafsir: (Int) -> Unit = {},
) {
    val on = Color(p.on)
    var tab by remember { mutableStateOf(startTab) }
    val sheetState = rememberFullSheetState()
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onClose,
        shape = SheetShape,
        sheetState = sheetState,
        containerColor = Color(p.bg), contentColor = on,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.66f).navigationBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> AyahTab(p, ayah, page, page in bookmarks, opts.trans, opts.lang, onTafsir = { ayah?.let { a -> scope.launch { sheetState.hide(); onTafsir(a) } } }) { onToggleBookmark(page) }
                    1 -> SurahsTab(p, page, onGo)
                    2 -> ParasTab(p, page, onGo)
                    3 -> SavedTab(p, bookmarks, onGo, onToggleBookmark)
                    else -> SettingsTab(p, opts, onOpts, onClearRecent)
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                PillBar(p, SHEET_ITEMS, tab, null, onSelect = { tab = it })
            }
        }
    }
}

private val SHEET_ITEMS = listOf(
    BarItem("Ayah", MIcon.MENU_BOOK), BarItem("Surahs", MIcon.FORMAT_LIST_NUMBERED), BarItem("Paras", MIcon.GRID_VIEW),
    BarItem("Saved", MIcon.BOOKMARK), BarItem("Settings", MIcon.TUNE),
)

@Composable
private fun NumberBadge(n: Int, on: Color, lit: Color? = null, onLit: Color = Color.Unspecified) {
    Box(Modifier.size(38.dp).clip(CircleShape).background(lit ?: on.copy(alpha = 0.09f)), contentAlignment = Alignment.Center) {
        Txt("$n", 13, 700, if (lit != null) onLit else on.copy(alpha = 0.8f))
    }
}

@Composable
private fun SurahsTab(p: Pal, page: Int, onGo: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    var query by remember { mutableStateOf("") }
    val here = remember(page) { QuranData.pageInfo(page).first }
    val shown = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) QuranData.surahs.indices.toList()
        else QuranData.surahs.indices.filter { qnorm(QuranData.surahs[it].en).contains(qnorm(q)) || QuranData.surahs[it].ar.contains(q) || "${it + 1}" == q }
    }
    Column(Modifier.fillMaxSize()) {
        // the same search box as the Quran page, compressed
        ChipSearch(query, { query = it }, "Search the 114 surahs", p, compact = true) { shown.singleOrNull()?.let { onGo(QuranData.surahs[it].page) } }
        LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 20.dp)) {
            itemsIndexed(shown, key = { _, i -> i }) { _, i ->
                val s = QuranData.surahs[i]
                val cur = i == here
                Row(
                    Modifier.animateItem().fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (cur) Color(p.pri).copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onGo(s.page) }.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberBadge(i + 1, on, if (cur) Color(p.pri) else null, Color(p.onPri))
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Txt(s.en, 16, 600, on)
                        Txt("${s.count} ayahs · page ${s.page}", 12, 500, mut)
                    }
                    Text(String(intArrayOf(s.glyph, 0xE903), 0, 2), style = TextStyle(color = on, fontSize = 22.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl))
                }
            }
        }
    }
}

@Composable
private fun ParasTab(p: Pal, page: Int, onGo: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val here = remember(page) { QuranData.paraOfPage(page) }
    // the paras run right to left (para 1 at the top right), as the Quran is read; each card keeps its own left-to-right text
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        gridItemsIndexed(QuranData.paras) { i, para ->
            val cur = i + 1 == here
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Column(
                Modifier.clip(RoundedCornerShape(24.dp)).background(if (cur) Color(p.pri) else on.copy(alpha = 0.07f))
                    .clickable { onGo(para.page) }.padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Txt("Para ${i + 1}", 13, 700, if (cur) Color(p.onPri) else mut, Modifier.weight(1f))
                    Txt("page ${para.page}", 11, 500, if (cur) Color(p.onPri).copy(alpha = 0.8f) else mut)
                }
                Text(
                    para.name, Modifier.fillMaxWidth().padding(top = 8.dp), maxLines = 1,
                    style = TextStyle(color = if (cur) Color(p.onPri) else on, fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.End),
                )
            }
            }
        }
    }
    }
}

@Composable
private fun SavedTab(p: Pal, bookmarks: Set<Int>, onGo: (Int) -> Unit, onRemove: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val list = bookmarks.sorted()
    if (list.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(44.dp)) { drawBookmark(on.copy(alpha = 0.35f), false) }
            Txt("Nothing saved yet", 17, 700, on, Modifier.padding(top = 14.dp))
            Txt("Touch the page number at the top of a page, or use Save in the Ayah tab, to keep your place.", 14, 500, mut, Modifier.padding(top = 6.dp), align = TextAlign.Center)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(list) { _, pg ->
            val info = QuranData.pageInfo(pg)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.07f)).clickable { onGo(pg) }.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(20.dp)) { drawBookmark(Color(0xFFFF9800), true) }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Txt("Page $pg", 16, 700, on)
                    Txt("${QuranData.surahs[info.first].en} · para ${info.second}", 12, 500, mut)
                }
                Txt("Remove", 13, 600, Color(p.pri), Modifier.clip(RoundedCornerShape(50)).clickable { onRemove(pg) }.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun SettingsTab(p: Pal, o: QOpts, onOpts: (QOpts) -> Unit, onClearRecent: () -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().sheetFade(Color(p.bg)).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Group("Page colour", p) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp)) {
                QURAN_THEMES.forEachIndexed { i, name ->
                    val sel = o.theme == i
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onOpts(o.copy(theme = i)) }.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(Color(quranSwatch(i)))
                                .border(if (sel) 3.dp else 1.dp, if (sel) Color(p.pri) else on.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (i == 0) Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.horizontalGradient(0f to Color(0xFF0A2A22), 0.5f to Color(0xFF0A2A22), 0.5f to Color(0xFFF7F0DC), 1f to Color(0xFFF7F0DC))))
                            if (sel) Canvas(Modifier.size(20.dp)) {
                                val ink = if (quranSwatch(i) == 0xFF000000L || i == 4 || i == 0) Color.White else Color(0xFF1B1B1B)
                                drawLine(ink, Offset(size.width * 0.2f, size.height * 0.55f), Offset(size.width * 0.42f, size.height * 0.78f), 2.5.dp.toPx(), StrokeCap.Round)
                                drawLine(ink, Offset(size.width * 0.42f, size.height * 0.78f), Offset(size.width * 0.82f, size.height * 0.28f), 2.5.dp.toPx(), StrokeCap.Round)
                            }
                        }
                        Txt(name, 11, if (sel) 700 else 500, if (sel) on else Color(p.mut), Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        Group("On the page", p) {
            SwitchRow("Colour the marks", "Amber circle at the end of a ruku, green at a quarter of a para, blue first word of a para", o.marks, p) { onOpts(o.copy(marks = it)) }
            Box(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 18.dp).background(on.copy(alpha = 0.07f)))
            SwitchRow("Ruled lines", "A thin line between the rows, as in the printed 16-line Quran", o.lines, p) { onOpts(o.copy(lines = it)) }
            Box(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 18.dp).background(on.copy(alpha = 0.07f)))
            SwitchRow("Keep the screen on", "While the Quran is open", o.keepOn, p) { onOpts(o.copy(keepOn = it)) }
        }
        Group("Translation", p) {
            Row(Modifier.fillMaxWidth().padding(10.dp).clip(RoundedCornerShape(22.dp)).background(on.copy(alpha = 0.06f)).padding(4.dp)) {
                listOf("Urdu", "English", "Both").forEachIndexed { i, label ->
                    val sel = o.lang == i
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (sel) Color(p.pri) else Color.Transparent)
                            .clickable { onOpts(o.copy(lang = i)) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Txt(label, 13, 600, if (sel) Color(p.onPri) else on) }
                }
            }
            Txt("Urdu: Junagarhi · English: Saheeh International", 12, 500, mut, Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp))
        }
        Group("Translation size", p) {
            Row(Modifier.fillMaxWidth().padding(10.dp).clip(RoundedCornerShape(22.dp)).background(on.copy(alpha = 0.06f)).padding(4.dp)) {
                listOf("Small", "Medium", "Large").forEachIndexed { i, label ->
                    val sel = o.trans == i
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (sel) Color(p.pri) else Color.Transparent)
                            .clickable { onOpts(o.copy(trans = i)) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Txt(label, 13, 600, if (sel) Color(p.onPri) else on) }
                }
            }
        }
        Group("Reading history", p) {
            Row(
                Modifier.fillMaxWidth().clickable { onClearRecent(); Toast.makeText(context, "Recent pages cleared", Toast.LENGTH_SHORT).show() }.padding(horizontal = 18.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Txt("Clear recent pages", 15, 600, on)
                    Txt("Your place and your saved pages stay", 12, 500, mut, Modifier.padding(top = 2.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun Group(title: String, p: Pal, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Txt(title, 13, 600, Color(p.mut), Modifier.padding(start = 10.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(p.on).copy(alpha = 0.06f)), content = content)
    }
}

@Composable
private fun SwitchRow(title: String, sub: String?, checked: Boolean, p: Pal, onChange: (Boolean) -> Unit) {
    val on = Color(p.on)
    val track by animateColorAsState(if (checked) Color(p.pri) else on.copy(alpha = 0.2f), tween(200), label = "track")
    val knob by animateDpAsState(if (checked) 22.dp else 2.dp, tween(200), label = "knob")
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Txt(title, 15, 600, on)
            if (sub != null) Txt(sub, 12, 500, Color(p.mut), Modifier.padding(top = 2.dp))
        }
        Box(Modifier.width(48.dp).height(28.dp).clip(CircleShape).background(track)) {
            Box(Modifier.offset(x = knob, y = 2.dp).size(24.dp).clip(CircleShape).background(if (checked) Color(p.onPri) else Color.White.copy(alpha = 0.92f)))
        }
    }
}

private fun DrawScope.drawBookmark(c: Color, filled: Boolean) = drawMIcon(MIcon.BOOKMARK, c, filled)

@Composable
private fun ActionTile(label: String, active: Boolean, p: Pal, modifier: Modifier, onClick: () -> Unit, onHold: (() -> Unit)? = null, icon: DrawScope.(Color) -> Unit) {
    val on = Color(p.on)
    val fg = if (active) Color(p.onPri) else on
    val haptic = LocalHapticFeedback.current
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(if (active) Color(p.pri) else on.copy(alpha = 0.07f))
            .pointerInput(onHold != null) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { if (onHold != null) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onHold() } },
                )
            }.padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(24.dp)) { icon(this, fg) }
        Txt(label, 12, 600, fg, Modifier.padding(top = 6.dp))
    }
}

/** The touched ayah: as printed, its Urdu translation, and what you can do with it. */
@Composable
private fun AyahTab(p: Pal, ayah: Int?, page: Int, pageBookmarked: Boolean, trans: Int, lang: Int, onTafsir: () -> Unit, onToggleBookmark: () -> Unit) {
    val context = LocalContext.current
    val on = Color(p.on); val mut = Color(p.mut)
    if (ayah == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Txt("Touch an ayah", 17, 700, on)
            Txt("Touch any ayah on a page to read its translation here, copy it or share it.", 14, 500, mut, Modifier.padding(top = 6.dp), align = TextAlign.Center)
        }
        return
    }
    val urdu by produceState<String?>(null, ayah) { value = withContext(Dispatchers.IO) { QuranData.translation(context, ayah) } }
    val english by produceState<String?>(null, ayah) { value = withContext(Dispatchers.IO) { QuranData.english(context, ayah) } }
    val surah = QuranData.surahOf(ayah)
    val number = QuranData.ayahInSurah(ayah)
    val arabic = remember(ayah) { QuranData.ayahFull(ayah) }
    val tSize = listOf(16, 19, 23)[trans.coerceIn(0, 2)]
    Column(Modifier.fillMaxSize().sheetFade(Color(p.bg)).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt(QuranData.surahs[surah].en, 22, 700, on)
                Txt("Ayah $number · page $page · para ${QuranData.paraOfPage(page)}", 13, 500, mut)
            }
            Text(String(intArrayOf(QuranData.surahs[surah].glyph, 0xE903), 0, 2), style = TextStyle(color = Color(p.pri), fontSize = 26.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl))
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(on.copy(alpha = 0.07f)).padding(horizontal = 18.dp, vertical = 20.dp)) {
            Text(
                arabic, Modifier.fillMaxWidth(),
                style = TextStyle(color = on, fontSize = 26.sp, lineHeight = 52.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center),
            )
        }
        Spacer(Modifier.height(16.dp))
        if (lang != 1) Text(
            urdu ?: "", Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            style = TextStyle(color = on, fontSize = tSize.sp, lineHeight = (tSize * 2).sp, fontFamily = UrduNastaliq, textDirection = TextDirection.Rtl, textAlign = TextAlign.Start),
        )
        if (lang == 2) Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(on.copy(alpha = 0.1f)))
        if (lang != 0) Text(
            english ?: "", Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            style = TextStyle(color = on.copy(alpha = 0.92f), fontSize = (tSize - 2).sp, lineHeight = ((tSize - 2) * 1.55f).sp, fontFamily = Sans),
        )
        Row(
            Modifier.padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(on.copy(alpha = 0.09f)).clickable(onClick = onTafsir)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Txt("Tafseer", 16, 700, on)
                Txt("Ibn Kathir, in English and Urdu", 12, 500, mut)
            }
            Canvas(Modifier.size(20.dp)) { drawChevronRight(on) }
        }
        Spacer(Modifier.height(18.dp))
        val shownText = listOfNotNull(if (lang != 1) urdu else null, if (lang != 0) english else null).joinToString("\n\n")
        val text = "$arabic\n\n$shownText\n\n(${QuranData.surahs[surah].en} ${surah + 1}:$number)"
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTile("Copy", false, p, Modifier.weight(1f), {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Ayah", text))
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
            }) { c -> drawMIcon(MIcon.CONTENT_COPY, c) }
            ActionTile("Share", false, p, Modifier.weight(1f), {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }, {
                // hold: the ayah as a picture
                val parts = buildList {
                    if (lang != 1 && !urdu.isNullOrBlank()) add(ShareCard.Part(urdu!!, true))
                    if (lang != 0 && !english.isNullOrBlank()) add(ShareCard.Part(english!!, false))
                }
                ShareCard.share(context, arabic, parts, "${QuranData.surahs[surah].en} · ${surah + 1}:$number", QuranData.surahs[surah].glyph)
            }) { c -> drawMIcon(MIcon.SHARE, c) }
            ActionTile(if (pageBookmarked) "Saved" else "Save page", pageBookmarked, p, Modifier.weight(1f), onToggleBookmark) { c -> drawMIcon(MIcon.BOOKMARK, c, pageBookmarked) }
        }
        Spacer(Modifier.height(14.dp))
    }
}

/** The list fades into the sheet's own colour at its top and bottom (Brief You's S-curve, as on the home screen), so nothing is cut sharply. */
internal fun Modifier.sheetFade(color: Color): Modifier = this.drawWithContent {
    drawContent()
    val fade = 18.dp.toPx()
    drawRect(edgeFadeBrush(color, solidAtBottom = false, height = fade), size = androidx.compose.ui.geometry.Size(size.width, fade))
    translate(top = size.height - fade) {
        drawRect(edgeFadeBrush(color, solidAtBottom = true, height = fade), size = androidx.compose.ui.geometry.Size(size.width, fade))
    }
}
