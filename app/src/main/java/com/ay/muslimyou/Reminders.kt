package com.ay.muslimyou

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * The Namaz page's fasting reminders: Monday and Thursday (and the evening before), and the white days (13th to 15th of the Hijri month).
 * Nothing shows in Ramadan, on the day of Eid, or on the days of tashreeq (11th to 13th of Dhul Hijjah), when fasting is not allowed.
 * The wording and the days follow the sunnah as commonly taught; unchecked by a scholar, see HANDOVER.md.
 */
private fun fastDays(now: LocalDateTime, hijriShift: Int, maghrib: LocalTime): List<Reminder> {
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
        if (monThu(dow) && allowed(hToday) && now.toLocalTime().isBefore(maghrib)) add(Reminder("A sunnah fast today", "Deeds are presented to Allah on Mondays and Thursdays."))
        else if (monThu(dow.plus(1)) && allowed(hTomorrow) && now.hour >= 15) add(Reminder("A sunnah fast tomorrow", "Deeds are presented to Allah on Mondays and Thursdays."))
    }
}

// Pages that follow the reminder of the day on every fasting day; unchecked by a scholar, see HANDOVER.md.
internal val fastTips = listOf(
    Reminder("Eat suhoor", "There is blessing in the meal before dawn."),
    Reminder("Break your fast on time", "At Maghrib, with dates or water."),
    Reminder("Guard your tongue", "If someone insults you, say: I am fasting."),
)

/** The fasting card: the reminder (or reminders) of the day, then the tips. Empty when there is nothing to fast. */
internal fun fastReminders(now: LocalDateTime, hijriShift: Int, maghrib: LocalTime): List<Reminder> = fastDays(now, hijriShift, maghrib).let { if (it.isEmpty()) it else it + fastTips }

/** A card that shows only at certain times; [pref] is its switch in Settings, Cards on Namaz. */
internal class TimedCard(val pref: String, val label: String, val reminders: List<Reminder>)

/**
 * The other reminder cards, each for the part of the day or the year it belongs to, worked out from the prayer times and the Hijri date:
 * the last third of the night, Duha, the morning and evening adhkar, witr, the first nine days of Dhul Hijjah, the odd nights of the last
 * ten of Ramadan, and the days of Eid. The wording follows what is commonly taught; unchecked by a scholar, see HANDOVER.md.
 */
internal fun timedCards(s: Settings, now: ZonedDateTime, day: Day): List<TimedCard> = buildList {
    val h = HijrahDate.from(now.toLocalDate().plusDays(s.hijriShift.toLong()))
    val month = h.get(ChronoField.MONTH_OF_YEAR); val dom = h.get(ChronoField.DAY_OF_MONTH)
    val duhaFrom = day.sunrise.plusMinutes(s.afterSunrise.toLong())
    val night = now.isBefore(day.fajr) || !now.isBefore(day.isha)

    // the last third of the night, until Fajr
    Schedule.extras(s, now).firstOrNull { it.label.startsWith("Tahajjud") }?.let { third ->
        if ((!now.isBefore(third.at) && now.isBefore(day.fajr)) || FastTest.shows("cardLastThird")) add(TimedCard("cardLastThird", "Tahajjud reminder", listOf(
            Reminder("The last third of the night", "Allah is near at this hour and answers those who call on Him."),
            Reminder("Pray tahajjud", "Even two rak'ahs. Pray them in pairs."),
            Reminder("Make dua", "Ask for what you need, for yourself and for others."),
            Reminder("Ask for forgiveness", "The believers asked forgiveness in the hours before dawn (51:18)."),
        )))
    }
    // Duha, from the end of the makruh time after sunrise until the one before Dhuhr
    if ((!now.isBefore(duhaFrom) && now.isBefore(day.dhuhr.minusMinutes(s.beforeDhuhr.toLong()))) || FastTest.shows("cardDuha")) add(TimedCard("cardDuha", "Duha reminder", listOf(
        Reminder("Duha prayer", "Pray after the sun has risen well, before Dhuhr."),
        Reminder("Two rak'ahs are enough", "It stands in for the charity owed for every joint of your body."),
    )))
    // adhkar: the morning ones from Fajr until Duha begins, the evening ones from Asr until Isha
    val morning = (!now.isBefore(day.fajr) && now.isBefore(duhaFrom)) || (FastTest.shows("cardAdhkar") && now.isBefore(day.asr))
    val evening = !now.isBefore(day.asr) && now.isBefore(day.isha)
    if (morning || evening || FastTest.shows("cardAdhkar")) add(TimedCard("cardAdhkar", "Adhkar reminder", listOf(
        Reminder(if (morning) "Morning adhkar" else "Evening adhkar", if (morning) "Start the day with the adhkar." else "End the day with the adhkar.", open = "Open", action = { AdhkarOpen.pending = true }),
        Reminder("Ayat al-Kursi", "Recite it morning and evening."),
        Reminder("The three Quls", "Al-Ikhlas, al-Falaq and an-Nas, three times each."),
        Reminder("Subhan Allahi wa bihamdihi", "Say it 100 times."),
    )))
    // witr, from Isha until Fajr
    if (night || FastTest.shows("cardWitr")) add(TimedCard("cardWitr", "Witr reminder", listOf(
        Reminder("Pray witr before you sleep", "Unless you trust yourself to wake for it."),
        Reminder("Witr is an odd number", "One, three, five or more rak'ahs. Allah is Witr and loves the witr."),
    )))
    // the first nine days of Dhul Hijjah
    if ((month == 12 && dom in 1..9) || FastTest.shows("cardHijjah")) add(TimedCard("cardHijjah", "Dhul Hijjah reminder", listOf(
        Reminder("The best days of the year", "No days are better for good deeds."),
        Reminder("Say takbir", "Allahu akbar, aloud, in the mosque, the street and at home."),
        Reminder("Fast, above all Arafah", "Fasting the 9th expiates the sins of the year before and after."),
        Reminder("Give charity", "Give more and do more good in these days."),
    )))
    // the odd nights of the last ten of Ramadan; the night begins at Maghrib, a day ahead of the date
    val qadrNight = if (!now.isBefore(day.maghrib)) dom + 1 else dom
    if ((month == 9 && night && qadrNight in 21..29 && qadrNight % 2 == 1) || FastTest.shows("cardQadr")) add(TimedCard("cardQadr", "Laylat al-Qadr reminder", listOf(
        Reminder("Look for Laylat al-Qadr", "Better than a thousand months. Seek it on the odd nights."),
        Reminder("Pray in the night", "Whoever stands in prayer on it with faith is forgiven."),
        Reminder("Say the dua", "Allahumma innaka afuwwun tuhibbul afwa fa'fu anni."),
        Reminder("Read and give", "Recite the Quran and give charity tonight."),
    )))
    // Eid al-Fitr (1 Shawwal) and Eid al-Adha (10 Dhul Hijjah)
    val fitr = month == 10 && dom == 1
    if (fitr || (month == 12 && dom == 10) || FastTest.shows("cardEid")) add(TimedCard("cardEid", "Eid reminder", listOf(
        Reminder("Eid Mubarak", "Take ghusl and wear your best clothes."),
        Reminder("Before the prayer", if (fitr) "Eat dates and pay zakat al-fitr before the Eid prayer." else "Eat after the Eid prayer, not before it."),
        Reminder("Say takbir", "Say it on the way to the prayer."),
        Reminder("Return another way", "Go by one road and come back by another."),
    )))
}
