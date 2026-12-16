@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.ay.muslimyou

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.CancellationException
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

/**
 * Settings, a page of its own (not a sheet), built the way Brief You builds its settings: a round back button and a search in the top bar,
 * a large title, an attention card when something needs you, sections of joined cards whose rows each carry an icon on a cookie shape and
 * a live line saying what is set, and a page for each part (Namaz, Quran, Hadith, Dua, Colours and sky, Sources, Developer).
 * Every choice is kept where its page already looks for it and shows there at once ([Prefs]).
 */
@Composable
fun SettingsPage(
    start: String?,
    s: Settings,
    p: Pal,
    message: String?,
    onChange: (Settings) -> Unit,
    onUseLocation: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(start ?: "main") }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val entry = remember { start ?: "main" }
    val parent = when {
        screen == entry -> null
        screen == "city" || screen == "method" || screen == "makruh" -> "namaz"
        else -> "main"
    }
    val on = Color(p.on)
    val locationOff = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
    val haptic = LocalHapticFeedback.current
    val drag = remember { Animatable(0f) }
    val commit = remember { Animatable(0f) }
    var silent by remember { mutableStateOf(false) }
    val scrolls = remember { HashMap<String, androidx.compose.foundation.ScrollState>() }
    var fromRight by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    // back: the page shrinks and slides with the finger (predictive back); letting go goes up one level or closes the page
    PredictiveBackHandler(enabled = !closing) { events ->
        try {
            events.collect { e -> fromRight = e.swipeEdge == BackEventCompat.EDGE_RIGHT; drag.snapTo(e.progress) }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            when {
                searching -> { searching = false; query = ""; drag.animateTo(0f, tween(200)) }
                parent != null -> {
                    // the sub-screen slides away over its parent, which was waiting underneath
                    commit.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                    silent = true; screen = parent
                    drag.snapTo(0f); commit.snapTo(0f)
                    androidx.compose.runtime.withFrameNanos { }; androidx.compose.runtime.withFrameNanos { }
                    silent = false
                }
                else -> { closing = true; drag.animateTo(1f, tween(180)); onClose() }
            }
        } catch (e: CancellationException) {
            drag.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        }
    }
    val go: (String) -> Unit = { screen = it }
    val depth = { name: String -> when (name) { "main" -> 0; "city", "method", "makruh" -> 2; else -> 1 } }
    Column(
        Modifier.fillMaxSize()
            .graphicsLayer {
                val d = if (parent == null) drag.value else 0f
                val side = if (fromRight) -1f else 1f
                scaleX = 1f - 0.1f * d; scaleY = 1f - 0.1f * d
                translationX = side * d * 24.dp.toPx()
                alpha = if (closing) (1f - drag.value).coerceIn(0f, 1f) else 1f
                shape = RoundedCornerShape((32 * d).dp); clip = d > 0f
            }
            .background(Color(p.bg)).pointerInput(Unit) { detectTapGestures { } }.statusBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundTop(p, "Back") { if (searching) { searching = false; query = "" } else if (parent != null) screen = parent else onClose() }
            Box(Modifier.weight(1f))
            if (screen == "main") RoundTop(p, "Search", lit = searching) { searching = !searching; if (!searching) query = "" }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // while a sub-screen is being dragged away, its parent waits underneath, a little to the left
            if (parent != null && (drag.value > 0f || commit.value > 0f)) {
                Box(Modifier.fillMaxSize().graphicsLayer { translationX = -(1f - drag.value.coerceAtLeast(commit.value)) * 40.dp.toPx(); alpha = 0.6f + 0.4f * drag.value.coerceAtLeast(commit.value) }) {
                    ScreenBody(parent, p, s, scrolls, locationOff, searching, query, { query = it }, message, onChange, onUseLocation, onClose, go, { screen = it; searching = false; query = "" })
                }
            }
            AnimatedContent(
                targetState = screen, modifier = Modifier.fillMaxSize().graphicsLayer {
                    val d = if (parent != null) drag.value else 0f
                    val side = if (fromRight) -1f else 1f
                    scaleX = 1f - 0.08f * d; scaleY = 1f - 0.08f * d
                    translationX = side * (d * 28.dp.toPx() + commit.value * size.width)
                    alpha = 1f - 0.5f * commit.value
                    shape = RoundedCornerShape((28 * d).dp); clip = d > 0f
                },
                transitionSpec = {
                    if (silent) EnterTransition.None togetherWith ExitTransition.None
                    else {
                        val deeper = depth(targetState) > depth(initialState)
                        val dir = if (deeper) 1 else -1
                        (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { dir * it / 5 } + fadeIn(tween(260, delayMillis = 60))) togetherWith
                            (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -dir * it / 6 } + fadeOut(tween(160)))
                    }
                },
                label = "settings screen",
            ) { shown ->
                Box(Modifier.fillMaxSize().background(Color(p.bg))) {
                    ScreenBody(shown, p, s, scrolls, locationOff, searching, query, { query = it }, message, onChange, onUseLocation, onClose, go, { screen = it; searching = false; query = "" })
                }
            }
        }
    }
}

