package com.ay.muslimyou

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Which names are open on the Dua tab: Allah's, or the Prophet's. */
internal enum class NamesKind(val title: String, val arabic: String) {
    ALLAH("Names of Allah", "أسماء الله"),
    PROPHET("Names of the Prophet", "أسماء النبي"),
    ;
    val list: List<NameEntry> get() = if (this == ALLAH) NamesData.allah else NamesData.prophet
    val short: String get() = if (this == ALLAH) "Allah's names" else "Prophet's names"
}

/** The two tiles under the time-of-day card. A small ﷺ follows النبي in the Arabic (the only app font that has the sign is Mehr Nastaliq). */
@Composable
internal fun NamesTiles(p: Pal, onOpen: (NamesKind) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NamesKind.values().forEach { k -> NamesTile(p, k, Modifier.weight(1f)) { onOpen(k) } }
    }
}

@Composable
private fun NamesTile(p: Pal, kind: NamesKind, modifier: Modifier, onClick: () -> Unit) {
    val on = Color(p.on)
    val haptic = LocalHapticFeedback.current
    Column(
        modifier.clip(RoundedCornerShape(28.dp)).background(on.copy(alpha = 0.07f))
            .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }
            .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
    ) {
        // the small ﷺ is its own text, to the left of the Arabic, so the two never overlap
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (kind == NamesKind.PROPHET) {
                Text("ﷺ", Modifier.padding(end = 8.dp), style = TextStyle(color = on.copy(alpha = 0.7f), fontSize = 15.sp, fontFamily = UrduNastaliq))
            }
            Text(kind.arabic, maxLines = 1, style = TextStyle(color = on, fontSize = 27.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
        }
        Txt(kind.short, 14, 700, on, Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth().padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("${kind.list.size} names", 12, 500, Color(p.mut), Modifier.weight(1f))
            Box(Modifier.size(28.dp).clip(CircleShape).background(Color(p.pri)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(16.dp)) { drawChevronRight(Color(p.onPri)) }
            }
        }
    }
}

/** The names read one a page: a progress line, the Arabic in a rounded panel, how it is said and what it means; Copy in the bar. */
@Composable
internal fun NamesReader(p: Pal, kind: NamesKind, start: Int) {
    val context = LocalContext.current
    val list = kind.list
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    val pager = rememberPagerState(initialPage = start.coerceIn(0, list.size - 1)) { list.size }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var sheet by remember { mutableStateOf(false) }
    val prefs = remember { context.getSharedPreferences("dua", Context.MODE_PRIVATE) }
    var savedSet by remember { mutableStateOf(prefs.getStringSet("nbm", emptySet())!!.toSet()) }
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.1f)).semantics { contentDescription = "Back" }.pressClick(0.9f) { back?.onBackPressed() },
                contentAlignment = Alignment.Center,
            ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Txt(kind.title, 20, 600, on)
                Txt("${pager.currentPage + 1} of ${list.size}", 12, 500, mut)
            }
        }
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(on.copy(alpha = 0.12f))) {
            Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth((pager.currentPage + 1f) / list.size).height(3.dp).clip(CircleShape).background(Color(p.pri)))
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 12.dp, reverseLayout = true) { i ->
                val id = "${kind.name}:$i"
                NameCard(p, kind, list[i], id in savedSet) {
                    val next = if (id in savedSet) savedSet - id else savedSet + id
                    savedSet = next; prefs.edit().putStringSet("nbm", next).apply()
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(170.dp).drawBehind { drawRect(edgeFadeBrush(bg, solidAtBottom = true)) })
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).width(290.dp)
                    .clip(RoundedCornerShape(32.dp)).background(androidx.compose.ui.graphics.lerp(bg, on, 0.12f)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // read from right to left like the Arabic: the next name is to the left, so Next sits on the left
                DuaRound(p, null, "Next name", pager.currentPage < list.size - 1, true, true) { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
                // a random name: a quick way to browse
                Row(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(24.dp)).background(on.copy(alpha = 0.1f))
                        .semantics { contentDescription = "Go to a random name" }
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            var r = pager.currentPage
                            while (list.size > 1 && r == pager.currentPage) r = kotlin.random.Random.nextInt(list.size)
                            scope.launch { pager.animateScrollToPage(r) }
                        },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    Canvas(Modifier.size(20.dp)) { drawMIcon(MIcon.SHUFFLE, on) }
                    Txt("Random", 14, 700, on, Modifier.padding(start = 5.dp))
                }
                DuaRound(p, null, "Previous name", pager.currentPage > 0, false, true) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
                DuaRound(p, MIcon.FORMAT_LIST_NUMBERED, "All the names", true, false) { sheet = true }
            }
        }
    }
    if (sheet) NamesSheet(p, kind, pager.currentPage, savedSet, onJump = { i -> sheet = false; scope.launch { pager.scrollToPage(i) } }, onClose = { sheet = false })
}

