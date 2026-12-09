package com.ay.muslimyou

import android.content.Context

data class Settings(
    val placeName: String = Cities.default.name,
    val lat: Double = Cities.default.lat,
    val lng: Double = Cities.default.lng,
    val method: Method = Method.Karachi,
    val hanafi: Boolean = true,
    /** Minutes kept clear of prayer: after sunrise, before Dhuhr, before sunset. */
    val afterSunrise: Int = 20,
    val beforeDhuhr: Int = 10,
    val beforeSunset: Int = 20,
    val hijriShift: Int = 0,
    val followSky: Boolean = true,
)

object SettingsStore {
    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(c: Context): Settings {
        val p = prefs(c)
        val d = Settings()
        return Settings(
            placeName = p.getString("place", d.placeName) ?: d.placeName,
            lat = p.getFloat("lat", d.lat.toFloat()).toDouble(),
            lng = p.getFloat("lng", d.lng.toFloat()).toDouble(),
            method = Method.entries.firstOrNull { it.name == p.getString("method", null) } ?: d.method,
            hanafi = p.getBoolean("hanafi", d.hanafi),
            afterSunrise = p.getInt("afterSunrise", d.afterSunrise),
            beforeDhuhr = p.getInt("beforeDhuhr", d.beforeDhuhr),
            beforeSunset = p.getInt("beforeSunset", d.beforeSunset),
            hijriShift = p.getInt("hijriShift", d.hijriShift),
            followSky = p.getBoolean("followSky", d.followSky),
        )
    }

    fun save(c: Context, s: Settings) {
        prefs(c).edit()
            .putString("place", s.placeName).putFloat("lat", s.lat.toFloat()).putFloat("lng", s.lng.toFloat())
            .putString("method", s.method.name).putBoolean("hanafi", s.hanafi)
            .putInt("afterSunrise", s.afterSunrise).putInt("beforeDhuhr", s.beforeDhuhr).putInt("beforeSunset", s.beforeSunset)
            .putInt("hijriShift", s.hijriShift).putBoolean("followSky", s.followSky)
            .apply()
    }
}
