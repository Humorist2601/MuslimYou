@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.ay.muslimyou

import android.Manifest
import android.content.Context
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.dropShadow
import androidx.graphics.shapes.toPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.drawscope.withTransform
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
    val locationOff = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
    val scrolls = remember { HashMap<String, androidx.compose.foundation.ScrollState>() }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        Level(start ?: "main", p, s, scrolls, locationOff, message, onChange, onUseLocation, onClose)
    }
}

/**
 * One level of Settings: its own screen and, when you open something from it, the next level as a reader over it. Every level is a
 * [ReaderHost] like the readers of the Quran, Hadith and Dua pages, so going back follows the finger the same way: the screen you leave
 * shrinks away over the one behind. The back arrow goes through the same gesture.
 */
@Composable
private fun Level(
    screen: String, p: Pal, s: Settings, scrolls: HashMap<String, androidx.compose.foundation.ScrollState>, locationOff: Boolean,
    message: String?, onChange: (Settings) -> Unit, onUseLocation: () -> Unit, onClose: () -> Unit,
) {
    var child by remember { mutableStateOf<String?>(null) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    // with the search open, back closes the search first (this handler is newer than the reader's, so it goes first)
    BackHandler(enabled = searching) { searching = false; query = "" }
    ReaderHost(
        base = p, readerOpen = child != null, onBarHidden = {}, onClosed = { child = null },
        home = {
            Column(Modifier.fillMaxSize().background(Color(p.bg)).statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundTop(p, "Back") { if (searching) { searching = false; query = "" } else back?.onBackPressed() }
                    // the big title shrinks away as you scroll and this one takes its place in the bar
                    val bar = scrolls.getOrPut(screen) { androidx.compose.foundation.ScrollState(0) }
                    Txt(
                        screenTitle(screen), 20, 600, Color(p.on),
                        Modifier.weight(1f).padding(start = 14.dp).graphicsLayer {
                            val t = collapse(bar, 56.dp.toPx())
                            alpha = ((t - 0.4f) / 0.6f).coerceIn(0f, 1f); translationY = (1f - t) * 10.dp.toPx()
                        },
                    )
                    if (screen == "main") RoundTop(p, "Search", lit = searching) { searching = !searching; if (!searching) query = "" }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    ScreenBody(
                        screen, p, s, scrolls, locationOff, searching, query, { query = it }, message, onChange, onUseLocation, onClose,
                        { child = it }, { found -> if (found != "main") child = found; searching = false; query = "" },
                    )
                    // the list fades into the top bar and into the screen's bottom edge, as on the other pages
                    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(28.dp).background(edgeFadeBrush(Color(p.bg), solidAtBottom = false)))
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(edgeFadeBrush(Color(p.bg), solidAtBottom = true)).navigationBarsPadding().height(40.dp))
                }
            }
        },
        reader = { child?.let { Level(it, p, s, scrolls, locationOff, message, onChange, onUseLocation, onClose) } },
    )
}

private fun screenTitle(name: String) = when (name) {
    "namaz" -> "Namaz"; "quran" -> "Quran"; "hadith" -> "Hadith"; "dua" -> "Dua"; "about" -> "About"; "adjust" -> "Adjust times"; "notifications" -> "Prayer alerts"; "silence" -> "Vibrate at prayer time"; "check" -> "Check that it works"; "sources" -> "Sources and licences"
    "reminders" -> "Reminders and cards"; "app" -> "App settings"; "zakat" -> "Zakat"; "dev" -> "Developer"; "backup" -> "Backup and reset"; else -> "Settings"
}

/** How far the big title has collapsed into the top bar: 0 at the top, 1 once scrolled 56 dp. */
private fun collapse(scroll: androidx.compose.foundation.ScrollState, px: Float) = (scroll.value / px).coerceIn(0f, 1f)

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
        Txt(
            screenTitle(shown), 34, 600, on,
            Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 18.dp).graphicsLayer {
                val t = collapse(scroll, 56.dp.toPx())
                alpha = 1f - t; scaleX = 1f - 0.18f * t; scaleY = scaleX
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                translationY = -t * 10.dp.toPx()
            },
            wide = true,
        )
        if (shown == "main") {
            AnimatedVisibility(searching, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) { SearchField(p, query, onQuery) }
            if (searching) SearchResults(p, query, openFound)
            else MainSettings(p, s, locationOff, onUseLocation, onChange, go)
        } else when (shown) {
            "namaz" -> NamazSettings(p, s, message, locationOff, onChange, onUseLocation, go)
            "reminders" -> ReminderList(p)
            "adjust" -> AdjustSettings(p, s, onChange)
            "notifications" -> NotificationSettings(p, go)
            "silence" -> SilenceSettings(p)
            "check" -> CheckPage(p)
            "quran" -> QuranSettings(p)
            "hadith" -> HadithSettings(p)
            "dua" -> DuaSettings(p)
            "app" -> AppPage(p, s, onChange, go)
            "about" -> AboutSettings(p, go)
            "sources" -> SourcesSettings(p)
            "zakat" -> ZakatPage(p)
            "dev" -> DevSettings(p, onClose)
            "backup" -> BackupSettings(p, onChange)
        }
        Box(Modifier.height(32.dp))
    }
}

// ---------- the top bar and search ----------

@Composable
private fun RoundTop(p: Pal, label: String, lit: Boolean = false, onClick: () -> Unit) {
    val on = Color(p.on)
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(if (lit) p.heroColor() else on.copy(alpha = 0.1f)).semantics { contentDescription = label }.pressClick(0.9f, tick = true, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val fg = if (lit) p.heroOn() else on
        if (label == "Back") Canvas(Modifier.size(18.dp)) { drawChevronLeft(fg) } else Canvas(Modifier.size(22.dp)) { drawMIcon(MIcon.SEARCH, fg) }
    }
}

@Composable
private fun SearchField(p: Pal, query: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(50)).border(1.5.dp, Color(p.pri), RoundedCornerShape(50)).padding(horizontal = 24.dp, vertical = 16.dp)) {
        if (query.isEmpty()) Txt("Search settings", 16, 400, Color(p.mut))
        BasicTextField(
            value = query, onValueChange = onChange, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(focus),
            textStyle = TextStyle(color = Color(p.on), fontSize = 16.sp, fontFamily = Sans), cursorBrush = SolidColor(Color(p.pri)),
        )
    }
}

private class Hit(val title: String, val path: String, val screen: String, val icon: MIcon)

private val HITS = listOf(
    Hit("Namaz", "Settings", "namaz", MIcon.MOSQUE), Hit("City", "Namaz", "namaz", MIcon.EXPLORE), Hit("Use my location", "Namaz · City", "namaz", MIcon.EXPLORE),
    Hit("Calculation method", "Namaz", "namaz", MIcon.TUNE), Hit("Asr", "Namaz", "namaz", MIcon.WB_TWILIGHT), Hit("Clock, 12 or 24 hour", "Namaz", "namaz", MIcon.TUNE),
    Hit("Adjust times", "Namaz", "adjust", MIcon.TUNE), Hit("Fine-tune times, minutes for each prayer", "Adjust times", "adjust", MIcon.TUNE), Hit("Makruh times", "Adjust times", "adjust", MIcon.SHIELD),
    Hit("Far north and south, high latitudes", "Adjust times", "adjust", MIcon.EXPLORE), Hit("Hijri date", "Adjust times", "adjust", MIcon.BEDTIME),
    Hit("Zakat calculator", "App settings", "zakat", MIcon.PAYMENTS), Hit("Backup and restore", "App settings", "backup", MIcon.SHIELD), Hit("Reset settings", "Backup and reset", "backup", MIcon.CLOSE), Hit("Clear bookmarks, recent pages, saved hadith and duas", "Backup and reset", "backup", MIcon.CLOSE),
    Hit("Prayer alerts", "Settings", "notifications", MIcon.MOSQUE), Hit("Prayer reminders, notification at prayer time", "Prayer alerts", "notifications", MIcon.MOSQUE), Hit("Azaan, vibrate or silent", "Prayer alerts", "notifications", MIcon.MOSQUE), Hit("Silence the phone, vibrate at prayer time", "Prayer alerts", "silence", MIcon.BEDTIME), Hit("Sunrise reminder", "Prayer alerts", "notifications", MIcon.WB_TWILIGHT),
    Hit("Test notification", "Prayer alerts", "check", MIcon.MOSQUE), Hit("Next notification", "Prayer alerts", "check", MIcon.MOSQUE), Hit("Battery, allow background activity", "Prayer alerts", "check", MIcon.SHIELD),
    Hit("Reminders and cards", "Settings", "reminders", MIcon.GRID_VIEW), Hit("Verse of the day", "Reminders and cards", "reminders", MIcon.MENU_BOOK), Hit("Hadith of the day", "Reminders and cards", "reminders", MIcon.ARTICLE),
    Hit("Fasting reminders", "Reminders and cards", "reminders", MIcon.GRID_VIEW), Hit("Friday card", "Reminders and cards", "reminders", MIcon.GRID_VIEW), Hit("Tahajjud, Duha, adhkar, witr, Eid reminders", "Reminders and cards", "reminders", MIcon.GRID_VIEW),
    Hit("Quran", "Settings", "quran", MIcon.MENU_BOOK), Hit("Page by page or verse by verse", "Quran", "quran", MIcon.MENU_BOOK), Hit("Colour the marks", "Quran", "quran", MIcon.MENU_BOOK), Hit("Ruled lines", "Quran", "quran", MIcon.MENU_BOOK),
    Hit("Keep the screen on", "App settings", "app", MIcon.TUNE), Hit("Text size", "Quran, Hadith, Dua", "quran", MIcon.TUNE), Hit("Language, translation", "Quran", "quran", MIcon.MENU_BOOK),
    Hit("Tafseer, show the ayah above", "Quran", "quran", MIcon.MENU_BOOK), Hit("Night surahs tile", "Quran", "quran", MIcon.BEDTIME), Hit("Ayat al-Kursi tile", "Quran", "quran", MIcon.MENU_BOOK),
    Hit("Hadith", "Settings", "hadith", MIcon.ARTICLE), Hit("Hadith language", "Hadith", "hadith", MIcon.ARTICLE), Hit("Show the grade", "Hadith", "hadith", MIcon.ARTICLE),
    Hit("Dua", "Settings", "dua", MIcon.VOLUNTEER_ACTIVISM), Hit("Transliteration", "Dua", "dua", MIcon.VOLUNTEER_ACTIVISM), Hit("Hide the narration", "Dua", "dua", MIcon.VOLUNTEER_ACTIVISM),
    Hit("Colours and sky", "App settings", "app", MIcon.WB_TWILIGHT), Hit("Follow the sky", "App settings", "app", MIcon.WB_TWILIGHT), Hit("Sky animation", "App settings", "app", MIcon.WB_TWILIGHT),
    Hit("Haptics", "App settings", "app", MIcon.TUNE), Hit("About", "Settings", "about", MIcon.FAVORITE), Hit("Source code", "About", "about", MIcon.ARTICLE), Hit("Sources and licences", "About", "sources", MIcon.SHIELD), Hit("Developer, test tools", "About", "dev", MIcon.SHUFFLE),
)

