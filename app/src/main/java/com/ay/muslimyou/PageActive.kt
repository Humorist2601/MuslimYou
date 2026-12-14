package com.ay.muslimyou

import androidx.compose.runtime.compositionLocalOf

/** False while a page of the home rail is off screen but still kept ready; its sky, clock and turning patterns then rest to save battery. */
val LocalPageActive = compositionLocalOf { true }
