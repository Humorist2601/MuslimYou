package com.ay.muslimyou

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Settings: one page of rows that open a page each (Namaz, Quran, Hadith, Dua), then what belongs to the whole app. Every choice is kept
 * where the page it belongs to already looks for it, and shows there at once ([Prefs]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    start: String?,
    s: Settings,
    p: Pal,
    message: String?,
    onChange: (Settings) -> Unit,
    onUseLocation: () -> Unit,
    onClose: () -> Unit,
) {
    val on = Color(p.on)
    var screen by remember { mutableStateOf(start ?: "main") }
    val parent = when (screen) { "city", "method", "makruh" -> "namaz"; "main" -> null; else -> "main" }
    BackHandler(enabled = parent != null) { screen = parent ?: "main" }
    ModalBottomSheet(
        onDismissRequest = onClose,
        shape = SheetShape,
        sheetState = rememberFullSheetState(),
        containerColor = Color(p.bg),
        contentColor = on,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding()) {
            val title = when (screen) {
                "namaz" -> "Namaz"; "quran" -> "Quran"; "hadith" -> "Hadith"; "dua" -> "Dua"; "city" -> "City"; "method" -> "Calculation method"
                "makruh" -> "Makruh times"; "about" -> "Sources and licences"; "dev" -> "Developer"; else -> "Settings"
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (parent != null) Box(
                    Modifier.padding(end = 12.dp).size(44.dp).clip(CircleShape).background(on.copy(alpha = 0.08f)).semantics { contentDescription = "Back" }.clickable { screen = parent },
                    contentAlignment = Alignment.Center,
                ) { Canvas(Modifier.size(18.dp)) { drawChevronLeft(on) } }
                Txt(title, 26, 600, on, Modifier.padding(start = if (parent == null) 8.dp else 0.dp))
            }
            when (screen) {
                "namaz" -> NamazSettings(p, s, onChange) { screen = it }
                "city" -> CitySettings(p, s, message, onChange, onUseLocation)
                "method" -> MethodSettings(p, s, onChange)
                "makruh" -> MakruhSettings(p, s, onChange)
                "quran" -> QuranSettings(p)
                "hadith" -> HadithSettings(p)
                "dua" -> DuaSettings(p)
                "about" -> AboutSettings(p)
                "dev" -> DevSettings(p, onClose)
                else -> MainSettings(p, s, onChange) { screen = it }
            }
            Box(Modifier.height(32.dp))
        }
    }
}

// ---------- building blocks ----------

@Composable
private fun SGroup(title: String?, p: Pal, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = 10.dp)) {
        if (title != null) Txt(title, 13, 600, Color(p.mut), Modifier.padding(start = 10.dp, top = 6.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(p.on).copy(alpha = 0.06f)), content = content)
    }
}

@Composable
private fun SDivider(p: Pal) = Box(Modifier.fillMaxWidth().height(1.dp).padding(horizontal = 18.dp).background(Color(p.on).copy(alpha = 0.07f)))

@Composable
private fun SToggle(p: Pal, title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Txt(title, 15, 600, Color(p.on))
            if (sub != null) Txt(sub, 12, 500, Color(p.mut), Modifier.padding(top = 2.dp))
        }
        AppSwitch(p, checked)
    }
}

@Composable
private fun SChoice(p: Pal, title: String, sub: String?, labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Txt(title, 15, 600, Color(p.on))
        if (sub != null) Txt(sub, 12, 500, Color(p.mut), Modifier.padding(top = 2.dp))
        SlideSwitch(p, labels, selected, Modifier.padding(top = 10.dp), onSelect)
    }
}

@Composable
private fun SLink(p: Pal, title: String, sub: String?, value: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Txt(title, 15, 600, Color(p.on))
            if (sub != null) Txt(sub, 12, 500, Color(p.mut), Modifier.padding(top = 2.dp))
        }
        if (value != null) Txt(value, 13, 600, Color(p.mut), Modifier.padding(end = 6.dp))
        Canvas(Modifier.size(16.dp)) { drawChevronRight(Color(p.mut)) }
    }
}

