package com.ay.muslimyou

import android.content.Context
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.LinearEasing
import kotlin.math.min
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.activity.BackEventCompat
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime
import java.time.LocalDateTime

internal fun quranPrefs(c: Context) = c.getSharedPreferences("quran", Context.MODE_PRIVATE)

/** The pages you last closed the reader on, newest first. */
internal fun recentPages(c: Context): List<Int> =
    (quranPrefs(c).getString("recent", "") ?: "").split(',').mapNotNull { it.toIntOrNull() }

internal fun pushRecentPage(c: Context, page: Int) {
    val list = (listOf(page) + recentPages(c).filter { it != page }).take(8)
    quranPrefs(c).edit().putString("recent", list.joinToString(",")).apply()
}

val QURAN_THEMES = listOf("App", "Light", "Dark", "Sepia", "Sepia dark", "AMOLED")

/** The sky's accent, lightened for a dark reading page or deepened for a light one. */
private fun accentOn(base: Pal, night: Boolean): Long {
    val c = Color(base.pri)
    val light = c.luminance() > 0.25f
    val out = when {
        night && !light -> androidx.compose.ui.graphics.lerp(c, Color.White, 0.55f)
        !night && light -> androidx.compose.ui.graphics.lerp(c, Color.Black, 0.55f)
        else -> c
    }
    return out.toArgb().toLong() and 0xFFFFFFFFL
}

/** A highlight fill and its text in the accent, over a reading page: a soft tint of the accent on the page colour. */
private fun accentFill(base: Pal, bg: Long, night: Boolean): Pair<Long, Long> {
    val accent = Color(accentOn(base, night))
    fun argb(c: Color) = c.toArgb().toLong() and 0xFFFFFFFFL
    return argb(androidx.compose.ui.graphics.lerp(Color(bg), accent, if (night) 0.3f else 0.22f)) to
        argb(androidx.compose.ui.graphics.lerp(accent, if (night) Color.White else Color.Black, if (night) 0.7f else 0.55f))
}

/** The colour of each swatch in the settings. */
fun quranSwatch(theme: Int): Long = when (theme) {
    1 -> 0xFFF6F6F2; 2 -> 0xFF121212; 3 -> 0xFFEAD9B5; 4 -> 0xFF241D14; 5 -> 0xFF000000; else -> 0xFF0A2A22
}

/**
 * The page colours of the Quran: the app's own, or a fixed set for reading. The accent is always the app's. The new ones follow what the research on reading
 * on screens agrees on (see HANDOVER.md): dark text on a light page reads best for most eyes, but not pure white and pure black (they glare and smear), so
 * Light is an off-white with near-black text (15.7:1) and Dark is Material's dark grey #121212 with soft white text (14.2:1); Sepia dark is the same idea in warm
 * brown (10.6:1). AMOLED stays true black for the battery; its text is already soft.
 */
fun quranPal(base: Pal, theme: Int): Pal = when (theme) {
    1 -> accentFill(base, 0xFFF6F6F2, night = false).let { (fill, ink) -> Pal(base.skyTop, base.skyMid, base.skyLow, 0xFFF6F6F2, 0xFFECECE6, 0xFF1C1C1C, 0xFF6A6A63, accentOn(base, night = false), 0xFFFFFFFFL, fill, ink) }
    2 -> accentFill(base, 0xFF121212, night = true).let { (fill, ink) -> Pal(base.skyTop, base.skyMid, base.skyLow, 0xFF121212, 0xFF1E1E1E, 0xFFE0E0E0, 0xFFA0A0A0, accentOn(base, night = true), 0xFF14141CL, fill, ink) }
    3 -> Pal(base.skyTop, base.skyMid, base.skyLow, 0xFFEAD9B5, 0xFFE0CCA2, 0xFF3B2A14, 0xFF7C6742, accentOn(base, night = false), 0xFFFFFFFFL, 0xFFDCC79B, 0xFF3B2A14)
    4 -> Pal(base.skyTop, base.skyMid, base.skyLow, 0xFF241D14, 0xFF2E261B, 0xFFDCCDB0, 0xFFA39578, accentOn(base, night = true), 0xFF14141CL, 0xFF3B3022, 0xFFEBDDBF)
    5 -> accentFill(base, 0xFF000000, night = true).let { (fill, ink) -> Pal(base.skyTop, base.skyMid, base.skyLow, 0xFF000000, 0xFF0E0E0E, 0xFFE8E8E8, 0xFF8A8A8A, accentOn(base, night = true), 0xFF14141CL, fill, ink) }
    else -> base
}

