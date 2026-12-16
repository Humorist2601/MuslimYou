package com.ay.muslimyou

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    s: Settings,
    p: Pal,
    message: String?,
    onChange: (Settings) -> Unit,
    onUseLocation: () -> Unit,
    onClose: () -> Unit,
) {
    val on = Color(p.on)
    val accent = Color(p.pri)
    ModalBottomSheet(
        onDismissRequest = onClose,
        shape = SheetShape,
        sheetState = rememberFullSheetState(),
        containerColor = Color(p.bg),
        contentColor = on,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding()) {
            Txt("Settings", 22, 600, on)
            Box(Modifier.height(8.dp))

            Heading("City", accent)
            Txt(s.placeName, 14, 400, Color(p.mut))
            Box(
                Modifier.padding(vertical = 10.dp).clip(RoundedCornerShape(50)).background(accent)
                    .clickable(onClick = onUseLocation).padding(horizontal = 20.dp, vertical = 12.dp),
            ) { Txt("Use my location", 15, 700, Color(p.onPri)) }
            if (message != null) Txt(message, 13, 400, Color(p.mut), Modifier.padding(bottom = 8.dp))
            Cities.all.forEach { c ->
                Choice(c.name, c.name == s.placeName, on, accent) { onChange(s.copy(placeName = c.name, lat = c.lat, lng = c.lng)) }
            }

            Heading("Calculation method", accent)
            Method.entries.forEach { m -> Choice(m.label, m == s.method, on, accent) { onChange(s.copy(method = m)) } }

            Heading("Asr", accent)
            Choice("Hanafi (shadow twice the object)", s.hanafi, on, accent) { onChange(s.copy(hanafi = true)) }
            Choice("Shafi'i, Maliki, Hanbali (shadow once)", !s.hanafi, on, accent) { onChange(s.copy(hanafi = false)) }

            Heading("Makruh time", accent)
            Txt("Starting points to check with your imam; they are not a ruling.", 13, 400, Color(p.mut))
            Stepper("After sunrise", "${s.afterSunrise} min", on, accent,
                { onChange(s.copy(afterSunrise = (s.afterSunrise - 5).coerceAtLeast(0))) },
                { onChange(s.copy(afterSunrise = (s.afterSunrise + 5).coerceAtMost(60))) })
            Stepper("Before Dhuhr", "${s.beforeDhuhr} min", on, accent,
                { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr - 5).coerceAtLeast(0))) },
                { onChange(s.copy(beforeDhuhr = (s.beforeDhuhr + 5).coerceAtMost(60))) })
            Stepper("Before sunset", "${s.beforeSunset} min", on, accent,
                { onChange(s.copy(beforeSunset = (s.beforeSunset - 5).coerceAtLeast(0))) },
                { onChange(s.copy(beforeSunset = (s.beforeSunset + 5).coerceAtMost(60))) })

            Heading("Hijri date", accent)
            Txt("The date follows the Umm al-Qura calendar. Move it a day to match your moon sighting.", 13, 400, Color(p.mut))
            Stepper("Days moved", (if (s.hijriShift > 0) "+" else "") + s.hijriShift, on, accent,
                { onChange(s.copy(hijriShift = (s.hijriShift - 1).coerceAtLeast(-2))) },
                { onChange(s.copy(hijriShift = (s.hijriShift + 1).coerceAtMost(2))) })

            Heading("Colours", accent)
            Choice("Follow the sky", s.followSky, on, accent) { onChange(s.copy(followSky = true)) }
            Choice("Phone's light or dark, changing with the time of day", !s.followSky, on, accent) { onChange(s.copy(followSky = false)) }

            Heading("About", accent)
            Txt("The landscape in the sky is adapted from \"The 25th Hour\" by Louis Coyle (louie.co.nz/25th_hour), through the MIT-licensed port by Ju1-js.", 13, 400, Color(p.mut))
            Box(Modifier.height(6.dp))
            Txt("Quran: IndoPak text and 16-line page layout from the Quran Revision Companion app (MIT). Urdu translation: Junagarhi, from Tanzil (tanzil.net). Verses: English by Saheeh International. Hadith: Bukhari, Muslim and the Sunan via hadith-api, Nawawi's Forty, Hadith Qudsi and Riyad as-Salihin. Duas: Hisn al-Muslim by Sa'id al-Qahtani, text from the Hugging Face dataset M-AI-C/hisnulmuslim (licence not yet confirmed). Fonts: Digital Khatt IndoPak, surah-name and Bismillah calligraphy, Mehr Nastaliq (licences not yet confirmed).", 13, 400, Color(p.mut))

            Heading("Test Ramadan, Friday and reminders", accent)
            Txt("Pretend it is Ramadan to see Fajr and Maghrib renamed Sehri and Iftar, or Friday to see Dhuhr renamed Jumu'ah and the Friday card. Off again when the app restarts.", 13, 400, Color(p.mut))
            Choice("Pretend it is Ramadan", FastTest.ramadan, on, accent) { FastTest.ramadan = !FastTest.ramadan }
            Choice("Pretend it is Friday", FastTest.friday, on, accent) { FastTest.friday = !FastTest.friday }
            Txt("Reminders: the Namaz page fasting cards, and the tiles on the Quran page.", 13, 400, Color(p.mut))
            Choice("Show the \"sunnah fast tomorrow\" card", FastTest.fast, on, accent) { FastTest.fast = !FastTest.fast }
            Choice("Show the white days card", FastTest.white, on, accent) { FastTest.white = !FastTest.white }
            Choice("Quran page: night tiles (Al-Mulk, As-Sajdah, Baqarah 285-286)", FastTest.night, on, accent) { FastTest.night = !FastTest.night }
            Choice("Quran page: Ayat al-Kursi after prayer tile", FastTest.afterPrayer, on, accent) { FastTest.afterPrayer = !FastTest.afterPrayer }

            Heading("Test the sky", accent)
            Txt("Shows a small bar on Home to set the time of day, play a whole day in seconds, and pick the moon. Off again when the app restarts.", 13, 400, Color(p.mut))
            Choice("Show the sky test bar", SkyTest.on, on, accent) { SkyTest.on = !SkyTest.on; if (SkyTest.on) onClose() }
            Box(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Heading(text: String, color: Color) {
    Box(Modifier.height(20.dp))
    Txt(text, 15, 700, color, Modifier.fillMaxWidth().padding(bottom = 4.dp))
}
