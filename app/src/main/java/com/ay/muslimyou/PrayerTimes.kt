package com.ay.muslimyou

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.floor

/** How the Fajr and Isha angles are chosen. */
enum class Method(val label: String, val fajr: Double, val isha: Double, val ishaMinutesAfterMaghrib: Int = 0) {
    Karachi("University of Islamic Sciences, Karachi", 18.0, 18.0),
    MuslimWorldLeague("Muslim World League", 18.0, 17.0),
    Isna("Islamic Society of North America", 15.0, 15.0),
    Egyptian("Egyptian General Authority", 19.5, 17.5),
    UmmAlQura("Umm al-Qura, Makkah", 18.5, 0.0, 90),
}

/** One day's times, as moments in the zone they were worked out for. */
data class Day(
    val fajr: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val dhuhr: ZonedDateTime,
    val asr: ZonedDateTime,
    val maghrib: ZonedDateTime,
    val isha: ZonedDateTime,
)

/** Prayer times worked out on the phone (the method used by praytimes.org); no internet needed. */
object PrayerTimes {
    fun day(date: LocalDate, lat: Double, lng: Double, zone: ZoneId, method: Method, hanafi: Boolean, highLat: Int = 0): Day {
        val tz = zone.rules.getOffset(date.atTime(12, 0).atZone(zone).toInstant()).totalSeconds / 3600.0
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - lng / 360.0

        fun decl(t: Double) = sunPosition(jd + t).first
        fun midDay(t: Double) = fixHour(12 - sunPosition(jd + t).second)
        fun angleTime(angle: Double, t: Double, before: Boolean): Double {
            val d = decl(t)
            val v = arccos((-sin(angle) - sin(d) * sin(lat)) / (cos(d) * cos(lat))) / 15
            return midDay(t) + if (before) -v else v
        }
        fun asrTime(t: Double): Double {
            val factor = if (hanafi) 2.0 else 1.0
            val angle = -arccot(factor + tan(abs(lat - decl(t))))
            return angleTime(angle, t, false)
        }

        val shift = tz - lng / 15
        var fajr = angleTime(method.fajr, 5 / 24.0, true) + shift
        val sunrise = angleTime(0.833, 6 / 24.0, true) + shift
        val dhuhr = midDay(12 / 24.0) + shift
        val asr = asrTime(13 / 24.0) + shift
        val maghrib = angleTime(0.833, 18 / 24.0, false) + shift
        var isha = if (method.ishaMinutesAfterMaghrib > 0) maghrib + method.ishaMinutesAfterMaghrib / 60.0
        else angleTime(method.isha, 18 / 24.0, false) + shift

        // Far from the equator in summer the sun may not sink far enough, so Fajr and Isha would be wrong: they are then kept within a share
        // of the night (the praytimes.org rules). Nowhere near the equator's usual latitudes does this change anything.
        if (highLat != 0) {
            val night = fixHour(sunrise - maghrib)
            fun portion(angle: Double) = when (highLat) { 1 -> 0.5; 2 -> 1 / 7.0; else -> angle / 60.0 } * night
            if (fixHour(sunrise - fajr) > portion(method.fajr)) fajr = sunrise - portion(method.fajr)
            if (method.ishaMinutesAfterMaghrib == 0 && fixHour(isha - maghrib) > portion(method.isha)) isha = maghrib + portion(method.isha)
        }

        // Whole minutes, rounded to the safe side: Fajr and sunrise down (never late for the start of fasting), Maghrib and Isha up (never early for breaking the fast)
        fun at(h: Double, mode: Int = 0): ZonedDateTime = date.atStartOfDay(zone).plusMinutes(
            when (mode) { -1 -> floor(h * 60 + 1e-6).toLong(); 1 -> kotlin.math.ceil(h * 60 - 1e-6).toLong(); else -> Math.round(h * 60) }
        )
        return Day(at(fajr, -1), at(sunrise, -1), at(dhuhr), at(asr), at(maghrib, 1), at(isha, 1))
    }

    private fun rad(d: Double) = Math.toRadians(d)
    private fun sin(d: Double) = kotlin.math.sin(rad(d))
    private fun cos(d: Double) = kotlin.math.cos(rad(d))
    private fun tan(d: Double) = kotlin.math.tan(rad(d))
    private fun arccos(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun arcsin(x: Double) = Math.toDegrees(asin(x))
    private fun arccot(x: Double) = Math.toDegrees(atan(1 / x))
    private fun fix(a: Double, m: Double) = a - m * floor(a / m)
    private fun fixHour(a: Double) = fix(a, 24.0)

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    /** The sun's declination (degrees) and the equation of time (hours). */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sin(g) + 0.020 * sin(2 * g), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15)
        return arcsin(sin(e) * sin(l)) to (q / 15 - ra)
    }
}