/**
 * The Quran tab: its home page first; the reader opens from it (page 0 means "where you stopped"). Both slide in from the right, and
 * going back follows the finger (the progressive back gesture): the reader shrinks away over the home page, the home page over the app.
 */
@Composable
fun QuranSection(base: Pal, embedded: Boolean = false, bottomPad: Int = 0, onReader: (Boolean) -> Unit = {}, onClose: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reader by remember { mutableStateOf<Int?>(null) }
    // the ayah to open at in verse mode when the way in is a surah or an ayah (a surah can start part way down its page)
    var verseTarget by remember { mutableStateOf<Int?>(null) }
    // a request from another page (the Friday card) to open the Quran at a page: taken once this page is the one on screen
    val pageActive = LocalPageActive.current
    // opened from the verse of the day: verse by verse whatever mode is chosen, for this reading only
    var forceVerse by remember { mutableStateOf(false) }
    LaunchedEffect(reader) { if (reader == null) { verseTarget = null; forceVerse = false } }
    LaunchedEffect(QuranOpen.pending, pageActive) {
        val pg = QuranOpen.pending
        if (pg != null && embedded && pageActive) { verseTarget = QuranOpen.pendingAyah; forceVerse = QuranOpen.pendingVerse; QuranOpen.pendingAyah = null; QuranOpen.pendingVerse = false; QuranOpen.pending = null; reader = pg }
    }
    var theme by remember { mutableIntStateOf(quranPrefs(context).getInt("theme", 0)) }
    // page by page (the Mushaf) or verse by verse; chosen on the home, remembered
    // page by page or verse by verse: chosen in Settings, Quran, and read live here
    val verseMode = Prefs.bool("quran", "verseMode", false)
    val p = remember(base, theme) { quranPal(base, theme) }
    // where you stopped, kept live: the reader reports each page as it settles, so the home's hero card is already right while the reader is
    // still closing (read from the saved page only after the reader had gone, the old verse showed for a moment)
    var lastPage by remember { mutableIntStateOf(quranPrefs(context).getInt("page", 1)) }
    var recentTick by remember { mutableIntStateOf(0) }
    val leave = remember { Animatable(0f) }
    // the reader's back gesture, built from Brief You's BackPreview.kt (see BackPreview.kt)
    var phase by remember { mutableIntStateOf(BACK_IDLE) }
    val raw = remember { Animatable(0f) }      // the gesture's raw progress (animated back to 0 when cancelled)
    val settle = remember { Animatable(0f) }   // linear 0..1 over 450 ms after you let go and it goes back
    var dy by remember { mutableFloatStateOf(0f) }
    var fromRight by remember { mutableStateOf(false) }
    var releasedAt by remember { mutableFloatStateOf(0f) }
    val dark = Color(base.bg).luminance() < 0.5f
    val density = androidx.compose.ui.platform.LocalDensity.current
    val view = androidx.compose.ui.platform.LocalView.current
    val marginPx = with(density) { 8.dp.toPx() }
    val offsetPx = with(density) { 96.dp.toPx() }
    // the display's own corner radius, as the system uses, or 28 dp where the phone doesn't say
    val cornerPx = remember(view) {
        (if (android.os.Build.VERSION.SDK_INT >= 31) view.rootWindowInsets?.getRoundedCorner(android.view.RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() else null)
            ?.takeIf { it > 0f } ?: with(density) { 28.dp.toPx() }
    }
    val cornerDp = with(density) { cornerPx.toDp() }

    val open = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = reader != null && phase != BACK_COMMIT) { events ->
        phase = BACK_DRAG
        var startY = -1f
        try {
            events.collect { e ->
                raw.snapTo(e.progress)
                fromRight = e.swipeEdge == BackEventCompat.EDGE_RIGHT
                if (startY < 0f) startY = e.touchY
                dy = e.touchY - startY
            }
            releasedAt = raw.value
            settle.snapTo(0f)
            // the recent list is brought up to date as you let go, not after the home has grown back
            pushRecentPage(context, quranPrefs(context).getInt("page", 1)); recentTick++
            phase = BACK_COMMIT
            settle.animateTo(1f, tween(BACK_COMMIT_MS, easing = LinearEasing))
            // the opening's state is cleared in the same step as the reader goes: left for the next frame, the home showed for one frame
            // shifted left and dimmed (seen in a recording)
            open.snapTo(0f)
            reader = null
            phase = BACK_IDLE; raw.snapTo(0f); dy = 0f; settle.snapTo(0f)
        } catch (e: CancellationException) {
            releasedAt = raw.value
            phase = BACK_CANCEL
            scope.launch { raw.animateTo(0f, tween(BACK_CANCEL_MS, easing = FastOutSlowInEasing)); dy = 0f; phase = BACK_IDLE }
        }
    }
    // the app's bar returns as the home grows back (when you let go), not after the reader has gone
    // (it waits until the home has nearly grown back: before that the home is still off to the left and the bar would sit out of line with it)
    val barHidden by remember { derivedStateOf { reader != null && !(phase == BACK_COMMIT && settle.value >= 0.6f) } }
    LaunchedEffect(barHidden) { onReader(barHidden) }
    // opening: the reverse of the back gesture's end. The home slips 96 dp left and dims; the reader comes in from 96 dp to the right,
    // growing from 92% and fading in over the first quarter
    LaunchedEffect(reader != null) {
        if (reader != null) { open.snapTo(0f); open.animateTo(1f, tween(BACK_COMMIT_MS, easing = BackEmphasizedEasing)) } else open.snapTo(0f)
    }
    PredictiveBackHandler(enabled = reader == null && !embedded) { events ->
        try {
            events.collect { leave.snapTo(it.progress) }
            leave.animateTo(1f, tween(160))
            onClose()
        } catch (e: CancellationException) {
            scope.launch { leave.animateTo(0f, tween(200)) }
        }
    }
    Box(
        Modifier.fillMaxSize()
            // the backdrop the two cards sit on, dimmed like the screen behind
            .drawBehind {
                drawRect(Color(base.bg))
                val a = if (phase == BACK_IDLE) (if (reader != null) (if (dark) BACK_SCRIM_DARK else BACK_SCRIM_LIGHT) * open.value else 0f) else backDim(phase, settle.value, dark)
                if (a > 0f) drawRect(Color.Black, alpha = a)
            }
            .graphicsLayer {
                val l = leave.value
                scaleX = 1f - 0.1f * l; scaleY = scaleX
                alpha = 1f - l * l
                shape = RoundedCornerShape((32f * l).dp); clip = l > 0f
            },
    ) {
        // the screen behind (the Quran home): 96 dp to the left, as small as the page you leave, dimmed, growing back when you let go
        Box(
            Modifier.fillMaxSize()
                // a covered page is not there for screen readers, nor for the scrolling screenshot, which would otherwise scroll it instead of the page on top
                .then(if (reader != null) Modifier.clearAndSetSemantics {} else Modifier)
                .graphicsLayer {
                    if (phase != BACK_IDLE) {
                        val pl = backPlace(phase, true, raw.value, releasedAt, settle.value, dy, fromRight, size.width, size.height, marginPx, offsetPx)
                        scaleX = pl.scale; scaleY = pl.scale; translationX = pl.x; translationY = pl.y
                        shape = RoundedCornerShape(cornerDp); clip = true
                    } else if (reader != null && open.value > 0f) {
                        translationX = -offsetPx * open.value
                        shape = RoundedCornerShape(cornerDp); clip = true
                    }
                }
                .drawWithContent {
                    drawContent()
                    val a = if (phase == BACK_IDLE) (if (reader != null) (if (dark) BACK_SCRIM_DARK else BACK_SCRIM_LIGHT) * open.value else 0f) else backDim(phase, settle.value, dark)
                    if (a > 0f) drawRect(Color.Black, alpha = a)
                },
        ) {
            QuranHome(base, if (embedded) null else ({ scope.launch { leave.animateTo(1f, tween(220)); onClose() } }), bottomPad, { reader = it }, { ay -> verseTarget = ay; reader = QuranData.pageOfAyah(ay) }, reader, lastPage, recentTick, verseMode, { quranPrefs(context).edit().remove("recent").apply(); recentTick++ }) { Prefs.setBool("quran", "verseMode", it) }
        }
        if (reader != null) {
            // the screen you leave: shrinks to 90%, slides right from the left edge, follows the finger; after you let go it grows back
            // while sliding 96 dp further, and fades out within the first fifth
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    if (phase != BACK_IDLE) {
                        val pl = backPlace(phase, false, raw.value, releasedAt, settle.value, dy, fromRight, size.width, size.height, marginPx, offsetPx)
                        scaleX = pl.scale; scaleY = pl.scale; translationX = pl.x; translationY = pl.y; alpha = pl.alpha
                        shape = RoundedCornerShape(cornerDp); clip = true
                    } else if (open.value < 1f) {
                        val o = open.value
                        val sc = 0.92f + 0.08f * o
                        scaleX = sc; scaleY = sc; translationX = offsetPx * (1f - o); alpha = minOf(1f, o / 0.25f)
                        shape = RoundedCornerShape(cornerDp); clip = true
                    }
                },
            ) {
                if (verseMode || forceVerse) {
                    // opens at the ayah you stopped on when that is on the page asked for, else at the page's first ayah
                    val startAyah = remember {
                        val pg = reader ?: 0
                        val saved = quranPrefs(context).getInt("verse", -1)
                        if (!QuranData.isLoaded) QuranData.load(context)
                        if (verseTarget != null) verseTarget!!
                        else if (pg == 0) (if (saved >= 0) saved else QuranData.firstAyahOfPage(quranPrefs(context).getInt("page", 1)))
                        else if (saved >= 0 && QuranData.pageOfAyah(saved) == pg) saved else QuranData.firstAyahOfPage(pg)
                    }
                    VerseReader(base, startAyah) { ay ->
                        val pg = QuranData.pageOfAyah(ay)
                        quranPrefs(context).edit().putInt("verse", ay).putInt("page", pg).apply()
                        lastPage = pg
                    }
                } else QuranReader(p, startPage = reader ?: 0, onTheme = { theme = it }, onPage = { lastPage = it })
            }
        }
    }
}

