package com.ay.muslimyou

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDateTime

internal fun quranPrefs(c: Context) = c.getSharedPreferences("quran", Context.MODE_PRIVATE)

/** The pages you last closed the reader on, newest first. */
internal fun recentPages(c: Context): List<Int> =
    (quranPrefs(c).getString("recent", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }

internal fun pushRecentPage(c: Context, page: Int) {
    val list = (listOf(page) + recentPages(c).filter { it != page }).take(8)
    quranPrefs(c).edit().putString("recent", list.joinToString(",")).apply()
}

/** The Quran tab: its home page first; the reader opens from it (page 0 means "where you stopped"). */
@Composable
fun QuranSection(p: Pal, onClose: () -> Unit) {
    var reader by remember { mutableStateOf<Int?>(null) }
    Box(Modifier.fillMaxSize()) {
        QuranHome(p, onClose, { reader = it }, reader)
        AnimatedVisibility(
            visible = reader != null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(320)) { it / 10 },
            exit = fadeOut(tween(180)),
        ) { QuranReader(p, startPage = reader ?: 0) { reader = null } }
    }
}

private class Goto(val title: String, val sub: String, val page: Int)

/** What a typed destination means: "2:255", "page 50", a surah's number or part of its name. */
private fun gotoFor(q: String): List<Goto> {
    val out = ArrayList<Goto>()
    Regex("""^(\d{1,3})\s*[:.]\s*(\d{1,3})$""").find(q)?.let { m ->
        val s = m.groupValues[1].toInt(); val a = m.groupValues[2].toInt()
        val sur = QuranData.surahs.getOrNull(s - 1)
        if (sur != null && a in 1..sur.count) out += Goto("${sur.en} $s:$a", "page ${QuranData.pageOfAyah(sur.start + a - 1)}", QuranData.pageOfAyah(sur.start + a - 1))
        return out
    }
    Regex("""^(?:page|pg|p)\s*(\d{1,3})$""", RegexOption.IGNORE_CASE).find(q)?.let { m ->
        val n = m.groupValues[1].toInt()
        if (n in 1..QuranData.PAGES) out += Goto("Page $n", QuranData.surahs[QuranData.pageInfo(n).first].en, n)
        return out
    }
    Regex("""^(\d{1,3})$""").find(q)?.let { m ->
        val n = m.groupValues[1].toInt()
        QuranData.surahs.getOrNull(n - 1)?.let { out += Goto("Surah $n · ${it.en}", "page ${it.page}", it.page) }
        if (n in 1..QuranData.PAGES) out += Goto("Page $n", QuranData.surahs[QuranData.pageInfo(n).first].en, n)
    }
    return out
}

private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