@Composable
private fun SearchResults(p: Pal, query: String, open: (String) -> Unit) {
    val q = query.trim()
    if (q.isEmpty()) return
    val matches = HITS.filter { it.title.contains(q, ignoreCase = true) && (DevTools.open || !it.title.startsWith("Developer")) }
    Txt(if (matches.size == 1) "1 result" else "${matches.size} results", 14, 600, Color(p.mut), Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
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
        modifier = Modifier.padding(horizontal = 16.dp).drawBehind {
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
            shown.forEachIndexed { i, row ->
                // the press highlight takes the card's own corners
                row.placeRelativeWithLayer(0, y) {
                    val big = 24.dp.toPx(); val small = 6.dp.toPx()
                    val top = if (i == 0) big else small; val bottom = if (i == shown.lastIndex) big else small
                    shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
                    clip = true
                }
                bounds += y to row.height; y += row.height + gap
            }
            if (bounds != rows) rows = bounds
        }
    }
}

@Composable
private fun Section(title: String, p: Pal) = CapLabel(title, Color(p.pri), Modifier.padding(start = 24.dp, top = 22.dp, bottom = 8.dp))

/** The icon on a cookie shape, tinted by the section: tone 0 the accent, 1 neutral, 2 the reminder tint. */
@Composable
private fun Tile(p: Pal, icon: MIcon, index: Int, tone: Int, prayer: String? = null) {
    val shapes = listOf(MaterialShapes.Cookie4Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie9Sided, MaterialShapes.SoftBurst)
    val (container, content) = when (tone) {
        0 -> Color(p.cont) to Color(p.onCont)
        2 -> Color(p.rem) to Color(p.onRem)
        else -> Color(p.on).copy(alpha = 0.13f) to Color(p.on)
    }
    Box(Modifier.padding(end = 14.dp).size(44.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(44.dp).clip(shapes[index % shapes.size].toShape()).background(container))
        // a prayer's own icon, the same as on the Namaz page
        if (prayer == null) Canvas(Modifier.size(22.dp)) { drawMIcon(icon, content) }
        else if (prayer == "Sunrise") SunriseIcon(content, 22.dp) else PrayerIcon(Prayer.valueOf(prayer), content, 22.dp)
    }
}

@Composable
private fun SRow(p: Pal, icon: MIcon?, index: Int, tone: Int, title: AnnotatedString, desc: String?, onClick: (() -> Unit)?, prayer: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).let { if (onClick != null) it.pressClick(1f, tick = true, onClick = onClick) else it }.padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Tile(p, icon, index, tone, prayer)
        Column(Modifier.weight(1f)) {
            Txt(title, 16, 600, Color(p.on))
            if (desc != null) Txt(desc, 14, 400, Color(p.mut), Modifier.padding(top = 1.dp))
        }
        if (trailing != null) Box(Modifier.padding(start = 12.dp)) { trailing() }
    }
}

@Composable
private fun SRow(p: Pal, icon: MIcon?, index: Int, tone: Int, title: String, desc: String?, onClick: (() -> Unit)?, prayer: String? = null, trailing: (@Composable () -> Unit)? = null) =
    SRow(p, icon, index, tone, AnnotatedString(title), desc, onClick, prayer, trailing)

@Composable
private fun Chevron(p: Pal) = Canvas(Modifier.size(16.dp)) { drawChevronRight(Color(p.mut)) }

@Composable
private fun Pill(p: Pal, text: String) {
    Txt(text, 14, 600, p.heroOn(), Modifier.clip(CircleShape).background(p.heroColor()).padding(horizontal = 18.dp, vertical = 10.dp))
}

@Composable
private fun SToggle(p: Pal, icon: MIcon, index: Int, tone: Int, title: String, desc: String?, checked: Boolean, prayer: String? = null, onChange: (Boolean) -> Unit) =
    SRow(p, icon, index, tone, title, desc, { onChange(!checked) }, prayer) { AppSwitch(p, checked) }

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
private fun SStepper(p: Pal, icon: MIcon, index: Int, tone: Int, title: String, desc: String?, value: String, onMinus: () -> Unit, onPlus: () -> Unit, prayer: String? = null) {
    SRow(p, icon, index, tone, title, desc, null, prayer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("−", 20, 700, Color(p.on), Modifier.size(44.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.1f)).semantics { contentDescription = "Less" }.pressClick(0.9f, tick = true, onClick = onMinus).padding(top = 8.dp), TextAlign.Center)
            Txt(value, 16, 700, Color(p.on), Modifier.padding(horizontal = 10.dp), TextAlign.Center)
            Txt("+", 20, 700, Color(p.on), Modifier.size(44.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.1f)).semantics { contentDescription = "More" }.pressClick(0.9f, tick = true, onClick = onPlus).padding(top = 8.dp), TextAlign.Center)
        }
    }
}

private fun pref(file: String, key: String, def: Boolean) = Prefs.bool(file, key, def)

private fun methodShort(m: Method) = when (m) {
    Method.Karachi -> "Karachi"; Method.MuslimWorldLeague -> "Muslim World League"; Method.Isna -> "ISNA"; Method.Egyptian -> "Egyptian"; Method.UmmAlQura -> "Umm al-Qura"
}

private val SIZES = listOf("Small", "Medium", "Large")
private val LANGS3 = listOf("Urdu", "English", "Both")

/** Every switch under Cards on Namaz. */
private val CARD_KEYS = listOf("cardVerse", "cardHadith", "cardFast", "cardFriday", "cardLastThird", "cardDuha", "cardAdhkar", "cardWitr", "cardHijjah", "cardQadr", "cardEid", "cardZakat")

// ---------- the main page ----------

@Composable
private fun MainSettings(p: Pal, s: Settings, locationOff: Boolean, onUseLocation: () -> Unit, onChange: (Settings) -> Unit, go: (String) -> Unit) {
    val context = LocalContext.current
    if (locationOff) {
        JoinedGroup(p) { SRow(p, MIcon.EXPLORE, 2, 1, "Location is off", "Prayer times use ${s.placeName}", onUseLocation) { Pill(p, "Turn on") } }
    }
    Section("Prayer times", p)
    JoinedGroup(p) {
        SRow(p, MIcon.MOSQUE, 0, 0, "Namaz", "${s.placeName} · ${methodShort(s.method)} · ${if (s.hanafi) "Hanafi" else "standard Asr"}", { go("namaz") }) { Chevron(p) }
    }
    Section("Notifications and reminders", p)
    JoinedGroup(p) {
        SRow(p, MIcon.MOSQUE, 0, 0, "Prayer alerts", reminderSummary(), { go("notifications") }) { Chevron(p) }
        val shown = CARD_KEYS.count { pref("settings", it, true) }
        val notify = DailyAlerts.KEYS.count { pref("settings", "nt_$it", DailyAlerts.defaultOn(it)) }
        SRow(p, MIcon.GRID_VIEW, 1, 0, "Reminders and cards", "$shown of ${CARD_KEYS.size} cards shown · $notify notify", { go("reminders") }) { Chevron(p) }
    }
    Section("Reading", p)
    JoinedGroup(p) {
        val tiles = listOf("tileNight", "tileKursi").count { pref("quran", it, true) }
        SRow(p, MIcon.MENU_BOOK, 4, 2, "Quran", "${if (pref("quran", "verseMode", false)) "Verse by verse" else "Page by page"} \u00B7 ${LANGS3[Prefs.int("quran", "lang", 2).coerceIn(0, 2)]} · ${SIZES[Prefs.int("quran", "mushafSize", 1).coerceIn(0, 2)].lowercase()} text · $tiles tiles", { go("quran") }) { Chevron(p) }
        val hl = listOf("Arabic only", "English only", "Arabic and English")[Prefs.int("hadith", "lang", 2).coerceIn(0, 2)]
        SRow(p, MIcon.ARTICLE, 5, 2, "Hadith", "$hl · ${SIZES[Prefs.int("hadith", "size", 1).coerceIn(0, 2)].lowercase()} · grade ${if (pref("hadith", "grade", true)) "shown" else "hidden"}", { go("hadith") }) { Chevron(p) }
        SRow(p, MIcon.VOLUNTEER_ACTIVISM, 2, 2, "Dua", "Transliteration ${if (pref("dua", "translit", true)) "on" else "off"} · narration ${if (pref("dua", "short", false)) "hidden" else "shown"}", { go("dua") }) { Chevron(p) }
    }
    Section("App", p)
    JoinedGroup(p) {
        SRow(p, MIcon.TUNE, 0, 1, "App settings", "Theme, haptics, screen, zakat, backup", { go("app") }) { Chevron(p) }
        SRow(p, MIcon.FAVORITE, 3, 1, "About", "Version, sources and licences", { go("about") }) { Chevron(p) }
    }
    val version = remember { try { context.packageManager.getPackageInfo(context.packageName, 0).versionName } catch (e: Exception) { null } }
    if (version != null) Txt("Muslim You $version", 14, 400, Color(p.mut), Modifier.fillMaxWidth().padding(top = 26.dp), TextAlign.Center)
}

