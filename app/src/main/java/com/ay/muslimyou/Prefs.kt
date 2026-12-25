package com.ay.muslimyou

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue

/**
 * The choices made in Settings, held where every page can see them change at once. Reading one inside a composable makes that part redraw
 * when it changes; writing one also saves it. The files are the same ones each page already used ("quran", "dua", "hadith", "settings"),
 * so nothing saved before is lost.
 */
object Prefs {
    private var app: Context? = null
    private val map = mutableStateMapOf<String, Any>()

    fun init(c: Context) {
        if (app != null) return
        app = c.applicationContext
        for (f in listOf("settings", "quran", "hadith", "dua", "zakat")) {
            c.getSharedPreferences(f, Context.MODE_PRIVATE).all.forEach { (k, v) -> if (v != null && v !is Set<*>) map["$f/$k"] = v }
        }
    }

    /** Reads every file again, after a backup has been restored. */
    fun reload(c: Context) {
        map.clear()
        for (f in listOf("settings", "quran", "hadith", "dua", "zakat")) {
            c.getSharedPreferences(f, Context.MODE_PRIVATE).all.forEach { (k, v) -> if (v != null && v !is Set<*>) map["$f/$k"] = v }
        }
    }

    fun bool(file: String, key: String, def: Boolean): Boolean = map["$file/$key"] as? Boolean ?: def
    fun int(file: String, key: String, def: Int): Int = map["$file/$key"] as? Int ?: def

    fun string(file: String, key: String): String = map["$file/$key"] as? String ?: ""

    fun setString(file: String, key: String, v: String) {
        map["$file/$key"] = v
        app?.getSharedPreferences(file, Context.MODE_PRIVATE)?.edit()?.putString(key, v)?.apply()
    }

    fun setBool(file: String, key: String, v: Boolean) {
        map["$file/$key"] = v
        app?.getSharedPreferences(file, Context.MODE_PRIVATE)?.edit()?.putBoolean(key, v)?.apply()
    }

    /** Puts a choice back to its starting value (it is read as unset again). */
    fun remove(file: String, key: String) {
        map.remove("$file/$key")
        app?.getSharedPreferences(file, Context.MODE_PRIVATE)?.edit()?.remove(key)?.apply()
    }

    fun setInt(file: String, key: String, v: Int) {
        map["$file/$key"] = v
        app?.getSharedPreferences(file, Context.MODE_PRIVATE)?.edit()?.putInt(key, v)?.apply()
    }
}

/** A request, from a sheet's "More in Settings" row, to open Settings at one page ("quran", "dua", "hadith", "namaz"). */
object SettingsOpen {
    var request by mutableStateOf<String?>(null)
}

/** The system's tick, or nothing when Haptics is off in Settings. */
@androidx.compose.runtime.Composable
fun rememberHaptics(): androidx.compose.ui.hapticfeedback.HapticFeedback {
    val real = androidx.compose.ui.platform.LocalHapticFeedback.current
    val on = Prefs.bool("settings", "haptics", true)
    return androidx.compose.runtime.remember(real, on) {
        if (on) real else object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {}
        }
    }
}