/** One screen of Settings with its title; each keeps its own scroll position, so the parent is still where you left it. */
@Composable
private fun ScreenBody(
    shown: String, p: Pal, s: Settings, scrolls: HashMap<String, androidx.compose.foundation.ScrollState>, locationOff: Boolean,
    searching: Boolean, query: String, onQuery: (String) -> Unit, message: String?, onChange: (Settings) -> Unit, onUseLocation: () -> Unit,
    onClose: () -> Unit, go: (String) -> Unit, openFound: (String) -> Unit,
) {
    val on = Color(p.on)
    val scroll = scrolls.getOrPut(shown) { androidx.compose.foundation.ScrollState(0) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).navigationBarsPadding()) {
        val title = when (shown) {
            "namaz" -> "Namaz"; "quran" -> "Quran"; "hadith" -> "Hadith"; "dua" -> "Dua"; "city" -> "City"; "method" -> "Method"
            "makruh" -> "Makruh times"; "cards" -> "Cards on Namaz"; "colours" -> "Colours and sky"; "about" -> "Sources"; "dev" -> "Developer"; else -> "Settings"
        }
        Txt(title, 34, 600, on, Modifier.padding(start = 28.dp, end = 24.dp, top = 14.dp, bottom = 18.dp), wide = true)
        if (shown == "main") {
            AnimatedVisibility(searching, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) { SearchField(p, query, onQuery) }
            if (searching) SearchResults(p, query, openFound)
            else MainSettings(p, s, locationOff, onUseLocation, go)
        } else when (shown) {
            "namaz" -> NamazSettings(p, s, onChange, go)
            "cards" -> CardsSettings(p)
            "city" -> CitySettings(p, s, message, locationOff, onChange, onUseLocation)
            "method" -> MethodSettings(p, s, onChange)
            "makruh" -> MakruhSettings(p, s, onChange)
            "quran" -> QuranSettings(p)
            "hadith" -> HadithSettings(p)
            "dua" -> DuaSettings(p)
            "colours" -> ColourSettings(p, s, onChange)
            "about" -> AboutSettings(p)
            "dev" -> DevSettings(p, onClose)
        }
        Box(Modifier.height(32.dp))
    }
}

// ---------- the top bar and search ----------

@Composable
private fun RoundTop(p: Pal, label: String, lit: Boolean = false, onClick: () -> Unit) {
    val on = Color(p.on)
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(if (lit) Color(p.pri) else on.copy(alpha = 0.1f)).semantics { contentDescription = label }.pressClick(0.9f, tick = true, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val fg = if (lit) Color(p.onPri) else on
        if (label == "Back") Canvas(Modifier.size(18.dp)) { drawChevronLeft(fg) } else Canvas(Modifier.size(22.dp)) { drawMIcon(MIcon.SEARCH, fg) }
    }
}

@Composable
private fun SearchField(p: Pal, query: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.5.dp, Color(p.pri), RoundedCornerShape(16.dp)).padding(horizontal = 18.dp, vertical = 16.dp)) {
        if (query.isEmpty()) Txt("Search settings", 16, 400, Color(p.mut))
        BasicTextField(
            value = query, onValueChange = onChange, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(focus),
            textStyle = TextStyle(color = Color(p.on), fontSize = 16.sp, fontFamily = Sans), cursorBrush = SolidColor(Color(p.pri)),
        )
    }
}

private class Hit(val title: String, val path: String, val screen: String, val icon: MIcon)

