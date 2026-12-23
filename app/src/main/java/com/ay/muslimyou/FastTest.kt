package com.ay.muslimyou

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Switches in Settings to see the Ramadan, Friday and reminder cards on any day. Off again when the app restarts. */
object FastTest {
    var ramadan by mutableStateOf(false)
    var friday by mutableStateOf(false)
    /** the "a sunnah fast tomorrow" card on the Namaz page */
    var fast by mutableStateOf(false)
    /** the "white days" card on the Namaz page */
    var white by mutableStateOf(false)
    /** the night tiles (Al-Mulk, As-Sajdah, Baqarah 285-286) on the Quran page */
    var night by mutableStateOf(false)
    /** the Ayat al-Kursi tile, which normally shows for 30 minutes after a prayer */
    var afterPrayer by mutableStateOf(false)
    /** the timed reminder cards (Reminders.kt) shown whatever the hour or date, by their switch key such as "cardDuha" */
    val force = mutableStateMapOf<String, Boolean>()
    fun shows(key: String) = force[key] == true
}