@Composable
private fun SStepper(p: Pal, title: String, sub: String?, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Txt(title, 15, 600, Color(p.on))
            if (sub != null) Txt(sub, 12, 500, Color(p.mut), Modifier.padding(top = 2.dp))
        }
        Txt("\u2212", 20, 700, Color(p.on), Modifier.size(40.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.09f)).clickable(onClick = onMinus).padding(top = 6.dp), androidx.compose.ui.text.style.TextAlign.Center)
        Txt(value, 15, 700, Color(p.on), Modifier.padding(horizontal = 10.dp), androidx.compose.ui.text.style.TextAlign.Center)
        Txt("+", 20, 700, Color(p.on), Modifier.size(40.dp).clip(CircleShape).background(Color(p.on).copy(alpha = 0.09f)).clickable(onClick = onPlus).padding(top = 6.dp), androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun pref(file: String, key: String, def: Boolean) = Prefs.bool(file, key, def)

// ---------- the pages ----------

@Composable
private fun MainSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit, go: (String) -> Unit) {
    SGroup("Pages", p) {
        SLink(p, "Namaz", "City, method, clock, cards") { go("namaz") }
        SDivider(p)
        SLink(p, "Quran", "Marks, translation, text size, tiles") { go("quran") }
        SDivider(p)
        SLink(p, "Hadith", "Language, text size, grade") { go("hadith") }
        SDivider(p)
        SLink(p, "Dua", "Transliteration, narration, screen") { go("dua") }
    }
    SGroup("App", p) {
        SChoice(p, "Colours", "Follow the sky, or the phone's light and dark", listOf("Follow the sky", "Phone"), if (s.followSky) 0 else 1) { onChange(s.copy(followSky = it == 0)) }
        SDivider(p)
        SChoice(p, "Sky animation", "The moving landscape on the Namaz page", listOf("Full", "Battery saver", "Still"), Prefs.int("settings", "sky", 0)) { Prefs.setInt("settings", "sky", it) }
        SDivider(p)
        SToggle(p, "Haptics", "The tick on long press and in the readers", pref("settings", "haptics", true)) { Prefs.setBool("settings", "haptics", it) }
    }
    SGroup("About", p) {
        SLink(p, "Sources and licences", "Texts, fonts, sky artwork") { go("about") }
        SDivider(p)
        SLink(p, "Developer", "Test tools") { go("dev") }
    }
}

@Composable
private fun NamazSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit, go: (String) -> Unit) {
    SGroup("Times", p) {
        SLink(p, "City", null, s.placeName) { go("city") }
        SDivider(p)
        SLink(p, "Calculation method", s.method.label) { go("method") }
        SDivider(p)
        SChoice(p, "Asr", "Hanafi: the shadow twice the object. Others: once", listOf("Hanafi", "Shafi'i, Maliki, Hanbali"), if (s.hanafi) 0 else 1) { onChange(s.copy(hanafi = it == 0)) }
        SDivider(p)
        SLink(p, "Makruh times", "${s.afterSunrise} / ${s.beforeDhuhr} / ${s.beforeSunset} min") { go("makruh") }
        SDivider(p)
        SStepper(p, "Hijri date", "Move a day to match your moon sighting", (if (s.hijriShift > 0) "+" else "") + s.hijriShift,
            { onChange(s.copy(hijriShift = (s.hijriShift - 1).coerceAtLeast(-2))) }, { onChange(s.copy(hijriShift = (s.hijriShift + 1).coerceAtMost(2))) })
    }
    SGroup("Display", p) {
        SChoice(p, "Clock", "How times are written", listOf("24 hour", "12 hour"), if (pref("settings", "h12", false)) 1 else 0) { Prefs.setBool("settings", "h12", it == 1) }
    }
    SGroup("Cards on the Namaz page", p) {
        SToggle(p, "Verse of the day", "Opens verse by verse", pref("settings", "cardVerse", true)) { Prefs.setBool("settings", "cardVerse", it) }
        SDivider(p)
        SToggle(p, "Hadith of the day", "Opens the hadith", pref("settings", "cardHadith", true)) { Prefs.setBool("settings", "cardHadith", it) }
        SDivider(p)
        SToggle(p, "Fasting reminders", "Mondays and Thursdays, white days", pref("settings", "cardFast", true)) { Prefs.setBool("settings", "cardFast", it) }
        SDivider(p)
        SToggle(p, "Friday card", "Surah Al-Kahf and salawat", pref("settings", "cardFriday", true)) { Prefs.setBool("settings", "cardFriday", it) }
    }
}

@Composable
private fun CitySettings(p: Pal, s: Settings, message: String?, onChange: (Settings) -> Unit, onUseLocation: () -> Unit) {
    val on = Color(p.on); val accent = Color(p.pri)
    Txt(s.placeName, 14, 400, Color(p.mut), Modifier.padding(start = 10.dp))
    Box(
        Modifier.padding(horizontal = 10.dp, vertical = 10.dp).clip(RoundedCornerShape(50)).background(accent).clickable(onClick = onUseLocation).padding(horizontal = 20.dp, vertical = 12.dp),
    ) { Txt("Use my location", 15, 700, Color(p.onPri)) }
    if (message != null) Txt(message, 13, 400, Color(p.mut), Modifier.padding(start = 10.dp, bottom = 8.dp))
    SGroup(null, p) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            Cities.all.forEach { c -> Choice(c.name, c.name == s.placeName, on, accent) { onChange(s.copy(placeName = c.name, lat = c.lat, lng = c.lng)) } }
        }
    }
}