private val HITS = listOf(
    Hit("Namaz", "Settings", "namaz", MIcon.MOSQUE), Hit("City", "Namaz", "city", MIcon.EXPLORE), Hit("Use my location", "Namaz · City", "city", MIcon.EXPLORE),
    Hit("Calculation method", "Namaz", "method", MIcon.TUNE), Hit("Asr", "Namaz", "namaz", MIcon.WB_TWILIGHT), Hit("Makruh times", "Namaz", "makruh", MIcon.SHIELD),
    Hit("Hijri date", "Namaz", "namaz", MIcon.BEDTIME), Hit("Clock, 12 or 24 hour", "Namaz", "namaz", MIcon.TUNE),
    Hit("Verse of the day", "Cards on Namaz", "cards", MIcon.MENU_BOOK), Hit("Hadith of the day", "Cards on Namaz", "cards", MIcon.ARTICLE),
    Hit("Fasting reminders", "Cards on Namaz", "cards", MIcon.GRID_VIEW), Hit("Friday card", "Cards on Namaz", "cards", MIcon.GRID_VIEW),
    Hit("Quran", "Settings", "quran", MIcon.MENU_BOOK), Hit("Colour the marks", "Quran", "quran", MIcon.MENU_BOOK), Hit("Ruled lines", "Quran", "quran", MIcon.MENU_BOOK),
    Hit("Keep the screen on", "Quran, Hadith, Dua", "quran", MIcon.TUNE), Hit("Text size", "Quran, Hadith", "quran", MIcon.TUNE), Hit("Translation", "Quran", "quran", MIcon.MENU_BOOK),
    Hit("Tafseer, show the ayah above", "Quran", "quran", MIcon.MENU_BOOK), Hit("Night surahs tile", "Quran", "quran", MIcon.BEDTIME), Hit("Ayat al-Kursi tile", "Quran", "quran", MIcon.MENU_BOOK),
    Hit("Hadith", "Settings", "hadith", MIcon.ARTICLE), Hit("Hadith language", "Hadith", "hadith", MIcon.ARTICLE), Hit("Show the grade", "Hadith", "hadith", MIcon.ARTICLE),
    Hit("Dua", "Settings", "dua", MIcon.VOLUNTEER_ACTIVISM), Hit("Transliteration", "Dua", "dua", MIcon.VOLUNTEER_ACTIVISM), Hit("Hide the narration", "Dua", "dua", MIcon.VOLUNTEER_ACTIVISM),
    Hit("Colours and sky", "Settings", "colours", MIcon.WB_TWILIGHT), Hit("Follow the sky", "Colours and sky", "colours", MIcon.WB_TWILIGHT), Hit("Sky animation", "Colours and sky", "colours", MIcon.WB_TWILIGHT),
    Hit("Haptics", "Settings", "main", MIcon.TUNE), Hit("Sources and licences", "Settings", "about", MIcon.SHIELD), Hit("Developer, test tools", "Settings", "dev", MIcon.SHUFFLE),
)

@Composable
private fun SearchResults(p: Pal, query: String, open: (String) -> Unit) {
    val q = query.trim()
    if (q.isEmpty()) return
    val matches = HITS.filter { it.title.contains(q, ignoreCase = true) }
    Txt(if (matches.size == 1) "1 result" else "${matches.size} results", 14, 600, Color(p.mut), Modifier.padding(horizontal = 28.dp, vertical = 12.dp))
    if (matches.isEmpty()) return
    JoinedGroup(p) {
        matches.forEachIndexed { i, h ->
            SRow(p, h.icon, i, 0, marked(h.title, q, p), h.path, { open(h.screen) })
        }
    }
}

private fun marked(text: String, q: String, p: Pal): AnnotatedString = buildAnnotatedString {
    val at = text.indexOf(q, ignoreCase = true)
    if (at < 0) { append(text); return@buildAnnotatedString }
    append(text.substring(0, at))
    withStyle(SpanStyle(color = Color(p.pri), fontWeight = FontWeight.Bold)) { append(text.substring(at, at + q.length)) }
    append(text.substring(at + q.length))
}

// ---------- building blocks ----------

/** Rows of one section as joined cards: 24 dp outside, 6 dp between rows, 3 dp apart (DESIGN.md); each row draws no background of its own. */
@Composable
private fun JoinedGroup(p: Pal, content: @Composable () -> Unit) {
    val color = Color(p.card)
    var rows by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }
    Layout(
        content = content,
        modifier = Modifier.padding(horizontal = 20.dp).drawBehind {
            val n = rows.size
            rows.forEachIndexed { i, (top, h) ->
                val big = 24.dp.toPx(); val small = 6.dp.toPx()
                val shape = RoundedCornerShape(
                    topStart = if (i == 0) big else small, topEnd = if (i == 0) big else small,
                    bottomStart = if (i == n - 1) big else small, bottomEnd = if (i == n - 1) big else small,
                )
                val outline = shape.createOutline(Size(size.width, h.toFloat()), layoutDirection, this)
                translate(top = top.toFloat()) { drawOutline(outline, color) }
            }
        },
    ) { measurables, constraints ->
        val gap = 3.dp.roundToPx()
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val shown = placeables.filter { it.height > 0 }
        val height = shown.sumOf { it.height } + gap * (shown.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            var y = 0
            val bounds = ArrayList<Pair<Int, Int>>(shown.size)
            shown.forEach { it.placeRelative(0, y); bounds += y to it.height; y += it.height + gap }
            if (bounds != rows) rows = bounds
        }
    }
}

