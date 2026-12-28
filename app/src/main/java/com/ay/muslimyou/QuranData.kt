package com.ay.muslimyou

import android.content.Context
import org.json.JSONObject

/** One word of a row. [marker] is the ayah-end mark; [ruku] and [portion] decorate that mark. */
class QWord(val text: String, val ayah: Int, val marker: Boolean, val ruku: Boolean, val portion: String?, val paraStart: Boolean = false)

/** One row of a mushaf page. */
sealed interface QLine
/** A surah banner; [bismillah] when the Bismillah calligraphy sits inside the same row. [surah] counts from 0. */
class QHeader(val surah: Int, val bismillah: Boolean) : QLine
/** A row holding only the Bismillah. */
object QBism : QLine
/** A row of text. [surahLast] is the last row of a surah, which is not stretched to the page width. */
class QWords(val words: List<QWord>, val surahLast: Boolean) : QLine

/**
 * The Quran in the IndoPak script and the 16-line layout (548 pages), ported from the Quran Revision Companion app (MIT).
 * assets/quran/indopak.txt: 6236 ayahs, one a line, words split by a space (ayah 0 is the Bismillah of Al-Fatihah).
 * assets/quran/pages.txt: a line a page, "ayah:word" for where each row starts (ayah -1 is a surah banner, word 0 - n is surah n,
 * word -999 is a Bismillah row). assets/quran/meta.json: surah names and glyphs, page starts of each surah and para, para names,
 * rukus, quarter marks and the last row of each surah. assets/quran/ur.txt: Urdu translation (Junagarhi, from Tanzil), one ayah a line.
 */
object QuranData {
    class Surah(val en: String, val ar: String, val count: Int, val start: Int, val page: Int, val glyph: Int)
    class Para(val start: Int, val page: Int, val name: String)

    const val PAGES = 548
    private const val AYAHS = 6236

