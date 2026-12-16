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
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** The times that can have a reminder, in the order they are listed in Settings. */
val ALERT_TIMES = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

/**
 * Prayer reminders. Only the next one is ever scheduled: when its alarm fires the notification is shown and the one after it is set, so
 * there is one alarm at a time. The alarm is put back when the app opens, when Settings change, and after a restart or a change of
 * time or time zone ([PrayerBootReceiver]). Nothing leaves the phone.
 *
 * The choices live in the "settings" preferences: remind (on or off), remindMode (0 azaan, 1 vibrate, 2 silent), remindLead (minutes before)
 * and rm_<Name> for each time (Sunrise is off until you turn it on). Azaan is offered only when the recording is in the app
 * (res/raw/azaan.*, and res/raw/azaan_fajr.* for Fajr); without it the mode falls back to silent.
 */
object PrayerAlerts {
    private const val ALARM_CODE = 7001

    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun on(name: String, c: Context) = prefs(c).getBoolean("rm_$name", name != "Sunrise")

    private fun rawId(c: Context, name: String) = c.resources.getIdentifier(name, "raw", c.packageName)

    /** Whether the azaan recording is in this build. */
    fun hasAzaan(c: Context) = rawId(c, "azaan") != 0

    /** The mode in use: azaan falls back to silent while there is no recording. */
    fun mode(c: Context): Int = prefs(c).getInt("remindMode", 2).let { if (it == 0 && !hasAzaan(c)) 2 else it.coerceIn(0, 2) }

    private fun pending(c: Context, extras: Intent.() -> Unit = {}): PendingIntent =
        PendingIntent.getBroadcast(c, ALARM_CODE, Intent(c, PrayerAlarmReceiver::class.java).apply(extras), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Cancels the waiting alarm and, when reminders are on, sets one for the next time you asked to be reminded of. */
    fun reschedule(context: Context) {
        val c = context.applicationContext
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(c))
        val p = prefs(c)
        if (!p.getBoolean("remind", false)) return
        val lead = p.getInt("remindLead", 0)
        val now = ZonedDateTime.now()
        val next = Schedule.alertTimes(SettingsStore.load(c), now)
            .filter { on(it.first, c) }
            .map { it to it.second.minusMinutes(lead.toLong()) }
            .filter { it.second.isAfter(now) }
            .minByOrNull { it.second } ?: return
        val whenMs = next.second.toInstant().toEpochMilli()
        val pi = pending(c) { putExtra("name", next.first.first); putExtra("at", next.first.second.toInstant().toEpochMilli()); putExtra("lead", lead) }
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        }
    }

    /** One channel for each way of alerting (a channel's sound and vibration cannot be changed once it exists). */
    private fun channel(c: Context, mode: Int, name: String): String {
        val fajrOwn = mode == 0 && name == "Fajr" && rawId(c, "azaan_fajr") != 0
        val id = when { fajrOwn -> "prayer_azaan_fajr"; mode == 0 -> "prayer_azaan"; mode == 1 -> "prayer_vibrate"; else -> "prayer_silent" }
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(id) == null) {
            val label = when (id) { "prayer_azaan_fajr" -> "Prayer reminders, Fajr azaan"; "prayer_azaan" -> "Prayer reminders, azaan"; "prayer_vibrate" -> "Prayer reminders, vibrate"; else -> "Prayer reminders, silent" }
            val ch = NotificationChannel(id, label, NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = "A notification at the time of prayer"
            when (mode) {
                0 -> {
                    val raw = rawId(c, if (fajrOwn) "azaan_fajr" else "azaan")
                    ch.setSound(Uri.parse("android.resource://${c.packageName}/$raw"), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    ch.enableVibration(false)
                }
                1 -> { ch.setSound(null, null); ch.enableVibration(true); ch.vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 400) }
                else -> { ch.setSound(null, null); ch.enableVibration(false) }
            }
            nm.createNotificationChannel(ch)
        }
        return id
    }

    @SuppressLint("MissingPermission")
    fun show(c: Context, name: String, atMs: Long, lead: Int) {
        val p = prefs(c)
        if (!p.getBoolean("remind", false) || !on(name, c)) return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val time = ZonedDateTime.ofInstant(Instant.ofEpochMilli(atMs), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(if (p.getBoolean("h12", false)) "h:mm a" else "HH:mm"))
        val title = when { lead > 0 -> "$name in $lead min"; name == "Sunrise" -> "Sunrise"; else -> "$name time" }
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, channel(c, mode(c), name))
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText("$time in ${SettingsStore.load(c).placeName}")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setTimeoutAfter(60L * 60 * 1000)
            .build()
        NotificationManagerCompat.from(c).notify(ALERT_TIMES.indexOf(name) + 100, n)
    }
}

/** The alarm: shows the notification, then sets the next alarm. Not reachable from other apps. */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name")
        if (name != null) PrayerAlerts.show(context, name, intent.getLongExtra("at", 0L), intent.getIntExtra("lead", 0))
        PrayerAlerts.reschedule(context)
    }
}

/** After a restart, an update of the app, or a change of time or time zone: puts the alarm back. It only reschedules. */
class PrayerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = PrayerAlerts.reschedule(context)
}
