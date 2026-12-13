package com.ay.muslimyou

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Switches in Settings to see the Ramadan and Friday tags on any day. Off again when the app restarts. */
object FastTest {
    var ramadan by mutableStateOf(false)
    var friday by mutableStateOf(false)
}
