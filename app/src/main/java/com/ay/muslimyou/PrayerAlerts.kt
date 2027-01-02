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
import android.app.Service
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.IBinder
import androidx.core.app.ServiceCompat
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
 * The choices live in the "settings" preferences: remind (on or off), remindMode (0 azaan, 1 vibrate, 2 silent, 4 azaan even when the phone is silent), rmm_<Name> (the same for one time only), remindLead (minutes before)
 * and rm_<Name> for each time (Sunrise is off until you turn it on). Azaan is offered only when the recording is in the app
 * (res/raw/azaan.*: the first two takbirs, the same for every prayer); without it the mode falls back to silent.
 */
object PrayerAlerts {
    private const val ALARM_CODE = 7001

    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun on(name: String, c: Context) = prefs(c).getBoolean("rm_$name", name != "Sunrise")

    // the ids are read from R directly: looked up by name against the package name they came back 0 in the nightly build, whose package
    // name has ".nightly" on the end while the resources keep the app's own
    private fun rawId(@Suppress("UNUSED_PARAMETER") c: Context, name: String) = when (name) { "azaan" -> R.raw.azaan; else -> 0 }

    /** Whether the azaan recording is in this build. */
    fun hasAzaan(c: Context) = rawId(c, "azaan") != 0

    /** The azaan, even when the phone is on silent, vibrate or Do Not Disturb. (3 is taken by the early-reminder channel.) */
    const val ALWAYS = 4

    fun isAzaan(mode: Int) = mode == 0 || mode == ALWAYS
    private fun known(mode: Int) = mode in 0..2 || mode == ALWAYS

    /** The mode in use: azaan falls back to silent while there is no recording. */
    fun mode(c: Context): Int = prefs(c).getInt("remindMode", 2).let { if (!known(it) || (isAzaan(it) && !hasAzaan(c))) 2 else it }

    /** The mode for one time: its own choice (rmm_<Name>) if it has one, otherwise the one for all. */
    fun mode(c: Context, name: String): Int {
        val own = prefs(c).getInt("rmm_$name", -1)
        return if (!known(own)) mode(c) else if (isAzaan(own) && !hasAzaan(c)) 2 else own
    }

