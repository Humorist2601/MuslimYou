package com.ay.muslimyou

import androidx.compose.ui.graphics.Color

/** One set of colours for each part of the day; the whole screen follows the sky. */
enum class Phase(
    val skyTop: Long, val skyMid: Long, val skyLow: Long,
    val bg: Long, val card: Long, val on: Long, val mut: Long,
    val pri: Long, val onPri: Long, val cont: Long, val onCont: Long,
) {
    Night(0xFF050818, 0xFF0E1538, 0xFF222B57, 0xFF0C1024, 0xFF171C36, 0xFFE4E6FA, 0xFFB4B9DA, 0xFFBCC5FF, 0xFF17205A, 0xFF252D62, 0xFFE0E3FF),
    Fajr(0xFF232A66, 0xFF6A4F8E, 0xFFE58F86, 0xFF17122B, 0xFF251E40, 0xFFEFE7FA, 0xFFC3B5D8, 0xFFF3B9C9, 0xFF4A1830, 0xFF46305F, 0xFFF6E2FF),
    Morning(0xFF0F55A8, 0xFF3484C8, 0xFFA9D5EE, 0xFFF3F8FD, 0xFFE5EEF8, 0xFF111C27, 0xFF45566A, 0xFF14609D, 0xFFFFFFFF, 0xFFC9E2FA, 0xFF04233D),
    Afternoon(0xFF1D5390, 0xFF668BAB, 0xFFEFCA8D, 0xFFFDF6EA, 0xFFF5E9D4, 0xFF231A0B, 0xFF5E5039, 0xFF87560A, 0xFFFFFFFF, 0xFFFCDC9F, 0xFF2D1C00),
    Dusk(0xFF322F6E, 0xFFA2567A, 0xFFFF9A55, 0xFF211320, 0xFF32202F, 0xFFFBE8EC, 0xFFD6B5BF, 0xFFFFB597, 0xFF541C05, 0xFF5D2C3C, 0xFFFFDBE0),

    // The same parts of the day in the other mode, for "follow the phone's light or dark".
    NightLight(0xFF050818, 0xFF0E1538, 0xFF222B57, 0xFFF1F2FB, 0xFFE4E7F7, 0xFF121530, 0xFF494E70, 0xFF3F4FA8, 0xFFFFFFFF, 0xFFD6DBFA, 0xFF0B1245),
    FajrLight(0xFF232A66, 0xFF6A4F8E, 0xFFE58F86, 0xFFFBF1F5, 0xFFF5E3EA, 0xFF2A1420, 0xFF6B4C5C, 0xFF9C3F63, 0xFFFFFFFF, 0xFFFBD4E2, 0xFF3E0A22),
    MorningDark(0xFF0F55A8, 0xFF3484C8, 0xFFA9D5EE, 0xFF0B1620, 0xFF14222F, 0xFFE1EAF2, 0xFFA9B9C7, 0xFF9CCBF4, 0xFF00344F, 0xFF1E3A52, 0xFFD2E8FF),
    AfternoonDark(0xFF1D5390, 0xFF668BAB, 0xFFEFCA8D, 0xFF1A130A, 0xFF281E12, 0xFFF2E6D4, 0xFFCBB9A0, 0xFFF1BE70, 0xFF452B00, 0xFF4A3718, 0xFFFFDEA8),
    DuskLight(0xFF322F6E, 0xFFA2567A, 0xFFFF9A55, 0xFFFDF1EA, 0xFFF8E1D5, 0xFF2D170F, 0xFF6E4C3E, 0xFFA14418, 0xFFFFFFFF, 0xFFFFD9C8, 0xFF3A1100);

    val sky = listOf(Color(skyTop), Color(skyMid), Color(skyLow))

    /** This part of the day, in the phone's light or dark mode. */
    fun forTheme(dark: Boolean): Phase = when (this) {
        Night -> if (dark) Night else NightLight
        Fajr -> if (dark) Fajr else FajrLight
        Morning -> if (dark) MorningDark else Morning
        Afternoon -> if (dark) AfternoonDark else Afternoon
        Dusk -> if (dark) Dusk else DuskLight
        else -> this
    }
}
