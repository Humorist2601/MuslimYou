package com.ay.muslimyou

import android.content.Context
import android.util.LruCache
import org.json.JSONObject

/**
 * The tafseer texts kept in the app: assets/tafsir/{ur,en}/<surah>.json, each {"g": [texts], "m": [index into g for each ayah, -1 for none]}.
 * Ibn Kathir explains several ayahs together, so an ayah points at the shared text. ur: Tafseer Ibn Kathir (Urdu); en: Tafsir Ibn Kathir
 * (abridged). Both come from the spa5k/tafsir_api packaging of the quran.com texts; their licences are not confirmed (see HANDOVER.md).
 */
object Tafsir {
    const val URDU = "ur"
    const val ENGLISH = "en"

    private class Entry(val groups: List<String>, val map: IntArray)
    private val cache = LruCache<String, Entry>(6)

    @Synchronized
    private fun entry(context: Context, lang: String, surah: Int): Entry? {
        val key = "$lang/$surah"
        cache.get(key)?.let { return it }
        return try {
            val o = JSONObject(context.applicationContext.assets.open("tafsir/$lang/$surah.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
            val g = o.getJSONArray("g"); val m = o.getJSONArray("m")
            Entry(List(g.length()) { g.getString(it) }, IntArray(m.length()) { m.getInt(it) }).also { cache.put(key, it) }
        } catch (e: Exception) { null }
    }

    /** The tafseer of an ayah (surah and ayah counted from 1), or null. */
    fun get(context: Context, lang: String, surah: Int, ayah: Int): String? {
        val e = entry(context, lang, surah) ?: return null
        val i = e.map.getOrNull(ayah - 1) ?: return null
        return e.groups.getOrNull(i)?.trim()?.ifEmpty { null }
    }

    /** The ayahs (counted from 1) that share the explanation of this one: Ibn Kathir often explains several together. */
    fun range(context: Context, lang: String, surah: Int, ayah: Int): IntRange? {
        val e = entry(context, lang, surah) ?: return null
        val i = e.map.getOrNull(ayah - 1) ?: return null
        if (i < 0) return ayah..ayah
        var lo = ayah - 1; while (lo > 0 && e.map[lo - 1] == i) lo--
        var hi = ayah - 1; while (hi < e.map.size - 1 && e.map[hi + 1] == i) hi++
        return (lo + 1)..(hi + 1)
    }
}