    private var text: List<String> = emptyList()
    private var rows: List<IntArray> = emptyList()
    private var lastRows: Map<Int, Set<Int>> = emptyMap()
    private var englishList: List<String>? = null
    private var rukus: Set<Int> = emptySet()
    private val paraStarts: Set<Int> get() = paras.map { it.start }.toSet()
    private var portions: Map<Int, String> = emptyMap()
    private var urdu: List<String>? = null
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
        val g = m.getJSONArray("glyphs")
        surahs = List(sa.length()) { i ->
            val o = sa.getJSONObject(i)
            Surah(o.getString("en"), o.getString("ar"), o.getInt("n"), o.getInt("start"), o.getInt("page"), g.getInt(i))
        }
        val pa = m.getJSONArray("paras")
        val pn = m.getJSONArray("paraNames")
        paras = List(pa.length()) { i ->
            val o = pa.getJSONObject(i)
            Para(o.getInt("start"), o.getInt("page"), pn.getString(i).replace("‌", ""))
        }
        val lo = m.getJSONObject("last")
        lastRows = lo.keys().asSequence().associate { k ->
            val arr = lo.getJSONArray(k)
            k.toInt() to List(arr.length()) { arr.getInt(it) }.toSet()
        }
        val ru = m.getJSONArray("rukus")
        rukus = List(ru.length()) { ru.getInt(it) }.toSet()
        val po = m.getJSONObject("portions")
        portions = po.keys().asSequence().associate { k ->
            k.toInt() to when (po.getInt(k)) { 1 -> "¼"; 2 -> "½"; else -> "¾" }
        }
        rows = r
        text = t // last, so isLoaded means everything is ready
    }

    private fun words(ayah: Int): List<String> = text[ayah].split(' ').filter { it.isNotEmpty() }

    /** An ayah as it is printed, words joined by a space, with its end mark. */
    fun ayahFull(ayah: Int): String = words(ayah).joinToString(" ")

    /** The Bismillah, without the verse-end mark. */
    val bismillah: List<String> get() = words(0).filter { !it.startsWith("۝") }

    /** One ayah (surah and ayah counted from 1) without its end mark, or null if there is none. */
    fun ayahText(surah: Int, ayah: Int): String? {
        if (!isLoaded) return null
        val s = surahs.getOrNull(surah - 1) ?: return null
        if (ayah < 1 || ayah > s.count) return null
        return words(s.start + ayah - 1).filter { !it.startsWith("۝") }.joinToString(" ")
    }

    /** The Urdu translation of an ayah (counted from the book's start, 0), or null. */
    @Synchronized
    fun translation(context: Context, ayah: Int): String? {
        val list = urdu ?: context.applicationContext.assets.open("quran/ur.txt").bufferedReader(Charsets.UTF_8).use { it.readLines() }.also { urdu = it }
        return list.getOrNull(ayah)?.trim()?.ifEmpty { null }
    }

    /** The English translation of an ayah (Saheeh International; counted from the book's start, 0), or null. */
    @Synchronized
    fun english(context: Context, ayah: Int): String? {
        val list = englishList ?: context.applicationContext.assets.open("quran/en.txt").bufferedReader(Charsets.UTF_8).use { it.readLines() }.also { englishList = it }
        return list.getOrNull(ayah)?.trim()?.ifEmpty { null }
    }

    fun surahOf(ayah: Int): Int = surahs.indexOfLast { it.start <= ayah }.coerceAtLeast(0)
    fun ayahInSurah(ayah: Int): Int = ayah - surahs[surahOf(ayah)].start + 1
    fun paraOfPage(page: Int): Int = paras.indexOfLast { it.page <= page }.coerceAtLeast(0) + 1 // counted from 1

    private fun firstAyahRow(page: Int): Pair<Int, Int>? {
        val r = rows[page - 1]
        for (i in 0 until r.size / 2) if (r[2 * i] >= 0) return r[2 * i] to r[2 * i + 1]
        return null
    }

    /** The first ayah (counted from the book's start) of a page. */
    fun firstAyahOfPage(page: Int): Int = firstAyahRow(page.coerceIn(1, PAGES))?.first?.coerceAtLeast(0) ?: 0

    /** The page (from 1) an ayah (counted from the book's start) is on. */
    fun pageOfAyah(ayah: Int): Int {
        var best = 1
        for (pg in 1..PAGES) {
            val f = firstAyahRow(pg)?.first ?: continue
            if (f <= ayah) best = pg else break
        }
        return best
    }

    /** The surah (from 0) at the top of a page, and its para (from 1). */
    fun pageInfo(page: Int): Pair<Int, Int> {
        val abs = firstAyahRow(page)?.first ?: 0
        return surahOf(abs) to paraOfPage(page)
    }

    /** The surah (from 0) of the last ayah on a page: the name the printed page shows at its top corner. */
    fun lastSurahOfPage(page: Int): Int {
        val r = rows[page - 1]
        for (i in r.size / 2 - 1 downTo 0) if (r[2 * i] >= 0) return surahOf(r[2 * i])
        return surahOf(0)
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
                // a Bismillah drawn inside the banner when text follows; Al-Fatihah has it in its banner as well as its first ayah, At-Tawbah has none
                val drawBism = surah != 8 && i + 1 < n && r[2 * (i + 1)] >= 0
                out += QHeader(surah, drawBism)
                continue
            }
            // where the next row of text starts: this page, else the next page, else the end of the book
            var na = AYAHS; var nw = 0
            var found = false
            for (j in i + 1 until n) if (r[2 * j] >= 0) { na = r[2 * j]; nw = r[2 * j + 1]; found = true; break }
            if (!found && page < PAGES) firstAyahRow(page + 1)?.let { na = it.first; nw = it.second }
            val list = ArrayList<QWord>()
            var ca = a; var from = w
            while (true) {
                val ws = words(ca)
                val end = if (ca == na) nw else ws.size
                if (from < end) for (k in from until minOf(end, ws.size)) {
                    val marker = ws[k].contains('۝')
                    // at a quarter of the para the sign (¼ ½ ¾) is drawn above the circle in place of the ruku's ع; stop signs stay, the quarter's sign beside them
                    val q = if (marker) portions[ca] else null
                    val shown = if (marker && q != null) ws[k].replace("\u08D6", "") else ws[k]
                    list += QWord(shown, ca, marker, marker && ca in rukus, q, k == 0 && ca in paraStarts)
                }
                if (ca >= na) break
                ca++; from = 0
                if (ca >= AYAHS) break
            }
            out += QWords(list, lastRows[page - 1]?.contains(i) == true)
        }
        return out
    }
}
