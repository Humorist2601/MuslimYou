package com.ay.muslimyou

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import java.time.DayOfWeek
import java.time.ZonedDateTime

/**
 * Puts the phone on vibrate for a while at each prayer time, then puts the ringer back. It only touches a phone that is ringing normally,
 * and only puts it back if it is still on vibrate, so a choice you make yourself is left alone.
 *
 * In the "settings" preferences: quiet (on or off), quietAfter and quietFor (minutes), quietJumAfter and quietJumFor for Friday's Dhuhr,
 * and quietUntil (when the ringer is due back, 0 when the app has not changed it).
 */
object Silencer {
    val KEYS = listOf("quiet", "quietAfter", "quietFor", "quietJumAfter", "quietJumFor")
    private const val START = 7301
    private const val END = 7302

    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun allowed(c: Context) = c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    private fun pending(c: Context, code: Int, minutes: Int = 0): PendingIntent = PendingIntent.getBroadcast(
        c, code, Intent(c, SilenceReceiver::class.java).putExtra("start", code == START).putExtra("minutes", minutes),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun set(c: Context, atMs: Long, pi: PendingIntent) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi)
        } catch (e: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi) }
    }

    /** Sets the next start, and the end of a silence already running (or ends it, if it is overdue or has been switched off). */
    fun reschedule(context: Context) {
        val c = context.applicationContext
        val p = prefs(c)
        val on = p.getBoolean("quiet", false)
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(c, START))
        val until = p.getLong("quietUntil", 0L)
        if (until > 0L) { if (!on || System.currentTimeMillis() >= until) restore(c) else set(c, until, pending(c, END)) }
        if (!on || !allowed(c)) return
        val now = ZonedDateTime.now()
        val next = Schedule.alertTimes(SettingsStore.load(c), now).filter { it.first != "Sunrise" }.map { (name, t) ->
            val jumuah = name == "Dhuhr" && t.dayOfWeek == DayOfWeek.FRIDAY
            val after = p.getInt(if (jumuah) "quietJumAfter" else "quietAfter", 0)
            val minutes = if (jumuah) p.getInt("quietJumFor", 45) else p.getInt("quietFor", 20)
            // never sooner than a minute after: the azaan and the notification must be heard first
            t.plusMinutes(after.coerceAtLeast(1).toLong()) to minutes
        }.filter { it.first.isAfter(now) }.minByOrNull { it.first } ?: return
        set(c, next.first.toInstant().toEpochMilli(), pending(c, START, next.second))
    }

    fun start(c: Context, minutes: Int) {
        val p = prefs(c)
        if (!p.getBoolean("quiet", false) || !allowed(c) || minutes <= 0) return
        val audio = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        // already quiet by your own choice: leave it, and leave it that way afterwards
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL && p.getLong("quietUntil", 0L) == 0L) return
        try { audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE } catch (e: SecurityException) { return }
        p.edit().putLong("quietUntil", System.currentTimeMillis() + minutes * 60_000L).apply()
    }

    private fun restore(c: Context) {
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(c, END))
        val audio = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.ringerMode == AudioManager.RINGER_MODE_VIBRATE && allowed(c)) {
            try { audio.ringerMode = AudioManager.RINGER_MODE_NORMAL } catch (e: SecurityException) { }
        }
        prefs(c).edit().remove("quietUntil").apply()
    }

    fun end(c: Context) = restore(c)
}

/** The two silencing alarms. Not reachable from other apps. */
class SilenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra("start", false)) Silencer.start(context, intent.getIntExtra("minutes", 0)) else Silencer.end(context)
        Silencer.reschedule(context)
    }
}
