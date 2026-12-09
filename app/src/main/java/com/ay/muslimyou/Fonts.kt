package com.ay.muslimyou

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** Google Sans Flex, one file for every weight (as in Brief You). */
val Sans = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(R.font.google_sans_flex, weight = FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)
