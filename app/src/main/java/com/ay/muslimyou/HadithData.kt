package com.ay.muslimyou

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A book of a collection ("Faith"). [start] is the global index of its first hadith; [first] and [last] are its first and last hadith numbers. */
class HSection(val name: String, val count: Int, val start: Int, val first: String, val last: String)
class HCollection(val id: String, val name: String, val count: Int, val secs: List<HSection>)
/** One hadith: its number in the collection, the Arabic (with the chain), the English, and the grade ("Sahih", "Hasan", "Daif"...). */
class HItem(val number: String, val ar: String, val en: String, val grade: String)
class HHit(val c: HCollection, val index: Int, val snippet: String)

/**
 * The full collections (assets/hadith/<id>/index.json and one file per book, made from fawazahmed0/hadith-api: Arabic and English, with the grades
 * of al-Albani for the Sunan and the Muwatta). A hadith is found by its index in the collection (0 to count - 1), which is how the reader pages.
 */
object HadithData {
    @Volatile var collections: List<HCollection> = emptyList(); private set
    val isLoaded: Boolean get() = collections.isNotEmpty()
    private val cache = LruCache<String, List<HItem>>(8)

    fun load(context: Context) {
        if (isLoaded) return
        val am = context.applicationContext.assets
        val list = JSONArray(am.open("hadith/collections.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
        val out = ArrayList<HCollection>()
        for (i in 0 until list.length()) {
            val id = list.getJSONObject(i).getString("id")
            val o = JSONObject(am.open("hadith/$id/index.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
            val sa = o.getJSONArray("secs")
            out += HCollection(id, o.getString("name"), o.getInt("count"), List(sa.length()) { k ->
                val s = sa.getJSONArray(k)
                HSection(s.getString(0), s.getInt(1), s.getInt(2), s.get(3).toString(), s.get(4).toString())
            })
        }
        collections = out
    }

    fun byId(id: String): HCollection? = collections.firstOrNull { it.id == id }

    /** The book that holds the hadith at [index]. */
    fun secOf(c: HCollection, index: Int): Int {
        var lo = 0; var hi = c.secs.size - 1
        while (lo < hi) { val mid = (lo + hi + 1) / 2; if (c.secs[mid].start <= index) lo = mid else hi = mid - 1 }
        return lo
    }

    private fun parse(text: String): List<HItem> {
        val a = JSONArray(text)
        return List(a.length()) { i -> val r = a.getJSONArray(i); HItem(r.get(0).toString(), r.getString(1), r.getString(2), r.getString(3)) }
    }

    private fun section(context: Context, c: HCollection, k: Int): List<HItem> {
        val key = "${c.id}/$k"
        cache.get(key)?.let { return it }
        val text = context.applicationContext.assets.open("hadith/${c.id}/$k.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parse(text).also { cache.put(key, it) }
    }

    fun get(context: Context, c: HCollection, index: Int): HItem? {
        if (index !in 0 until c.count) return null
        val k = secOf(c, index)
        return section(context, c, k).getOrNull(index - c.secs[k].start)
    }

    /** The index of hadith number [number] in [c], or null. Numbers such as 402.2 exist (an extra of a hadith). */
    fun find(context: Context, c: HCollection, number: String): Int? {
        val n = number.trim().toDoubleOrNull() ?: return null
        for ((k, s) in c.secs.withIndex()) {
            val lo = s.first.toDoubleOrNull() ?: continue; val hi = s.last.toDoubleOrNull() ?: continue
            if (n < minOf(lo, hi) || n > maxOf(lo, hi)) continue
            val j = section(context, c, k).indexOfFirst { it.number.toDoubleOrNull() == n }
            if (j >= 0) return s.start + j
        }
        return null
    }

    /** English words in any collection: up to [limit] hadith. Reads the books' files as text first and parses only the ones that hold the words. */
    suspend fun search(context: Context, query: String, limit: Int = 40): List<HHit> = withContext(Dispatchers.IO) {
        val q = query.trim()
        val out = ArrayList<HHit>()
        if (q.length < 3) return@withContext out
        val am = context.applicationContext.assets
        for (c in collections) for (k in c.secs.indices) {
            ensureActive()
            val key = "${c.id}/$k"
            val items = cache.get(key) ?: run {
                val text = am.open("hadith/${c.id}/$k.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (!text.contains(q, ignoreCase = true)) return@run null
                parse(text).also { cache.put(key, it) }
            } ?: continue
            for ((j, it) in items.withIndex()) {
                val at = it.en.indexOf(q, ignoreCase = true)
                if (at < 0) continue
                val from = (at - 40).coerceAtLeast(0); val to = (at + q.length + 90).coerceAtMost(it.en.length)
                out += HHit(c, c.secs[k].start + j, (if (from > 0) "…" else "") + it.en.substring(from, to).replace('\n', ' ') + (if (to < it.en.length) "…" else ""))
                if (out.size >= limit) return@withContext out
            }
        }
        out
    }

    /** "bukhari 25", "muslim 1000", "abu dawud 3": the collection and the number, or null. */
    fun parseGoto(q: String): Pair<HCollection, String>? {
        val m = Regex("""^\s*([A-Za-z' .\-]+?)\s*(\d+(?:\.\d+)?)\s*$""").find(q) ?: return null
        val name = m.groupValues[1].lowercase().filter { it.isLetter() }
        if (name.isEmpty()) return null
        val id = when {
            name.startsWith("bukh") -> "bukhari"
            name.startsWith("mus") && !name.startsWith("muw") -> "muslim"
            name.startsWith("abu") || name.startsWith("dawud") || name.startsWith("daud") -> "abudawud"
            name.startsWith("tirm") || name.startsWith("tirmid") -> "tirmidhi"
            name.startsWith("nasa") || name.startsWith("nisai") -> "nasai"
            name.contains("majah") || name.contains("maja") || name.startsWith("ibn") -> "ibnmajah"
            name.startsWith("malik") || name.startsWith("muw") -> "malik"
            name.contains("quds") -> "qudsi"
            name.startsWith("riy") || name.startsWith("ria") -> "riyad"
            name.startsWith("nawa") || name.startsWith("forty") || name.startsWith("arba") -> "nawawi"
            else -> return null
        }
        return byId(id)?.let { it to m.groupValues[2] }
    }

    /** The collection id and number a daily hadith's source line points at ("Sahih al-Bukhari 1434", "Forty Hadith of an-Nawawi, 20"), or null. */
    fun parseSource(src: String): Pair<String, String>? {
        val m = Regex("""^(.*?)[ ,]+(\d+)\b""").find(src) ?: return null
        val n = m.groupValues[1]
        val id = when {
            n.startsWith("Riyad") -> "riyad"
            n.startsWith("Hadith Qudsi") || n.startsWith("Forty Hadith Qudsi") -> "qudsi"
            n.startsWith("Sahih al-Bukhari") -> "bukhari"
            n.startsWith("Sahih Muslim") -> "muslim"
            n.contains("Tirmidhi") -> "tirmidhi"
            n.contains("Dawud") -> "abudawud"
            n.contains("Majah") -> "ibnmajah"
            n.contains("Nasa") -> "nasai"
            n.contains("Nawawi") -> "nawawi"
            n.contains("Malik") -> "malik"
            else -> return null
        }
        return id to m.groupValues[2]
    }
}
