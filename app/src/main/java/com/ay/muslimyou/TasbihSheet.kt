package com.ay.muslimyou

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot

/** One phrase of a tasbih, and how many times it is said (0 is without an end). */
private class TasbihStep(val name: String, val arabic: String, val meaning: String, val times: Int)

/** A tasbih to choose: its phrases are counted one after another on the same string of beads. */
private class TasbihSet(val id: String, val name: String, val note: String, val steps: List<TasbihStep>) {
    /** The count at which the whole tasbih is done; 0 for the free count. */
    val end = steps.sumOf { it.times }
    fun startOf(step: Int) = steps.take(step).sumOf { it.times }
    /** The phrase the count [n] belongs to. */
    fun stepAt(n: Int): Int = if (end == 0) 0 else steps.indices.first { it == steps.lastIndex || n <= startOf(it + 1) }
}

private val TASBIHS = listOf(
    TasbihSet(
        "prayer", "After prayer", "33 · 33 · 34",
        listOf(
            TasbihStep("SubhanAllah", "سُبْحَانَ اللّٰهِ", "Glory be to Allah", 33),
            TasbihStep("Alhamdulillah", "اَلْحَمْدُ لِلّٰهِ", "All praise is for Allah", 33),
            TasbihStep("Allahu akbar", "اَللّٰهُ أَكْبَرُ", "Allah is the greatest", 34),
        ),
    ),
    TasbihSet("istighfar", "Astaghfirullah", "100", listOf(TasbihStep("Astaghfirullah", "أَسْتَغْفِرُ اللّٰهَ", "I ask Allah for forgiveness", 100))),
    TasbihSet("durood", "Durood", "100", listOf(TasbihStep("Durood", "اَللّٰهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ", "O Allah, send blessings on Muhammad", 100))),
    TasbihSet("tahlil", "La ilaha illallah", "100", listOf(TasbihStep("La ilaha illallah", "لَا إِلٰهَ إِلَّا اللّٰهُ", "There is no god but Allah", 100))),
    TasbihSet("free", "Free count", "no target", listOf(TasbihStep("Free count", "", "Count anything you like", 0))),
)

/**
 * The tasbih: a string of beads across the sheet. Tap anywhere above the chips, or pull a bead along the string to the left, to count. Each tasbih
 * keeps its own count when the sheet is closed (a finished one starts again the next time).
 */