@Composable
private fun Section(title: String, p: Pal) = Txt(title, 14, 600, Color(p.mut), Modifier.padding(start = 28.dp, top = 22.dp, bottom = 8.dp))

/** The icon on a cookie shape, tinted by the section: tone 0 the accent, 1 neutral, 2 the reminder tint. */
@Composable
private fun Tile(p: Pal, icon: MIcon, index: Int, tone: Int) {
    val shapes = listOf(MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie9Sided, MaterialShapes.SoftBurst)
    val (container, content) = when (tone) {
        0 -> Color(p.cont) to Color(p.onCont)
        2 -> Color(p.rem) to Color(p.onRem)
        else -> Color(p.on).copy(alpha = 0.13f) to Color(p.on)
    }
    Box(Modifier.padding(end = 14.dp).size(44.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(44.dp).clip(shapes[index % shapes.size].toShape()).background(container))
        Canvas(Modifier.size(22.dp)) { drawMIcon(icon, content) }
    }
}

@Composable
private fun SRow(p: Pal, icon: MIcon?, index: Int, tone: Int, title: AnnotatedString, desc: String?, onClick: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).let { if (onClick != null) it.pressClick(0.98f, tick = true, onClick = onClick) else it }.padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Tile(p, icon, index, tone)
        Column(Modifier.weight(1f)) {
            Txt(title, 16, 600, Color(p.on))
            if (desc != null) Txt(desc, 14, 400, Color(p.mut), Modifier.padding(top = 1.dp))
        }
        if (trailing != null) Box(Modifier.padding(start = 12.dp)) { trailing() }
    }
}

@Composable
private fun SRow(p: Pal, icon: MIcon?, index: Int, tone: Int, title: String, desc: String?, onClick: (() -> Unit)?, trailing: (@Composable () -> Unit)? = null) =
    SRow(p, icon, index, tone, AnnotatedString(title), desc, onClick, trailing)

@Composable
private fun Chevron(p: Pal) = Canvas(Modifier.size(16.dp)) { drawChevronRight(Color(p.mut)) }

@Composable
private fun Pill(p: Pal, text: String) {
    Txt(text, 14, 600, Color(p.onPri), Modifier.clip(CircleShape).background(Color(p.pri)).padding(horizontal = 18.dp, vertical = 10.dp))
}

@Composable
private fun SToggle(p: Pal, icon: MIcon, index: Int, tone: Int, title: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit) =
    SRow(p, icon, index, tone, title, desc, { onChange(!checked) }) { AppSwitch(p, checked) }

@Composable
private fun SChoice(p: Pal, icon: MIcon, index: Int, tone: Int, title: String, desc: String?, labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tile(p, icon, index, tone)
            Column(Modifier.weight(1f)) {
                Txt(title, 16, 600, Color(p.on))
                if (desc != null) Txt(desc, 14, 400, Color(p.mut), Modifier.padding(top = 1.dp))
            }
        }
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        SlideSwitch(p, labels, selected, Modifier.padding(top = 12.dp)) { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); onSelect(it) }
    }
}

@Composable
private fun SStepper(p: Pal, icon: MIcon, index: Int, tone: Int, title: String, desc: String?, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    SRow(p, icon, index, tone, title, desc, null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("−", 20, 700, Color(p.on), Modifier.size(36.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.1f)).semantics { contentDescription = "Less" }.pressClick(0.9f, tick = true, onClick = onMinus).padding(top = 4.dp), TextAlign.Center)
            Txt(value, 16, 700, Color(p.on), Modifier.padding(horizontal = 10.dp), TextAlign.Center)
            Txt("+", 20, 700, Color(p.on), Modifier.size(36.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.1f)).semantics { contentDescription = "More" }.pressClick(0.9f, tick = true, onClick = onPlus).padding(top = 4.dp), TextAlign.Center)
        }
    }
}

private fun pref(file: String, key: String, def: Boolean) = Prefs.bool(file, key, def)

private fun methodShort(m: Method) = when (m) {
    Method.Karachi -> "Karachi"; Method.MuslimWorldLeague -> "Muslim World League"; Method.Isna -> "ISNA"; Method.Egyptian -> "Egyptian"; Method.UmmAlQura -> "Umm al-Qura"
}

private val SIZES = listOf("Small", "Medium", "Large")
private val LANGS3 = listOf("Urdu", "English", "Both")