    private fun pending(c: Context, extras: Intent.() -> Unit = {}): PendingIntent =
        PendingIntent.getBroadcast(c, ALARM_CODE, Intent(c, PrayerAlarmReceiver::class.java).apply(extras), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Cancels the waiting alarm and, when reminders are on, sets one for the next time you asked to be reminded of. */
    fun reschedule(context: Context) {
        Silencer.reschedule(context)      // silencing at prayer time has its own alarms
        DailyAlerts.reschedule(context)   // the daily notifications have their own alarm; put it back at the same moments
        val c = context.applicationContext
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(c))
        val p = prefs(c)
        if (!p.getBoolean("remind", false)) return
        val lead = p.getInt("remindLead", 0)
        val now = ZonedDateTime.now()
        // (when the alarm rings, the prayer, its time, minutes before). With a lead there are two: the early reminder, then the time itself
        val next = Schedule.alertTimes(SettingsStore.load(c), now)
            .filter { on(it.first, c) }
            .flatMap { (n, t) ->
                buildList {
                    if (lead > 0) add(Triple(t.minusMinutes(lead.toLong()), n to t, lead))
                    if (lead == 0 || n != "Sunrise") add(Triple(t, n to t, 0))
                }
            }
            .filter { it.first.isAfter(now) }
            .minByOrNull { it.first } ?: return
        val whenMs = next.first.toInstant().toEpochMilli()
        val pi = pending(c) { putExtra("name", next.second.first); putExtra("at", next.second.second.toInstant().toEpochMilli()); putExtra("lead", next.third) }
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        }
    }

    /** One channel for each way of alerting (a channel's sound and vibration cannot be changed once it exists). */
    private fun channel(c: Context, mode: Int, name: String): String {
        val id = when (mode) { 0 -> "prayer_azaan"; 1 -> "prayer_vibrate4"; EARLY -> "prayer_early3"; else -> "prayer_silent" }
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(id) == null) {
            val label = when (id) { "prayer_azaan" -> "Prayer reminders, azaan"; "prayer_vibrate4" -> "Prayer reminders, vibrate"; "prayer_early3" -> "Prayer reminders, early"; else -> "Prayer reminders, silent" }
            val ch = NotificationChannel(id, label, NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = if (mode == EARLY) "A short buzz before the time of prayer" else "A notification at the time of prayer"
            when (mode) {
                0 -> {
                    val raw = rawId(c, "azaan")
                    ch.setSound(Uri.parse("android.resource://${c.packageName}/$raw"), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    ch.enableVibration(false)
                }
                1 -> {
                    ch.setSound(null, null); ch.enableVibration(true)
                    // the phone's own long notification pulse, three times instead of its two, so a prayer is known without looking
                    ch.vibrationPattern = threeLong()
                }
                // the short one the phone gives a notification with sound when it is on vibrate, as Brief You's articles get
                EARLY -> { ch.setSound(null, null); ch.enableVibration(true); ch.vibrationPattern = shortBuzz() }
                else -> { ch.setSound(null, null); ch.enableVibration(false) }
            }
            nm.createNotificationChannel(ch)
            // the channels with the earlier patterns: a pattern cannot be changed, so they were replaced
            if (mode == 1) { nm.deleteNotificationChannel("prayer_vibrate"); nm.deleteNotificationChannel("prayer_vibrate2"); nm.deleteNotificationChannel("prayer_vibrate3") }
            if (mode == EARLY) { nm.deleteNotificationChannel("prayer_early"); nm.deleteNotificationChannel("prayer_early2") }
        }
        return id
    }

    /** Android's fallback notification vibration (two short pulses). */
    private fun shortBuzz() = systemPattern("config_notificationFallbackVibePattern", longArrayOf(0, 100, 150, 100))

    /** Android's default notification vibration with its last pause and pulse once more. */
    private fun threeLong() = systemPattern("config_defaultNotificationVibePattern", longArrayOf(0, 350, 250, 350)).let { it + it.takeLast(2).toLongArray() }

    /** A vibration pattern read from the phone itself; plain Android's values if it will not say. */
    @SuppressLint("DiscouragedApi")
    private fun systemPattern(resource: String, plain: LongArray): LongArray {
        val res = android.content.res.Resources.getSystem()
        val id = res.getIdentifier(resource, "array", "android")
        val read = if (id == 0) null else runCatching { res.getIntArray(id).map { it.toLong() }.toLongArray() }.getOrNull()
        return if (read != null && read.size >= 4) read else plain
    }

    /** The channel kind for a reminder ahead of the time: one short buzz. */
    private const val EARLY = 3
    private const val NOTIF_BASE = 100
    internal fun notifId(name: String) = ALERT_TIMES.indexOf(name) + NOTIF_BASE

    /** The name a time is called by: Friday's Dhuhr is Jumu'ah, as on the Namaz page. */
    private fun shown(name: String, at: ZonedDateTime) = if (name == "Dhuhr" && at.dayOfWeek == java.time.DayOfWeek.FRIDAY) "Jumu'ah" else name

    /** The notification for one time. [playing] is the one the azaan service holds while the azaan sounds: it has a Stop button and stays. */
    internal fun build(c: Context, name: String, atMs: Long, lead: Int, effMode: Int, playing: Boolean, test: Boolean = false): android.app.Notification {
        val p = prefs(c)
        val fmt = DateTimeFormatter.ofPattern(if (p.getBoolean("h12", false)) "h:mm a" else "HH:mm")
        val time = ZonedDateTime.ofInstant(Instant.ofEpochMilli(atMs), ZoneId.systemDefault()).format(fmt)
        val called = shown(name, ZonedDateTime.ofInstant(Instant.ofEpochMilli(atMs), ZoneId.systemDefault()))
        val title = (when { lead > 0 -> "$called in $lead min"; name == "Sunrise" -> "Sunrise"; else -> "It is now $called time" }).let { if (test) "Test: $it" else it }
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val city = SettingsStore.load(c).placeName
        // the time after this one, for the second line when the notification is opened out
        val after = Schedule.alertTimes(SettingsStore.load(c), ZonedDateTime.ofInstant(Instant.ofEpochMilli(atMs), ZoneId.systemDefault()))
            .firstOrNull { it.second.toInstant().toEpochMilli() > atMs + 60_000 }
        val line = "$time \u00B7 $city"
        val next = if (after != null) "Next: ${shown(after.first, after.second)} at ${after.second.format(fmt)}" else null
        val big = listOfNotNull(line, if (playing) "Playing the azaan" else null, next).joinToString("\n")
        val b = NotificationCompat.Builder(c, channel(c, effMode, name))
            .setGroup("prayer")
            .setSmallIcon(R.drawable.ic_stat_nur)
            .setColor(Tint.appPurple)
            .setContentTitle(title)
            .setContentText(if (playing) "Playing the azaan \u00B7 $time" else line)
            .setStyle(NotificationCompat.BigTextStyle().bigText(big))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            // an early reminder counts down to the time itself in the header (the system keeps it running); at the time there is nothing to count
            .setWhen(atMs).setShowWhen(lead > 0).setUsesChronometer(lead > 0).setChronometerCountDown(lead > 0)
            .setContentIntent(open)
        if (playing) b.addAction(0, "Stop", PendingIntent.getService(c, 7200, Intent(c, AzaanService::class.java).setAction("stop"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setOngoing(true).setOnlyAlertOnce(true)
        // an early reminder goes away at the time itself, so its countdown never runs below zero; the others stay an hour
        else b.setAutoCancel(true).setTimeoutAfter(if (lead > 0) (atMs - System.currentTimeMillis()).coerceAtLeast(1_000L) else 60L * 60 * 1000)
        if (!test) b.addAction(0, "Snooze 5 min", PendingIntent.getBroadcast(c, 7100 + ALERT_TIMES.indexOf(name), Intent(c, PrayerAlarmReceiver::class.java).putExtra("snooze", true).putExtra("name", name).putExtra("at", atMs), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        return b.build()
    }

    /** The next reminder: when it rings and what it is (for Settings). */
    fun next(context: Context): Pair<ZonedDateTime, String>? {
        val c = context.applicationContext
        if (!prefs(c).getBoolean("remind", false)) return null
        val lead = prefs(c).getInt("remindLead", 0)
        val now = ZonedDateTime.now()
        return Schedule.alertTimes(SettingsStore.load(c), now).filter { on(it.first, c) }.flatMap { (n, t) ->
            buildList {
                if (lead > 0) add(t.minusMinutes(lead.toLong()) to "${shown(n, t)} in $lead min")
                if (lead == 0 || n != "Sunrise") add(t to (if (n == "Sunrise") "Sunrise" else "${shown(n, t)} time"))
            }
        }.filter { it.first.isAfter(now) }.minByOrNull { it.first }
    }

    /** The phone is on silent or vibrate, or in Do Not Disturb: the azaan then stays quiet (an alarm sound would not by itself). */
    fun muted(c: Context): Boolean {
        val filter = c.getSystemService(NotificationManager::class.java).currentInterruptionFilter
        return c.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            (filter != NotificationManager.INTERRUPTION_FILTER_ALL && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
    }

    /**
     * Sends a test of the next prayer. With the azaan chosen it goes the way the real one does, by an alarm ten seconds from now, so
     * it can be heard with the app closed and the phone locked; otherwise the notification comes at once, without sound.
     */
    @SuppressLint("MissingPermission")
    fun test(context: Context) {
        val c = context.applicationContext
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val (name, at) = Schedule.alertTimes(SettingsStore.load(c), ZonedDateTime.now()).first { it.second.isAfter(ZonedDateTime.now()) }
        val m = mode(c)
        val atMs = at.toInstant().toEpochMilli()
        if (!isAzaan(m)) { NotificationManagerCompat.from(c).notify(199, build(c, name, atMs, 0, m, false, test = true)); return }
        val pi = PendingIntent.getBroadcast(c, 7003, Intent(c, PrayerAlarmReceiver::class.java).putExtra("test", true).putExtra("name", name).putExtra("at", atMs), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val whenMs = System.currentTimeMillis() + 10_000L
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        } catch (e: SecurityException) { am.set(AlarmManager.RTC_WAKEUP, whenMs, pi) }
    }

    /** The test alarm rang: the azaan as at prayer time, or one vibration-only notification when the phone is muted. */
    @SuppressLint("MissingPermission")
    fun ringTest(c: Context, name: String, atMs: Long) {
        if (mode(c) == ALWAYS || !muted(c)) {
            try {
                ContextCompat.startForegroundService(c, Intent(c, AzaanService::class.java).putExtra("name", name).putExtra("at", atMs).putExtra("test", true))
                return
            } catch (e: Exception) { }
        }
        NotificationManagerCompat.from(c).notify(199, build(c, name, atMs, 0, 1, false, test = true))
    }

    @SuppressLint("MissingPermission")
    fun show(c: Context, name: String, atMs: Long, lead: Int, quiet: Boolean = false) {
        val p = prefs(c)
        if (!p.getBoolean("remind", false) || !on(name, c)) return
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val m = mode(c, name)
        // the azaan sounds only at the time itself (not on an early reminder or a snooze) and not at sunrise
        val azaanNow = isAzaan(m) && lead == 0 && !quiet && name != "Sunrise"
        // the time itself is a new notification, not an update of the early one
        if (lead == 0) NotificationManagerCompat.from(c).cancel(notifId(name))
        val muted = m != ALWAYS && muted(c)
        if (azaanNow && !muted) {
            // played in full by a service, with a Stop button: a notification's own sound is cut short by Android
            try {
                ContextCompat.startForegroundService(c, Intent(c, AzaanService::class.java).putExtra("name", name).putExtra("at", atMs))
                return
            } catch (e: Exception) { /* not allowed right now: the notification with its own sound below */ }
        }
        // silent stays silent; ahead of the time (and a snoozed azaan) is one vibration; at the time, a longer pattern or the azaan
        // the last azaan case is the fallback when the service could not start; sunrise has no azaan
        val kind = when { m == 2 -> 2; lead > 0 || (isAzaan(m) && quiet) -> EARLY; isAzaan(m) -> if (muted || name == "Sunrise") 1 else 0; else -> m }
        NotificationManagerCompat.from(c).notify(notifId(name), build(c, name, atMs, lead, kind, false))
    }
}

/** Plays the azaan to the end as a foreground service (so Android does not cut it), with its notification showing Stop and Snooze. */
class AzaanService : Service() {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var name: String? = null
    private var at = 0L
    private var test = false

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = intent?.getStringExtra("name")
        if (intent?.action == "stop" || n == null) { finish(); return START_NOT_STICKY }
        release()
        name = n; at = intent.getLongExtra("at", 0L); test = intent.getBooleanExtra("test", false)
        ServiceCompat.startForeground(
            this, PrayerAlerts.notifId(n), PrayerAlerts.build(this, n, at, 0, 2, true, test),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0,
        )
        try {
            // an alarm sound: Android 17 silently drops any other kind started from the background
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attrs).build().also { am.requestAudioFocus(it) }
            val fd = resources.openRawResourceFd(R.raw.azaan)
            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); fd.close()
                setOnCompletionListener { finish() }
                setOnErrorListener { _, _, _ -> finish(); true }
                prepare(); start()
            }
        } catch (e: Exception) { finish() }
        return START_NOT_STICKY
    }

    private fun release() {
        try { player?.release() } catch (e: Exception) { }
        player = null
        focus?.let { try { (getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(it) } catch (e: Exception) { } }
        focus = null
    }

    /** The azaan is over (or stopped): the sound goes, and the notification stays as an ordinary one you can swipe away. */
    @SuppressLint("MissingPermission")
    private fun finish() {
        release()
        val n = name
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        if (n != null) NotificationManagerCompat.from(this).notify(PrayerAlerts.notifId(n), PrayerAlerts.build(this, n, at, 0, 2, false, test))
        stopSelf()
    }

    override fun onDestroy() { release(); super.onDestroy() }
}

/** Takes the notification away and shows it again in five minutes. */
internal fun snoozeAlert(c: Context, name: String, atMs: Long) {
    c.stopService(Intent(c, AzaanService::class.java))
    NotificationManagerCompat.from(c).cancel(PrayerAlerts.notifId(name))
    // a reminder is at most 15 minutes early: a time further off than that is not one to snooze (it would come back as "Fajr in 628 min")
    if (atMs - System.currentTimeMillis() > 20 * 60_000L) return
    val whenMs = System.currentTimeMillis() + 5 * 60_000L
    // the notification for the time itself is already coming by then: a snooze would only cover it with a quieter one
    if (name != "Sunrise" && c.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("remindLead", 0) > 0 && atMs > System.currentTimeMillis() && whenMs >= atMs - 60_000L) return
    val left = ((atMs - whenMs + 59_999L) / 60_000L).toInt().coerceAtLeast(0)
    val pi = PendingIntent.getBroadcast(c, 7002, Intent(c, PrayerAlarmReceiver::class.java).putExtra("name", name).putExtra("at", atMs).putExtra("lead", left).putExtra("quiet", true), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    try {
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
    } catch (e: SecurityException) { am.set(AlarmManager.RTC_WAKEUP, whenMs, pi) }
}

/** The alarm: shows the notification, then sets the next alarm. Not reachable from other apps. */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name")
        if (intent.getBooleanExtra("test", false)) { if (name != null) PrayerAlerts.ringTest(context, name, intent.getLongExtra("at", 0L)); return }
        if (intent.getBooleanExtra("snooze", false)) { if (name != null) snoozeAlert(context, name, intent.getLongExtra("at", 0L)); return }
        if (name != null) PrayerAlerts.show(context, name, intent.getLongExtra("at", 0L), intent.getIntExtra("lead", 0), intent.getBooleanExtra("quiet", false))
        PrayerAlerts.reschedule(context)
    }
}

/** After a restart, an update of the app, or a change of time or time zone: puts the alarm back. It only reschedules. */
class PrayerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = PrayerAlerts.reschedule(context)
}

/** Plays an azaan inside Settings so you can hear it: one at a time, at the media volume, until it ends or you stop it. */
object AzaanPreview {
    /** -1 nothing, 0 the azaan, 1 the Fajr azaan. */
    var playing by androidx.compose.runtime.mutableIntStateOf(-1); private set
    var seconds by androidx.compose.runtime.mutableIntStateOf(0); private set
    var length by androidx.compose.runtime.mutableIntStateOf(0); private set
    private var mp: MediaPlayer? = null

    fun toggle(c: Context, which: Int) {
        val again = playing == which
        stop()
        if (again) return
        try {
            val fd = c.resources.openRawResourceFd(R.raw.azaan)
            mp = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); fd.close()
                setOnCompletionListener { stop() }
                setOnErrorListener { _, _, _ -> stop(); true }
                prepare(); start()
            }
            length = (mp?.duration ?: 0) / 1000; seconds = 0; playing = which
        } catch (e: Exception) { stop() }
    }

    /** Follows the sound; also ends the preview if the player stopped without saying so (the clip's end), so the button goes back. */
    fun tick() {
        val m = mp ?: return
        try { if (!m.isPlaying) stop() else seconds = m.currentPosition / 1000 } catch (e: Exception) { stop() }
    }

    fun stop() {
        try { mp?.release() } catch (e: Exception) { }
        mp = null; playing = -1; seconds = 0
    }
}