@Composable
fun TasbihSheet(p: Pal, onClose: () -> Unit) {
    val fore = Color(p.on); val mut = Color(p.mut)
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val vibrator = remember { context.getSystemService(Vibrator::class.java) }
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }
    val set = TASBIHS[Prefs.int("dua", "tasbihSet", 0).coerceIn(TASBIHS.indices)]
    val key = "tasbih_${set.id}"
    val total = Prefs.int("dua", key, 0)
    val done = set.end > 0 && total >= set.end
    LaunchedEffect(set.id) { if (set.end > 0 && Prefs.int("dua", key, 0) >= set.end) Prefs.setInt("dua", key, 0) }

    // the phrase on show; when one is finished it stays a moment, then the next one comes up at 0
    var step by remember(set.id) { mutableIntStateOf(set.stepAt(total)) }
    LaunchedEffect(set.id, total) {
        val at = set.stepAt(total)
        step = at
        if (set.end > 0 && at < set.steps.lastIndex && total == set.startOf(at + 1)) { delay(700); step = at + 1 }
    }

    // what Undo brings back after "Start again", until the next count
    var before by remember(set.id) { mutableIntStateOf(0) }

    /** One more; false when the tasbih is already done. */
    fun count(): Boolean {
        val n = Prefs.int("dua", key, 0)
        if (set.end > 0 && n >= set.end) return false
        Prefs.setInt("dua", key, n + 1)
        before = 0
        val ends = if (set.end == 0) (n + 1) % 100 == 0 else set.steps.indices.any { set.startOf(it + 1) == n + 1 }
        // the system's ticks all feel alike, so the end of a phrase gets a real buzz
        if (!ends) haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        else if (Prefs.bool("settings", "haptics", true)) vibrator?.vibrate(VibrationEffect.createOneShot(250L, 255))
        return true
    }

    // where the string is: the count, gliding. While a finger pulls a bead the string follows it instead.
    val string = remember(set.id) { Animatable(total.toFloat()) }
    var pulling by remember(set.id) { mutableStateOf(false) }
    var pull by remember(set.id) { mutableFloatStateOf(0f) }
    LaunchedEffect(set.id, total, pulling) { if (!pulling) string.animateTo(total.toFloat(), spring(dampingRatio = 0.72f, stiffness = 260f)) }
    val close by animateFloatAsState(if (done) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 120f), label = "close")

    // the list of tasbihs takes the place of the number and the string
    val shown by animateFloatAsState(if (picking) 0f else 1f, tween(180), label = "shown")

    ObjectSheet(p, onClose) {
        BeadString(
            { if (pulling) Prefs.int("dua", key, 0) + pull else string.value }, if (set.end == 0) Int.MAX_VALUE else set.end,
            set.steps.indices.drop(1).map { set.startOf(it) }, { close }, p, Modifier.graphicsLayer { alpha = shown },
        )
        // everything above the chips counts
        Box(
            Modifier.fillMaxWidth().padding(top = 76.dp).height(340.dp)
                .semantics { contentDescription = "${set.steps[step].name}, $total counted"; onClick("Count") { count() } }
                .pointerInput(set.id) { detectTapGestures { if (picking) { picking = false } else { count() } } }
                .pointerInput(set.id) {
                    val one = 84.dp.toPx() // how far a pull is for one bead
                    fun letGo() {
                        val at = Prefs.int("dua", key, 0) + pull
                        if (pull > 0.35f) count()
                        pull = 0f
                        scope.launch { string.snapTo(at); pulling = false }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { pull = 0f; pulling = true },
                        onDragEnd = { letGo() }, onDragCancel = { letGo() },
                    ) { change, dx ->
                        change.consume()
                        val n = Prefs.int("dua", key, 0)
                        pull = if (set.end > 0 && n >= set.end) 0f else (pull - dx / one).coerceAtLeast(0f)
                        while (pull >= 1f) { if (!count()) { pull = 0f; break }; pull -= 1f }
                    }
                },
        )
        Column(Modifier.fillMaxWidth().padding(top = 76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Crossfade(set.steps[step], animationSpec = tween(260), label = "phrase") { st ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(72.dp), contentAlignment = Alignment.Center) {
                        if (st.arabic.isNotEmpty()) Text(
                            st.arabic,
                            style = TextStyle(
                                color = fore, fontSize = 40.sp, lineHeight = 70.sp, fontFamily = IndoPak,
                                textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
                            ),
                            maxLines = 1,
                        )
                    }
                    Txt(if (done) "May Allah accept it" else st.meaning, 14, 600, mut)
                }
            }
            Box(Modifier.graphicsLayer { alpha = shown }) { RollingCount(if (done) set.end else total - (if (set.end == 0) 0 else set.startOf(step)), 88f, fore) }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 26.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val turn by animateFloatAsState(if (picking) 180f else 0f, label = "turn")
            Row(
                Modifier.height(44.dp).clip(RoundedCornerShape(50)).semantics { contentDescription = "${set.name}. Choose a tasbih" }
                    .clickable { picking = !picking }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Txt(set.name, 20, 600, fore)
                Canvas(Modifier.size(22.dp).graphicsLayer { rotationZ = turn }) { drawMIcon(MIcon.ARROW_DOWN, fore) }
            }
            JoinedButtons(
                listOf(
                    JoinedButton("Undo", { drawMIcon(MIcon.UNDO, it) }) {
                        val n = Prefs.int("dua", key, 0)
                        if (n == 0 && before > 0) { Prefs.setInt("dua", key, before); before = 0 } else if (n > 0) Prefs.setInt("dua", key, n - 1)
                    },
                    JoinedButton("Start again", { drawMIcon(MIcon.RESTART, it) }) {
                        val n = Prefs.int("dua", key, 0)
                        if (n > 0) { before = n; Prefs.setInt("dua", key, 0) }
                    },
                ),
                Color(p.card), fore,
            )
        }
        val rise = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.85f, stiffness = 420f)
        AnimatedVisibility(!picking, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
            FillChips(
                set.steps.mapIndexed { i, st ->
                    val n = if (set.end == 0) total else (total - set.startOf(i)).coerceIn(0, st.times)
                    FillChip(st.name, if (st.times == 0) "$n" else "$n / ${st.times}", if (st.times == 0) 0f else n / st.times.toFloat())
                },
                p,
            )
        }
        AnimatedVisibility(
            picking, Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically(rise) { it / 4 }, exit = fadeOut() + slideOutVertically(rise) { it / 4 },
        ) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                TASBIHS.forEachIndexed { i, t ->
                    val on = t === set
                    val up = if (i == 0) 24.dp else 6.dp
                    val down = if (i == TASBIHS.lastIndex) 24.dp else 6.dp
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(topStart = up, topEnd = up, bottomStart = down, bottomEnd = down))
                            .background(Color(if (on) p.pri else p.card))
                            .clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); Prefs.setInt("dua", "tasbihSet", i); picking = false }
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Txt(t.name, 16, 600, Color(if (on) p.onPri else p.on))
                        Txt(t.note, 14, 600, Color(if (on) p.onPri else p.mut))
                    }
                }
            }
        }
    }
}

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }

/**
 * The beads on their string, which sweeps down across the sheet from right to left. Bead number n is the n-th count: the counted ones are in the
 * accent and lie to the left, the one just counted hangs large in the middle with a soft glow, and the ones still to come wait on the right in the
 * container colour. A slim divider follows each of [dividers] (the counts at which a phrase ends), as on a real tasbih.
 * [at] is where the string is (the count, with the part of a bead being pulled); [close] draws the beads together when the tasbih is done.
 */
@Composable
private fun BoxScope.BeadString(at: () -> Float, end: Int, dividers: List<Int>, close: () -> Float, p: Pal, modifier: Modifier) {
    Spacer(
        modifier.matchParentSize().drawWithCache {
            val fx = size.width / OBJECT_SHEET_W
            val u = density
            val accent = Color(p.pri); val cont = Color(p.cont)
            val path = Path().apply { moveTo(450 * fx, 262 * u); cubicTo(270 * fx, 262 * u, 190 * fx, 392 * u, -40 * fx, 378 * u) }
            val measure = PathMeasure().apply { setPath(path, false) }
            val length = measure.length
            // how far along the string its middle is
            var lo = 0f; var hi = length
            repeat(24) { val m = (lo + hi) / 2; if (measure.getPosition(m).x > size.width / 2) lo = m else hi = m }
            val middle = lo
            val line = accent.copy(alpha = 0.55f); val none = accent.copy(alpha = 0f)
            val thread = Brush.horizontalGradient(0f to none, 0.22f to line, 0.78f to line, 1f to none, startX = 0f, endX = size.width)
            val step = 37f * u
            val strength = if (p.isLight) 0.18f else 0.26f
            fun waiting(o: Offset, r: Float) = Brush.radialGradient(
                0f to lerp(cont, Color.White, if (p.isLight) 0.5f else 0.16f), 0.55f to cont, 1f to lerp(cont, Color.Black, if (p.isLight) 0.08f else 0.16f),
                center = Offset(o.x - 0.24f * r, o.y - 0.4f * r), radius = 1.7f * r,
            )
            onDrawBehind {
                drawPath(path, thread, style = Stroke(2f * u))
                val now = at(); val c = close()
                val wide = mix(72f * u, step, c) // the room around the bead in the middle
                // a place on the string, counted in beads; each divider on the way takes a little room of its own
                fun place(q: Float): Float = q * step + 17f * u * dividers.sumOf { (q - it).coerceIn(0f, 1f).toDouble() }.toFloat()
                val here = place(now)
                fun along(q: Float): Float = middle - (place(q) - here) - (wide - step) * (q - now).coerceIn(-1f, 1f)
                fun edge(x: Float) = ease(x / (size.width * 0.22f)) * ease((size.width - x) / (size.width * 0.22f))
                for (d in dividers) {
                    val w = along(d + 0.5f)
                    if (w < 0f || w > length) continue
                    val o = measure.getPosition(w); val t = measure.getTangent(w)
                    val len = hypot(t.x, t.y).coerceAtLeast(0.001f)
                    val side = Offset(-t.y / len, t.x / len) * (15f * u)
                    drawLine(accent.copy(alpha = edge(o.x)), o - side, o + side, 12f * u, StrokeCap.Round)
                }
                // the one in the middle is drawn last, over its neighbours' edges
                val beads = (floor(now).toInt() - 12..ceil(now).toInt() + 12).sortedByDescending { abs(it - now) }
                for (n in beads) {
                    if (n < 1) continue
                    val extra = n > end // past the last count: only there when the string closes
                    if (extra && c <= 0.01f) continue
                    val away = n - now
                    val w = along(n.toFloat())
                    if (w < 0f || w > length) continue
                    val o = measure.getPosition(w)
                    val a = edge(o.x) * (if (extra) c.coerceIn(0f, 1f) else 1f)
                    if (a <= 0.01f) continue
                    val lit = if (extra) 1f else (1f - away).coerceIn(0f, 1f)
                    val big = (1f - abs(away)).coerceIn(0f, 1f) * (1f - c.coerceIn(0f, 1f))
                    val r = (17.5f + 5.5f * big) * u
                    val glow = big * lit * a * strength
                    if (glow > 0.005f) drawCircle(
                        Brush.radialGradient(0.2f to accent.copy(alpha = glow), 0.6f to accent.copy(alpha = glow * 0.35f), 1f to none, center = o, radius = 64f * u), 64f * u, o,
                    )
                    if (lit < 1f) drawCircle(waiting(o, r), r, o, alpha = a)
                    if (lit > 0f) drawCircle(beadBrush(p, o, r), r, o, alpha = a * lit)
                }
            }
        },
    )
}
