package com.ay.muslimyou

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * A backup is one JSON file holding everything the app keeps: Settings, Quran (where you stopped, bookmarks), Hadith and Dua (saved duas,
 * counters). It is written to and read from a file the person picks, so nothing leaves the phone by itself.
 */
object Backup {
    private val FILES = listOf("settings", "quran", "hadith", "dua")

    fun export(c: Context): String {
        val files = JSONObject()
        for (f in FILES) {
            val items = JSONObject()
            c.getSharedPreferences(f, Context.MODE_PRIVATE).all.forEach { (k, v) ->
                val e = JSONObject()
                when (v) {
                    is Boolean -> e.put("t", "b").put("v", v)
                    is Int -> e.put("t", "i").put("v", v)
                    is Long -> e.put("t", "l").put("v", v)
                    is Float -> e.put("t", "f").put("v", v.toDouble())
                    is String -> e.put("t", "s").put("v", v)
                    is Set<*> -> e.put("t", "ss").put("v", JSONArray(v.map { it.toString() }))
                    else -> return@forEach
                }
                items.put(k, e)
            }
            files.put(f, items)
        }
        return JSONObject().put("app", "MuslimYou").put("version", 1).put("files", files).toString(1)
    }

    /** True when [text] is a backup this app wrote. */
    fun valid(text: String): Boolean = try { JSONObject(text).let { it.optString("app") == "MuslimYou" && it.optJSONObject("files") != null } } catch (e: Exception) { false }

    /** Replaces everything the app keeps with what the backup holds. */
    fun restore(c: Context, text: String) {
        val files = JSONObject(text).getJSONObject("files")
        for (f in FILES) {
            val items = files.optJSONObject(f) ?: continue
            val ed = c.getSharedPreferences(f, Context.MODE_PRIVATE).edit().clear()
            for (k in items.keys()) {
                val e = items.getJSONObject(k)
                val v = e.get("v")
                when (e.getString("t")) {
                    "b" -> ed.putBoolean(k, e.getBoolean("v"))
                    "i" -> ed.putInt(k, e.getInt("v"))
                    "l" -> ed.putLong(k, e.getLong("v"))
                    "f" -> ed.putFloat(k, e.getDouble("v").toFloat())
                    "s" -> ed.putString(k, v.toString())
                    "ss" -> ed.putStringSet(k, e.getJSONArray("v").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() })
                }
            }
            ed.commit()
        }
    }
}
