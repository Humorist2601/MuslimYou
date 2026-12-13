package com.ay.muslimyou

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** Google Sans Flex with its roundness axis fully on (the rounded look of Brief You). */
val Sans = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(
            R.font.google_sans_flex,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.Setting("ROND", 100f), FontVariation.weight(w)),
        )
    },
)

/** The widest Google Sans Flex, half rounded, as the big headings in Brief You: used for the countdown. */
val SansWide = FontFamily(
    Font(
        R.font.google_sans_flex,
        weight = FontWeight(636),
        variationSettings = FontVariation.Settings(
            FontVariation.Setting("wdth", 151f), FontVariation.Setting("ROND", 50f), FontVariation.weight(636),
        ),
    ),
)

/** The IndoPak script font (Digital Khatt IndoPak): all Arabic in the app, as in the printed 16-line mushaf. */
val IndoPak = FontFamily(Font(R.font.digital_khatt_indopak))