/** How the app looks and behaves, the zakat calculator and the backup. */
@Composable
private fun AppPage(p: Pal, s: Settings, onChange: (Settings) -> Unit, go: (String) -> Unit) {
    Section("Theme", p)
    ColourSettings(p, s, onChange)
    Section("Behaviour", p)
    JoinedGroup(p) {
        val hap = pref("settings", "haptics", true)
        SRow(p, MIcon.TUNE, 1, 1, "Haptics", "The tick on long press and in the readers", { Prefs.setBool("settings", "haptics", !hap) }) { AppSwitch(p, hap) }
        val keepOn = pref("quran", "keepon", false) || pref("hadith", "keepon", false) || pref("dua", "keepon", false)
        SRow(p, MIcon.TUNE, 2, 1, "Keep the screen on while reading", "The Quran, hadith and dua", { for (f in listOf("quran", "hadith", "dua")) Prefs.setBool(f, "keepon", !keepOn) }) { AppSwitch(p, keepOn) }
    }
    Section("Tools and data", p)
    JoinedGroup(p) {
        SRow(p, MIcon.PAYMENTS, 0, 1, "Zakat calculator", "Work out what is due", { go("zakat") }) { Chevron(p) }
        SRow(p, MIcon.SHIELD, 4, 1, "Backup and reset", "Save or restore everything, or start again", { go("backup") }) { Chevron(p) }
    }
}

/** Save everything to a file you pick, restore from one, or put every choice back to how the app started. */
@Composable
private fun BackupSettings(p: Pal, onChange: (Settings) -> Unit) {
    val context = LocalContext.current
    var reset by remember { mutableStateOf(false) }
    var clear by remember { mutableStateOf("") }
    val qp = remember { context.getSharedPreferences("quran", Context.MODE_PRIVATE) }
    val hp = remember { context.getSharedPreferences("hadith", Context.MODE_PRIVATE) }
    val dp = remember { context.getSharedPreferences("dua", Context.MODE_PRIVATE) }
    fun count(sp: android.content.SharedPreferences, vararg keys: String) = keys.sumOf { sp.getStringSet(it, emptySet())?.size ?: 0 }
    var restoring by remember { mutableStateOf<String?>(null) }
    fun say(text: String) = android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
    val save = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = try { context.contentResolver.openOutputStream(uri)?.use { it.write(Backup.export(context).toByteArray()) } != null } catch (e: Exception) { false }
            say(if (ok) "Backup saved" else "Could not save the backup")
        }
    }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try { context.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } } catch (e: Exception) { null }
            if (text != null && Backup.valid(text)) restoring = text else say("This is not a Muslim You backup")
        }
    }
    Txt("A backup is one file kept where you choose. It holds your settings, bookmarks, saved duas and where you stopped reading.", 14, 400, Color(p.mut), Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp))
    Section("Backup", p)
    JoinedGroup(p) {
        SRow(p, MIcon.SHARE, 0, 1, "Save a backup", "Writes one file to a place you pick", { save.launch("MuslimYou-backup-${java.time.LocalDate.now()}.json") })
        SRow(p, MIcon.CONTENT_COPY, 1, 1, "Restore a backup", "Replaces what is in the app now", { pick.launch(arrayOf("*/*")) })
    }
    Section("Clear saved items", p)
    JoinedGroup(p) {
        SRow(p, MIcon.CLOSE, 0, 1, "Clear recent Quran pages", "Removes the Recent row", { clear = "qrecent" })
        SRow(p, MIcon.BOOKMARK, 1, 1, "Clear Quran bookmarks", "${count(qp, "bm", "vbm")} saved", { clear = "qbm" })
        SRow(p, MIcon.CLOSE, 2, 1, "Clear hadith continue reading", "Removes the Continue card", { clear = "hlast" })
        SRow(p, MIcon.BOOKMARK, 3, 1, "Clear saved hadith", "${count(hp, "bm")} saved", { clear = "hbm" })
        SRow(p, MIcon.BOOKMARK, 4, 1, "Clear saved duas", "${count(dp, "bm")} saved", { clear = "dbm" })
    }
    Section("Reset", p)
    JoinedGroup(p) { SRow(p, MIcon.CLOSE, 4, 1, "Reset settings", "Back to how the app started", { reset = true }) }
    if (reset) ConfirmDialog(
        p, MIcon.CLOSE, "Reset all settings?", "Namaz, Quran, Hadith, Dua, colours, reminders and notifications go back to how they were at the start. Saved items and where you stopped reading are kept.",
        "Reset", { resetSettings(onChange) }, { reset = false },
    )
    when (clear) {
        "qrecent" -> ConfirmDialog(p, MIcon.CLOSE, "Clear recent pages?", "The Recent row on the Quran page will be removed.", "Clear", { qp.edit().remove("recent").apply() }, { clear = "" })
        "qbm" -> ConfirmDialog(p, MIcon.BOOKMARK, "Clear bookmarks?", "${count(qp, "bm", "vbm")} saved pages and ayahs will be removed from this phone. This cannot be undone.", "Clear", { qp.edit().remove("bm").remove("vbm").apply() }, { clear = "" })
        "hlast" -> ConfirmDialog(p, MIcon.CLOSE, "Clear continue reading?", "The Continue card on the Hadith page will be removed.", "Clear", { hp.edit().remove("last").apply() }, { clear = "" })
        "hbm" -> ConfirmDialog(p, MIcon.BOOKMARK, "Clear saved hadith?", "${count(hp, "bm")} saved hadith will be removed from this phone. This cannot be undone.", "Clear", { hp.edit().remove("bm").apply() }, { clear = "" })
        "dbm" -> ConfirmDialog(p, MIcon.BOOKMARK, "Clear saved duas?", "${count(dp, "bm")} saved duas will be removed from this phone. This cannot be undone.", "Clear", { dp.edit().remove("bm").apply() }, { clear = "" })
    }
    restoring?.let { text ->
        ConfirmDialog(
            p, MIcon.CLOSE, "Restore this backup?", "Everything in the app is replaced with what is in the file, and the app restarts.",
            "Restore", {
                try {
                    Backup.restore(context, text); Prefs.reload(context)
                    var c = context
                    while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
                    (c as? android.app.Activity)?.recreate()
                } catch (e: Exception) { say("Could not restore the backup") }
            }, { restoring = null },
        )
    }
}

/** Every choice in Settings back to its starting value; saved items (bookmarks, where you stopped) are not touched. */
private fun resetSettings(onChange: (Settings) -> Unit) {
    for (k in listOf("h12", "haptics", "sky", *CARD_KEYS.toTypedArray(), *DailyAlerts.KEYS.map { "nt_$it" }.toTypedArray(), "remind", "remindMode", "remindLead", *Silencer.KEYS.toTypedArray()) + ALERT_TIMES.map { "rm_$it" } + ALERT_TIMES.map { "rmm_$it" }) Prefs.remove("settings", k)
    for (k in listOf("verseMode", "mushafSize", "lang", "marks", "lines", "keepon", "vurdu", "venglish", "tafsirAyah", "tileNight", "tileKursi")) Prefs.remove("quran", k)
    for (k in listOf("lang", "size", "grade", "keepon")) Prefs.remove("hadith", k)
    for (k in listOf("translit", "short", "keepon", "size")) Prefs.remove("dua", k)
    onChange(Settings())   // last: it saves and puts the reminder alarm back as it now is (off)
}

// ---------- a page each ----------

