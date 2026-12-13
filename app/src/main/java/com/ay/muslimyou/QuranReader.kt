package com.ay.muslimyou

import android.app.Activity
import android.content.Context
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** The font size, in pixels, that makes a full row fit the page width; found once for each width. */
private val fitCache = HashMap<Int, Float>()

private suspend fun fitSize(context: Context, widthPx: Float): Float = withContext(Dispatchers.Default) {
    fitCache[widthPx.roundToInt()]?.let { return@withContext it }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.digital_khatt_indopak)
        textSize = 100f
    }
    val fits = ArrayList<Float>()
    var pg = 3
    while (pg <= QuranData.PAGES) {
        var widest = 0f
        for (l in QuranData.lines(pg)) if (l is QWords) widest = maxOf(widest, paint.measureText(l.words.joinToString(" ")))
        if (widest > 0f) fits += 100f * widthPx / widest
        pg += 12
    }
    fits.sort()
    // a little under what most pages allow, so almost every full row fits without being squeezed
    val size = fits[(fits.size * 0.2f).toInt()] * 0.985f
    fitCache[widthPx.roundToInt()] = size
    size
}

/** The reader: the 16-line IndoPak mushaf, swiped like a book (page 1 on the right). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuranReader(p: Pal, onClose: () -> Unit) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(QuranData.isLoaded) }
    LaunchedEffect(Unit) {
        if (!ready) { withContext(Dispatchers.Default) { QuranData.load(context) }; ready = true }
    }
    BackHandler(onBack = onClose)
    val bg = Color(p.bg); val on = Color(p.on); val mut = Color(p.mut)
    val light = bg.luminance() > 0.5f
    // dark icons in the status bar over a light page
    val view = LocalView.current
    DisposableEffect(light) {
        var ctx: Context? = view.context
        while (ctx is android.content.ContextWrapper && ctx !is Activity) ctx = ctx.baseContext
        val w = (ctx as? Activity)?.window
        val c = w?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        c?.isAppearanceLightStatusBars = light
        onDispose { c?.isAppearanceLightStatusBars = false }
    }
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }) {
        if (!ready) {
            Txt("Opening the Quran…", 15, 500, mut, Modifier.align(Alignment.Center))
            return@Box
        }
        val prefs = remember { context.getSharedPreferences("quran", Context.MODE_PRIVATE) }
        val pager = rememberPagerState(initialPage = (prefs.getInt("page", 1) - 1).coerceIn(0, QuranData.PAGES - 1)) { QuranData.PAGES }
        LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { prefs.edit().putInt("page", it + 1).apply() } }
        var jump by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val shown = pager.currentPage + 1
        val info = remember(shown) { QuranData.pageInfo(shown) }

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(on, "Close", onClose) { c -> Canvas(Modifier.size(20.dp)) {
                    val s = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(c, Offset(size.width * 0.62f, size.height * 0.2f), Offset(size.width * 0.3f, size.height * 0.5f), s.width, StrokeCap.Round)
                    drawLine(c, Offset(size.width * 0.3f, size.height * 0.5f), Offset(size.width * 0.62f, size.height * 0.8f), s.width, StrokeCap.Round)
                } }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(QuranData.surahs[info.first].en, 17, 700, on)
                    Txt("Para ${info.second} · Page $shown of ${QuranData.PAGES}", 12, 500, mut)
                }
                RoundButton(on, "Go to surah or para", { jump = true }) { c -> Canvas(Modifier.size(20.dp)) {
                    for (i in 0..2) {
                        val y = size.height * (0.25f + i * 0.25f)
                        drawLine(c, Offset(size.width * 0.15f, y), Offset(size.width * 0.85f, y), 2.dp.toPx(), StrokeCap.Round)
                    }
                } }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() - 2 * 10.dp.toPx() }
                var sizePx by remember(widthPx) { mutableStateOf(fitCache[widthPx.roundToInt()]) }
                LaunchedEffect(widthPx) { if (sizePx == null) sizePx = fitSize(context, widthPx) }
                val size = sizePx
                if (size != null) {
                    HorizontalPager(state = pager, reverseLayout = true, modifier = Modifier.fillMaxSize()) { i ->
                        MushafPage(i + 1, size, p, Modifier.fillMaxSize())
                    }
                }
            }
        }
        if (jump) JumpSheet(p, onClose = { jump = false }) { page ->
            jump = false
            scope.launch { pager.scrollToPage(page - 1) }
        }
    }
}

@Composable
private fun RoundButton(on: Color, label: String, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.08f))
            .semantics { contentDescription = label }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { icon(on) }
}

/** One page: the page frame with sixteen rows. */
@Composable
private fun MushafPage(page: Int, sizePx: Float, p: Pal, modifier: Modifier) {
    val lines = remember(page) { QuranData.lines(page) }
    val sp = with(LocalDensity.current) { sizePx.toSp() }
    val on = Color(p.on); val mut = Color(p.mut)
    val frame = RoundedCornerShape(18.dp)
    BoxWithConstraints(modifier.clip(frame).background(Color(p.card).copy(alpha = 0.55f)).border(1.5.dp, mut.copy(alpha = 0.45f), frame).padding(horizontal = 10.dp, vertical = 8.dp)) {
        val rows = if (lines.size >= 16) 16 else lines.size + 2 // the short first pages get more room
        val rowH = maxHeight / rows
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            for (l in lines) Box(Modifier.fillMaxWidth().height(rowH), contentAlignment = Alignment.Center) {
                when (l) {
                    is QWords -> JustifiedLine(l.words, sp, on, justify = true)
                    QBism -> JustifiedLine(QuranData.bismillah, sp * 1.1f, on, justify = false)
                    is QHeader -> {
                        val s = QuranData.surahs[l.surah]
                        val box = RoundedCornerShape(10.dp)
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(
                                Modifier.fillMaxWidth().weight(if (l.bismillah) 0.55f else 0.8f).clip(box)
                                    .background(on.copy(alpha = 0.07f)).border(1.dp, mut.copy(alpha = 0.5f), box),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Txt(s.en, 11, 600, mut, Modifier.weight(1f))
                                    Text("سورة ${s.ar}", style = TextStyle(color = on, fontSize = sp * 1.1f, fontFamily = IndoPak, textDirection = TextDirection.Rtl), maxLines = 1)
                                    Txt("${s.count} ayahs", 11, 600, mut, Modifier.weight(1f), align = TextAlign.End)
                                }
                            }
                            if (l.bismillah) Box(Modifier.weight(0.45f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                JustifiedLine(QuranData.bismillah, sp * 0.9f, on, justify = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One row of words, right to left. A full row is stretched to the page width by widening the gaps between words
 * (as a printed mushaf does); a short row, such as the last row of a surah, stays centred; a row that is too wide is squeezed.
 */
@Composable
private fun JustifiedLine(words: List<String>, size: TextUnit, color: Color, justify: Boolean, modifier: Modifier = Modifier) {
    val style = TextStyle(color = color, fontSize = size, fontFamily = IndoPak, textDirection = TextDirection.Rtl)
    Layout(
        content = { words.forEach { Text(it, style = style, maxLines = 1, softWrap = false) } },
        modifier = modifier.fillMaxWidth(),
    ) { ms, c ->
        val w = c.maxWidth
        val ps = ms.map { it.measure(Constraints()) }
        val h = ps.maxOfOrNull { it.height } ?: 0
        val gapMin = size.toPx() * 0.2f
        val sum = ps.sumOf { it.width }.toFloat()
        val natural = sum + gapMin * (ps.size - 1).coerceAtLeast(0)
        val squeeze = if (natural > w) w / natural else 1f
        val stretch = justify && natural >= w * 0.8f && ps.size > 1
        val gap = if (stretch && natural <= w) (w - sum) / (ps.size - 1) else gapMin
        val rightStart = if (squeeze < 1f || stretch) w.toFloat() else w - (w - natural) / 2f
        layout(w, h) {
            var acc = 0f
            for (pl in ps) {
                pl.placeWithLayer((rightStart - acc - pl.width).roundToInt(), (h - pl.height) / 2) {
                    scaleX = squeeze; scaleY = squeeze; transformOrigin = TransformOrigin(1f, 0.5f)
                }
                acc += (pl.width + gap) * squeeze
            }
        }
    }
}

/** Go to a surah or a para. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JumpSheet(p: Pal, onClose: () -> Unit, onPage: (Int) -> Unit) {
    val on = Color(p.on); val mut = Color(p.mut)
    var tab by remember { mutableStateOf(0) }
    ModalBottomSheet(
        onDismissRequest = onClose,
        shape = SheetShape,
        sheetState = rememberFullSheetState(),
        containerColor = Color(p.bg), contentColor = on,
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f)) {
            Txt("Go to", 22, 600, on, Modifier.padding(horizontal = 24.dp))
            Row(Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
                listOf("Surahs", "Paras").forEachIndexed { i, label ->
                    val sel = tab == i
                    Box(
                        Modifier.padding(end = 8.dp).clip(RoundedCornerShape(50)).background(if (sel) Color(p.pri) else on.copy(alpha = 0.08f))
                            .clickable { tab = i }.padding(horizontal = 18.dp, vertical = 9.dp),
                    ) { Txt(label, 14, 600, if (sel) Color(p.onPri) else on) }
                }
            }
            if (tab == 0) LazyColumn(Modifier.weight(1f).navigationBarsPadding()) {
                itemsIndexed(QuranData.surahs) { i, s ->
                    Row(Modifier.fillMaxWidth().clickable { onPage(s.page) }.padding(horizontal = 24.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt("${i + 1}", 14, 600, mut, Modifier.width(36.dp))
                        Column(Modifier.weight(1f)) {
                            Txt(s.en, 16, 600, on)
                            Txt("${s.count} ayahs · page ${s.page}", 12, 500, mut)
                        }
                        Text(s.ar, style = TextStyle(color = on, fontSize = 20.sp, fontFamily = IndoPak, textDirection = TextDirection.Rtl))
                    }
                }
            } else LazyColumn(Modifier.weight(1f).navigationBarsPadding()) {
                itemsIndexed(QuranData.paras) { i, para ->
                    Row(Modifier.fillMaxWidth().clickable { onPage(para.page) }.padding(horizontal = 24.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt("${i + 1}", 14, 600, mut, Modifier.width(36.dp))
                        Txt("Para ${i + 1}", 16, 600, on, Modifier.weight(1f))
                        Txt("page ${para.page}", 13, 500, mut)
                    }
                }
            }
        }
    }
}
