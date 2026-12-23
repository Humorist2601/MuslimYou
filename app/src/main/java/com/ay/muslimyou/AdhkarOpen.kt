package com.ay.muslimyou

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * A request, from the adhkar reminder on the Namaz page, to open the morning and evening adhkar. [pending] is true until the Dua page
 * has opened them: MainActivity moves the rail to that page, which opens the reader once it is ready and clears the request.
 */
object AdhkarOpen {
    var pending by mutableStateOf(false)
}
