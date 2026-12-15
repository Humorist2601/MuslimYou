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
}