@Composable
private fun NamazSettings(p: Pal, s: Settings, message: String?, locationOff: Boolean, onChange: (Settings) -> Unit, onUseLocation: () -> Unit, go: (String) -> Unit) {
    var dialog by remember { mutableStateOf("") }
    Section("Times", p)
    JoinedGroup(p) {
        SRow(p, MIcon.EXPLORE, 0, 0, "City", s.placeName, { dialog = "city" }) { Chevron(p) }
        SRow(p, MIcon.TUNE, 1, 0, "Calculation method", s.method.label, { dialog = "method" }) { Chevron(p) }
        SRow(p, MIcon.WB_TWILIGHT, 3, 0, "Asr", if (s.hanafi) "Hanafi" else "Shafi'i, Maliki, Hanbali", { dialog = "asr" }) { Chevron(p) }
        SRow(p, MIcon.TUNE, 5, 0, "Adjust times", if (adjustSummary(s) == "No changes") "Minutes for each prayer, makruh times, far north and south, Hijri date" else adjustSummary(s), { go("adjust") }) { Chevron(p) }
    }
    Section("Display", p)
    JoinedGroup(p) {
        SChoice(p, MIcon.TUNE, 1, 1, "Clock", "How times are written", listOf("24 hour", "12 hour"), if (pref("settings", "h12", false)) 1 else 0) { Prefs.setBool("settings", "h12", it == 1) }
    }
    when (dialog) {
        "city" -> CityDialog(p, s, message, locationOff, onChange, onUseLocation, { dialog = "" })
        "method" -> ChoiceDialog(
            p, MIcon.TUNE, "Calculation method", "Pakistan usually follows Karachi. The angle is how far the sun is below the horizon at Fajr and Isha.",
            Method.entries.map { it.label to angles(it) }, s.method.ordinal, { onChange(s.copy(method = Method.entries[it])) }, { dialog = "" },
        )
        "asr" -> ChoiceDialog(
            p, MIcon.WB_TWILIGHT, "Asr", "When the afternoon prayer begins.",
            listOf("Hanafi" to "Shadow twice the object's length", "Shafi'i, Maliki, Hanbali" to "Shadow once the object's length"),
            if (s.hanafi) 0 else 1, { onChange(s.copy(hanafi = it == 0)) }, { dialog = "" },
        )
    }
}

private val LEADS = listOf(0, 5, 10, 15)
private fun leadLabel(m: Int) = if (m == 0) "At the time" else "$m min before"

@Composable
private fun reminderSummary(): String {
    if (!pref("settings", "remind", false)) return "Off"
    val azaan = PrayerAlerts.hasAzaan(LocalContext.current)
    val mode = Prefs.int("settings", "remindMode", 2).let { if (PrayerAlerts.isAzaan(it) && !azaan) 2 else it }
    return "On · ${modeName(mode).replaceFirstChar { it.lowercase() }} · ${leadLabel(Prefs.int("settings", "remindLead", 0)).replaceFirstChar { it.lowercase() }}"
}

/** A notification at each prayer time: silent, with a vibration, or with the azaan (once its recording is in the app). Sunrise is off until you turn it on. */

private val ZAKAT_OWNED = listOf("cash" to "Cash and bank", "gold" to "Gold, today's value", "silver" to "Silver, today's value", "business" to "Business stock and investments", "owed" to "Money owed to you")

/**
 * Zakat on savings: 2.5% of what you have less what you owe, once it reaches the threshold (nisab). The figures stay on the phone.
 * Nisab weights (612.36 g silver, 87.48 g gold) and what counts are the commonly taught ones; unchecked by a scholar, see HANDOVER.md.
 */
@Composable
private fun ZakatPage(p: Pal) {
    var edit by remember { mutableStateOf<Pair<String, String>?>(null) }
    var clearing by remember { mutableStateOf(false) }
    fun value(k: String) = Prefs.string("zakat", k).toDoubleOrNull() ?: 0.0
    fun money(v: Double) = java.text.NumberFormat.getIntegerInstance().format(Math.round(v))
    fun shown(k: String) = if (value(k) > 0) money(value(k)) else "Tap to enter"
    val byGold = Prefs.bool("zakat", "byGold", false)
    val grams = if (byGold) 87.48 else 612.36
    val price = if (byGold) "goldGram" else "silverGram"
    val net = (ZAKAT_OWNED.sumOf { value(it.first) } - value("debts")).coerceAtLeast(0.0)
    val nisab = value(price) * grams
    Section("What you have", p)
    JoinedGroup(p) {
        ZAKAT_OWNED.forEachIndexed { i, (k, label) -> SRow(p, MIcon.PAYMENTS, i, 0, label, shown(k), { edit = k to label }) { Chevron(p) } }
    }
    Section("Take away", p)
    JoinedGroup(p) { SRow(p, MIcon.CLOSE, 0, 1, "Debts due now", shown("debts"), { edit = "debts" to "Debts due now" }) { Chevron(p) } }
    Section("Threshold (nisab)", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.TUNE, 0, 1, "Measure by gold", if (byGold) "87.48 g of gold" else "612.36 g of silver", byGold) { Prefs.setBool("zakat", "byGold", it) }
        val label = if (byGold) "Gold price per gram" else "Silver price per gram"
        SRow(p, MIcon.PAYMENTS, 1, 1, label, shown(price), { edit = price to label }) { Chevron(p) }
    }
    Section("Zakat due", p)
    JoinedGroup(p) {
        val due = if (nisab > 0 && net < nisab) "Nothing due" else money(net * 0.025)
        val why = when {
            nisab <= 0 -> "2.5%. Enter the price per gram to check the threshold"
            net < nisab -> "${money(net)} is below the threshold of ${money(nisab)}"
            else -> "2.5% of ${money(net)}; threshold ${money(nisab)}"
        }
        SRow(p, MIcon.VOLUNTEER_ACTIVISM, 0, 2, due, why, null)
    }
    val amounts = ZAKAT_OWNED.map { it.first } + "debts"
    if (amounts.any { value(it) > 0 }) Box(Modifier.padding(top = 10.dp)) {
        JoinedGroup(p) { SRow(p, MIcon.CLOSE, 0, 1, "Clear all amounts", "The price per gram stays", { clearing = true }) }
    }
    if (clearing) ConfirmDialog(p, MIcon.CLOSE, "Clear all amounts?", "What you have and what you owe are emptied.", "Clear", { amounts.forEach { Prefs.remove("zakat", it) } }, { clearing = false })
    Txt("For wealth held for a lunar year. This is a guide, not a ruling: check your own case with a scholar.", 14, 400, Color(p.mut), Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp))
    edit?.let { (key, title) ->
        SheetDialog(p, MIcon.PAYMENTS, title, "Numbers only. Kept on this phone.", { edit = null }) {
            val focus = remember { androidx.compose.ui.focus.FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            Box(Modifier.padding(top = 8.dp, bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(p.on).copy(alpha = 0.08f)).padding(horizontal = 24.dp, vertical = 14.dp)) {
                BasicTextField(
                    value = Prefs.string("zakat", key),
                    onValueChange = { v -> Prefs.setString("zakat", key, v.filter { it.isDigit() || it == '.' }.take(14)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    textStyle = TextStyle(color = Color(p.on), fontSize = 20.sp, fontFamily = Sans), cursorBrush = SolidColor(Color(p.pri)),
                )
            }
        }
    }
}


/** Puts the phone on vibrate at each prayer time and back again afterwards. Needs the phone's Do Not Disturb access. */
@Composable
private fun SilenceSettings(p: Pal) {
    val context = LocalContext.current
    var dialog by remember { mutableStateOf("") }
    var back by remember { mutableStateOf(0) }
    val grant = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { back++; Silencer.reschedule(context) }
    val allowed = back >= 0 && Silencer.allowed(context)
    val on = pref("settings", "quiet", false)
    fun after(m: Int) = if (m == 0) "At the prayer time" else "$m min after the prayer time"
    Section("Silence the phone", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.BEDTIME, 0, 2, "Vibrate at prayer time", if (on && !allowed) "Allow Do Not Disturb access, then it works" else "Puts the ringer back afterwards", on) { want ->
            Prefs.setBool("settings", "quiet", want); Silencer.reschedule(context)
            if (want && !Silencer.allowed(context)) grant.launch(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        if (on) {
            if (!allowed) SRow(p, MIcon.SHIELD, 1, 1, "Allow Do Not Disturb access", "Opens the phone's settings", { grant.launch(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }) { Chevron(p) }
            SRow(p, MIcon.BEDTIME, 2, 2, "Starts", after(Prefs.int("settings", "quietAfter", 0)), { dialog = "quietAfter" }) { Chevron(p) }
            SRow(p, MIcon.BEDTIME, 3, 2, "Lasts", "${Prefs.int("settings", "quietFor", 20)} min", { dialog = "quietFor" }) { Chevron(p) }
            SRow(p, MIcon.MOSQUE, 4, 2, "Jumu'ah starts", after(Prefs.int("settings", "quietJumAfter", 0)), { dialog = "quietJumAfter" }) { Chevron(p) }
            SRow(p, MIcon.MOSQUE, 5, 2, "Jumu'ah lasts", "${Prefs.int("settings", "quietJumFor", 45)} min", { dialog = "quietJumFor" }) { Chevron(p) }
        }
    }
    val pick = when (dialog) {
        "quietAfter" -> Triple("Starts", listOf(0, 5, 10, 15, 20, 30), 0)
        "quietFor" -> Triple("Lasts", listOf(10, 15, 20, 30, 45), 20)
        "quietJumAfter" -> Triple("Jumu'ah starts", listOf(0, 15, 30, 45, 60, 75, 90), 0)
        "quietJumFor" -> Triple("Jumu'ah lasts", listOf(30, 45, 60, 90), 45)
        else -> null
    }
    if (pick != null) {
        val (title, values, def) = pick
        val key = dialog
        ChoiceDialog(
            p, MIcon.BEDTIME, title, null,
            values.map { (if (key.endsWith("After")) after(it) else "$it min") to null },
            values.indexOf(Prefs.int("settings", key, def)).coerceAtLeast(0),
            { Prefs.setInt("settings", key, values[it]); Silencer.reschedule(context) }, { dialog = "" },
        )
    }
}

private val HIGH_LAT = listOf<Pair<String, String?>>(
    "Off" to "The times are used as worked out",
    "Middle of the night" to "Fajr and Isha no more than half the night from sunrise and sunset",
    "One seventh of the night" to "Fajr and Isha no more than a seventh of the night away",
    "By the angle" to "A share of the night in proportion to the method's angle",
)

private fun adjustSummary(s: Settings): String {
    val all = listOf("Fajr" to s.fajrAdj, "Dhuhr" to s.dhuhrAdj, "Asr" to s.asrAdj, "Maghrib" to s.maghribAdj, "Isha" to s.ishaAdj).filter { it.second != 0 }
    return if (all.isEmpty()) "No changes" else all.joinToString(" · ") { "${it.first} ${if (it.second > 0) "+" else ""}${it.second}" }
}

/** Everything that moves a time or a date: minutes for each prayer, the makruh windows, far north and south, and the Hijri date. */
@Composable
private fun AdjustSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit) {
    var dialog by remember { mutableStateOf("") }
    Section("Each prayer", p)
    Txt("Move a time by whole minutes to match your mosque. Sunrise is not moved.", 14, 400, Color(p.mut), Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp))
    fun v(m: Int) = (if (m > 0) "+" else "") + "$m min"
    fun step(m: Int, d: Int) = (m + d).coerceIn(-30, 30)
    JoinedGroup(p) {
        SStepper(p, MIcon.WB_TWILIGHT, 0, 0, "Fajr", null, v(s.fajrAdj), { onChange(s.copy(fajrAdj = step(s.fajrAdj, -1))) }, { onChange(s.copy(fajrAdj = step(s.fajrAdj, 1))) }, prayer = "Fajr")
        SStepper(p, MIcon.WB_TWILIGHT, 1, 0, "Dhuhr", null, v(s.dhuhrAdj), { onChange(s.copy(dhuhrAdj = step(s.dhuhrAdj, -1))) }, { onChange(s.copy(dhuhrAdj = step(s.dhuhrAdj, 1))) }, prayer = "Dhuhr")
        SStepper(p, MIcon.WB_TWILIGHT, 2, 0, "Asr", null, v(s.asrAdj), { onChange(s.copy(asrAdj = step(s.asrAdj, -1))) }, { onChange(s.copy(asrAdj = step(s.asrAdj, 1))) }, prayer = "Asr")
        SStepper(p, MIcon.BEDTIME, 3, 0, "Maghrib", null, v(s.maghribAdj), { onChange(s.copy(maghribAdj = step(s.maghribAdj, -1))) }, { onChange(s.copy(maghribAdj = step(s.maghribAdj, 1))) }, prayer = "Maghrib")
        SStepper(p, MIcon.BEDTIME, 4, 0, "Isha", null, v(s.ishaAdj), { onChange(s.copy(ishaAdj = step(s.ishaAdj, -1))) }, { onChange(s.copy(ishaAdj = step(s.ishaAdj, 1))) }, prayer = "Isha")
    }
    Section("Times when prayer is disliked (makruh)", p)
    Txt("Starting points to check with your imam; they are not a ruling.", 14, 400, Color(p.mut), Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp))
    JoinedGroup(p) {
        SStepper(p, MIcon.WB_TWILIGHT, 0, 0, "After sunrise", null, "${s.afterSunrise} min", { onChange(s.copy(afterSunrise = (s.afterSunrise - 5).coerceAtLeast(0))) }, { onChange(s.copy(afterSunrise = (s.afterSunrise + 5).coerceAtMost(60))) })
        SStepper(p, MIcon.SHIELD, 1, 0, "Before Dhuhr", null, "${s.beforeDhuhr} min", { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr - 5).coerceAtLeast(0))) }, { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr + 5).coerceAtMost(60))) })
        SStepper(p, MIcon.BEDTIME, 2, 0, "Before sunset", null, "${s.beforeSunset} min", { onChange(s.copy(beforeSunset = (s.beforeSunset - 5).coerceAtLeast(0))) }, { onChange(s.copy(beforeSunset = (s.beforeSunset + 5).coerceAtMost(60))) })
    }
    Section("Places and dates", p)
    JoinedGroup(p) {
        SRow(p, MIcon.EXPLORE, 2, 0, "Far north and south", HIGH_LAT[s.highLat.coerceIn(0, 3)].first, { dialog = "lat" }) { Chevron(p) }
        SStepper(p, MIcon.BEDTIME, 4, 0, "Hijri date", "Move a day to match your moon sighting", (if (s.hijriShift > 0) "+" else "") + s.hijriShift,
            { onChange(s.copy(hijriShift = (s.hijriShift - 1).coerceAtLeast(-2))) }, { onChange(s.copy(hijriShift = (s.hijriShift + 1).coerceAtMost(2))) })
    }
    when (dialog) {
        "lat" -> ChoiceDialog(
            p, MIcon.EXPLORE, "Far north and south",
            "Where the sun does not sink far enough in summer, Fajr and Isha are kept within a share of the night. Other places are not changed.",
            HIGH_LAT, s.highLat.coerceIn(0, 3), { onChange(s.copy(highLat = it)) }, { dialog = "" },
        )
    }
}

