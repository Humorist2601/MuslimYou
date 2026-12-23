package com.ay.muslimyou

import androidx.compose.ui.graphics.Color

/** One set of colours for each part of the day; the whole screen follows the sky. */
enum class Phase(
    val skyTop: Long, val skyMid: Long, val skyLow: Long,
    val bg: Long, val card: Long, val on: Long, val mut: Long,
    val pri: Long, val onPri: Long, val cont: Long, val onCont: Long,
    /** The reminder card: the tertiary container of the scene (its text colour is [onRem]). */
    val rem: Long = cont, val onRem: Long = onCont,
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
    /** The reminder card: the tertiary container of the scene (its text colour is [onRem]). */
    val rem: Long = cont, val onRem: Long = onCont,
)

/** A moment on the sky clock with the real colours of the sky then: near the top, in the middle, and at the horizon. */
private class SkyKey(val at: Float, val top: Int, val mid: Int, val low: Int)
private fun k(at: Float, top: Int, mid: Int, low: Int) = SkyKey(at, top, mid, low)

/** Sampled from the sky as it is drawn, so the app's colours can follow it through the whole day instead of eight steps. */
private val skyKeys = listOf(
    k(0f, 0x30365E, 0x685176, 0x87677B),
    k(120f, 0x091035, 0x2F3057, 0x463C54),
    k(240f, 0x1E1942, 0x592E63, 0x83506D),
    k(300f, 0x412256, 0x913A7A, 0xB26080),
    k(332f, 0x59356D, 0xC54A8F, 0xE76D96),
    k(360f, 0x396A93, 0xAA98AE, 0xDBAAAB),
    k(390f, 0x10719F, 0x89BCBA, 0xC2CFAF),
    k(420f, 0x1A629B, 0x5E9CBA, 0x87B1BA),
    k(450f, 0x1A5E9A, 0x63A0BF, 0x8CBAC2),
    k(480f, 0x1B5D9A, 0x61A3C5, 0x88C0CE),
    k(520f, 0x1C5B9A, 0x59A2CE, 0x79C1DF),
    k(560f, 0x1C589B, 0x59A4D4, 0x62C1ED),
    k(620f, 0x275998, 0x73A9C2, 0x72C2D6),
    k(700f, 0x396599, 0x75A9BC, 0x7CC6CF),
    k(780f, 0x406797, 0x81A9B3, 0x8BC8C3),
    k(860f, 0x426392, 0x96A1A4, 0xADA694),
    k(920f, 0x3F517F, 0x956F7D, 0xC17E68),
    k(975f, 0x343F6B, 0x8B5668, 0xBA6553),
    k(1020f, 0x2D345C, 0x6F4C65, 0x995E58),
    k(1060f, 0x1B2043, 0x534664, 0x7B5C62),
    k(1100f, 0x0D1437, 0x2A3057, 0x4F4C61),
    k(1140f, 0x091035, 0x122347, 0x2A3F56),
    k(1200f, 0x081036, 0x132346, 0x283F53),
    k(1300f, 0x091036, 0x1E2B4E, 0x343F53),
    k(1400f, 0x091035, 0x1F244C, 0x403E53),
    k(1440f, 0x091035, 0x1F244C, 0x403E53),
)

