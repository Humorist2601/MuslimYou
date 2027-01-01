package com.ay.muslimyou

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * The daily notifications: the verse of the day (after Fajr), the hadith of the day (after Dhuhr) and a notification for each reminder card.
 * Like [PrayerAlerts], only the next one is ever scheduled: when its alarm fires it is shown and the one after it is set. What a reminder says
 * is what its card on the Namaz page says (the card's first page), worked out for the moment it fires, so a card that would not show then sends
 * nothing. The switches live in the "settings" preferences as nt_<key>. Wording follows the cards; unchecked by a scholar, see HANDOVER.md.
 */
object DailyAlerts {
    private const val ALARM_CODE = 7003
    private const val AFTER_PRAYER = 20L   // minutes after Fajr or Dhuhr for the verse and the hadith

    /** The switches, in the order of the Settings page. */
    val KEYS = listOf("verse", "hadith", "friday", "fast", "cardLastThird", "cardDuha", "cardAdhkar", "cardWitr", "cardHijjah", "cardQadr", "cardEid")
    private val ON_BY_DEFAULT = setOf("friday", "fast")

    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun on(c: Context, key: String) = prefs(c).getBoolean("nt_$key", key in ON_BY_DEFAULT)
    fun defaultOn(key: String) = key in ON_BY_DEFAULT

    private class Trigger(val key: String, val at: ZonedDateTime, val kind: Int = 0)

    /** Every notification that could fire in the next ten days, in the order of their keys, for the switches that are on. */
    private fun triggers(c: Context, s: Settings, from: ZonedDateTime): List<Trigger> = buildList {
        val zone = from.zone
        fun lastThird(d: java.time.LocalDate) {
            if (on(c, "cardLastThird")) Schedule.extras(s, d.atTime(12, 0).atZone(zone)).firstOrNull { it.label.startsWith("Tahajjud") }?.let { add(Trigger("cardLastThird", it.at)) }
        }
        lastThird(from.toLocalDate().minusDays(1))   // after midnight, tonight's last third belongs to yesterday's evening
        for (i in 0..9) {
            val d = from.toLocalDate().plusDays(i.toLong())
            val x = Schedule.dayFor(s, d, zone)
            fun put(key: String, at: ZonedDateTime, kind: Int = 0) { if (on(c, key)) add(Trigger(key, at, kind)) }
            put("verse", x.fajr.plusMinutes(AFTER_PRAYER))
            put("hadith", x.dhuhr.plusMinutes(AFTER_PRAYER))
            if (d.dayOfWeek == DayOfWeek.FRIDAY) put("friday", x.sunrise.plusMinutes(1))   // a minute after, clear of the sunrise alert
            put("fast", x.fajr.minusMinutes(45), 0)       // before dawn, for a fast today
            put("fast", x.isha.plusMinutes(1), 1)           // in the evening, for a fast tomorrow; a minute after the Isha alert
            lastThird(d)
            put("cardDuha", x.sunrise.plusMinutes(s.afterSunrise.toLong() + 1))
            put("cardAdhkar", x.fajr.plusMinutes(15), 0)
            put("cardAdhkar", x.asr.plusMinutes(30), 1)
            put("cardWitr", x.isha.plusMinutes(60))
            put("cardHijjah", x.fajr.plusMinutes(30))
            put("cardQadr", x.isha.plusMinutes(10))
            put("cardEid", x.fajr.plusMinutes(30))
        }
    }.filter { it.at.isAfter(from) }.filter { content(c, s, it) != null }

    /** Title, text and the label under the app name; null when the reminder has nothing to say at that moment. */
    private fun content(c: Context, s: Settings, t: Trigger): Triple<String, String, String>? {
        val date = t.at.toLocalDate()
        return when (t.key) {
            "verse" -> Daily.verse(c, date).let { Triple("${it.surahName} ${it.ref}", it.english, "Verse of the day") }
            "hadith" -> Daily.hadith(c, date).let { Triple(it.source, it.english, "Hadith of the day") }
            "friday" -> fridayFirst().let { Triple(it.title, it.note, "Friday reminder") }
            "fast" -> fastReminders(t.at.toLocalDateTime(), s.hijriShift, Schedule.dayFor(s, date, t.at.zone).maghrib.toLocalTime()).filter { it !in fastTips }
                // the six days of Shawwal are told once, on the 2nd; later days keep the Monday and Thursday notices
                .filter { it.title != "Six days of Shawwal" || HijrahDate.from(date.plusDays(s.hijriShift.toLong())).get(ChronoField.DAY_OF_MONTH) == 2 }
                .filter { if (t.kind == 1) it.title.contains("tomorrow", true) else !it.title.contains("tomorrow", true) }
                .firstOrNull()?.let { Triple(it.title, it.note, "Fasting reminder") }
            else -> timedCards(s, t.at, Schedule.dayFor(s, date, t.at.zone)).firstOrNull { it.pref == t.key }
                ?.let { card -> card.reminders[0].let { Triple(it.title, it.note, card.label) } }
        }
    }

    /** Cancels the waiting alarm and sets one for the next notification that is on. Safe to call at any time. */
    fun reschedule(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(c))
        if (KEYS.none { on(c, it) }) return
        val s = SettingsStore.load(c)
        val now = ZonedDateTime.now()
        val floor = maxOf(now.toInstant().toEpochMilli(), prefs(c).getLong("ntLast", 0L))
        val next = try { triggers(c, s, now).filter { it.at.toInstant().toEpochMilli() > floor }.minByOrNull { it.at } } catch (e: Exception) { null }
        if (next == null) {
            // nothing in the next ten days (only a rare reminder is on): wake in a week, without showing anything, and look again
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000, pending(c) { putExtra("wake", true) })
            return
        }
        val at = next.at.toInstant().toEpochMilli()
        val pi = pending(c) { putExtra("key", next.key); putExtra("kind", next.kind); putExtra("at", at) }
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
    }

    private fun pending(c: Context, extras: Intent.() -> Unit = {}): PendingIntent =
        PendingIntent.getBroadcast(c, ALARM_CODE, Intent(c, DailyAlarmReceiver::class.java).apply(extras), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** One channel each for the verse, the hadith and the reminders, so each can be set up on its own in Android. */
    private fun channel(c: Context, key: String): String {
        val (id, label, about) = when (key) {
            "verse" -> Triple("daily_verse", "Verse of the day", "One verse of the Quran each day")
            "hadith" -> Triple("daily_hadith", "Hadith of the day", "One hadith each day")
            else -> Triple("daily_reminders", "Reminders", "Friday, fasting and the other reminder cards")
        }
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.deleteNotificationChannel("daily") // the single channel these used to share
        if (nm.getNotificationChannel(id) == null) {
            val ch = NotificationChannel(id, label, NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = about
            ch.setSound(null, null); ch.enableVibration(false)
            nm.createNotificationChannel(ch)
        }
        return id
    }

    private fun granted(c: Context) = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Shows one notification now. A test says so in its title and always has something to show. */
    @SuppressLint("MissingPermission")
    private fun post(c: Context, s: Settings, t: Trigger, test: Boolean = false) {
        if (!granted(c)) return
        val (title, text, label) = content(c, s, t) ?: if (test) Triple("A reminder", "This is how a reminder looks.", "Reminder") else return
        val open = PendingIntent.getActivity(
            c, 7300 + KEYS.indexOf(t.key),
            Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("open", t.key).putExtra("day", t.at.toLocalDate().toEpochDay()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(c, channel(c, t.key))
            .setGroup("daily_${t.key}") // its own group, so Android does not fold it under a prayer time
            .setSmallIcon(R.drawable.ic_stat_nur).setColor(Tint.appPurple)
            .setContentTitle(if (test) "Test: $title" else title).setContentText(text).setSubText(label)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open).setAutoCancel(true).setTimeoutAfter(12L * 60 * 60 * 1000)
            .build()
        NotificationManagerCompat.from(c).notify(300 + KEYS.indexOf(t.key) * 2 + t.kind + if (test) 40 else 0, n)
    }

    /** Sends one now, to see how it looks and that notifications work. */
    fun test(c: Context, key: String) = post(c, SettingsStore.load(c), Trigger(key, ZonedDateTime.now()), test = true)

    /** The next daily notification: when it comes and what it is. */
    fun next(c: Context): Pair<ZonedDateTime, String>? {
        if (KEYS.none { on(c, it) }) return null
        val s = SettingsStore.load(c)
        val t = try { triggers(c, s, ZonedDateTime.now()).minByOrNull { it.at } } catch (e: Exception) { null } ?: return null
        return t.at to (content(c, s, t)?.third ?: t.key)
    }

    /** Shows the notification the alarm was set for (and any other due in the same two minutes), then sets the next alarm. */
    @SuppressLint("MissingPermission")
    internal fun fire(c: Context, key: String, kind: Int, atMs: Long) {
        val s = SettingsStore.load(c)
        val zone = ZoneId.systemDefault()
        val granted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        prefs(c).edit().putLong("ntLast", atMs + 120_000L).apply()
        if (granted) {
            val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(atMs - 1_000L), zone)
            val due = (triggers(c, s, now).filter { it.at.toInstant().toEpochMilli() in atMs..(atMs + 120_000L) } + Trigger(key, ZonedDateTime.ofInstant(Instant.ofEpochMilli(atMs), zone), kind))
                .distinctBy { it.key + it.kind }
            for (t in due) post(c, s, t)
        }
        reschedule(c)
    }
}

/** The alarm for a daily notification. Not reachable from other apps. */
class DailyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra("key") ?: return DailyAlerts.reschedule(context)
        DailyAlerts.fire(context, key, intent.getIntExtra("kind", 0), intent.getLongExtra("at", System.currentTimeMillis()))
    }
}