// ---------- the main page ----------

@Composable
private fun MainSettings(p: Pal, s: Settings, locationOff: Boolean, onUseLocation: () -> Unit, go: (String) -> Unit) {
    val context = LocalContext.current
    if (locationOff) {
        JoinedGroup(p) { SRow(p, MIcon.EXPLORE, 2, 1, "Location is off", "Prayer times use ${s.placeName}", onUseLocation) { Pill(p, "Turn on") } }
    }
    Section("Prayer times", p)
    JoinedGroup(p) {
        SRow(p, MIcon.MOSQUE, 0, 0, "Namaz", "${s.placeName} · ${methodShort(s.method)} · ${if (s.hanafi) "Hanafi" else "standard Asr"}", { go("namaz") }) { Chevron(p) }
        val cards = listOf("cardVerse", "cardHadith", "cardFast", "cardFriday").count { pref("settings", it, true) }
        SRow(p, MIcon.GRID_VIEW, 1, 0, "Cards on Namaz", if (cards == 4) "Verse, hadith, fasting, Friday · all shown" else "$cards of 4 shown", { go("cards") }) { Chevron(p) }
    }
    Section("Reading", p)
    JoinedGroup(p) {
        val tiles = listOf("tileNight", "tileKursi").count { pref("quran", it, true) }
        SRow(p, MIcon.MENU_BOOK, 4, 2, "Quran", "${LANGS3[Prefs.int("quran", "lang", 2).coerceIn(0, 2)]} · ${SIZES[Prefs.int("quran", "mushafSize", 1).coerceIn(0, 2)].lowercase()} text · $tiles tiles", { go("quran") }) { Chevron(p) }
        val hl = listOf("Arabic only", "English only", "Arabic and English")[Prefs.int("hadith", "lang", 2).coerceIn(0, 2)]
        SRow(p, MIcon.ARTICLE, 5, 2, "Hadith", "$hl · ${SIZES[Prefs.int("hadith", "size", 1).coerceIn(0, 2)].lowercase()} · grade ${if (pref("hadith", "grade", true)) "shown" else "hidden"}", { go("hadith") }) { Chevron(p) }
        SRow(p, MIcon.VOLUNTEER_ACTIVISM, 2, 2, "Dua", "Transliteration ${if (pref("dua", "translit", true)) "on" else "off"} · narration ${if (pref("dua", "short", true)) "hidden" else "shown"}", { go("dua") }) { Chevron(p) }
    }
    Section("App", p)
    JoinedGroup(p) {
        SRow(p, MIcon.WB_TWILIGHT, 0, 1, "Colours and sky", "${if (s.followSky) "Follow the sky" else "Phone light or dark"} · ${listOf("full animation", "battery saver", "still")[Prefs.int("settings", "sky", 0).coerceIn(0, 2)]}", { go("colours") }) { Chevron(p) }
        val hap = pref("settings", "haptics", true)
        SRow(p, MIcon.TUNE, 1, 1, "Haptics", "The tick on long press and in the readers", { Prefs.setBool("settings", "haptics", !hap) }) { AppSwitch(p, hap) }
        SRow(p, MIcon.SHIELD, 3, 1, "Sources and licences", "Texts, fonts, sky artwork", { go("about") }) { Chevron(p) }
        SRow(p, MIcon.SHUFFLE, 5, 1, "Developer", "Test tools", { go("dev") }) { Chevron(p) }
    }
    val version = remember { try { context.packageManager.getPackageInfo(context.packageName, 0).versionName } catch (e: Exception) { null } }
    if (version != null) Txt("Muslim You $version", 14, 400, Color(p.mut), Modifier.fillMaxWidth().padding(top = 26.dp), TextAlign.Center)
}

// ---------- a page each ----------