private fun angles(m: Method): String {
    fun d(v: Double) = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
    return "Fajr ${d(m.fajr)}°, " + if (m.ishaMinutesAfterMaghrib > 0) "Isha ${m.ishaMinutesAfterMaghrib} min after Maghrib" else "Isha ${d(m.isha)}°"
}

/** One reminder: the card on the Namaz page, and the notification, each with its own switch. [at] says when the notification comes. */
private class ReminderItem(val title: String, val desc: String, val at: String, val icon: MIcon, val card: String, val notify: String?)

private class ReminderGroup(val title: String, val icon: MIcon, val items: List<ReminderItem>)

private val REMINDER_GROUPS = listOf(
    ReminderGroup("Every day", MIcon.MENU_BOOK, listOf(
        ReminderItem("Verse of the day", "Opens verse by verse", "20 minutes after Fajr", MIcon.MENU_BOOK, "cardVerse", "verse"),
        ReminderItem("Hadith of the day", "Opens the hadith", "20 minutes after Dhuhr", MIcon.ARTICLE, "cardHadith", "hadith"),
    )),
    ReminderGroup("Through the week", MIcon.MOSQUE, listOf(
        ReminderItem("Friday", "Al-Kahf, getting ready, salawat, the hour of acceptance", "On Friday morning, after sunrise", MIcon.MOSQUE, "cardFriday", "friday"),
        ReminderItem("Fasting", "Mondays and Thursdays, white days, Arafah, Ashura, Shawwal", "Before dawn, and the evening before", MIcon.BEDTIME, "cardFast", "fast"),
    )),
    ReminderGroup("Night and day", MIcon.BEDTIME, listOf(
        ReminderItem("Last third of the night", "Tahajjud and dua, until Fajr", "When it begins", MIcon.BEDTIME, "cardLastThird", "cardLastThird"),
        ReminderItem("Duha prayer", "From after sunrise until before Dhuhr", "When the time for Duha begins", MIcon.WB_TWILIGHT, "cardDuha", "cardDuha"),
        ReminderItem("Morning and evening adhkar", "Opens the adhkar", "After Fajr, and after Asr", MIcon.MENU_BOOK, "cardAdhkar", "cardAdhkar"),
        ReminderItem("Witr", "After Isha, until Fajr", "An hour after Isha", MIcon.BEDTIME, "cardWitr", "cardWitr"),
    )),
    ReminderGroup("Special days", MIcon.VOLUNTEER_ACTIVISM, listOf(
        ReminderItem("Dhul Hijjah", "The first nine days", "Each morning of the nine days", MIcon.VOLUNTEER_ACTIVISM, "cardHijjah", "cardHijjah"),
        ReminderItem("Laylat al-Qadr", "The odd nights of the last ten of Ramadan", "After Isha on those nights", MIcon.BEDTIME, "cardQadr", "cardQadr"),
        ReminderItem("Eid", "The days of Eid al-Fitr and Eid al-Adha", "On the morning of Eid", MIcon.MOSQUE, "cardEid", "cardEid"),
        ReminderItem("Zakat", "A card to work out what is due", "Card only, during Ramadan", MIcon.PAYMENTS, "cardZakat", null),
    )),
)