@Composable
private fun MethodSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit) {
    SGroup(null, p) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            Method.entries.forEach { m -> Choice(m.label, m == s.method, Color(p.on), Color(p.pri)) { onChange(s.copy(method = m)) } }
        }
    }
}

@Composable
private fun MakruhSettings(p: Pal, s: Settings, onChange: (Settings) -> Unit) {
    Txt("Starting points to check with your imam; they are not a ruling.", 13, 400, Color(p.mut), Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp))
    SGroup(null, p) {
        SStepper(p, "After sunrise", null, "${s.afterSunrise} min", { onChange(s.copy(afterSunrise = (s.afterSunrise - 5).coerceAtLeast(0))) }, { onChange(s.copy(afterSunrise = (s.afterSunrise + 5).coerceAtMost(60))) })
        SDivider(p)
        SStepper(p, "Before Dhuhr", null, "${s.beforeDhuhr} min", { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr - 5).coerceAtLeast(0))) }, { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr + 5).coerceAtMost(60))) })
        SDivider(p)
        SStepper(p, "Before sunset", null, "${s.beforeSunset} min", { onChange(s.copy(beforeSunset = (s.beforeSunset - 5).coerceAtLeast(0))) }, { onChange(s.copy(beforeSunset = (s.beforeSunset + 5).coerceAtMost(60))) })
    }
}

@Composable
private fun QuranSettings(p: Pal) {
    SGroup("Page by page", p) {
        SToggle(p, "Colour the marks", "Ruku, quarter and para marks", pref("quran", "marks", true)) { Prefs.setBool("quran", "marks", it) }
        SDivider(p)
        SToggle(p, "Ruled lines", "A thin line between the rows", pref("quran", "lines", true)) { Prefs.setBool("quran", "lines", it) }
        SDivider(p)
        SToggle(p, "Keep the screen on", "While the Quran is open", pref("quran", "keepon", false)) { Prefs.setBool("quran", "keepon", it) }
        SDivider(p)
        SChoice(p, "Text size", "The Arabic of the page", listOf("Small", "Medium", "Large"), Prefs.int("quran", "mushafSize", 1)) { Prefs.setInt("quran", "mushafSize", it) }
        SDivider(p)
        SChoice(p, "Translation", "Under each ayah you touch", listOf("Urdu", "English", "Both"), Prefs.int("quran", "lang", 2)) { Prefs.setInt("quran", "lang", it) }
    }
    SGroup("Verse by verse", p) {
        SToggle(p, "Urdu translation", "Under the Arabic", pref("quran", "vurdu", true)) { Prefs.setBool("quran", "vurdu", it) }
        SDivider(p)
        SToggle(p, "English translation", "Saheeh International", pref("quran", "venglish", true)) { Prefs.setBool("quran", "venglish", it) }
    }
    SGroup("Tafseer", p) {
        SToggle(p, "Show the ayah above", "The Arabic at the top of the page", pref("quran", "tafsirAyah", true)) { Prefs.setBool("quran", "tafsirAyah", it) }
    }
    SGroup("Tiles on the Quran page", p) {
        SToggle(p, "Night surahs", "Al-Mulk, As-Sajdah, Baqarah 285-286", pref("quran", "tileNight", true)) { Prefs.setBool("quran", "tileNight", it) }
        SDivider(p)
        SToggle(p, "Ayat al-Kursi after prayer", null, pref("quran", "tileKursi", true)) { Prefs.setBool("quran", "tileKursi", it) }
    }
}

@Composable
private fun HadithSettings(p: Pal) {
    val context = LocalContext.current
    val hp = remember { context.getSharedPreferences("hadith", Context.MODE_PRIVATE) }
    var confirm by remember { mutableStateOf("") }
    SGroup("Reading", p) {
        SChoice(p, "Language", "What each hadith shows", listOf("Arabic", "English", "Both"), Prefs.int("hadith", "lang", 2)) { Prefs.setInt("hadith", "lang", it) }
        SDivider(p)
        SChoice(p, "Text size", null, listOf("Small", "Medium", "Large"), Prefs.int("hadith", "size", 1)) { Prefs.setInt("hadith", "size", it) }
        SDivider(p)
        SToggle(p, "Show the grade", "Sahih, Hasan, Da'if beside the number", pref("hadith", "grade", true)) { Prefs.setBool("hadith", "grade", it) }
        SDivider(p)
        SToggle(p, "Keep the screen on", "While a hadith is open", pref("hadith", "keepon", false)) { Prefs.setBool("hadith", "keepon", it) }
    }
    SGroup("Saved", p) {
        SLink(p, if (confirm == "last") "Tap again to clear" else "Clear continue reading", "Removes the Continue card") {
            if (confirm == "last") { hp.edit().remove("last").apply(); confirm = "" } else confirm = "last"
        }
        SDivider(p)
        val n = hp.getStringSet("bm", emptySet())?.size ?: 0
        SLink(p, if (confirm == "bm") "Tap again to clear" else "Clear saved hadith", "$n saved") {
            if (confirm == "bm") { hp.edit().remove("bm").apply(); confirm = "" } else confirm = "bm"
        }
    }
}

