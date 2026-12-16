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
        // the day of Arafah (9 Dhul Hijjah) and Ashura (10 Muharram, with the 9th or 11th), and the six days of Shawwal after Eid
        if (month(hToday) == 12 && day(hToday) == 9) add(Reminder("The day of Arafah today", "Fasting the day of Arafah is recommended for those not on Hajj."))
        else if (month(hTomorrow) == 12 && day(hTomorrow) == 9 && now.hour >= 15) add(Reminder("The day of Arafah tomorrow", "Fasting the day of Arafah is recommended for those not on Hajj."))
        if (month(hToday) == 1 && day(hToday) in 9..10) add(Reminder(if (day(hToday) == 10) "Ashura today" else "The 9th of Muharram today", "Fasting Ashura, the 10th, is recommended, with the 9th or the 11th beside it."))
        else if (month(hTomorrow) == 1 && day(hTomorrow) in 9..10 && now.hour >= 15) add(Reminder(if (day(hTomorrow) == 10) "Ashura tomorrow" else "The 9th of Muharram tomorrow", "Fasting Ashura, the 10th, is recommended, with the 9th or the 11th beside it."))
        if (month(hToday) == 10 && day(hToday) in 2..24) add(Reminder("Six days of Shawwal", "Fasting six days in Shawwal after Ramadan is recommended; they need not be in a row."))
        val dow = now.dayOfWeek
        val monThu = { d: DayOfWeek -> d == DayOfWeek.MONDAY || d == DayOfWeek.THURSDAY }
        if (monThu(dow) && allowed(hToday) && now.hour < 18) add(Reminder("A sunnah fast today", "Deeds are presented to Allah on Mondays and Thursdays."))
        else if (monThu(dow.plus(1)) && allowed(hTomorrow) && now.hour >= 15) add(Reminder("A sunnah fast tomorrow", "Deeds are presented to Allah on Mondays and Thursdays."))
    }
}