private class Goto(val title: String, val sub: String, val page: Int, val ayah: Int? = null)

/** What a typed destination means: "2:255", "page 50", a surah's number or part of its name. */
private class Suggest(val label: String, val name: String, val ayah: Int, val glyph: Int?)

private fun gotoFor(q: String): List<Goto> {
    val out = ArrayList<Goto>()
    Regex("""^(\d{1,3})\s*[:.]\s*(\d{1,3})$""").find(q)?.let { m ->
        val s = m.groupValues[1].toInt(); val a = m.groupValues[2].toInt()
        val sur = QuranData.surahs.getOrNull(s - 1)
        if (sur != null && a in 1..sur.count) out += Goto("${sur.en} $s:$a", "page ${QuranData.pageOfAyah(sur.start + a - 1)}", QuranData.pageOfAyah(sur.start + a - 1), sur.start + a - 1)
        return out
    }
    Regex("""^(?:page|pg|p)\s*(\d{1,3})$""", RegexOption.IGNORE_CASE).find(q)?.let { m ->
        val n = m.groupValues[1].toInt()
        if (n in 1..QuranData.PAGES) out += Goto("Page $n", QuranData.surahs[QuranData.pageInfo(n).first].en, n)
        return out
    }
    Regex("""^(\d{1,3})$""").find(q)?.let { m ->
        val n = m.groupValues[1].toInt()
        QuranData.surahs.getOrNull(n - 1)?.let { out += Goto("Surah $n · ${it.en}", "page ${it.page}", it.page, it.start) }
        if (n in 1..QuranData.PAGES) out += Goto("Page $n", QuranData.surahs[QuranData.pageInfo(n).first].en, n)
    }
    return out
}