@Composable
private fun QuranHome(p: Pal, onClose: () -> Unit, onOpen: (Int) -> Unit, readerOpen: Int?) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(QuranData.isLoaded) }
    LaunchedEffect(Unit) {
        if (!ready) { withContext(Dispatchers.Default) { QuranData.load(context) }; ready = true }
    }
    BackHandler(onBack = onClose)
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    LightStatusBar(bg.luminance() > 0.5f)
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.08f))
                        .semantics { contentDescription = "Back" }.clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(20.dp)) {
                        drawLine(on, Offset(size.width * 0.62f, size.height * 0.2f), Offset(size.width * 0.3f, size.height * 0.5f), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(on, Offset(size.width * 0.3f, size.height * 0.5f), Offset(size.width * 0.62f, size.height * 0.8f), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
                Txt("Quran", 26, 700, on, Modifier.padding(start = 14.dp).weight(1f))
                Text("القرآن الكريم", Modifier.padding(end = 8.dp), style = TextStyle(color = mut, fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
            }
            if (!ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Txt("Opening the Quran…", 15, 500, mut) }
                return@Column
            }
            val prefs = remember(readerOpen) { quranPrefs(context) }
            val last = remember(readerOpen) { prefs.getInt("page", 1).coerceIn(1, QuranData.PAGES) }
            val recents = remember(readerOpen) { recentPages(context).filter { it != last }.take(6) }
            val bookmarks = remember(readerOpen) { (prefs.getStringSet("bm", emptySet()) ?: emptySet()).mapNotNull { it.toIntOrNull() }.sorted() }
            var query by remember { mutableStateOf("") }
            var tab by remember { mutableStateOf(0) }
            val q = query.trim()
            val goto = remember(q) { if (q.isEmpty()) emptyList() else gotoFor(q) }
            val found = remember(q) {
                if (q.isEmpty()) QuranData.surahs.indices.toList()
                else QuranData.surahs.indices.filter { i ->
                    val s = QuranData.surahs[i]
                    norm(s.en).contains(norm(q)) || s.ar.contains(q)
                }
            }
            val info = QuranData.pageInfo(last)
            val now = remember { LocalDateTime.now() }
            // two quiet suggestions that depend on the day and the hour
            val suggestions = buildList {
                if (now.dayOfWeek == DayOfWeek.FRIDAY) add("Al-Kahf" to 17)
                if (now.hour >= 20 || now.hour < 4) add("Al-Mulk" to 66)
            }

            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
                item {
                    Box(
                        Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                            .background(on.copy(alpha = 0.08f)).padding(horizontal = 20.dp, vertical = 15.dp),
                    ) {
                        if (query.isEmpty()) Txt("Go to a surah, a page, or 2:255", 15, 500, mut)
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = TextStyle(color = on, fontSize = 15.sp, fontFamily = Sans),
                            cursorBrush = SolidColor(on),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = {
                                (goto.firstOrNull()?.page ?: found.singleOrNull()?.let { QuranData.surahs[it].page })?.let(onOpen)
                            }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (q.isEmpty()) {
                    item { HeroCard(p, last, info.first, info.second, onOpen) }
                    item { ParaMap(p, on, info.second, onOpen) }
                    if (suggestions.isNotEmpty()) item {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            suggestions.forEach { (name, idx) ->
                                val day = if (name == "Al-Kahf") "Friday" else "Tonight"
                                Row(
                                    Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(p.cont))
                                        .clickable { onOpen(QuranData.surahs[idx].page) }.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Txt(day, 12, 500, Color(p.onCont).copy(alpha = 0.75f))
                                        Txt(name, 15, 700, Color(p.onCont))
                                    }
                                    Text(
                                        String(intArrayOf(QuranData.surahs[idx].glyph, 0xE903), 0, 2),
                                        style = TextStyle(color = Color(p.onCont), fontSize = 20.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl),
                                    )
                                }
                            }
                        }
                    }
                    if (recents.isNotEmpty()) {
                        item { Txt("Recent", 14, 600, mut, Modifier.padding(start = 24.dp, top = 14.dp, bottom = 8.dp)) }
                        item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recents) { pg -> PageChip(pg, on, onOpen) }
                            }
                        }
                    }
                    if (bookmarks.isNotEmpty()) {
                        item { Txt("Bookmarks", 14, 600, mut, Modifier.padding(start = 24.dp, top = 14.dp, bottom = 8.dp)) }
                        item {
                            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(bookmarks) { pg -> PageChip(pg, on, onOpen) }
                            }
                        }
                    }
                    item {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                            listOf("Surahs", "Paras").forEachIndexed { i, label ->
                                val sel = tab == i
                                Box(
                                    Modifier.padding(end = 8.dp).clip(RoundedCornerShape(50)).background(if (sel) Color(p.pri) else on.copy(alpha = 0.08f))
                                        .clickable { tab = i }.padding(horizontal = 18.dp, vertical = 9.dp),
                                ) { Txt(label, 14, 600, if (sel) Color(p.onPri) else on) }
                            }
                        }
                    }
                }
                items(goto) { g ->
                    Row(Modifier.fillMaxWidth().clickable { onOpen(g.page) }.padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Txt(g.title, 16, 700, Color(p.pri)); Txt(g.sub, 12, 500, mut) }
                        Txt("Go", 13, 700, Color(p.pri))
                    }
                }
                if (q.isNotEmpty() || tab == 0) {
                    itemsIndexed(found) { _, i ->
                        val s = QuranData.surahs[i]
                        Row(Modifier.fillMaxWidth().clickable { onOpen(s.page) }.padding(horizontal = 24.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Txt("${i + 1}", 14, 600, mut, Modifier.width(36.dp))
                            Column(Modifier.weight(1f)) {
                                Txt(s.en, 16, 600, on)
                                Txt("${s.count} ayahs · page ${s.page}", 12, 500, mut)
                            }
                            Text(String(intArrayOf(s.glyph, 0xE903), 0, 2), style = TextStyle(color = on, fontSize = 22.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl))
                        }
                    }
                } else {
                    itemsIndexed(QuranData.paras) { i, para ->
                        Row(Modifier.fillMaxWidth().clickable { onOpen(para.page) }.padding(horizontal = 24.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Txt("${i + 1}", 14, 600, mut, Modifier.width(36.dp))
                            Column(Modifier.weight(1f)) {
                                Txt("Para ${i + 1}", 16, 600, on)
                                Txt("page ${para.page}", 12, 500, mut)
                            }
                            Text(para.name, style = TextStyle(color = on, fontSize = 20.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageChip(page: Int, on: Color, onOpen: (Int) -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(20.dp)).background(on.copy(alpha = 0.08f)).clickable { onOpen(page) }.padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Txt("Page $page", 14, 700, on)
        Txt(QuranData.surahs[QuranData.pageInfo(page).first].en, 12, 500, on.copy(alpha = 0.65f))
    }
}

/** The big "Continue reading" card: where you stopped, a line of that page, and a round go button. */
@Composable
private fun HeroCard(p: Pal, page: Int, surah: Int, para: Int, onOpen: (Int) -> Unit) {
    val onPri = Color(p.onPri)
    val preview = remember(page) {
        (QuranData.lines(page).firstOrNull { it is QWords } as? QWords)?.words?.joinToString(" ") { it.text } ?: ""
    }
    Box(
        Modifier.padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(36.dp))
            .background(Color(p.pri)).clickable { onOpen(0) },
    ) {
        // the surah's own calligraphy, large and faint, as the card's watermark
        Text(
            String(intArrayOf(QuranData.surahs[surah].glyph, 0xE903), 0, 2),
            Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 62.dp),
            style = TextStyle(color = onPri.copy(alpha = 0.13f), fontSize = 92.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl),
        )
        Column(Modifier.padding(24.dp)) {
            Txt("Continue reading", 13, 600, onPri.copy(alpha = 0.8f))
            Txt(QuranData.surahs[surah].en, 30, 700, onPri, Modifier.padding(top = 2.dp))
            Txt("Page $page · Para $para", 14, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
            Text(
                preview, Modifier.padding(top = 18.dp).fillMaxWidth(), maxLines = 1, softWrap = false,
                style = TextStyle(color = onPri.copy(alpha = 0.92f), fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl),
            )
            Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(onPri.copy(alpha = 0.22f))) {
                        Box(Modifier.fillMaxWidth(page / QuranData.PAGES.toFloat()).height(6.dp).clip(CircleShape).background(onPri))
                    }
                    Txt("$page of ${QuranData.PAGES} pages", 12, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 6.dp))
                }
                Box(Modifier.padding(start = 18.dp).size(52.dp).clip(CircleShape).background(onPri), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(20.dp)) {
                        val c = Color(p.pri)
                        drawLine(c, Offset(size.width * 0.38f, size.height * 0.2f), Offset(size.width * 0.7f, size.height * 0.5f), 2.5.dp.toPx(), StrokeCap.Round)
                        drawLine(c, Offset(size.width * 0.7f, size.height * 0.5f), Offset(size.width * 0.38f, size.height * 0.8f), 2.5.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    }
}

/** The thirty paras as a map: done, where you are, still to come. Touch one to open it. */
@Composable
private fun ParaMap(p: Pal, on: Color, current: Int, onOpen: (Int) -> Unit) {
    val pri = Color(p.pri); val onPri = Color(p.onPri)
    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(on.copy(alpha = 0.06f)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("The 30 paras", 14, 600, on, Modifier.weight(1f))
            Txt("Para $current of 30", 12, 500, on.copy(alpha = 0.65f))
        }
        for (r in 0 until 3) Row(Modifier.fillMaxWidth().padding(top = if (r == 0) 12.dp else 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in 0 until 10) {
                val n = r * 10 + c + 1
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(8.dp))
                        .background(when { n == current -> pri; n < current -> pri.copy(alpha = 0.4f); else -> on.copy(alpha = 0.1f) })
                        .clickable { onOpen(QuranData.paras[n - 1].page) },
                    contentAlignment = Alignment.Center,
                ) { Txt("$n", 11, 700, if (n == current) onPri else on.copy(alpha = if (n < current) 0.85f else 0.55f)) }
            }
        }
    }
}
