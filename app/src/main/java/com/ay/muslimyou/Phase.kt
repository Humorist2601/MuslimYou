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
    DuskLight(0xFF322F6E, 0xFFA2567A, 0xFFFF9A55, 0xFFFDF1EA, 0xFFF8E1D5, 0xFF2D170F, 0xFF6E4C3E, 0xFFA14418, 0xFFFFFFFF, 0xFFFFD9C8, 0xFF3A1100),
    Sunrise(0xFF2B3A78, 0xFFD9728A, 0xFFFFB06A, 0xFFFDF6F2, 0xFFF7EBE3, 0xFF26160D, 0xFF6A5244, 0xFF8A3F14, 0xFFFFFFFF, 0xFFFBDDCB, 0xFF3F1903),
    SunriseDark(0xFF2B3A78, 0xFFD9728A, 0xFFFFB06A, 0xFF1C120D, 0xFF281C15, 0xFFF6E8DF, 0xFFD5C0B4, 0xFFFCB992, 0xFF431F0A, 0xFF463125, 0xFFFFE2D1),
    Midday(0xFF0A63B8, 0xFF3E9BE0, 0xFFB8E4F7, 0xFFF2FBFD, 0xFFE3F3F7, 0xFF0D2126, 0xFF44626A, 0xFF14738A, 0xFFFFFFFF, 0xFFCBF1FB, 0xFF03333F),
    MiddayDark(0xFF0A63B8, 0xFF3E9BE0, 0xFFB8E4F7, 0xFF0D191C, 0xFF152428, 0xFFDFF1F6, 0xFFB4CED5, 0xFF92E7FC, 0xFF0A3743, 0xFF253F46, 0xFFD1F6FF),
    Sunset(0xFF3A2A6B, 0xFFC4505E, 0xFFFF8A3D, 0xFF1C0F0D, 0xFF281715, 0xFFF6E2DF, 0xFFD5B8B4, 0xFFFCA092, 0xFF43110A, 0xFF462A25, 0xFFFFD7D1),
    SunsetLight(0xFF3A2A6B, 0xFFC4505E, 0xFFFF8A3D, 0xFFFDF3F2, 0xFFF7E6E3, 0xFF26100D, 0xFF6A4944, 0xFF8A2414, 0xFFFFFFFF, 0xFFFBD1CB, 0xFF3F0B03);

    val sky = listOf(Color(skyTop), Color(skyMid), Color(skyLow))

    /** This part of the day, in the phone's light or dark mode. */
    fun forTheme(dark: Boolean): Phase = when (this) {
        Night -> if (dark) Night else NightLight
        Fajr -> if (dark) Fajr else FajrLight
        Morning -> if (dark) MorningDark else Morning
        Afternoon -> if (dark) AfternoonDark else Afternoon
        Dusk -> if (dark) Dusk else DuskLight
        Sunrise -> if (dark) SunriseDark else Sunrise
        Midday -> if (dark) MiddayDark else Midday
        Sunset -> if (dark) Sunset else SunsetLight
        else -> this
    }
}

/** The colours on screen right now: one part of the day, or a blend of two while the day moves from one to the next. */
class Pal(
    val skyTop: Long, val skyMid: Long, val skyLow: Long,
    val bg: Long, val card: Long, val on: Long, val mut: Long,
    val pri: Long, val onPri: Long, val cont: Long, val onCont: Long,
)

private fun Phase.toPal() = Pal(skyTop, skyMid, skyLow, bg, card, on, mut, pri, onPri, cont, onCont)

private fun mixC(a: Long, b: Long, f: Float): Long {
    fun ch(s: Int) = (((a shr s) and 255) + (((b shr s) and 255) - ((a shr s) and 255)) * f).toInt().coerceIn(0, 255).toLong()
    return 0xFF000000L or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun mixPal(a: Phase, b: Phase, f: Float) = Pal(
    mixC(a.skyTop, b.skyTop, f), mixC(a.skyMid, b.skyMid, f), mixC(a.skyLow, b.skyLow, f),
    mixC(a.bg, b.bg, f), mixC(a.card, b.card, f), mixC(a.on, b.on, f), mixC(a.mut, b.mut, f),
    mixC(a.pri, b.pri, f), mixC(a.onPri, b.onPri, f), mixC(a.cont, b.cont, f), mixC(a.onCont, b.onCont, f),
)

private val turns = listOf(
    Triple(332f, Phase.Night, Phase.Fajr), Triple(420f, Phase.Fajr, Phase.Sunrise),
    Triple(500f, Phase.Sunrise, Phase.Morning), Triple(620f, Phase.Morning, Phase.Midday),
    Triple(820f, Phase.Midday, Phase.Afternoon), Triple(975f, Phase.Afternoon, Phase.Sunset),
    Triple(1060f, Phase.Sunset, Phase.Dusk), Triple(1140f, Phase.Dusk, Phase.Night),
)

/**
 * The colours for a moment on the sky clock (Fajr 332, sunrise 420, Dhuhr 720, Asr 922, Maghrib 1020, Isha 1108). Eight parts
 * of the day; near each change they melt into the next over about 50 sky minutes, so nothing jumps. [dark] null follows the
 * sky; true or false keeps the phone's dark or light mode.
 */
fun palAt(minute: Float, dark: Boolean?): Pal {
    val t = ((minute % 1440f) + 1440f) % 1440f
    val w = 25f
    fun pick(p: Phase) = if (dark == null) p else p.forTheme(dark)
    for ((at, from, to) in turns) {
        if (t >= at - w && t <= at + w) {
            val x = (t - (at - w)) / (2 * w)
            return mixPal(pick(from), pick(to), x * x * (3 - 2 * x))
        }
    }
    val now = when {
        t < 332f || t >= 1140f -> Phase.Night
        t < 420f -> Phase.Fajr
        t < 500f -> Phase.Sunrise
        t < 620f -> Phase.Morning
        t < 820f -> Phase.Midday
        t < 975f -> Phase.Afternoon
        t < 1060f -> Phase.Sunset
        else -> Phase.Dusk
    }
    return pick(now).toPal()
}
