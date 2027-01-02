package com.ay.muslimyou

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.pager.PagerState
import android.content.res.Configuration
import android.app.Activity
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
private fun spOf(dp: Float): TextUnit = with(LocalDensity.current) { dp.dp.toSp() }


/** The reader's settings, kept in the "quran" preferences. [trans] is the translation text size in the sheet: 0 small, 1 medium, 2 large; [lang] is 0 Urdu, 1 English, 2 both. */
data class QOpts(val marks: Boolean, val lines: Boolean, val keepOn: Boolean, val trans: Int, val lang: Int, val theme: Int = 0)

/** What the touch sheet was opened for: which tab, and which ayah (if one was touched). */
private class SheetReq(val tab: Int, val ayah: Int?)

/** The reader: the 16-line IndoPak mushaf, swiped like a book (page 1 on the right). Touch an ayah for its sheet. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuranReader(p: Pal, startPage: Int = 0, onTheme: (Int) -> Unit = {}, onPage: (Int) -> Unit = {}) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(QuranData.isLoaded) }
    LaunchedEffect(Unit) {
        if (!ready) { withContext(Dispatchers.Default) { QuranData.load(context) }; ready = true }
    }
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    val light = bg.luminance() > 0.5f
    LightStatusBar(light)
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }) {
        if (!ready) {
            Txt("Opening the Quran…", 16, 500, mut, Modifier.align(Alignment.Center))
            return@Box
        }
        val prefs = remember { context.getSharedPreferences("quran", Context.MODE_PRIVATE) }
        // sideways, two pages are open side by side as in the book: page 1 and 2, then 3 and 4, the odd one on the right
        val land = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        // the page you are on, kept across a turn of the phone: sideways it stays the one you held upright until you swipe away from its pair
        var at by remember { mutableIntStateOf((if (startPage > 0) startPage else prefs.getInt("page", 1)).coerceIn(1, QuranData.PAGES)) }
        fun indexOf(page: Int) = if (land) (page - 1) / 2 else page - 1
        val pager = remember(land) { PagerState(currentPage = indexOf(at)) { if (land) (QuranData.PAGES + 1) / 2 else QuranData.PAGES } }
        fun pageAt(index: Int) = if (!land) index + 1 else if (indexOf(at) == index) at else index * 2 + 1
        LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { at = pageAt(it); prefs.edit().putInt("page", at).apply(); onPage(at) } }
        var sheet by remember { mutableStateOf<SheetReq?>(null) }
        var tafsirAyah by remember { mutableStateOf<Int?>(null) }
        var tafsirShown by remember { mutableStateOf(false) }
        var bookmarks by remember { mutableStateOf((prefs.getStringSet("bm", emptySet()) ?: emptySet()).mapNotNull { it.toIntOrNull() }.toSet()) }
        fun toggleBookmark(page: Int) {
            bookmarks = if (page in bookmarks) bookmarks - page else bookmarks + page
            prefs.edit().putStringSet("bm", bookmarks.map { it.toString() }.toSet()).apply()
        }
        val scope = rememberCoroutineScope()
        val follow = remember { SheetFollow(scope) }
        fun openSheet(r: SheetReq) { sheet = r; follow.animateTo(1f, 320) }
        fun closeSheet(then: () -> Unit = {}) { follow.animateTo(0f, 240) { sheet = null; then() } }
        val shown = pageAt(pager.currentPage)
        val info = remember(shown) { QuranData.pageInfo(shown) }
        val fontDp = (if (LocalConfiguration.current.smallestScreenWidthDp > 550) 34f else 25f) * floatArrayOf(0.9f, 1f, 1.08f)[Prefs.int("quran", "mushafSize", 1).coerceIn(0, 2)]

        // the choices live in Prefs, so Settings changes them under the open page
        val opts = QOpts(Prefs.bool("quran", "marks", true), Prefs.bool("quran", "lines", true), Prefs.bool("quran", "keepon", false), Prefs.int("quran", "trans", 1), Prefs.int("quran", "lang", 2), Prefs.int("quran", "theme", 0))
        fun setOpts(o: QOpts) {
            val old = opts
            Prefs.setBool("quran", "marks", o.marks); Prefs.setBool("quran", "lines", o.lines); Prefs.setBool("quran", "keepon", o.keepOn)
            Prefs.setInt("quran", "trans", o.trans); Prefs.setInt("quran", "lang", o.lang); Prefs.setInt("quran", "theme", o.theme)
            if (o.theme != old.theme) onTheme(o.theme)
        }
        val view = LocalView.current
        DisposableEffect(opts.keepOn) {
            view.keepScreenOn = opts.keepOn
            onDispose { view.keepScreenOn = false }
        }

        val hideBars = land && !tafsirShown
        DisposableEffect(hideBars) {
            var ctx: Context? = view.context
            while (ctx is android.content.ContextWrapper && ctx !is Activity) ctx = ctx.baseContext
            val bars = (ctx as? Activity)?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
            if (hideBars && bars != null) {
                bars.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
            onDispose { if (hideBars) bars?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
        }

        // sideways the camera hole is on one side only: the same room is left on both, so the pair sits in the middle of the screen
        val cut = WindowInsets.displayCutout.asPaddingValues()
        val dir = LocalLayoutDirection.current
        val cutSide = maxOf(cut.calculateLeftPadding(dir), cut.calculateRightPadding(dir))

        // no bar on top: the strip above the page already names the surah, the page and the para. Back closes; the pill below, or any ayah, opens the sheet.
        // swiping up anywhere on the page opens the sheet, as the pill below does (the page has no vertical scroll of its own)
        val swipeUpPx = with(LocalDensity.current) { 56.dp.toPx() }
        ReaderHost(
            base = p, readerOpen = tafsirShown, onBarHidden = {}, onClosed = { tafsirShown = false },
            home = {
        Column(
            Modifier.fillMaxSize().then(if (land) Modifier.padding(horizontal = cutSide) else Modifier.statusBarsPadding().navigationBarsPadding())
                .graphicsLayer {
                    // the page blurs as the sheet comes up (Android 12 and up; the dim alone before)
                    if (android.os.Build.VERSION.SDK_INT >= 31 && follow.progress > 0.02f) {
                        val r = 14f * follow.progress * density
                        renderEffect = androidx.compose.ui.graphics.BlurEffect(r, r, androidx.compose.ui.graphics.TileMode.Clamp)
                    }
                }
                // swiping up anywhere on the page pulls the sheet up with the finger; letting go finishes it either way
                .draggable(
                    // only an upward movement opens the sheet; a downward swipe on the page does nothing
                    rememberDraggableState { dy ->
                        if (sheet == null && dy < 0f) { follow.snapTo(0f); sheet = SheetReq(1, null) }
                        if (sheet != null) follow.dragBy(dy)
                    },
                    Orientation.Vertical,
                    onDragStopped = { v -> if (sheet != null) follow.settle(v, { sheet = null }) },
                ),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                @Composable fun page(n: Int, font: Float, modifier: Modifier) = MushafPage(
                    page = n, p = p, fontDp = font, highlight = sheet?.ayah ?: -1, opts = opts,
                    bookmarked = n in bookmarks, onToggleBookmark = { toggleBookmark(n) },
                    onTapAyah = { a -> openSheet(SheetReq(0, a)) },
                    modifier = modifier,
                )
                HorizontalPager(state = pager, reverseLayout = true, modifier = Modifier.fillMaxSize()) { i ->
                    if (!land) page(i + 1, fontDp, Modifier.fillMaxSize())
                    else BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp)) {
                        // a whole page has to fit the short side, so the letters follow the height of a row, and the page is only as wide as
                        // suits them (a page stretched across half the screen has holes between its words)
                        val rowH = (maxHeight.value - 46f) / 16f
                        val size = floatArrayOf(0.94f, 1f, 1.05f)[Prefs.int("quran", "mushafSize", 1).coerceIn(0, 2)]
                        val font = min(fontDp, rowH * 0.69f * size)
                        val wide = min(font * 20.6f, (maxWidth.value - 29f) / 2f).dp
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center) {
                            val left = i * 2 + 2
                            if (left <= QuranData.PAGES) page(left, font, Modifier.width(wide).fillMaxHeight()) else Spacer(Modifier.width(wide))
                            Box(Modifier.padding(horizontal = 14.dp).width(1.dp).fillMaxHeight().background(on.copy(alpha = 0.2f)))
                            page(i * 2 + 1, font, Modifier.width(wide).fillMaxHeight())
                        }
                    }
                }
            }
            // a very slight progress line: one segment per para (as long as the para), filling from the right as the pages go, the para you are in brighter (the same thickness).
            // It is also the way into the sheet (tap it, or swipe up anywhere), so there is no separate pill
            if (!land) ProgressStrip(shown, Color(p.pri), on, onClick = { openSheet(SheetReq(1, null)) })
        }
        sheet?.let { req ->
            QuranSheet(
                p = p, follow = follow, startTab = req.tab, ayah = req.ayah, page = req.ayah?.let { QuranData.pageOfAyah(it) } ?: shown, bookmarks = bookmarks,
                opts = opts, onOpts = { setOpts(it) }, onClearRecent = { prefs.edit().remove("recent").apply() },
                onToggleBookmark = { toggleBookmark(it) },
                onGo = { page -> closeSheet(); at = page; scope.launch { pager.scrollToPage(indexOf(page)); prefs.edit().putInt("page", page).apply(); onPage(page) } },
                onClose = { sheet = null },
                onTafsir = { a -> closeSheet { tafsirAyah = a; tafsirShown = true } },
            )
        }
            },
            reader = {
                val ay = tafsirAyah ?: 0
                TafsirPage(p, QuranData.surahOf(ay), QuranData.ayahInSurah(ay) - 1) { _, _ -> }
            },
        )
    }
}

/**
 * One page, as the reference app draws it: a thin strip on top (surah name, page number, para name), then the rows,
 * each ruled off by a line; a row is a surah banner, a Bismillah, or a line of text.
 */
