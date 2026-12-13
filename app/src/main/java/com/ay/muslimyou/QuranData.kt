package com.ay.muslimyou

import android.content.Context
import org.json.JSONObject

/** One row of a mushaf page. */
sealed interface QLine
/** A surah banner; [bismillah] when the Bismillah is drawn inside the same row. [surah] counts from 0. */
class QHeader(val surah: Int, val bismillah: Boolean) : QLine
/** A row holding only the Bismillah. */
object QBism : QLine
/** A row of the text: its words, in reading order. */
class QWords(val words: List<String>) : QLine

/**
 * The Quran in the IndoPak script and the 16-line layout (548 pages), from the Quran Revision Companion app (MIT).
 * assets/quran/indopak.txt: 6236 ayahs, one a line, words split by a space (ayah 0 is the Bismillah of Al-Fatihah).
 * assets/quran/pages.txt: a line a page, "ayah:word" for where each row starts (ayah -1 is a surah banner, word 0 - n is surah n,
 * word -999 is a Bismillah row). assets/quran/meta.json: surah names and the page each surah and para starts on.
 */
object QuranData {
    class Surah(val en: String, val ar: String, val count: Int, val start: Int, val page: Int)
    class Para(val start: Int, val page: Int)

    const val PAGES = 548
    private const val AYAHS = 6236

    private var text: List<String> = emptyList()
    private var rows: List<IntArray> = emptyList()
    var surahs: List<Surah> = emptyList(); private set
    var paras: List<Para> = emptyList(); private set

    val isLoaded get() = text.isNotEmpty()

    @Synchronized
    fun load(context: Context) {
        if (isLoaded) return
        val a = context.applicationContext.assets
        val t = a.open("quran/indopak.txt").bufferedReader(Charsets.UTF_8).use { it.readLines() }
        val r = a.open("quran/pages.txt").bufferedReader(Charsets.UTF_8).use { it.readLines() }.map { line ->
            line.split(' ').flatMap { it.split(':') }.map { it.toInt() }.toIntArray()
        }
        val m = JSONObject(a.open("quran/meta.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        val sa = m.getJSONArray("surahs")
        surahs = List(sa.length()) { i ->
            val o = sa.getJSONObject(i)
            Surah(o.getString("en"), o.getString("ar"), o.getInt("n"), o.getInt("start"), o.getInt("page"))
        }
        val pa = m.getJSONArray("paras")
        paras = List(pa.length()) { i -> pa.getJSONObject(i).let { Para(it.getInt("start"), it.getInt("page")) } }
        rows = r
        text = t // last, so isLoaded means everything is ready
    }

    private fun words(ayah: Int): List<String> = text[ayah].split(' ').filter { it.isNotEmpty() }

    /** The Bismillah, without the verse-end mark. */
    val bismillah: List<String> get() = words(0).filter { !it.startsWith("۝") }

    /** One ayah (surah and ayah counted from 1) without its end mark, or null if there is none. */
    fun ayahText(surah: Int, ayah: Int): String? {
        if (!isLoaded) return null
        val s = surahs.getOrNull(surah - 1) ?: return null
        if (ayah < 1 || ayah > s.count) return null
        return words(s.start + ayah - 1).filter { !it.startsWith("۝") }.joinToString(" ")
    }

    private fun firstAyahRow(page: Int): Pair<Int, Int>? {
        val r = rows[page - 1]
        for (i in 0 until r.size / 2) if (r[2 * i] >= 0) return r[2 * i] to r[2 * i + 1]
        return null
    }

    /** The surah (from 0) and para (from 1) at the top of a page, counted from 1. */
    fun pageInfo(page: Int): Pair<Int, Int> {
        val abs = firstAyahRow(page)?.first ?: 0
        val s = surahs.indexOfLast { it.start <= abs }.coerceAtLeast(0)
        val p = paras.indexOfLast { it.start <= abs }.coerceAtLeast(0) + 1
        return s to p
    }

    /** The rows of a page (counted from 1), words already cut to each row. */
    fun lines(page: Int): List<QLine> {
        val r = rows[page - 1]
        val n = r.size / 2
        val out = ArrayList<QLine>(n)
        for (i in 0 until n) {
            val a = r[2 * i]; val w = r[2 * i + 1]
            if (a < 0) {
                if (w == -999) { out += QBism; continue }
                val surah = -w
                val drawBism = surah != 0 && surah != 8 && i + 1 < n && r[2 * (i + 1)] >= 0
                out += QHeader(surah, drawBism)
                continue
            }
            // where the next row of text starts: this page, else the next page, else the end of the book
            var na = AYAHS; var nw = 0
            var found = false
            for (j in i + 1 until n) if (r[2 * j] >= 0) { na = r[2 * j]; nw = r[2 * j + 1]; found = true; break }
            if (!found && page < PAGES) firstAyahRow(page + 1)?.let { na = it.first; nw = it.second }
            val list = ArrayList<String>()
            var ca = a; var from = w
            while (true) {
                val ws = words(ca)
                val end = if (ca == na) nw else ws.size
                if (from < end) list.addAll(ws.subList(from, minOf(end, ws.size)))
                if (ca >= na) break
                ca++; from = 0
                if (ca >= AYAHS) break
            }
            out += QWords(list)
        }
        return out
    }
}