@Composable
private fun NamazSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit, go: (String) -> Unit) {
    Section("Times", p)
    JoinedGroup(p) {
        SRow(p, MIcon.EXPLORE, 0, 0, "City", s.placeName, { go("city") }) { Chevron(p) }
        SRow(p, MIcon.TUNE, 1, 0, "Calculation method", s.method.label, { go("method") }) { Chevron(p) }
        SChoice(p, MIcon.WB_TWILIGHT, 3, 0, "Asr", "Hanafi: shadow twice the object. Others: once", listOf("Hanafi", "Shafi'i, Maliki, Hanbali"), if (s.hanafi) 0 else 1) { onChange(s.copy(hanafi = it == 0)) }
        SRow(p, MIcon.SHIELD, 2, 0, "Makruh times", "${s.afterSunrise} min after sunrise · ${s.beforeDhuhr} before Dhuhr · ${s.beforeSunset} before sunset", { go("makruh") }) { Chevron(p) }
        SStepper(p, MIcon.BEDTIME, 4, 0, "Hijri date", "Move a day to match your moon sighting", (if (s.hijriShift > 0) "+" else "") + s.hijriShift,
            { onChange(s.copy(hijriShift = (s.hijriShift - 1).coerceAtLeast(-2))) }, { onChange(s.copy(hijriShift = (s.hijriShift + 1).coerceAtMost(2))) })
    }
    Section("Display", p)
    JoinedGroup(p) {
        SChoice(p, MIcon.TUNE, 1, 1, "Clock", "How times are written", listOf("24 hour", "12 hour"), if (pref("settings", "h12", false)) 1 else 0) { Prefs.setBool("settings", "h12", it == 1) }
    }
}

@Composable
private fun CardsSettings(p: Pal) {
    Txt("Choose which cards show under the prayer times.", 14, 400, Color(p.mut), Modifier.padding(start = 28.dp, end = 28.dp, bottom = 8.dp))
    JoinedGroup(p) {
        SToggle(p, MIcon.MENU_BOOK, 4, 2, "Verse of the day", "Opens verse by verse", pref("settings", "cardVerse", true)) { Prefs.setBool("settings", "cardVerse", it) }
        SToggle(p, MIcon.ARTICLE, 5, 2, "Hadith of the day", "Opens the hadith", pref("settings", "cardHadith", true)) { Prefs.setBool("settings", "cardHadith", it) }
        SToggle(p, MIcon.BEDTIME, 1, 2, "Fasting reminders", "Mondays and Thursdays, white days", pref("settings", "cardFast", true)) { Prefs.setBool("settings", "cardFast", it) }
        SToggle(p, MIcon.MOSQUE, 0, 2, "Friday card", "Surah Al-Kahf and salawat", pref("settings", "cardFriday", true)) { Prefs.setBool("settings", "cardFriday", it) }
    }
}

@Composable
private fun CitySettings(p: Pal, s: Settings, message: String?, locationOff: Boolean, onChange: (Settings) -> Unit, onUseLocation: () -> Unit) {
    JoinedGroup(p) {
        SRow(p, MIcon.EXPLORE, 2, 0, "Use my location", message ?: if (locationOff) "Asks to allow approximate location" else "The city is set from where you are", onUseLocation) { Pill(p, "Use") }
    }
    Section("Cities", p)
    JoinedGroup(p) {
        Cities.all.forEachIndexed { i, c ->
            SRow(p, null, i, 0, c.name, null, { onChange(s.copy(placeName = c.name, lat = c.lat, lng = c.lng)) }) {
                if (c.name == s.placeName) Txt("Selected", 14, 600, Color(p.pri))
            }
        }
    }
}

@Composable
private fun MethodSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit) {
    JoinedGroup(p) {
        Method.entries.forEachIndexed { i, m ->
            SRow(p, null, i, 0, m.label, null, { onChange(s.copy(method = m)) }) {
                if (m == s.method) Txt("Selected", 14, 600, Color(p.pri))
            }
        }
    }
}

@Composable
private fun MakruhSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit) {
    Txt("Starting points to check with your imam; they are not a ruling.", 14, 400, Color(p.mut), Modifier.padding(start = 28.dp, end = 28.dp, bottom = 8.dp))
    JoinedGroup(p) {
        SStepper(p, MIcon.WB_TWILIGHT, 0, 0, "After sunrise", null, "${s.afterSunrise} min", { onChange(s.copy(afterSunrise = (s.afterSunrise - 5).coerceAtLeast(0))) }, { onChange(s.copy(afterSunrise = (s.afterSunrise + 5).coerceAtMost(60))) })
        SStepper(p, MIcon.SHIELD, 1, 0, "Before Dhuhr", null, "${s.beforeDhuhr} min", { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr - 5).coerceAtLeast(0))) }, { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr + 5).coerceAtMost(60))) })
        SStepper(p, MIcon.BEDTIME, 2, 0, "Before sunset", null, "${s.beforeSunset} min", { onChange(s.copy(beforeSunset = (s.beforeSunset - 5).coerceAtLeast(0))) }, { onChange(s.copy(beforeSunset = (s.beforeSunset + 5).coerceAtMost(60))) })
    }
}

