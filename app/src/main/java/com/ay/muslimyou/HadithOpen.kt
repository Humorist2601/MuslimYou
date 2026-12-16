package com.ay.muslimyou

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * A request, from the hadith of the day on the Namaz page, to open that hadith. [pending] holds the card's source line ("Sahih al-Bukhari 1434");
 * MainActivity moves the rail to the Hadith page, which opens the reader once it is on screen and clears the request. A source the full
 * collections do not hold (Riyad as-Salihin, Hadith Qudsi) just brings up the Hadith page.
 */
object HadithOpen {
    var pending by mutableStateOf<String?>(null)
}