private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f
private fun sstep(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
private fun chan(c: Int, s: Int) = ((c shr s) and 255) / 255f
private fun mixRgb(a: Int, b: Int, f: Float): Int {
    fun ch(s: Int) = (lerp(chan(a, s), chan(b, s), f) * 255f + .5f).toInt().coerceIn(0, 255)
    return (255 shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}
private fun lum(c: Int) = .2126f * chan(c, 16) + .7152f * chan(c, 8) + .0722f * chan(c, 0)

/** Hue (0 to 360) and saturation of a colour. */
private fun hueSat(c: Int): Pair<Float, Float> {
    val r = chan(c, 16); val g = chan(c, 8); val b = chan(c, 0)
    val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
    if (d < 1e-4f) return 0f to 0f
    val h = when (mx) { r -> ((g - b) / d) % 6f; g -> (b - r) / d + 2f; else -> (r - g) / d + 4f } * 60f
    val l = (mx + mn) / 2f
    return ((h + 360f) % 360f) to (d / (1f - Math.abs(2f * l - 1f)).coerceAtLeast(1e-3f))
}

private fun hsl(h: Float, s: Float, l: Float): Long {
    val hh = ((h % 360f) + 360f) % 360f
    val ss = s.coerceIn(0f, 1f); val ll = l.coerceIn(0f, 1f)
    val c = (1f - Math.abs(2f * ll - 1f)) * ss
    val x = c * (1f - Math.abs((hh / 60f) % 2f - 1f))
    val m = ll - c / 2f
    val (r, g, b) = when ((hh / 60f).toInt()) {
        0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
    }
    fun q(v: Float) = ((v + m) * 255f + .5f).toInt().coerceIn(0, 255).toLong()
    return 0xFF000000L or (q(r) shl 16) or (q(g) shl 8) or q(b)
}

/**
 * The colours for a moment on the sky clock (Fajr 332, sunrise 420, Dhuhr 720, Asr 922, Maghrib 1020, Isha 1108). They are worked
 * out from the sky's own colours at that moment (its hue and richness), so the app is rose at Fajr, blue-green at noon,
 * amber-magenta at sunset and ink blue at night, and slides between them without steps. [dark] null follows the sky (dark when
 * the sky is dim); true or false keeps the phone's dark or light mode.
 */
fun palAt(minute: Float, dark: Boolean?): Pal {
    val t = ((minute % 1440f) + 1440f) % 1440f
    val i = skyKeys.indexOfLast { it.at <= t }.coerceIn(0, skyKeys.size - 2)
    val a = skyKeys[i]; val b = skyKeys[i + 1]
    val f = ((t - a.at) / (b.at - a.at)).coerceIn(0f, 1f)
    val top = mixRgb(0xFF000000.toInt() or a.top, 0xFF000000.toInt() or b.top, f)
    val mid = mixRgb(0xFF000000.toInt() or a.mid, 0xFF000000.toInt() or b.mid, f)
    val low = mixRgb(0xFF000000.toInt() or a.low, 0xFF000000.toInt() or b.low, f)

    // Material 3 roles, coloured by the scene: the neutrals (surfaces, text) take the hue of the top of the sky at low chroma, the primary
    // takes the horizon, the secondary (Now tile, verse card) the top of the sky, and the tertiary (reminder card) the horizon hue + 60 degrees
    val (ht, st) = hueSat(top); val (hl, sl) = hueSat(low)
    val sn = (st * .45f).coerceIn(.18f, .34f)
    val sp = (sl * 1.2f + .1f).coerceIn(.55f, .85f)
    val ss = (st * .7f).coerceIn(.3f, .5f)
    val hq = (hl + 60f) % 360f

    val dim = (lum(top) + lum(mid) + lum(low)) / 3f
    val darkW = when (dark) { true -> 1f; false -> 0f; null -> if (dim < .475f) 1f else 0f   // a clean switch: a blend of light and dark made text unreadable }

    fun mixL(dk: Long, lt: Long) = mixRgb(dk.toInt(), lt.toInt(), 1f - darkW).toLong() and 0xFFFFFFFFL
    return Pal(
        skyTop = top.toLong() and 0xFFFFFFFFL, skyMid = mid.toLong() and 0xFFFFFFFFL, skyLow = low.toLong() and 0xFFFFFFFFL,
        bg = mixL(hsl(ht, sn, .07f), hsl(ht, sn, .975f)),
        card = mixL(hsl(ht, sn, .12f), hsl(ht, sn, .93f)),
        on = mixL(hsl(ht, sn * .5f, .90f), hsl(ht, sn * .5f, .10f)),
        mut = mixL(hsl(ht, sn * .8f, .78f), hsl(ht, sn * .8f, .30f)),
        pri = mixL(hsl(hl, sp, .78f), hsl(hl, sp, .30f)),
        onPri = mixL(hsl(hl, sp, .16f), 0xFFFFFFFFL),
        cont = mixL(hsl(hl, .4f, .28f), hsl(hl, .45f, .80f)),
        onCont = mixL(hsl(hl, .4f, .90f), hsl(hl, .4f, .12f)),
        rem = mixL(hsl(hq, .40f, .26f), hsl(hq, .55f, .88f)),
        onRem = mixL(hsl(hq, .65f, .82f), hsl(hq, .70f, .20f)),
    )
}
