package com.ay.muslimyou

import android.content.Context
import org.json.JSONArray
import java.time.LocalDate

/**
 * A verse, or a short passage of a few ayahs ([ayah] to [to]), with its translation. Arabic: the IndoPak text of the Quran reader (looked up by surah and ayah); English: Saheeh International.
 * Data lives in assets/verses.json (365 verses, one for each day, then it starts again), each with its explanation
 * from Al-Mukhtasar, one item an ayah.
 */
data class Verse(val surah: Int, val ayah: Int, val to: Int, val surahName: String, val arabic: String, val english: String, val explanation: List<String>) {
    /** "3:133", or "3:133\u2013135" for a passage. */
    val ref: String get() = if (to > ayah) "$surah:$ayah\u2013$to" else "$surah:$ayah"
}

/**
 * A hadith with its source. Data lives in assets/hadith.json: 365 hadith from Sahih al-Bukhari and Sahih Muslim,
 * with the text and translation of HadeethEnc.com, unchanged. [lessons] are HadeethEnc's points ([points]) or, where
 * it lists none, its explanation. The source line gives the number in the app's own copy of the book.
 */
data class Hadith(val source: String, val arabic: String, val english: String, val lessons: List<String>, val points: Boolean)

object Daily {
    private var verses: List<Verse>? = null
    private var hadith: List<Hadith>? = null

    private fun read(context: Context, name: String): JSONArray =
        JSONArray(context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() })

    private fun strings(a: JSONArray): List<String> = List(a.length()) { a.getString(it) }

    /** The verse for a date: the same all day, a new one tomorrow, never random. */
    fun verse(context: Context, date: LocalDate): Verse {
        QuranData.load(context)
        val list = verses ?: read(context.applicationContext, "verses.json").let { a ->
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                val s = o.getInt("s"); val from = o.getInt("a"); val to = o.optInt("to", from)
                // a passage: each ayah from the reader's text, with its number after it (the card adds the last one)
                val texts = (from..to).map { QuranData.ayahText(s, it) }
                val arabic = if (texts.any { it == null }) o.getString("ar") else texts.withIndex().joinToString(" ") { (n, t) ->
                    if (from + n < to) "$t \uFD3F${arabicNumber(from + n)}\uFD3E" else "$t"
                }
                Verse(s, from, to, o.getString("n"), arabic, o.getString("en"), strings(o.getJSONArray("les")))
            }
        }.also { verses = it }
        return list[Math.floorMod(date.toEpochDay(), list.size.toLong()).toInt()]
    }

    /** The hadith for a date. Offset by 7 so it does not change in step with the verse. */
    fun hadith(context: Context, date: LocalDate): Hadith {
        val list = hadith ?: read(context.applicationContext, "hadith.json").let { a ->
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                Hadith(o.getString("ref"), o.getString("ar"), o.getString("en"), strings(o.getJSONArray("les")), o.getBoolean("points"))
            }
        }.also { hadith = it }
        return list[Math.floorMod(date.toEpochDay() + 7, list.size.toLong()).toInt()]
    }
}
