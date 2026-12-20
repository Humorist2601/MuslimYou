package com.ay.muslimyou

import android.content.Context
import org.json.JSONObject

/** One piece of a dua's text: [kind] 't' is transliteration, 'e' the English. Kept only so searching can look through the text. */
class DuaBlock(val kind: Char, val text: String)

/**
 * One part of a dua: the line before it ([top], the narration, e.g. "The Prophet would say:"), the Arabic, how it is said, the English,
 * a line after it, and how many times it is said ([times], 0 when it is not given).
 */
class DuaPart(val top: String, val arabic: String, val translit: String, val english: String, val bottom: String, val times: Int)

/**
 * One dua as the Hisnul Muslim app lists it: a title and one or more [parts]. [number] is unique in this app ("h1.93": category 1, chapter 93;
 * a single saved part is "h1.93#1"). [reference] holds the printed references of the whole dua, one per line.
 */
class Dua(val number: String, val chapter: String, val arabic: String, val blocks: List<DuaBlock>, val reference: String, val group: String, val parts: List<DuaPart> = emptyList()) {
    /** Used for a single saved part ("When visiting the sick, part 2"); empty otherwise. */
    var distinct: String? = null; internal set
    /** Where it sits in the whole book, so saved duas come out in book order. */
    var order: Int = 0; internal set
    val title: String get() = distinct ?: chapter
    /** The English only, for searching and a one-line preview. */
    val english: String by lazy { blocks.filter { it.kind == 'e' }.joinToString(" ") { it.text } }
    internal val haystack: String by lazy { (chapter + " " + english + " " + group).lowercase() }
}

class DuaGroup(val id: String, val name: String, val icon: MIcon, val items: List<Dua>)

/** A situation ("Worried", "In debt"): duas gathered from several categories by words in their titles. */
class DuaSituation(val id: String, val name: String, val icon: MIcon, val items: List<Dua>, val keys: String = "")

/** One row on the Dua home: a category. */
class DuaEntry(val name: String, val icon: MIcon, val items: List<Dua>)

/** A heading on the Dua home and the rows under it. */
class DuaShelf(val title: String, val entries: List<DuaEntry>)

/**
 * The duas: the Hisnul Muslim app's own 10 categories, with their chapter names and the parts inside each chapter, exactly as that app lists
 * them (assets/dua/hm.json). Hisn al-Muslim is "Fortress of the Muslim", compiled by Sa'id ibn Wahf al-Qahtani. The compiled text and its
 * translations are NOT licensed to this app: it is for one private phone only. See HANDOVER.md before it is ever shared.
 */
object DuaData {
    var groups: List<DuaGroup> = emptyList(); private set
    var all: List<Dua> = emptyList(); private set
    var situations: List<DuaSituation> = emptyList(); private set
    var shelves: List<DuaShelf> = emptyList(); private set
    private var byNumber: Map<String, Dua> = emptyMap()
    private val singles = HashMap<String, Dua>()
    val isLoaded get() = groups.isNotEmpty()

    private val icons = mapOf(
        "illness" to MIcon.HEALTH_AND_SAFETY, "daily" to MIcon.CHECKROOM, "travel" to MIcon.FLIGHT, "morning" to MIcon.WB_TWILIGHT,
        "prayer" to MIcon.MOSQUE, "wellbeing" to MIcon.FAVORITE, "trials" to MIcon.SHIELD, "hajj" to MIcon.EXPLORE,
        "quran" to MIcon.MENU_BOOK, "azkar" to MIcon.BEDTIME,
    )