/** A round button for one half of a reminder (the card or the bell): filled is on, one tap turns it on or off. */
@Composable
private fun RoundToggle(p: Pal, bell: Boolean, on: Boolean, label: String, onChange: (Boolean) -> Unit) {
    val ink = if (on) p.heroOn() else Color(p.mut)
    Box(
        Modifier.size(44.dp).clip(CircleShape)
            .background(if (on) p.heroColor() else Color.Transparent)
            .border(1.5.dp, if (on) p.heroColor() else Color(p.mut).copy(alpha = 0.35f), CircleShape)
            .semantics { contentDescription = label + if (on) ", on" else ", off" }
            .pressClick(0.9f, tick = true) { onChange(!on) },
        contentAlignment = Alignment.Center,
    ) { Canvas(Modifier.size(22.dp)) { drawMIcon(if (bell) MIcon.NOTIFICATIONS else MIcon.GRID_VIEW, ink) } }
}

/** Every reminder in a few cards, like Brief You's Feed settings: round buttons that switch in place, filter chips, and an All row. Tap a name for its times and a test. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ReminderList(p: Pal) {
    val context = LocalContext.current
    var open by remember { mutableStateOf<ReminderItem?>(null) }
    var filter by remember { mutableStateOf(0) }
    var asked by remember { mutableStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked++; DailyAlerts.reschedule(context) }
    val allowed = asked >= 0 && (android.os.Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    fun cardOn(r: ReminderItem) = pref("settings", r.card, true)
    fun notifyOn(r: ReminderItem) = r.notify != null && pref("settings", "nt_${r.notify}", DailyAlerts.defaultOn(r.notify))
    fun setNotify(r: ReminderItem, on: Boolean) {
        Prefs.setBool("settings", "nt_${r.notify}", on)
        DailyAlerts.reschedule(context)
        if (on && !allowed) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val all = REMINDER_GROUPS.flatMap { it.items }
    val cards = all.count { cardOn(it) }
    val notifying = all.count { notifyOn(it) }
    val canNotify = all.filter { it.notify != null }
    Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("All ${all.size}", "Notifying $notifying", "Cards $cards").forEachIndexed { i, label ->
            val sel = filter == i
            Txt(
                label, 14, 600, if (sel) p.heroOn() else Color(p.on),
                Modifier.clip(RoundedCornerShape(12.dp)).background(if (sel) p.heroColor() else Color.Transparent)
                    .border(1.5.dp, if (sel) p.heroColor() else Color(p.mut).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .pressClick(0.95f, tick = true) { filter = i }.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
    // all at once
    Row(
        Modifier.padding(horizontal = 16.dp).padding(bottom = 3.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 6.dp, bottomEnd = 6.dp)).background(Color(p.card)).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(end = 12.dp).size(44.dp).clip(CircleShape).background(Color(p.rem)), contentAlignment = Alignment.Center) { Canvas(Modifier.size(22.dp)) { drawMIcon(MIcon.GRID_VIEW, Color(p.onRem)) } }
        Column(Modifier.weight(1f)) {
            Txt("All reminders", 16, 600, Color(p.on))
            Txt("Set every reminder at once", 14, 400, Color(p.mut))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundToggle(p, false, cards == all.size, "All cards") { on -> all.forEach { Prefs.setBool("settings", it.card, on) } }
            RoundToggle(p, true, notifying == canNotify.size, "All notifications") { on ->
                canNotify.forEach { Prefs.setBool("settings", "nt_${it.notify}", on) }
                DailyAlerts.reschedule(context)
                if (on && !allowed) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    val groups = REMINDER_GROUPS.map { g -> g to g.items.filter { filter == 0 || (filter == 1 && notifyOn(it)) || (filter == 2 && cardOn(it)) } }.filter { it.second.isNotEmpty() }
    groups.forEachIndexed { gi, (g, items) ->
        val n = items.size
        val notify = items.count { notifyOn(it) }
        val last = gi == groups.lastIndex
        val outer = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = if (last) 28.dp else 6.dp, bottomEnd = if (last) 28.dp else 6.dp)
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 3.dp).fillMaxWidth().clip(outer).background(Color(p.card)).padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)) {
            Row(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(18.dp)) { drawMIcon(g.icon, Color(p.pri)) }
                CapLabel(g.title, Color(p.pri), Modifier.padding(start = 8.dp).weight(1f))
                Txt("$notify of ${items.count { it.notify != null }} notify", 14, 600, Color(p.mut))
            }
            items.forEachIndexed { i, r ->
                val shape = RoundedCornerShape(topStart = if (i == 0) 16.dp else 6.dp, topEnd = if (i == 0) 16.dp else 6.dp, bottomStart = if (i == n - 1) 16.dp else 6.dp, bottomEnd = if (i == n - 1) 16.dp else 6.dp)
                Row(
                    Modifier.padding(top = if (i == 0) 0.dp else 3.dp).fillMaxWidth().clip(shape).background(Color(p.bg)).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = { open = r }, onLongClick = { open = r }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.padding(end = 12.dp).size(44.dp).clip(CircleShape).background(Color(p.rem)), contentAlignment = Alignment.Center) { Canvas(Modifier.size(22.dp)) { drawMIcon(r.icon, Color(p.onRem)) } }
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Txt(r.title, 16, 600, Color(p.on))
                            Txt(r.at, 14, 400, Color(p.mut))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoundToggle(p, false, cardOn(r), r.title + ", card") { Prefs.setBool("settings", r.card, it) }
                        if (r.notify != null) RoundToggle(p, true, notifyOn(r), r.title + ", notification") { setNotify(r, it) }
                        else Box(Modifier.size(44.dp))
                    }
                }
            }
        }
    }
    open?.let { r ->
        SheetDialog(p, r.icon, r.title, r.desc, { open = null }) {
            SToggle(p, MIcon.GRID_VIEW, 0, 2, "Show the card", "On the Namaz page, when it is the time", cardOn(r)) { Prefs.setBool("settings", r.card, it) }
            if (r.notify != null) {
                SToggle(p, MIcon.MOSQUE, 1, 2, "Send a notification", r.at, notifyOn(r)) { setNotify(r, it) }
                SRow(p, MIcon.SHIELD, 2, 1, "Send a test now", "Shows how the notification looks", { if (allowed) DailyAlerts.test(context, r.notify) else ask.launch(Manifest.permission.POST_NOTIFICATIONS) })
            }
        }
    }
}

private fun modeName(m: Int) = when (m) { 0 -> "Azaan"; PrayerAlerts.ALWAYS -> "Azaan, even on silent"; 1 -> "Vibrate"; else -> "Silent" }

/** Hearing the azaan, what comes next, a test, and the battery limit. */
@Composable
private fun CheckPage(p: Pal) {
    val context = LocalContext.current
    var asked by remember { mutableStateOf(0) }
    var back by remember { mutableStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked++; PrayerAlerts.reschedule(context); DailyAlerts.reschedule(context) }
    val battery = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { back++ }
    val allowed = asked >= 0 && (android.os.Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    val on = pref("settings", "remind", false)
    val azaan = PrayerAlerts.hasAzaan(context)
    val mode = PrayerAlerts.mode(context)
    JoinedGroup(p) {
        if (azaan) {
            fun clock(t: Int) = "${t / 60}:${"%02d".format(t % 60)}"
            val now = AzaanPreview.playing == 0
            SRow(p, MIcon.MOSQUE, 3, 2, "Listen to the azaan", if (now) "Playing  ${clock(AzaanPreview.seconds)} of ${clock(AzaanPreview.length)}" else "Plays here, at the media volume", { AzaanPreview.toggle(context, 0) }) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(p.heroColor()), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(20.dp)) {
                        val w = size.width
                        if (now) drawRoundRect(p.heroOn(), androidx.compose.ui.geometry.Offset(w * 0.2f, w * 0.2f), androidx.compose.ui.geometry.Size(w * 0.6f, w * 0.6f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
                        else drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(w * 0.28f, w * 0.14f); lineTo(w * 0.88f, w * 0.5f); lineTo(w * 0.28f, w * 0.86f); close() }, p.heroOn())
                    }
                }
            }
        }
        val next = if (asked >= 0 && on) PrayerAlerts.next(context) else null
        val fmt = java.time.format.DateTimeFormatter.ofPattern(if (pref("settings", "h12", false)) "EEE h:mm a" else "EEE HH:mm")
        SRow(p, MIcon.BEDTIME, 0, 1, "Next notification", if (next == null) "Nothing is set. Turn a bell on." else "${next.second}, ${next.first.format(fmt)}", null)
        SRow(p, MIcon.MOSQUE, 1, 1, "Send a test", if (PrayerAlerts.isAzaan(mode)) "Azaan in 10 seconds. Lock the phone to check." else "The next prayer, without sound", { if (allowed) PrayerAlerts.test(context) else ask.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Chevron(p) }
        val power = context.getSystemService(android.os.PowerManager::class.java)
        val free = back >= 0 && power.isIgnoringBatteryOptimizations(context.packageName)
        SRow(p, MIcon.SHIELD, 2, 1, "Background activity", if (free) "Allowed" else "If reminders arrive late, remove the battery limit", if (free) null else {
            {
                // Android's own box over this page; its full list only if the box cannot be shown
                try { battery.launch(android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:${context.packageName}"))) }
                catch (e: Exception) { try { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } catch (e: Exception) {} }
            }
        }) { if (!free) Chevron(p) }
    }
    // the preview stops when you leave the page, and its clock follows the sound
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { AzaanPreview.stop() } }
    LaunchedEffect(AzaanPreview.playing) { while (AzaanPreview.playing >= 0) { AzaanPreview.tick(); kotlinx.coroutines.delay(500) } }
}