@Composable
private fun NameCard(p: Pal, kind: NamesKind, e: NameEntry, saved: Boolean, onSave: () -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val context = LocalContext.current
    val text = "${e.arabic}\n${e.say}: ${e.meaning}" + if (e.source.isNotBlank()) "\n${e.source}" else ""

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(on.copy(alpha = 0.07f)).verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 130.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val grow = floatArrayOf(0.85f, 1f, 1.15f)[Prefs.int("dua", "namesSize", 1).coerceIn(0, 2)]
        Box(Modifier.clip(RoundedCornerShape(32.dp)).background(on.copy(alpha = 0.09f)).padding(horizontal = 36.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                e.arabic, maxLines = 2,
                style = TextStyle(color = on, fontSize = (50 * grow).sp, lineHeight = (90 * grow).sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Center),
            )
        }
        Txt(e.say, if (grow < 0.9f) 20 else 26, 700, on, Modifier.padding(top = 22.dp), align = TextAlign.Center)
        Txt(e.meaning, if (grow < 0.9f) 16 else 20, 500, Color(p.pri), Modifier.padding(top = 6.dp), align = TextAlign.Center)
        if (e.source.isNotBlank()) {
            Box(Modifier.padding(top = 22.dp, bottom = 16.dp).fillMaxWidth().height(1.dp).background(on.copy(alpha = 0.12f)))
            Txt(e.source, 14, 500, mut, align = TextAlign.Center)
        }
        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DuaAction(p, if (saved) "Saved" else "Save", saved, { c -> drawMIcon(MIcon.BOOKMARK, c, saved) }, onSave)
            DuaAction(p, "Copy", false, { c -> drawMIcon(MIcon.CONTENT_COPY, c) }, {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Name", text))
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
            })
            // as in the duas: tap shares the text, hold shares it as a picture
            DuaAction(p, "Share", false, { c -> drawMIcon(MIcon.SHARE, c) }, {
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
                context.startActivity(android.content.Intent.createChooser(send, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }, {
                ShareCard.share(context, e.arabic, listOf(ShareCard.Part("${e.say}: ${e.meaning}", false)), kind.title, null)
            })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NamesSheet(p: Pal, kind: NamesKind, index: Int, saved: Set<String>, onJump: (Int) -> Unit, onClose: () -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    val list = kind.list
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (index - 2).coerceAtLeast(0))
    ModalBottomSheet(
        onDismissRequest = onClose, shape = SheetShape, sheetState = rememberFullSheetState(),
        containerColor = Color(p.bg), contentColor = on,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.66f).navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
                Txt(kind.title, 16, 700, on, Modifier.weight(1f))
                Txt("${list.size} names", 12, 500, mut)
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Txt("Text size", 14, 600, mut, Modifier.padding(start = 8.dp))
                SlideSwitch(p, listOf("Small", "Medium", "Large"), Prefs.int("dua", "namesSize", 1).coerceIn(0, 2)) { Prefs.setInt("dua", "namesSize", it) }
            }
            LazyColumn(Modifier.fillMaxSize().sheetFade(Color(p.bg)), state = state, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 20.dp)) {
                itemsIndexed(list) { i, e ->
                    val cur = i == index
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (cur) Color(p.pri).copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onJump(i) }.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(if (cur) Color(p.pri) else on.copy(alpha = 0.09f)), contentAlignment = Alignment.Center) {
                            Txt("${i + 1}", 14, 700, if (cur) Color(p.onPri) else on.copy(alpha = 0.8f))
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(e.say, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = on, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = Sans))
                            Text(e.meaning, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(color = mut, fontSize = 12.sp, fontFamily = Sans))
                        }
                        Text(
                            e.arabic, Modifier.padding(start = 10.dp).width(96.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = TextStyle(color = on.copy(alpha = 0.8f), fontSize = 18.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl, textAlign = TextAlign.Right),
                        )
                        if ("${kind.name}:$i" in saved) Canvas(Modifier.padding(start = 8.dp).size(18.dp)) { drawMIcon(MIcon.BOOKMARK, Color(0xFFFF9800), true) }
                    }
                }
            }
        }
    }
}
