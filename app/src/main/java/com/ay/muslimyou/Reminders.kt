package com.ay.muslimyou

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * The Namaz page's fasting reminders: Monday and Thursday (and the evening before), and the white days (13th to 15th of the Hijri month).
 * Nothing shows in Ramadan, on the day of Eid, or on the days of tashreeq (11th to 13th of Dhul Hijjah), when fasting is not allowed.
 * The wording and the days follow the sunnah as commonly taught; unchecked by a scholar, see HANDOVER.md.
 */
internal fun fastReminders(now: LocalDateTime, hijriShift: Int): List<Reminder> {
    if (FastTest.fast || FastTest.white) return buildList {
        if (FastTest.white) add(Reminder("A white day today", "Fasting the 13th, 14th and 15th of the month is recommended."))
        if (FastTest.fast) add(Reminder("A sunnah fast tomorrow", "Deeds are presented to Allah on Mondays and Thursdays."))
    }
    val today = now.toLocalDate()
    fun h(offset: Long) = HijrahDate.from(today.plusDays(offset + hijriShift))
    fun month(d: HijrahDate) = d.get(ChronoField.MONTH_OF_YEAR)
    fun day(d: HijrahDate) = d.get(ChronoField.DAY_OF_MONTH)
    // days on which nobody should fast: all of Ramadan, 1 Shawwal, 10 to 13 Dhul Hijjah
    fun allowed(d: HijrahDate) = !(month(d) == 9 || (month(d) == 10 && day(d) == 1) || (month(d) == 12 && day(d) in 10..13))
    val hToday = h(0); val hTomorrow = h(1)
    return buildList {
        if (allowed(hToday) && day(hToday) in 13..15) add(Reminder("A white day today", "Fasting the 13th, 14th and 15th of the month is recommended."))
        if (allowed(hTomorrow) && day(hTomorrow) in 13..13 && day(hToday) == 12) add(Reminder("White days begin tomorrow", "Fasting the 13th, 14th and 15th of the month is recommended."))
        val dow = now.dayOfWeek
        val monThu = { d: DayOfWeek -> d == DayOfWeek.MONDAY || d == DayOfWeek.THURSDAY }
        if (monThu(dow) && allowed(hToday) && now.hour < 18) add(Reminder("A sunnah fast today", "Deeds are presented to Allah on Mondays and Thursdays."))
        else if (monThu(dow.plus(1)) && allowed(hTomorrow) && now.hour >= 15) add(Reminder("A sunnah fast tomorrow", "Deeds are presented to Allah on Mondays and Thursdays."))
    }
}