@Composable
private fun MushafPage(
    page: Int, p: Pal, fontDp: Float, highlight: Int, opts: QOpts, bookmarked: Boolean,
    onToggleBookmark: () -> Unit, onTapAyah: (Int) -> Unit, modifier: Modifier,
) {
    val lines = remember(page) { QuranData.lines(page) }
    val on = Color(p.on); val mut = Color(p.mut)
    val dark = Color(p.bg).luminance() < 0.5f
    val rule = if (opts.lines) on.copy(alpha = 0.28f) else Color.Transparent
    BoxWithConstraints(modifier.padding(horizontal = 4.dp)) {
        val avail = max(maxHeight.value, 200f)
        // sixteen rows share what is left after the top strip, the sixteen rule lines and a little spare
        val rowH = max((avail - 28f - 16f - 2f) / 16f, 10f).dp
        Column(Modifier.fillMaxWidth()) {
            TopStrip(page, on, bookmarked, onToggleBookmark)
            lines.forEachIndexed { idx, l ->
                when (l) {
                    is QWords -> {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(rule))
                        Box(
                            Modifier.fillMaxWidth().height(rowH).drawBehind {
                                drawLine(rule, Offset(0.5f, 0f), Offset(0.5f, size.height), 1.dp.toPx())
                                drawLine(rule, Offset(size.width - 0.5f, 0f), Offset(size.width - 0.5f, size.height), 1.dp.toPx())
                            }.padding(horizontal = 4.dp),
                        ) {
                            MushafRow(l.words, l.surahLast || page <= 2, page, fontDp, on, dark, highlight, Color(p.pri).copy(alpha = if (dark) 0.34f else 0.22f), opts.marks, onTapAyah, Modifier.fillMaxSize())
                        }
                    }
                    is QHeader -> Banner(l.surah, l.bismillah, rowH, p)
                    QBism -> Box(
                        Modifier.fillMaxWidth().height(rowH).background(Color(p.pri).copy(alpha = 0.3f)).border(1.dp, rule),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("﷽", style = TextStyle(color = on, fontSize = spOf(32f), lineHeight = spOf(44f), fontFamily = BismillahFont, textDirection = TextDirection.Rtl), maxLines = 1)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(rule))
        }
    }
}

/** The strip above a page: the surah of its last ayah, the page number (touch to bookmark), and the para. */
@Composable
private fun TopStrip(page: Int, on: Color, bookmarked: Boolean, onToggle: () -> Unit) {
    // the font is tall: give the line a box of its own and the strip room for it, or the names are cut in half
    val small = TextStyle(
        color = on, fontSize = spOf(13f), fontFamily = IndoPak, textDirection = TextDirection.Rtl,
        lineHeight = spOf(20f), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    // 28 dp: the 22 dp of the names and 6 dp of air above the first rule line
    // the page number is centred on the whole strip (not in what the two names leave), on the names' own line
    Box(Modifier.fillMaxWidth().height(28.dp).padding(bottom = 6.dp)) {
        Text(QuranData.surahs[QuranData.lastSurahOfPage(page)].ar, Modifier.align(Alignment.CenterStart).padding(start = 4.dp), style = small, maxLines = 1)
        Text(QuranData.paras[QuranData.paraOfPage(page) - 1].name, Modifier.align(Alignment.CenterEnd).padding(end = 4.dp), style = small, maxLines = 1)
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            // the bookmark has a slot of its own, with the same room on the other side, so the number stays where it is
            Box(Modifier.size(14.dp)) {
                if (bookmarked) Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    drawPath(
                        Path().apply { moveTo(w * 0.2f, 0f); lineTo(w * 0.8f, 0f); lineTo(w * 0.8f, h); lineTo(w * 0.5f, h * 0.72f); lineTo(w * 0.2f, h); close() },
                        Tint.bookmark,
                    )
                }
            }
            Text(
                page.toString(),
                Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onToggle).padding(horizontal = 6.dp).offset(y = 3.dp),
                style = TextStyle(
                    color = on, fontSize = spOf(13f), fontFamily = Sans, lineHeight = spOf(20f),
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                ),
            )
            Spacer(Modifier.size(14.dp))
        }
    }
}

