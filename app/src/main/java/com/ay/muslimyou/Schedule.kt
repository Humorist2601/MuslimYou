package com.ay.muslimyou

import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

enum class Prayer(val label: String) { Fajr("Fajr"), Dhuhr("Dhuhr"), Asr("Asr"), Maghrib("Maghrib"), Isha("Isha") }

/** Where the day stands, worked out from the times and the clock. */
data class Moment(
    val day: Day,
    /** What the countdown counts to, and when. */
    val nextName: String,
    val nextAt: ZonedDateTime,
    /** The prayer whose time it is now (none between sunrise and Dhuhr). */
    val current: Prayer?,
    /** The next of the five prayers. */
    val nextPrayer: Prayer,
    val makruhUntil: ZonedDateTime?,
    val phase: Phase,
) {
    fun at(p: Prayer): ZonedDateTime = when (p) {
        Prayer.Fajr -> day.fajr; Prayer.Dhuhr -> day.dhuhr; Prayer.Asr -> day.asr
        Prayer.Maghrib -> day.maghrib; Prayer.Isha -> day.isha
    }
}

object Schedule {
    internal fun dayFor(s: Settings, date: java.time.LocalDate, zone: ZoneId) =
        PrayerTimes.day(date, s.lat, s.lng, zone, s.method, s.hanafi, s.highLat).let {
            it.copy(
                fajr = it.fajr.plusMinutes(s.fajrAdj.toLong()), dhuhr = it.dhuhr.plusMinutes(s.dhuhrAdj.toLong()), asr = it.asr.plusMinutes(s.asrAdj.toLong()),
                maghrib = it.maghrib.plusMinutes(s.maghribAdj.toLong()), isha = it.isha.plusMinutes(s.ishaAdj.toLong()),
            )
        }

    /** Every time that can have a reminder, today's and tomorrow's, in order (the five prayers and sunrise). */
    fun alertTimes(s: Settings, now: ZonedDateTime): List<Pair<String, ZonedDateTime>> {
        val zone = now.zone
        return listOf(now.toLocalDate(), now.toLocalDate().plusDays(1)).flatMap { d ->
            val x = dayFor(s, d, zone)
            listOf("Fajr" to x.fajr, "Sunrise" to x.sunrise, "Dhuhr" to x.dhuhr, "Asr" to x.asr, "Maghrib" to x.maghrib, "Isha" to x.isha)
        }
    }

    fun moment(s: Settings, now: ZonedDateTime): Moment {
        val zone = now.zone
        val today = dayFor(s, now.toLocalDate(), zone)
        val tomorrow = dayFor(s, now.toLocalDate().plusDays(1), zone)

        val events = listOf(
            "Fajr" to today.fajr, "Sunrise" to today.sunrise, "Dhuhr" to today.dhuhr, "Asr" to today.asr,
            "Maghrib" to today.maghrib, "Isha" to today.isha, "Fajr" to tomorrow.fajr,
        )
        val next = events.first { it.second.isAfter(now) }

        val current: Prayer? = when {
            now.isBefore(today.fajr) -> Prayer.Isha            // after midnight, still last night's Isha
            now.isBefore(today.sunrise) -> Prayer.Fajr
            now.isBefore(today.dhuhr) -> null
            now.isBefore(today.asr) -> Prayer.Dhuhr
            now.isBefore(today.maghrib) -> Prayer.Asr
            now.isBefore(today.isha) -> Prayer.Maghrib
            else -> Prayer.Isha
        }
        val nextPrayer = when {
            now.isBefore(today.fajr) -> Prayer.Fajr
            now.isBefore(today.dhuhr) -> Prayer.Dhuhr
            now.isBefore(today.asr) -> Prayer.Asr
            now.isBefore(today.maghrib) -> Prayer.Maghrib
            now.isBefore(today.isha) -> Prayer.Isha
            else -> Prayer.Fajr
        }

        val windows = listOf(
            today.sunrise to today.sunrise.plusMinutes(s.afterSunrise.toLong()),
            today.dhuhr.minusMinutes(s.beforeDhuhr.toLong()) to today.dhuhr,
            today.maghrib.minusMinutes(s.beforeSunset.toLong()) to today.maghrib,
        )
        val makruh = windows.firstOrNull { !now.isBefore(it.first) && now.isBefore(it.second) }?.second

        val phase = when {
            now.isBefore(today.fajr) -> Phase.Night
            now.isBefore(today.sunrise) -> Phase.Fajr
            now.isBefore(today.asr) -> Phase.Morning
            now.isBefore(today.maghrib) -> Phase.Afternoon
            now.isBefore(today.isha) -> Phase.Dusk
            else -> Phase.Night
        }
        return Moment(today, next.first, next.second, current, nextPrayer, makruh, phase)
            
    }

    /**
     * The time of day on the mock-up's sky clock (Fajr 332, sunrise 420, Dhuhr 720, Asr 922, Maghrib 1020, Isha 1108),
     * stretched so each part of the sky lands on the real prayer time.
     */
    fun skyMinute(day: Day, now: ZonedDateTime): Float {
        val marks = listOf(
            day.isha.minusDays(1) to -332f, day.fajr to 332f, day.sunrise to 420f, day.dhuhr to 720f,
            day.asr to 922f, day.maghrib to 1020f, day.isha to 1108f, day.fajr.plusDays(1) to 1772f,
        )
        val i = marks.indexOfLast { !it.first.isAfter(now) }.coerceIn(0, marks.size - 2)
        val (a, b) = marks[i] to marks[i + 1]
        val span = Duration.between(a.first, b.first).seconds.toFloat()
        val f = (Duration.between(a.first, now).seconds / span).coerceIn(0f, 1f)
        return a.second + (b.second - a.second) * f
    }

    /** An extra time shown under the five prayers; [red] marks a time when prayer is not allowed. */
    data class Extra(val label: String, val at: ZonedDateTime, val red: Boolean = false)

    /**
     * The other times of the day: Ishraq, Duha, Zawal and, for the night now in progress or coming, the last third (Tahajjud)
     * and the middle of the night. Worked out from the same times as the prayers, so no internet is needed.
     */
    fun extras(s: Settings, now: ZonedDateTime): List<Extra> {
        val zone = now.zone
        val date = now.toLocalDate()
        val today = dayFor(s, date, zone)
        // the night that matters: last night until Fajr, then tonight
        val (evening, dawn) = if (now.isBefore(today.fajr)) dayFor(s, date.minusDays(1), zone).maghrib to today.fajr
        else today.maghrib to dayFor(s, date.plusDays(1), zone).fajr
        val night = Duration.between(evening, dawn)
        val dayLen = Duration.between(today.sunrise, today.maghrib)
        return listOf(
            Extra("Tahajjud, last third", dawn.minus(night.dividedBy(3))),
            Extra("Ishraq", today.sunrise.plusMinutes(s.afterSunrise.toLong())),
            Extra("Duha", today.sunrise.plus(dayLen.dividedBy(4))),
            Extra("Zawal, no prayer", today.dhuhr.minusMinutes(s.beforeDhuhr.toLong()), red = true),
            Extra("Awwabin", today.maghrib.plusMinutes(20)),
            Extra("Islamic midnight", evening.plus(night.dividedBy(2))),
        )
    }

    /** Whole minutes left, counting a started minute as a full one. */
    fun minutesLeft(now: ZonedDateTime, at: ZonedDateTime): Long {
        val s = Duration.between(now, at).seconds
        return if (s <= 0) 0 else (s + 59) / 60
    }
}