    @Synchronized
    fun load(context: Context) {
        if (isLoaded) return
        val text = context.applicationContext.assets.open("dua/hm.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val ca = JSONObject(text).getJSONArray("cats")
        val gs = ArrayList<DuaGroup>()
        var order = 0
        for (i in 0 until ca.length()) {
            val c = ca.getJSONObject(i)
            val cid = c.getInt("i"); val name = c.getString("n")
            val ha = c.getJSONArray("c")
            val items = List(ha.length()) { j ->
                val h = ha.getJSONObject(j)
                val pa = h.getJSONArray("p")
                val parts = List(pa.length()) { k ->
                    val o = pa.getJSONObject(k)
                    DuaPart(o.optString("o"), o.optString("a"), o.optString("t"), o.optString("e"), o.optString("b"), o.optInt("x", 0))
                }
                val ra = h.getJSONArray("r")
                val refs = (0 until ra.length()).joinToString("\n") { ra.getString(it) }
                val blocks = parts.flatMap { pt ->
                    buildList<DuaBlock> { if (pt.translit.isNotBlank()) add(DuaBlock('t', pt.translit)); if (pt.english.isNotBlank()) add(DuaBlock('e', pt.english)) }
                }
                Dua("h$cid.${h.getInt("i")}", h.getString("t"), parts.firstOrNull { it.arabic.isNotBlank() }?.arabic ?: "", blocks, refs, name, parts)
                    .also { it.order = (++order) * 100 }
            }
            gs += DuaGroup(c.getString("k"), name, icons[c.getString("k")] ?: MIcon.FAVORITE, items)
        }
        val flat = gs.flatMap { it.items }
        byNumber = flat.associateBy { it.number }
        all = flat
        build(gs)
        groups = gs
    }

    /** A dua by its number, or one saved part of a dua ("h1.93#1") made into a dua of its own with that single part. */
    fun byNumber(n: String): Dua? {
        byNumber[n]?.let { return it }
        val hash = n.indexOf('#')
        if (hash < 0) return null
        val whole = byNumber[n.substring(0, hash)] ?: return null
        val k = n.substring(hash + 1).toIntOrNull() ?: return null
        val part = whole.parts.getOrNull(k) ?: return null
        return synchronized(singles) {
            singles.getOrPut(n) {
                val blocks = buildList<DuaBlock> { if (part.translit.isNotBlank()) add(DuaBlock('t', part.translit)); if (part.english.isNotBlank()) add(DuaBlock('e', part.english)) }
                Dua(n, whole.chapter, part.arabic, blocks, whole.reference, whole.group, listOf(part)).also {
                    it.distinct = "${whole.chapter} (part ${k + 1})"; it.order = whole.order + k + 1
                }
            }
        }
    }

    /**
     * Which duas sit under each situation comes from words in the chapter titles, not from a scholar: see HANDOVER.md.
     * A chapter in two categories (e.g. "When waking up") counts once.
     */
    private fun build(gs: List<DuaGroup>) {
        val everything = gs.flatMap { it.items }.distinctBy { it.chapter }
        fun titled(pattern: String): List<Dua> { val r = Regex(pattern, RegexOption.IGNORE_CASE); return everything.filter { r.containsMatchIn(it.chapter) } }
        fun g(id: String) = gs.first { it.id == id }
        situations = listOf(
            DuaSituation("worried", "Worried", MIcon.SENTIMENT_DISSATISFIED, titled("anxiety|distress|sorrow|grief|hardship|calamit|hopeless"), "anxious anxiety sad sadness grief sorrow stress distress depressed worry"),
            DuaSituation("afraid", "Afraid", MIcon.SHIELD, titled("\\bfear|afraid|enemy|oppress|tyrant|apprehens"), "fear scared enemy afraid"),
            DuaSituation("debt", "In debt", MIcon.PAYMENTS, titled("debt"), "loan money debtor"),
            DuaSituation("unwell", "Unwell", MIcon.HEALING, titled("\\bsick|illness|\\bpain\\b|\\bcure\\b|ruqy|ailment"), "sick ill illness health sickness"),
            DuaSituation("doubt", "Doubts in faith", MIcon.CLOUD, titled("doubt|whisper|shaytaan|devil"), "faith waswasa shaytan"),
            DuaSituation("forgive", "Seeking forgiveness", MIcon.FAVORITE, titled("forgiv|repent|istagh|istigh"), "repent tawbah istighfar sin forgive"),
            DuaSituation("travel", "Travelling", MIcon.FLIGHT, g("travel").items, "journey safar trip"),
        ).filter { it.items.isNotEmpty() }
        // the home lists the app's own ten categories under one heading, in their order
        shelves = listOf(DuaShelf("Categories", gs.map { DuaEntry(it.name, it.icon, it.items) }))
    }

    /** The saved keys as duas, in book order (a saved part sits right after its dua). */
    fun savedIn(keys: Collection<String>): List<Dua> = keys.mapNotNull { byNumber(it) }.sortedBy { it.order }

    /** Situations whose name holds every word typed. */
    fun searchSituations(q: String): List<DuaSituation> {
        val words = q.lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return situations.filter { s -> words.all { w -> (s.name + " " + s.keys).lowercase().contains(w) } }
    }

    /** Duas whose title, English or category holds every word typed (the first 60). */
    fun search(q: String): List<Dua> {
        val words = q.lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val title = all.filter { d -> words.all { d.chapter.lowercase().contains(it) } }
        val rest = all.filter { d -> d !in title && (words.all { d.haystack.contains(it) } || d.arabic.contains(q.trim())) }
        return (title + rest).take(60)
    }

    private val footnote = Regex("""\s*\[\d+]""")

    /** The words of one part for Copy and Share: the Arabic, the transliteration if showing, the English, without the [1] footnote marks. */
    fun partText(part: DuaPart, translit: Boolean, narration: Boolean): String = buildList<String> {
        if (narration && part.top.isNotBlank()) add(part.top)
        if (part.arabic.isNotBlank()) add(part.arabic)
        if (translit && part.translit.isNotBlank()) add(part.translit)
        if (part.english.isNotBlank()) add(part.english.replace(footnote, ""))
        if (part.bottom.isNotBlank()) add(part.bottom)
        if (part.times > 1) add("(${part.times} times)")
    }.joinToString("\n\n")

    /** What Copy and Share send for one part, or for the whole dua when [part] is null: the text, then the title and where it comes from. */
    fun shareText(d: Dua, part: DuaPart?, translit: Boolean, narration: Boolean): String {
        val body = if (part != null) partText(part, translit, narration) else d.parts.joinToString("\n\n") { partText(it, translit, narration) }
        return "$body\n\n(${d.title}, Hisnul Muslim)"
    }

    fun english(part: DuaPart): String = part.english.replace(footnote, "")
}