private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

@Composable
private fun QuranHome(p: Pal, onClose: (() -> Unit)?, bottomPad: Int, onOpen: (Int) -> Unit, onOpenAyah: (Int) -> Unit, readerOpen: Int?, lastPage: Int, recentTick: Int, verseMode: Boolean, onClearRecent: () -> Unit, onMode: (Boolean) -> Unit) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(QuranData.isLoaded) }
    LaunchedEffect(Unit) {
        if (!ready) { withContext(Dispatchers.Default) { QuranData.load(context) }; ready = true }
    }
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    val homeList = androidx.compose.foundation.lazy.rememberLazyListState()
    val homeScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(ToTop.tick) { if (ToTop.tick > 0 && ToTop.page == 1) homeList.smoothToTop() }
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().zIndex(1f).longPressToTop { homeScope.launch { homeList.smoothToTop() } }
                    .drawBehind {
                        // the list fades in under the header (Brief You: 28 dp S-curve), drawn over the list
                        val fade = 28.dp.toPx()
                        translate(top = size.height) { drawRect(edgeFadeBrush(bg, solidAtBottom = false, height = fade), size = androidx.compose.ui.geometry.Size(size.width, fade)) }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onClose == null) Spacer(Modifier.width(12.dp)) else Box(
                    Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.08f))
                        .semantics { contentDescription = "Back" }.pressClick(0.9f, onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(20.dp)) {
                        drawLine(on, Offset(size.width * 0.62f, size.height * 0.2f), Offset(size.width * 0.3f, size.height * 0.5f), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(on, Offset(size.width * 0.3f, size.height * 0.5f), Offset(size.width * 0.62f, size.height * 0.8f), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
                Txt("Quran", 26, 700, on, Modifier.padding(start = if (onClose == null) 0.dp else 14.dp).weight(1f))
                Text("القرآن الكريم", Modifier.padding(end = if (onClose == null) 12.dp else 8.dp), style = TextStyle(color = mut, fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
            }
            if (!ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Txt("Opening the Quran…", 16, 500, mut) }
                return@Column
            }
            val prefs = remember(readerOpen) { quranPrefs(context) }
            val last = lastPage.coerceIn(1, QuranData.PAGES)
            val recents = remember(readerOpen, recentTick) { recentPages(context).filter { it != last }.take(6) }
            val bookmarks = remember(readerOpen) { (prefs.getStringSet("bm", emptySet()) ?: emptySet()).mapNotNull { it.toIntOrNull() }.sorted() }
            // ayahs saved in verse mode: "2:255" in prefs, as (surah, ayah) counted from 0
            val ayahMarks = remember(readerOpen) {
                (prefs.getStringSet("vbm", emptySet()) ?: emptySet()).mapNotNull { k ->
                    val (a, b) = k.split(':').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 } ?: return@mapNotNull null
                    if (a in 1..114) (a - 1) to (b - 1) else null
                }.sortedWith(compareBy({ it.first }, { it.second }))
            }
            val errorColor = Tint.error(bg.luminance() > 0.5f)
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
            // quiet suggestions that depend on the day and the hour; worked out again each time this page comes back on screen
            val pageActive = LocalPageActive.current
            val now = remember(pageActive, readerOpen) { LocalDateTime.now() }
            val afterPrayer = remember(pageActive, readerOpen) {
                FastTest.afterPrayer || run {
                    val zn = ZonedDateTime.now()
                    val m = Schedule.moment(SettingsStore.load(context), zn)
                    Prayer.entries.any { pr -> val t = m.at(pr); !t.isAfter(zn) && Duration.between(t, zn).toMinutes() < 30 }
                }
            }
            // Al-Kahf is for Friday, which ends at Maghrib
            val friday = remember(pageActive, readerOpen) {
                FastTest.friday || (now.dayOfWeek == DayOfWeek.FRIDAY && ZonedDateTime.now().let { it.isBefore(Schedule.moment(SettingsStore.load(context), it).day.maghrib) })
            }
            val suggestions = buildList {
                fun ayah(name: String, label: String, s: Int, a: Int) = Suggest(label, name, QuranData.surahs[s - 1].start + a - 1, null)
                if (friday) add(Suggest("Friday", "Al-Kahf", QuranData.surahs[17].start, QuranData.surahs[17].glyph))
                if (afterPrayer && Prefs.bool("quran", "tileKursi", true)) add(ayah("Ayat al-Kursi", "After prayer", 2, 255))
                if ((FastTest.night || now.hour >= 20 || now.hour < 4) && Prefs.bool("quran", "tileNight", true)) {
                    add(Suggest("Before sleep", "Al-Mulk", QuranData.surahs[66].start, QuranData.surahs[66].glyph))
                    add(Suggest("Before sleep", "As-Sajdah", QuranData.surahs[31].start, QuranData.surahs[31].glyph))
                    add(ayah("Baqarah 285-286", "At night", 2, 285))
                }
            }

            val showHome = q.isEmpty()
            LazyColumn(Modifier.fillMaxSize(), state = homeList, contentPadding = PaddingValues(top = 10.dp, bottom = (28 + bottomPad).dp + androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())) {
                item(key = "search") {
                    ChipSearch(query, { query = it }, "Go to a surah, a page, or 2:255", p) {
                        goto.firstOrNull()?.let { g -> g.ayah?.let(onOpenAyah) ?: onOpen(g.page) } ?: found.singleOrNull()?.let { onOpenAyah(QuranData.surahs[it].start) }
                    }
                }
                // the home sections fold away while you type, and unfold when the box is empty again
                item(key = "hero") { Reveal(showHome) { HeroCard(p, last, info.first, info.second, onOpen) } }
                item(key = "mode") {
                    Reveal(showHome) {
                        SlideSwitch(p, listOf("Page by page", "Verse by verse"), if (verseMode) 1 else 0, Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { onMode(it == 1) }
                    }
                }
                item(key = "paramap") { Reveal(showHome) { ParaMap(p, on, info.second, onOpen) } }
                item(key = "suggest") {
                    Reveal(showHome && suggestions.isNotEmpty()) {
                        val rowState1 = androidx.compose.foundation.lazy.rememberLazyListState()
                        LazyRow(Modifier.rowFades(rowState1, bg), state = rowState1, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(suggestions) { sg ->
                                Row(
                                    Modifier.widthIn(min = 150.dp).height(68.dp).clip(RoundedCornerShape(24.dp)).background(Color(p.sec))
                                        .clickable { onOpenAyah(sg.ayah) }.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.padding(end = if (sg.glyph != null) 12.dp else 0.dp)) {
                                        CapLabel(sg.label, Color(p.onSec))
                                        Text(sg.name, maxLines = 1, softWrap = false, style = TextStyle(color = Color(p.onSec), fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = Sans))
                                    }
                                    if (sg.glyph != null) Text(
                                        String(intArrayOf(sg.glyph, 0xE903), 0, 2),
                                        style = TextStyle(color = Color(p.onSec), fontSize = 20.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl),
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "recent") {
                    Reveal(showHome && recents.isNotEmpty()) {
                        Column {
                            CapLabel("Recent", Color(p.pri), Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp))
                            val rowState2 = androidx.compose.foundation.lazy.rememberLazyListState()
                            LazyRow(Modifier.rowFades(rowState2, bg), state = rowState2, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recents) { pg -> PageChip(pg, on, onOpen) }
                                // the last tile of the row, at its far end
                                item {
                                    Box(
                                        Modifier.clip(RoundedCornerShape(16.dp)).background(errorColor.copy(alpha = 0.16f)).clickable(onClick = onClearRecent)
                                            .height(56.dp).padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { Txt("Clear", 14, 700, errorColor) }
                                }
                            }
                        }
                    }
                }
                item(key = "bookmarks") {
                    Reveal(showHome && (if (verseMode) ayahMarks.isNotEmpty() else bookmarks.isNotEmpty())) {
                        Column {
                            CapLabel("Bookmarks", Color(p.pri), Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp))
                            val rowState3 = androidx.compose.foundation.lazy.rememberLazyListState()
                            LazyRow(Modifier.rowFades(rowState3, bg), state = rowState3, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (verseMode) items(ayahMarks) { (sr, ay) ->
                                    Column(
                                        Modifier.clip(RoundedCornerShape(16.dp)).background(on.copy(alpha = 0.08f))
                                            .clickable { onOpenAyah(QuranData.surahs[sr].start + ay) }.padding(horizontal = 16.dp, vertical = 10.dp),
                                    ) {
                                        Txt("${sr + 1}:${ay + 1}", 14, 700, on)
                                        Txt(QuranData.surahs[sr].en, 12, 500, on.copy(alpha = 0.65f))
                                    }
                                } else items(bookmarks) { pg -> PageChip(pg, on, onOpen) }
                            }
                        }
                    }
                }
                item(key = "tabs") {
                    Reveal(showHome) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                            listOf("Surahs", "Paras").forEachIndexed { i, label ->
                                val sel = tab == i
                                val fill by animateColorAsState(if (sel) p.heroColor() else on.copy(alpha = 0.08f), tween(220), label = "tabFill")
                                Box(
                                    Modifier.padding(end = 8.dp).clip(RoundedCornerShape(50)).background(fill)
                                        .clickable { tab = i }.padding(horizontal = 18.dp, vertical = 9.dp),
                                ) { Txt(label, 14, 600, if (sel) p.heroOn() else on) }
                            }
                        }
                    }
                }
                items(goto, key = { "go" + it.title }) { g ->
                    Row(Modifier.animateItem().fillMaxWidth().clickable { g.ayah?.let(onOpenAyah) ?: onOpen(g.page) }.padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Txt(g.title, 16, 700, Color(p.pri)); Txt(g.sub, 12, 500, mut) }
                        Txt("Go", 14, 700, Color(p.pri))
                    }
                }
                if (q.isNotEmpty() || tab == 0) {
                    itemsIndexed(found, key = { _, i -> "s$i" }) { n, i ->
                        val s = QuranData.surahs[i]
                        ListTile(
                            p, i + 1, s.en, "${s.count} ayahs · page ${s.page} · para ${QuranData.paraOfPage(s.page)}", i == info.first,
                            Modifier.animateItem(), { onOpenAyah(s.start) }, n == 0, n == found.lastIndex,
                        ) {
                            Text(String(intArrayOf(s.glyph, 0xE903), 0, 2), style = TextStyle(color = on, fontSize = 24.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl))
                        }
                    }
                } else {
                    itemsIndexed(QuranData.paras, key = { i, _ -> "p$i" }) { i, para ->
                        ListTile(
                            p, i + 1, "Para ${i + 1}", "${QuranData.surahs[QuranData.pageInfo(para.page).first].en} · page ${para.page}", i + 1 == info.second,
                            Modifier.animateItem(), { onOpenAyah(para.start) }, i == 0, i == QuranData.paras.lastIndex,
                        ) {
                            Text(para.name, style = TextStyle(color = on, fontSize = 20.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
                        }
                    }
                }
            }
        }
    }
}

/**
 * One surah or para in the lists: its own rounded tile with the number in an accent badge, the name and a line of detail, and the
 * name in calligraphy at the end. The one you are reading is tinted in the accent.
 */
@Composable
private fun ListTile(
    p: Pal, number: Int, title: String, sub: String, current: Boolean, modifier: Modifier, onClick: () -> Unit,
    first: Boolean = true, last: Boolean = true, end: @Composable () -> Unit,
) = ListRow(p, title, sub, onClick, modifier, first, last, current, chevron = false, lead = { NumTile(p, number, current) }, trail = end)

/** A part of the home page that folds in and out. */
@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible,
        enter = fadeIn(tween(260)) + expandVertically(tween(320)),
        exit = fadeOut(tween(140)) + shrinkVertically(tween(260)),
    ) { content() }
}

