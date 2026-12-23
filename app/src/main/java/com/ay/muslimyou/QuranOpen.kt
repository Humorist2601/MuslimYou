package com.ay.muslimyou

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * A request, made from another page (the Friday card on the Namaz page), to open the Quran at a page. MainActivity moves the rail to the
 * Quran page; the Quran page opens its reader once it is the page on screen, then clears the request.
 */
object QuranOpen {
    var pending by mutableStateOf<Int?>(null)

    /** With [pending]: the ayah to open at in verse-by-verse mode (a surah starts part way down its page). */
    var pendingAyah by mutableStateOf<Int?>(null)

    /** With [pending]: open in verse-by-verse mode whatever mode is chosen (the verse of the day). */
    var pendingVerse by mutableStateOf(false)
}