@Composable
private fun DuaSettings(p: Pal) {
    val context = LocalContext.current
    val dp = remember { context.getSharedPreferences("dua", Context.MODE_PRIVATE) }
    var confirm by remember { mutableStateOf(false) }
    SGroup("Reading", p) {
        SToggle(p, "Transliteration", "The dua in Latin letters, under the Arabic", pref("dua", "translit", true)) { Prefs.setBool("dua", "translit", it) }
        SDivider(p)
        SToggle(p, "Hide the narration", "Leave out lines such as \"Jabir said:\"", pref("dua", "short", true)) { Prefs.setBool("dua", "short", it) }
        SDivider(p)
        SToggle(p, "Keep the screen on", "While a dua is open", pref("dua", "keepon", false)) { Prefs.setBool("dua", "keepon", it) }
    }
    SGroup("Saved", p) {
        val n = dp.getStringSet("bm", emptySet())?.size ?: 0
        SLink(p, if (confirm) "Tap again to clear" else "Clear saved duas", "$n saved") {
            if (confirm) { dp.edit().remove("bm").apply(); confirm = false } else confirm = true
        }
    }
}

@Composable
private fun AboutSettings(p: Pal) {
    Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        Txt(PARA1, 13, 400, Color(p.mut))
        Box(Modifier.height(10.dp))
        Txt(PARA2, 13, 400, Color(p.mut))
    }
}

@Composable
private fun DevSettings(p: Pal, onClose: () -> Unit) {
    Txt("Tools for checking the cards and the sky. They are off again when the app restarts.", 13, 400, Color(p.mut), Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp))
    SGroup("Namaz page", p) {
        SToggle(p, "Pretend it is Ramadan", "Fajr and Maghrib become Sehri and Iftar", FastTest.ramadan) { FastTest.ramadan = it }
        SDivider(p)
        SToggle(p, "Pretend it is Friday", "Dhuhr becomes Jumu'ah and the Friday card shows", FastTest.friday) { FastTest.friday = it }
        SDivider(p)
        SToggle(p, "Show the \"sunnah fast tomorrow\" card", null, FastTest.fast) { FastTest.fast = it }
        SDivider(p)
        SToggle(p, "Show the white days card", null, FastTest.white) { FastTest.white = it }
    }
    SGroup("Quran page", p) {
        SToggle(p, "Night tiles", "Al-Mulk, As-Sajdah, Baqarah 285-286", FastTest.night) { FastTest.night = it }
        SDivider(p)
        SToggle(p, "Ayat al-Kursi after prayer tile", null, FastTest.afterPrayer) { FastTest.afterPrayer = it }
    }
    SGroup("Sky", p) {
        SToggle(p, "Show the sky test bar", "Set the time of day, play a day, pick the moon", SkyTest.on) { SkyTest.on = it; if (it) onClose() }
    }
}

private const val PARA1 = "The landscape in the sky is adapted from \"The 25th Hour\" by Louis Coyle (louie.co.nz/25th_hour), through the MIT-licensed port by Ju1-js."
private const val PARA2 = "Quran: IndoPak text and 16-line page layout from the Quran Revision Companion app (MIT). Urdu translation: Junagarhi, from Tanzil (tanzil.net). Verses: English by Saheeh International. Hadith: Bukhari, Muslim and the Sunan via hadith-api, Nawawi's Forty, Hadith Qudsi and Riyad as-Salihin. Duas: Hisn al-Muslim by Sa'id al-Qahtani, text from the Hugging Face dataset M-AI-C/hisnulmuslim (licence not yet confirmed). Fonts: Digital Khatt IndoPak, surah-name and Bismillah calligraphy, Mehr Nastaliq (licences not yet confirmed)."

/** The row a reading sheet shows in place of the choices that moved to Settings. */
@Composable
internal fun MoreInSettings(p: Pal, page: String, sub: String) = SLink(p, "More in Settings", sub) { SettingsOpen.request = page }