/**
 * Prayer alerts: how they sound, then each time with a bell to switch it. There is no separate main switch: the first bell turned on
 * starts the reminders and the last one turned off stops them ("remind").
 */
@Composable
private fun NotificationSettings(p: Pal, go: (String) -> Unit) {
    val context = LocalContext.current
    var asked by remember { mutableStateOf(0) }
    var dialog by remember { mutableStateOf("") }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked++; PrayerAlerts.reschedule(context); DailyAlerts.reschedule(context) }
    val allowed = asked >= 0 && (android.os.Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    val on = pref("settings", "remind", false)
    val azaan = PrayerAlerts.hasAzaan(context)
    val modes = if (azaan) listOf(0, PrayerAlerts.ALWAYS, 1, 2) else listOf(1, 2)
    val mode = PrayerAlerts.mode(context)
    fun bell(name: String) = on && Prefs.bool("settings", "rm_$name", name != "Sunrise")
    fun setBell(name: String, want: Boolean) {
        // the first bell from all off: only that one comes on
        if (want && !on) ALERT_TIMES.forEach { Prefs.setBool("settings", "rm_$it", false) }
        Prefs.setBool("settings", "rm_$name", want)
        Prefs.setBool("settings", "remind", want || ALERT_TIMES.any { it != name && bell(it) })
        PrayerAlerts.reschedule(context)
        if (want && !allowed) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    if (!allowed) JoinedGroup(p) { SRow(p, MIcon.SHIELD, 2, 1, "Notifications are off", "Allow them for Muslim You to receive these", { ask.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Pill(p, "Allow") } }
    if (!allowed) Spacer(Modifier.height(12.dp))
    JoinedGroup(p) {
        SRow(p, MIcon.TUNE, 1, 2, "Alert with", modeName(mode), { dialog = "mode" }) { Chevron(p) }
        SRow(p, MIcon.BEDTIME, 2, 2, "Remind me", leadLabel(Prefs.int("settings", "remindLead", 0)), { dialog = "lead" }) { Chevron(p) }
        val quiet = if (!pref("settings", "quiet", false)) "Off" else if (!Silencer.allowed(context)) "Needs Do Not Disturb access"
        else "On · ${Prefs.int("settings", "quietFor", 20)} min, Jumu'ah ${Prefs.int("settings", "quietJumFor", 45)} min"
        SRow(p, MIcon.BEDTIME, 0, 2, "Vibrate at prayer time", quiet, { go("silence") }) { Chevron(p) }
    }
    Section("Prayer times", p)
    JoinedGroup(p) {
        ALERT_TIMES.forEachIndexed { i, name ->
            val own = Prefs.int("settings", "rmm_$name", -1)
            val how = if (own in modes) modeName(own) else "Same as above"
            SRow(p, MIcon.MOSQUE, i, 0, name, if (bell(name)) how else "Off", { dialog = "rmm_$name" }, prayer = name) {
                RoundToggle(p, true, bell(name), "$name notification") { setBell(name, it) }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    JoinedGroup(p) {
        val next = if (asked >= 0 && on) PrayerAlerts.next(context) else null
        val fmt = java.time.format.DateTimeFormatter.ofPattern(if (pref("settings", "h12", false)) "EEE h:mm a" else "EEE HH:mm")
        SRow(p, MIcon.SHIELD, 0, 1, "Check that it works", if (next == null) "Nothing is set. Turn a bell on." else "Next: ${next.second}, ${next.first.format(fmt)}", { go("check") }) { Chevron(p) }
    }
    if (dialog.startsWith("rmm_")) {
        val name = dialog.removePrefix("rmm_")
        // the azaan never sounds at sunrise
        val own = if (name == "Sunrise") modes.filterNot { PrayerAlerts.isAzaan(it) } else modes
        val choices = listOf(-1) + own
        ChoiceDialog(
            p, MIcon.MOSQUE, "$name alert", "How this one tells you.",
            choices.map { m -> (if (m < 0) "Same as above" else modeName(m)) to null },
            choices.indexOf(Prefs.int("settings", "rmm_$name", -1)).coerceAtLeast(0),
            { Prefs.setInt("settings", "rmm_$name", choices[it]); PrayerAlerts.reschedule(context) }, { dialog = "" },
        )
    }
    when (dialog) {
        "mode" -> ChoiceDialog(
            p, MIcon.TUNE, "Alert with", "How a reminder tells you.",
            modes.map { m -> modeName(m) to when (m) { 0 -> "Stays quiet on silent or vibrate"; PrayerAlerts.ALWAYS -> "Plays at the alarm volume"; 1 -> "No sound"; else -> "Notification only" } },
            modes.indexOf(mode).coerceAtLeast(0), { Prefs.setInt("settings", "remindMode", modes[it]); PrayerAlerts.reschedule(context) }, { dialog = "" },
        )
        "lead" -> ChoiceDialog(
            p, MIcon.BEDTIME, "Remind me", "How long before the time.",
            LEADS.map { leadLabel(it) to null }, LEADS.indexOf(Prefs.int("settings", "remindLead", 0)).coerceAtLeast(0),
            { Prefs.setInt("settings", "remindLead", LEADS[it]); PrayerAlerts.reschedule(context) }, { dialog = "" },
        )
    }
}

@Composable
private fun QuranSettings(p: Pal) {
    Section("Reading mode", p)
    JoinedGroup(p) {
        SChoice(p, MIcon.MENU_BOOK, 5, 2, "Open the Quran", "The page as in the mushaf, or one ayah at a time", listOf("Page by page", "Verse by verse"), if (pref("quran", "verseMode", false)) 1 else 0) { Prefs.setBool("quran", "verseMode", it == 1) }
    }
    Section("Page by page", p)
    JoinedGroup(p) {
        SChoice(p, MIcon.TUNE, 0, 2, "Text size", "The Arabic of the page", SIZES, Prefs.int("quran", "mushafSize", 1)) { Prefs.setInt("quran", "mushafSize", it) }
        SChoice(p, MIcon.MENU_BOOK, 1, 2, "Language", "Under each ayah you touch", LANGS3, Prefs.int("quran", "lang", 2)) { Prefs.setInt("quran", "lang", it) }
        SToggle(p, MIcon.BOOKMARK, 3, 2, "Colour the marks", "Ruku, quarter and para marks", pref("quran", "marks", true)) { Prefs.setBool("quran", "marks", it) }
        SToggle(p, MIcon.ARTICLE, 2, 2, "Ruled lines", "A thin line between the rows", pref("quran", "lines", true)) { Prefs.setBool("quran", "lines", it) }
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
    Section("Reading", p)
    JoinedGroup(p) {
        SChoice(p, MIcon.ARTICLE, 5, 2, "Language", "What each hadith shows", listOf("Arabic", "English", "Both"), Prefs.int("hadith", "lang", 2)) { Prefs.setInt("hadith", "lang", it) }
        SChoice(p, MIcon.TUNE, 1, 2, "Text size", null, SIZES, Prefs.int("hadith", "size", 1)) { Prefs.setInt("hadith", "size", it) }
        SToggle(p, MIcon.SHIELD, 3, 2, "Show the grade", "Sahih, Hasan, Da'if beside the number", pref("hadith", "grade", true)) { Prefs.setBool("hadith", "grade", it) }
    }
}

@Composable
private fun DuaSettings(p: Pal) {
    Section("Reading", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.VOLUNTEER_ACTIVISM, 2, 2, "Transliteration", "The dua in Latin letters, under the Arabic", pref("dua", "translit", true)) { Prefs.setBool("dua", "translit", it) }
        SToggle(p, MIcon.ARTICLE, 3, 2, "Hide the narration", "Leave out the line before a dua, such as \"The Prophet would say:\"", pref("dua", "short", false)) { Prefs.setBool("dua", "short", it) }
        SChoice(p, MIcon.TUNE, 4, 2, "Text size", null, SIZES, Prefs.int("dua", "size", 24).let { if (it <= 22) 0 else if (it <= 28) 1 else 2 }) { Prefs.setInt("dua", "size", listOf(22, 24, 32)[it]) }
    }
}

@Composable
private fun ColourSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit) {
    var dialog by remember { mutableStateOf(false) }
    JoinedGroup(p) {
        SChoice(p, MIcon.WB_TWILIGHT, 0, 1, "Colours", "Follow the sky, the phone, or always light or dark", listOf("Sky", "Phone", "Light", "Dark"), s.colours.coerceIn(0, 3)) { onChange(s.copy(colours = it)) }
        SRow(p, MIcon.CLOUD, 1, 1, "Sky animation", listOf("Full", "Battery saver", "Still")[Prefs.int("settings", "sky", 0).coerceIn(0, 2)], { dialog = true }) { Chevron(p) }
    }
    if (dialog) ChoiceDialog(
        p, MIcon.CLOUD, "Sky animation", "The moving landscape on the Namaz page.",
        listOf("Full" to "Smooth, uses the most battery", "Battery saver" to "About 9 frames a second", "Still" to "A new picture each minute"),
        Prefs.int("settings", "sky", 0).coerceIn(0, 2), { Prefs.setInt("settings", "sky", it) }, { dialog = false },
    )
}

/** Every text, font and picture the app uses, who made it, and whether its licence has been confirmed. Not confirmed is said plainly. */
@Composable
private fun SourcesSettings(p: Pal) {
    val open = SOURCES.count { it.state == 1 }
    if (open > 0) Txt(
        "$open of ${SOURCES.size} sources have no confirmed licence yet. Settle them before sharing the app.", 14, 600, Color(p.onCont),
        Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(p.cont)).padding(horizontal = 20.dp, vertical = 16.dp),
    )
    JoinedGroup(p) {
        SOURCES.forEachIndexed { i, src ->
            SRow(p, null, i, 1, src.name, src.what + (if (src.note != null) "\n" + src.note else ""), null) { LicenceChip(p, src.state, src.licence) }
        }
    }
    Txt("Religious texts have not been checked by a scholar.", 14, 400, Color(p.mut), Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp))
}

/** The licence as a small pill: green-ish for confirmed, amber for not confirmed. */
@Composable
private fun LicenceChip(p: Pal, state: Int, text: String) {
    val color = if (state == 1) Tint.partial else Color(p.pri)
    Txt(if (state == 1) "Not confirmed" else text, 12, 600, color, Modifier.clip(CircleShape).background(color.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 5.dp))
}

private val ABOUT_SHAPES by lazy {
    with(MaterialShapes) { listOf(Cookie12Sided, Cookie4Sided, Cookie6Sided, Cookie7Sided, Cookie9Sided, Clover8Leaf) }
}

/** A [androidx.graphics.shapes.Morph] between two shapes, drawn as an outline that fills whatever it is given. */
private class MorphPolygonShape(private val morph: androidx.graphics.shapes.Morph, private val progress: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
        val m = androidx.compose.ui.graphics.Matrix().apply { scale(size.width, size.height) }
        val path = morph.toPath(progress = progress).asComposePath()
        path.transform(m)
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

private fun openUrl(context: Context, url: String) {
    try { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
}

/** About, as Brief You's: the logo on a big cookie that turns when touched, the name and version, then the groups. Developer tools are inside it. */
@Composable
private fun AboutSettings(p: Pal, go: (String) -> Unit) {
    val context = LocalContext.current
    val version = remember { try { context.packageManager.getPackageInfo(context.packageName, 0).versionName } catch (e: Exception) { null } }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val view = androidx.compose.ui.platform.LocalView.current
    val crescent = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(CRESCENT).toPath() }
    // as Brief You's About: a shape drawn at random each time the page opens, which melts into a circle while you hold it and back when you let go
    val morphProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    val morph = remember { androidx.graphics.shapes.Morph(ABOUT_SHAPES.random(), MaterialShapes.Circle) }
    val shape by remember { androidx.compose.runtime.derivedStateOf { MorphPolygonShape(morph, morphProgress.value) } }
    val logoColor = p.cont
    val glyph = p.onCont
    val morphSpec = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.8f, stiffness = 200f)
    val toasts = remember { arrayOfNulls<android.widget.Toast>(1) }
    fun tap() { if (Prefs.bool("settings", "haptics", true)) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP) }
    Column(Modifier.fillMaxWidth().padding(top = 44.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.pointerInput(Unit) {
                detectTapGestures(onPress = {
                    tap()
                    scope.launch { morphProgress.animateTo(1f, morphSpec) }
                    if (tryAwaitRelease() && !DevTools.open) {
                        DevTools.taps++
                        val left = 7 - DevTools.taps
                        if (left == 0) DevTools.open = true
                        if (left <= 3) {
                            val msg = if (left == 0) "Developer tools are on" else "$left more ${if (left == 1) "tap" else "taps"} for developer tools"
                            toasts[0]?.cancel()
                            toasts[0] = android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).also { it.show() }
                        }
                    }
                    scope.launch { morphProgress.animateTo(0f, morphSpec) }
                    tap()
                })
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(150.dp).background(Color(logoColor), shape)
                    .dropShadow(shape, androidx.compose.ui.graphics.shadow.Shadow(radius = 24.dp, spread = 16.dp, alpha = 0.1f, color = Color(logoColor))),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(56.dp)) {
                    val u = size.width / 42f
                    withTransform({ scale(u, u, pivot = androidx.compose.ui.geometry.Offset.Zero); translate(-33f, -33f) }) {
                        drawPath(crescent, Color(glyph))
                        drawPath(STAR, Color(glyph))
                    }
                }
            }
        }
        Txt("Muslim You", 34, 600, Color(p.on), Modifier.padding(top = 16.dp), TextAlign.Center, wide = true)
        if (version != null) Txt(version, 14, 600, Color(p.onCont), Modifier.padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(Color(p.cont)).padding(horizontal = 14.dp, vertical = 6.dp))
    }
    Section("About", p)
    JoinedGroup(p) {
        SRow(p, MIcon.ARTICLE, 0, 1, "Source code", "github.com/Humorist2601/MuslimYou", { openUrl(context, "https://github.com/Humorist2601/MuslimYou") })
        SRow(p, MIcon.SHIELD, 1, 1, "Sources and licences", "Texts, fonts, sky artwork", { go("sources") }) { Chevron(p) }
    }
    if (DevTools.open) {
        Section("Developer", p)
        JoinedGroup(p) {
            SRow(p, MIcon.SHUFFLE, 5, 1, "Developer", "Test tools for the sky, Ramadan, Friday and the cards", { go("dev") }) { Chevron(p) }
        }
    }
}