@Composable
private fun QuranSettings(p: Pal) {
    Section("Page by page", p)
    JoinedGroup(p) {
        SChoice(p, MIcon.TUNE, 0, 2, "Text size", "The Arabic of the page", SIZES, Prefs.int("quran", "mushafSize", 1)) { Prefs.setInt("quran", "mushafSize", it) }
        SChoice(p, MIcon.MENU_BOOK, 1, 2, "Translation", "Under each ayah you touch", LANGS3, Prefs.int("quran", "lang", 2)) { Prefs.setInt("quran", "lang", it) }
        SToggle(p, MIcon.BOOKMARK, 3, 2, "Colour the marks", "Ruku, quarter and para marks", pref("quran", "marks", true)) { Prefs.setBool("quran", "marks", it) }
        SToggle(p, MIcon.ARTICLE, 2, 2, "Ruled lines", "A thin line between the rows", pref("quran", "lines", true)) { Prefs.setBool("quran", "lines", it) }
        SToggle(p, MIcon.TUNE, 4, 2, "Keep the screen on", "While the Quran is open", pref("quran", "keepon", false)) { Prefs.setBool("quran", "keepon", it) }
    }
    Section("Verse by verse", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.MENU_BOOK, 1, 2, "Urdu translation", "Under the Arabic", pref("quran", "vurdu", true)) { Prefs.setBool("quran", "vurdu", it) }
        SToggle(p, MIcon.MENU_BOOK, 3, 2, "English translation", "Saheeh International", pref("quran", "venglish", true)) { Prefs.setBool("quran", "venglish", it) }
    }
    Section("Tafseer", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.ARTICLE, 5, 2, "Show the ayah above", "The Arabic at the top of the page", pref("quran", "tafsirAyah", true)) { Prefs.setBool("quran", "tafsirAyah", it) }
    }
    Section("Tiles on the Quran page", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.BEDTIME, 0, 2, "Night surahs", "Al-Mulk, As-Sajdah, Baqarah 285-286", pref("quran", "tileNight", true)) { Prefs.setBool("quran", "tileNight", it) }
        SToggle(p, MIcon.MOSQUE, 2, 2, "Ayat al-Kursi after prayer", null, pref("quran", "tileKursi", true)) { Prefs.setBool("quran", "tileKursi", it) }
    }
}

@Composable
private fun HadithSettings(p: Pal) {
    val context = LocalContext.current
    val hp = remember { context.getSharedPreferences("hadith", Context.MODE_PRIVATE) }
    var confirm by remember { mutableStateOf("") }
    Section("Reading", p)
    JoinedGroup(p) {
        SChoice(p, MIcon.ARTICLE, 5, 2, "Language", "What each hadith shows", listOf("Arabic", "English", "Both"), Prefs.int("hadith", "lang", 2)) { Prefs.setInt("hadith", "lang", it) }
        SChoice(p, MIcon.TUNE, 1, 2, "Text size", null, SIZES, Prefs.int("hadith", "size", 1)) { Prefs.setInt("hadith", "size", it) }
        SToggle(p, MIcon.SHIELD, 3, 2, "Show the grade", "Sahih, Hasan, Da'if beside the number", pref("hadith", "grade", true)) { Prefs.setBool("hadith", "grade", it) }
        SToggle(p, MIcon.TUNE, 4, 2, "Keep the screen on", "While a hadith is open", pref("hadith", "keepon", false)) { Prefs.setBool("hadith", "keepon", it) }
    }
    Section("Saved", p)
    JoinedGroup(p) {
        SRow(p, MIcon.CLOSE, 0, 1, if (confirm == "last") "Tap again to clear" else "Clear continue reading", "Removes the Continue card", {
            if (confirm == "last") { hp.edit().remove("last").apply(); confirm = "" } else confirm = "last"
        })
        val n = hp.getStringSet("bm", emptySet())?.size ?: 0
        SRow(p, MIcon.BOOKMARK, 2, 1, if (confirm == "bm") "Tap again to clear" else "Clear saved hadith", "$n saved", {
            if (confirm == "bm") { hp.edit().remove("bm").apply(); confirm = "" } else confirm = "bm"
        })
    }
}

@Composable
private fun DuaSettings(p: Pal) {
    val context = LocalContext.current
    val dp = remember { context.getSharedPreferences("dua", Context.MODE_PRIVATE) }
    var confirm by remember { mutableStateOf(false) }
    Section("Reading", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.VOLUNTEER_ACTIVISM, 2, 2, "Transliteration", "The dua in Latin letters, under the Arabic", pref("dua", "translit", true)) { Prefs.setBool("dua", "translit", it) }
        SToggle(p, MIcon.ARTICLE, 3, 2, "Hide the narration", "Leave out lines such as \"Jabir said:\"", pref("dua", "short", true)) { Prefs.setBool("dua", "short", it) }
        SToggle(p, MIcon.TUNE, 4, 2, "Keep the screen on", "While a dua is open", pref("dua", "keepon", false)) { Prefs.setBool("dua", "keepon", it) }
    }
    Section("Saved", p)
    JoinedGroup(p) {
        val n = dp.getStringSet("bm", emptySet())?.size ?: 0
        SRow(p, MIcon.BOOKMARK, 2, 1, if (confirm) "Tap again to clear" else "Clear saved duas", "$n saved", {
            if (confirm) { dp.edit().remove("bm").apply(); confirm = false } else confirm = true
        })
    }
}