@Composable
private fun PageChip(page: Int, on: Color, onOpen: (Int) -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).background(on.copy(alpha = 0.08f)).clickable { onOpen(page) }.height(56.dp).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Txt("Page $page", 14, 700, on)
        Txt(QuranData.surahs[QuranData.pageInfo(page).first].en, 12, 500, on.copy(alpha = 0.65f))
    }
}

/** The big "Continue reading" card: where you stopped, a line of that page, and a round go button. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeroCard(p: Pal, page: Int, surah: Int, para: Int, onOpen: (Int) -> Unit) {
    val onPri = Color(p.onCont)
    val preview = remember(page) {
        (QuranData.lines(page).firstOrNull { it is QWords } as? QWords)?.words?.joinToString(" ") { it.text } ?: ""
    }
    // the press feel of Brief You's hero card: squeezes, corners tighten, the cookie turns one bump, the arrow leans forward
    val press = rememberPressFeel(rest = 32.dp, held = 16.dp, bumps = 9, squeezeTo = 0.98f)
    // the chevron leans forward while the card is held (8 dp) and goes a little further when it opens
    val go = remember { Animatable(0f) }
    val goScope = rememberCoroutineScope()
    Box(
        with(press) { Modifier.padding(horizontal = 16.dp, vertical = 10.dp).squeeze().fillMaxWidth() }
            .clip(RoundedCornerShape(press.corner))
            .background(Color(p.cont))
            .clickable(interactionSource = press.interaction, indication = null) {
                goScope.launch { go.animateTo(1f, tween(140)); go.animateTo(0f, tween(320)) }
                onOpen(0)
            },
    ) {
        // the surah's own calligraphy, large and faint, as the card's watermark
        Text(
            String(intArrayOf(QuranData.surahs[surah].glyph, 0xE903), 0, 2),
            Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 62.dp),
            style = TextStyle(color = onPri.copy(alpha = 0.13f).compositeOver(Color(p.cont)), fontSize = 92.sp, fontFamily = SurahNames, textDirection = TextDirection.Rtl),
        )
        Column(Modifier.padding(24.dp)) {
            CapLabel("Continue reading", onPri)
            Txt(QuranData.surahs[surah].en, 26, 700, onPri, Modifier.padding(top = 2.dp))
            Txt("Page $page · Para $para", 14, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
            Text(
                preview, Modifier.padding(top = 18.dp).fillMaxWidth(), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(color = onPri, fontSize = 22.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl),
            )
            // the bar and the cookie share one centre line; the count sits under the bar
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(onPri.copy(alpha = 0.22f))) {
                    Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(page / QuranData.PAGES.toFloat()).height(6.dp).clip(CircleShape).background(onPri))
                }
                Box(
                    Modifier.padding(start = 18.dp).size(56.dp)
                        .graphicsLayer { rotationZ = press.turn }
                        .clip(MaterialShapes.Cookie9Sided.toShape()).background(Color(p.pri)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ = -press.turn }) {
                        val c = Color(p.onPri)
                        drawLine(c, Offset(size.width * 0.34f, size.height * 0.2f), Offset(size.width * 0.66f, size.height * 0.5f), 2.5.dp.toPx(), StrokeCap.Round)
                        drawLine(c, Offset(size.width * 0.66f, size.height * 0.5f), Offset(size.width * 0.34f, size.height * 0.8f), 2.5.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
            Txt("$page of ${QuranData.PAGES} pages", 12, 500, onPri.copy(alpha = 0.8f), Modifier.padding(top = 2.dp))
        }
    }
}

/** The thirty paras as a map: done, where you are, still to come. Touch one to open it. */
@Composable
private fun ParaMap(p: Pal, on: Color, current: Int, onOpen: (Int) -> Unit) {
    val pri = p.heroColor(); val onPri = p.heroOn()
    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(on.copy(alpha = 0.06f)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CapLabel("The 30 paras", Color(p.pri), Modifier.weight(1f))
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
                ) { Txt("$n", 12, 700, if (n == current) onPri else on.copy(alpha = if (n < current) 0.85f else 0.55f)) }
            }
        }
    }
}