/** The developer tools stay hidden until the About logo is tapped seven times; they stay on until turned off on their own page. */
private object DevTools {
    var open: Boolean
        get() = Prefs.bool("settings", "devTools", false)
        set(v) = Prefs.setBool("settings", "devTools", v)
    var taps = 0

    /** Hides the developer tools again and puts every test switch back. */
    fun turnOff() {
        open = false
        taps = 0
        FastTest.ramadan = false; FastTest.friday = false; FastTest.fast = false; FastTest.white = false
        FastTest.night = false; FastTest.afterPrayer = false; FastTest.force.clear()
        SkyTest.playing = false; SkyTest.on = false
    }
}

@Composable
private fun DevSettings(p: Pal, onClose: () -> Unit) {
    Txt("Tools for checking the cards and the sky. The test switches go off when the app restarts.", 14, 400, Color(p.mut), Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp))
    JoinedGroup(p) {
        SToggle(p, MIcon.SHUFFLE, 5, 1, "Developer tools", "Turn off to hide them again", true) { if (!it) { DevTools.turnOff(); onClose() } }
    }
    Section("Namaz page", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.BEDTIME, 0, 1, "Pretend it is Ramadan", "Fajr and Maghrib become Sehri and Iftar", FastTest.ramadan) { FastTest.ramadan = it }
        SToggle(p, MIcon.MOSQUE, 1, 1, "Pretend it is Friday", "Dhuhr becomes Jumu'ah and the Friday card shows", FastTest.friday) { FastTest.friday = it }
        SToggle(p, MIcon.GRID_VIEW, 2, 1, "Show the sunnah fast tomorrow card", null, FastTest.fast) { FastTest.fast = it }
        SToggle(p, MIcon.GRID_VIEW, 3, 1, "Show the white days card", null, FastTest.white) { FastTest.white = it }
    }
    Section("Reminder cards at any time", p)
    JoinedGroup(p) {
        SToggle(p, MIcon.BEDTIME, 0, 1, "Last third of the night", null, FastTest.shows("cardLastThird")) { FastTest.force["cardLastThird"] = it }
        SToggle(p, MIcon.WB_TWILIGHT, 1, 1, "Duha prayer", null, FastTest.shows("cardDuha")) { FastTest.force["cardDuha"] = it }
        SToggle(p, MIcon.MENU_BOOK, 2, 1, "Adhkar", "Morning, or evening after Asr", FastTest.shows("cardAdhkar")) { FastTest.force["cardAdhkar"] = it }
        SToggle(p, MIcon.BEDTIME, 3, 1, "Witr", null, FastTest.shows("cardWitr")) { FastTest.force["cardWitr"] = it }
        SToggle(p, MIcon.VOLUNTEER_ACTIVISM, 4, 1, "Dhul Hijjah", null, FastTest.shows("cardHijjah")) { FastTest.force["cardHijjah"] = it }
        SToggle(p, MIcon.BEDTIME, 5, 1, "Laylat al-Qadr", null, FastTest.shows("cardQadr")) { FastTest.force["cardQadr"] = it }
        SToggle(p, MIcon.MOSQUE, 0, 1, "Eid", "Shows the Eid al-Adha wording", FastTest.shows("cardEid")) { FastTest.force["cardEid"] = it }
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
private const val PARA2 = "Quran: IndoPak text and 16-line page layout from the Quran Revision Companion app (MIT). Urdu translation: Junagarhi, from Tanzil (tanzil.net). Verses: English by Saheeh International. Hadith: Bukhari, Muslim and the Sunan via hadith-api, Nawawi's Forty and Forty Hadith Qudsi via hadith-api, Riyad as-Salihin from the hadith-json dataset. Duas: Hisn al-Muslim by Sa'id al-Qahtani, in the arrangement and translations of the Hisnul Muslim app (not licensed to this app: private use only). Fonts: Digital Khatt IndoPak, surah-name and Bismillah calligraphy, Mehr Nastaliq (licences not yet confirmed)."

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