/** A surah banner: the ayah count, the Bismillah calligraphy (when it fits there) and the surah's name in calligraphy. */
@Composable
private fun Banner(surah: Int, bismillah: Boolean, rowH: Dp, p: Pal) {
    val s = QuranData.surahs[surah]
    val on = Color(p.on)
    val calligraphy = TextStyle(
        color = on, textDirection = TextDirection.Rtl, lineHeight = spOf(36f),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    Row(
        Modifier.fillMaxWidth().height(rowH).background(Color(p.pri).copy(alpha = 0.3f)).border(1.dp, on.copy(alpha = 0.28f)).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(" ${arabicNumber(s.count)}", style = calligraphy.copy(fontSize = spOf(22f), fontFamily = UrduNastaliq), maxLines = 1)
        Text("آياتها", style = calligraphy.copy(fontSize = spOf(22f), fontFamily = IndoPak), maxLines = 1)
        Spacer(Modifier.weight(1f))
        if (bismillah) {
            Text("﷽", style = calligraphy.copy(fontSize = spOf(32f), lineHeight = spOf(44f), fontFamily = BismillahFont), maxLines = 1)
            Spacer(Modifier.weight(1f))
        }
        Text(String(intArrayOf(s.glyph, 0xE903), 0, 2), style = calligraphy.copy(fontSize = spOf(22f), fontFamily = SurahNames), maxLines = 1)
    }
}

private fun wordText(w: QWord, dark: Boolean, marks: Boolean): AnnotatedString = buildAnnotatedString {
    if (!marks) { append(w.text); return@buildAnnotatedString }
    val hi = SpanStyle()
    when {
        // only the ayah circle is coloured: amber at the end of a ruku, green at a quarter of the para (the quarter wins if both)
        w.marker && w.portion != null -> withStyle(hi.merge(SpanStyle(color = if (dark) Color(0xFF9CCC65) else Color(0xFF2E7D32)))) { append(w.text) }
        w.marker && w.ruku -> withStyle(hi.merge(SpanStyle(color = if (dark) Color(0xFFFFB300) else Color(0xFFE65100)))) { append(w.text) }
        // the first word of a new para
        w.paraStart -> withStyle(hi.merge(SpanStyle(color = if (dark) Color(0xFF64B5F6) else Color(0xFF1565C0)))) { append(w.text) }
        else -> withStyle(hi) { append(w.text) }
    }
}

/**
 * One row of text, fitted the way the reference app does it. The text is set at a fixed size. Unless it is the last row of a surah
 * (or one of the first three pages) the gaps between words are widened until the row is as wide as the page; a row that is still
 * too wide is scaled down to fit, and one that is narrower stays centred.
 */
@Composable
private fun MushafRow(
    words: List<QWord>, last: Boolean, page: Int, fontDp: Float, color: Color, dark: Boolean,
    highlight: Int, hiColor: Color, marks: Boolean, onTap: (Int) -> Unit, modifier: Modifier,
) {
    // the font is very tall (2.2 em); like the reference app, count the line as 1.4 em high and centre the letters in it,
    // so the height of the page never shrinks the text: only the width does
    val style = TextStyle(
        color = color, fontSize = spOf(fontDp), fontFamily = IndoPak, textDirection = TextDirection.Rtl,
        lineHeight = spOf(fontDp * 1.4f),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    val rects = remember(words) { FloatArray(words.size * 2) }
    Layout(
        content = {
            words.forEach { w ->
                if (w.marker && w.portion != null) {
                    // the quarter's sign stands above the ayah number, where the ruku's ع would; if a stop sign (ج, ط …) is already
                    // there, the two sit side by side, centred over the number
                    val beside = w.text.any { it == '\u0615' || it in '\u06D6'..'\u06DC' }
                    Box {
                        // The number and its stop sign are one shaped glyph run, so to move the sign over it is drawn twice: below the cut as it
                        // is, and above the cut moved right. The cut is 0.59 em over the baseline: between the circle's top (0.565) and
                        // the sign's foot (0.615) in this font.
                        var baseline by remember { mutableFloatStateOf(0f) }
                        Text(
                            wordText(w, dark, marks), style = style, maxLines = 1, softWrap = false, onTextLayout = { baseline = it.firstBaseline },
                            modifier = if (!beside) Modifier else Modifier.drawWithContent {
                                val em = fontDp.dp.toPx()
                                val cut = baseline - 0.59f * em
                                clipRect(-size.width, cut, size.width * 2f, size.height * 2f) { this@drawWithContent.drawContent() }
                                translate(left = 0.23f * em) { clipRect(-size.width, -size.height, size.width * 2f, cut) { this@drawWithContent.drawContent() } }
                            },
                        )
                        Text(
                            w.portion, Modifier.align(Alignment.Center).absoluteOffset(x = (if (beside) -fontDp * 0.2f else 0f).dp, y = (-fontDp * if (beside) 0.4f else 0.46f).dp),
                            style = TextStyle(
                                color = if (!marks) color else if (dark) Color(0xFF9CCC65) else Color(0xFF2E7D32),
                                fontSize = spOf(fontDp * if (beside) 0.44f else 0.5f), fontFamily = Sans, fontWeight = FontWeight.Bold, lineHeight = spOf(fontDp * 0.6f),
                            ),
                            maxLines = 1, softWrap = false,
                        )
                    }
                } else Text(wordText(w, dark, marks), style = style, maxLines = 1, softWrap = false)
            }
            Text(" ", style = style, maxLines = 1, softWrap = false) // measures the width of a space
        },
        modifier = modifier.drawBehind {
            // one rounded band behind each run of the touched ayah in this row, so the highlight is a whole, not a mark on each word
            if (highlight < 0) return@drawBehind
            var i = 0
            while (i < words.size) {
                if (words[i].ayah != highlight) { i++; continue }
                var j = i
                while (j + 1 < words.size && words[j + 1].ayah == highlight) j++
                val l = rects[2 * j]; val rt = rects[2 * i + 1]
                if (rt > l) drawRoundRect(hiColor, Offset(l - 3.dp.toPx(), 2.dp.toPx()), androidx.compose.ui.geometry.Size(rt - l + 6.dp.toPx(), size.height - 4.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                i = j + 1
            }
        }.pointerInput(words) {
            detectTapGestures { off ->
                var best = -1; var bd = Float.MAX_VALUE
                for (i in words.indices) {
                    val l = rects[2 * i]; val r = rects[2 * i + 1]
                    val d = if (off.x < l) l - off.x else if (off.x > r) off.x - r else 0f
                    if (d < bd) { bd = d; best = i }
                }
                if (best >= 0) onTap(words[best].ayah)
            }
        },
    ) { ms, c ->
        val n = words.size
        val d = density
        val ps = ms.take(n).map { it.measure(Constraints()) }
        val spW = ms[n].measure(Constraints()).width.toFloat()
        val sumW = ps.sumOf { it.width }.toFloat()
        // the circle that ends an ayah sits against the last word of its own ayah (not against the first word of the next): that gap is a
        // small fixed one and takes no part in the spreading; every other gap is a space plus the spreading
        val glue = 3f * d
        val glued = BooleanArray(n) { i -> i + 1 < n && words[i + 1].marker }
        val nGlued = glued.count { it }
        val spaces = (n - 1 - nGlued).coerceAtLeast(0)
        val widthDp = min(c.maxWidth / d, 700f)
        // the reference widens the gaps by a rounded number of pixels and so leaves every row a few pixels short of the page;
        // here the gap is worked out exactly, so a row runs from edge to edge. The last row of a surah and pages 1 and 2 keep their own width.
        val plain = sumW + nGlued * glue + spaces * spW
        val wsDp = when {
            last || spaces == 0 -> 2f
            plain >= widthDp * d -> 0f
            else -> min(((widthDp * d - plain) / spaces) / d, 40f)
        }
        val gap = spW + wsDp * d
        val total = sumW + nGlued * glue + spaces * gap
        // only the width shrinks a row: a word with tall stacked marks must not make its whole row smaller
        val s = min(1f, c.maxWidth / max(total, 1f))
        val blockRight = (c.maxWidth + total * s) / 2f
        layout(c.maxWidth, c.maxHeight) {
            var acc = 0f
            ps.forEachIndexed { i, pl ->
                val right = blockRight - s * acc
                pl.placeWithLayer((right - pl.width).roundToInt(), (c.maxHeight - pl.height) / 2) {
                    scaleX = s; scaleY = s; transformOrigin = TransformOrigin(1f, 0.5f)
                }
                rects[2 * i] = right - pl.width * s; rects[2 * i + 1] = right
                acc += pl.width + (if (glued[i]) glue else gap)
            }
        }
    }
}


/** Dark icons in the status bar over a light page; put back when the page goes. */
@Composable
internal fun LightStatusBar(light: Boolean) {
    val view = LocalView.current
    DisposableEffect(light) {
        var ctx: Context? = view.context
        while (ctx is android.content.ContextWrapper && ctx !is Activity) ctx = ctx.baseContext
        val w = (ctx as? Activity)?.window
        val c = w?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val before = c?.isAppearanceLightStatusBars ?: false
        c?.isAppearanceLightStatusBars = light
        onDispose { c?.isAppearanceLightStatusBars = before }
    }
}

/** The Quran's progress as a slight line under the page: 30 segments, page 1 at the right (as the mushaf is read). */
@Composable
private fun ProgressStrip(page: Int, accent: Color, on: Color, onClick: () -> Unit) {
    val paras = QuranData.paras
    Canvas(
        Modifier.fillMaxWidth().height(30.dp).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 11.dp)
            .semantics { contentDescription = "Quran progress. Open surahs, paras, bookmarks and settings" },
    ) {
        val total = QuranData.PAGES
        val gap = 2.dp.toPx()
        val w = size.width
        for (i in paras.indices) {
            val start = paras[i].page
            val next = paras.getOrNull(i + 1)?.page ?: (total + 1)
            val right = w - w * (start - 1) / total - gap / 2f
            val left = w - w * (next - 1) / total + gap / 2f
            val current = page in start until next
            val th = 2.dp.toPx()
            val top = (size.height - th) / 2f
            val r = androidx.compose.ui.geometry.CornerRadius(th / 2f)
            drawRoundRect(on.copy(alpha = if (current) 0.28f else 0.12f), androidx.compose.ui.geometry.Offset(left, top), androidx.compose.ui.geometry.Size(right - left, th), r)
            val done = when { page >= next -> 1f; current -> ((page - start + 1).toFloat() / (next - start)).coerceIn(0f, 1f); else -> 0f }
            if (done > 0f) drawRoundRect(accent.copy(alpha = if (current) 1f else 0.5f), androidx.compose.ui.geometry.Offset(right - (right - left) * done, top), androidx.compose.ui.geometry.Size((right - left) * done, th), r)
        }
    }
}