/**
 * The search box, as in Brief You's text fields: a tonal rounded box with an outline, whose hint is the label. When you focus the box
 * or type, the label rises onto the top edge as a small chip (the accent while focused) and the outline thickens and takes the accent,
 * all with springs. A close button appears at the end once there is text.
 */
@Composable
internal fun ChipSearch(value: String, onValue: (String) -> Unit, label: String, p: Pal, compact: Boolean = false, onGo: () -> Unit) {
    val on = Color(p.on)
    // compact: the same search box, smaller, for the reader's sheet
    val minH = if (compact) 46.dp else 60.dp
    var focused by remember { mutableStateOf(false) }
    val rise by animateFloatAsState(if (focused || value.isNotEmpty()) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 500f), label = "chipRise")
    val ring by animateColorAsState(if (focused) Color(p.pri) else on.copy(alpha = 0.38f), label = "chipRing")
    val ringW by androidx.compose.animation.core.animateDpAsState(if (focused) 2.5.dp else 1.dp, label = "chipRingW")
    val chipBg by animateColorAsState(if (focused) p.heroColor() else on.copy(alpha = 0.16f).compositeOver(Color(p.bg)), label = "chipBg")
    val chipFg by animateColorAsState(if (focused) p.heroOn() else Color(p.mut), label = "chipFg")
    var boxH by remember { mutableIntStateOf(0) }
    var labelH by remember { mutableIntStateOf(0) }
    val shape = CircleShape   // fully rounded, like a pill
    val inset = if (compact) 20.dp else 24.dp
    Box(
        Modifier.padding(horizontal = if (compact) 16.dp else 20.dp).padding(top = if (compact) 12.dp else 14.dp, bottom = if (compact) 6.dp else 8.dp).fillMaxWidth().heightIn(min = minH)
            .onSizeChanged { boxH = it.height }.background(on.copy(alpha = 0.07f), shape),
    ) {
        // the outline first, so the chip covers it
        Box(Modifier.matchParentSize().border(ringW, ring, shape))
        Row(Modifier.fillMaxWidth().padding(start = inset, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(vertical = if (compact) 12.dp else 18.dp)) {
                BasicTextField(
                    value = value, onValueChange = onValue, singleLine = true,
                    textStyle = TextStyle(color = on, fontSize = if (compact) 14.sp else 16.sp, fontFamily = Sans),
                    cursorBrush = SolidColor(Color(p.pri)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onGo() }),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                )
            }
            androidx.compose.animation.AnimatedVisibility(value.isNotEmpty(), enter = fadeIn(tween(150)) + scaleIn(tween(200)), exit = fadeOut(tween(100)) + scaleOut(tween(150))) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).semantics { contentDescription = "Clear" }.clickable { onValue("") },
                    contentAlignment = Alignment.Center,
                ) { Canvas(Modifier.size(22.dp)) { drawMIcon(MIcon.CLOSE, Color(p.mut)) } }
            }
        }
        // the label: a hint in the box until it rises onto the edge as a chip
        Box(
            Modifier.align(Alignment.TopStart)
                .graphicsLayer {
                    val restY = (boxH.coerceAtMost(minH.roundToPx()) - labelH) / 2f
                    val upY = -labelH * 0.75f / 2f
                    translationX = androidx.compose.ui.util.lerp((inset - 10.dp).toPx(), inset.toPx(), rise)   // the risen chip sits where the pill's edge is flat
                    translationY = androidx.compose.ui.util.lerp(restY, upY, rise)
                    scaleX = androidx.compose.ui.util.lerp(1f, 0.75f, rise)
                    scaleY = scaleX
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                }
                .onSizeChanged { labelH = it.height }
                .drawBehind {
                    drawRoundRect(chipBg.copy(alpha = chipBg.alpha * rise), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f))
                }
                .padding(horizontal = 10.dp, vertical = 2.dp),
        ) {
            Text(label, style = TextStyle(fontSize = if (compact) 14.sp else 16.sp, fontFamily = Sans), color = androidx.compose.ui.graphics.lerp(Color(p.mut), chipFg, rise), maxLines = 1)
        }
    }
}
