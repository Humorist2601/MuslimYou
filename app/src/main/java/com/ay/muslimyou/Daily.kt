package com.ay.muslimyou

import android.content.Context
import org.json.JSONArray
import java.time.LocalDate

/**
 * A verse with its translation. Arabic: the IndoPak text of the Quran reader (looked up by surah and ayah); English: Saheeh International.
 * Data lives in assets/verses.json (404 verses, one for each day, then it starts again).
 */
data class Verse(val surah: Int, val ayah: Int, val surahName: String, val arabic: String, val english: String)

/**
 * A hadith with its source. Data lives in assets/hadith.json: Bukhari, Nawawi's Forty, Hadith Qudsi, and
 * Sunan hadith that al-Albani graded sahih or hasan.
 */
data class Hadith(val source: String, val arabic: String, val english: String)

object Daily {
    private var verses: List<Verse>? = null
    private var hadith: List<Hadith>? = null

    private fun read(context: Context, name: String): JSONArray =
        JSONArray(context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() })

    /** The verse for a date: the same all day, a new one tomorrow, never random. */
    fun verse(context: Context, date: LocalDate): Verse {
        QuranData.load(context)
        val list = verses ?: read(context.applicationContext, "verses.json").let { a ->
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                Verse(o.getInt("s"), o.getInt("a"), o.getString("n"), QuranData.ayahText(o.getInt("s"), o.getInt("a")) ?: o.getString("ar"), o.getString("en"))
            }
        }.also { verses = it }
        return list[Math.floorMod(date.toEpochDay(), list.size.toLong()).toInt()]
    }

    /** The hadith for a date. Offset by 7 so it does not change in step with the verse. */
    fun hadith(context: Context, date: LocalDate): Hadith {
        val list = hadith ?: read(context.applicationContext, "hadith.json").let { a ->
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                Hadith(o.getString("ref"), o.getString("ar"), o.getString("en"))
            }
        }.also { hadith = it }
        return list[Math.floorMod(date.toEpochDay() + 7, list.size.toLong()).toInt()]
    }
}