@Composable
private fun ColourSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit) {
    JoinedGroup(p) {
        SChoice(p, MIcon.WB_TWILIGHT, 0, 1, "Colours", "Follow the sky, or the phone's light and dark", listOf("Follow the sky", "Phone"), if (s.followSky) 0 else 1) { onChange(s.copy(followSky = it == 0)) }
        SChoice(p, MIcon.CLOUD, 1, 1, "Sky animation", "The moving landscape on the Namaz page", listOf("Full", "Battery saver", "Still"), Prefs.int("settings", "sky", 0)) { Prefs.setInt("settings", "sky", it) }
    }
}

@Composable
private fun AboutSettings(p: Pal) {
    Column(Modifier.padding(horizontal = 28.dp, vertical = 4.dp)) {
        Txt(PARA1, 14, 400, Color(p.mut))
        Box(Modifier.height(12.dp))
        Txt(PARA2, 14, 400, Color(p.mut))
    }
}

@Composable
private fun DevSettings(p: Pal, onClose: () -> Unit) {
    Txt("Tools for checking the cards and the sky. They are off again when the app restarts.", 14, 400, Color(p.mut), Modifier.padding(start = 28.dp, end = 28.dp, bottom = 8.dp))
    Section("Namaz page", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.BEDTIME, 0, 1, "Pretend it is Ramadan", "Fajr and Maghrib become Sehri and Iftar", FastTest.ramadan) { FastTest.ramadan = it }
        SToggle(p, MIcon.MOSQUE, 1, 1, "Pretend it is Friday", "Dhuhr becomes Jumu'ah and the Friday card shows", FastTest.friday) { FastTest.friday = it }
        SToggle(p, MIcon.GRID_VIEW, 2, 1, "Show the sunnah fast tomorrow card", null, FastTest.fast) { FastTest.fast = it }
        SToggle(p, MIcon.GRID_VIEW, 3, 1, "Show the white days card", null, FastTest.white) { FastTest.white = it }
    }
    Section("Quran page", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.BEDTIME, 4, 1, "Night tiles", "Al-Mulk, As-Sajdah, Baqarah 285-286", FastTest.night) { FastTest.night = it }
        SToggle(p, MIcon.MENU_BOOK, 5, 1, "Ayat al-Kursi after prayer tile", null, FastTest.afterPrayer) { FastTest.afterPrayer = it }
    }
    Section("Sky", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.WB_TWILIGHT, 0, 1, "Show the sky test bar", "Set the time of day, play a day, pick the moon", SkyTest.on) { SkyTest.on = it; if (it) onClose() }
    }
}

private const val PARA1 = "The landscape in the sky is adapted from \"The 25th Hour\" by Louis Coyle (louie.co.nz/25th_hour), through the MIT-licensed port by Ju1-js."
private const val PARA2 = "Quran: IndoPak text and 16-line page layout from the Quran Revision Companion app (MIT). Urdu translation: Junagarhi, from Tanzil (tanzil.net). Verses: English by Saheeh International. Hadith: Bukhari, Muslim and the Sunan via hadith-api, Nawawi's Forty, Hadith Qudsi and Riyad as-Salihin. Duas: Hisn al-Muslim by Sa'id al-Qahtani, text from the Hugging Face dataset M-AI-C/hisnulmuslim (licence not yet confirmed). Fonts: Digital Khatt IndoPak, surah-name and Bismillah calligraphy, Mehr Nastaliq (licences not yet confirmed)."

/** The row a reading sheet shows in place of the choices that moved to Settings. */
@Composable
internal fun MoreInSettings(p: Pal, page: String, sub: String) {
    Row(Modifier.fillMaxWidth().pressClick(0.98f, tick = true) { SettingsOpen.request = page }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Txt("More in Settings", 16, 600, Color(p.on))
            Txt(sub, 12, 500, Color(p.mut), Modifier.padding(top = 2.dp))
        }
        Canvas(Modifier.size(16.dp)) { drawChevronRight(Color(p.mut)) }
    }
}
