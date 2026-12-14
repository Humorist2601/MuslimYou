package com.ay.muslimyou

import android.content.Context
import org.json.JSONObject

/** One piece of a dua's text: [kind] 't' is transliteration, 'e' the English, 'n' a note about how to say it. */
class DuaBlock(val kind: Char, val text: String)

/** One dua. [number] is its number in the printed Hisn al-Muslim (some carry a letter), [chapter] the chapter heading it sits under. */
class Dua(val number: String, val chapter: String, val arabic: String, val blocks: List<DuaBlock>, val reference: String, val group: String) {
    /** The English only, for searching and a one-line preview. */
    val english: String by lazy { blocks.filter { it.kind == 'e' }.joinToString(" ") { it.text } }
    internal val haystack: String by lazy { (chapter + " " + english + " " + group).lowercase() }
}

class DuaGroup(val id: String, val name: String, val icon: MIcon, val items: List<Dua>)

/**
 * The duas: Hisn al-Muslim ("Fortress of the Muslim", compiled by Sa'id ibn Wahf al-Qahtani), 268 duas in 132 chapters, which the app groups
 * into 13 categories. assets/dua/duas.json is built from the public Hugging Face dataset M-AI-C/hisnulmuslim (Arabic with diacritics,
 * transliteration, English and the references, as printed). The dataset declares no licence, and the English and transliteration are the
 * translators' work: see HANDOVER.md before this app is ever shared.
 */
object DuaData {
    var groups: List<DuaGroup> = emptyList(); private set
    var all: List<Dua> = emptyList(); private set
    private var byNumber: Map<String, Dua> = emptyMap()
    val isLoaded get() = groups.isNotEmpty()

    private val icons = mapOf(
        "morning" to MIcon.WB_TWILIGHT, "sleep" to MIcon.BEDTIME, "home" to MIcon.CHECKROOM, "wudu" to MIcon.WATER_DROP,
        "prayer" to MIcon.MOSQUE, "worry" to MIcon.SHIELD, "illness" to MIcon.HEALTH_AND_SAFETY, "weather" to MIcon.CLOUD,
        "food" to MIcon.RESTAURANT, "family" to MIcon.GROUPS, "travel" to MIcon.FLIGHT, "hajj" to MIcon.EXPLORE, "dhikr" to MIcon.FAVORITE,
    )

    @Synchronized
    fun load(context: Context) {
        if (isLoaded) return
        val text = context.applicationContext.assets.open("dua/duas.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val ga = JSONObject(text).getJSONArray("groups")
        val gs = ArrayList<DuaGroup>()
        for (i in 0 until ga.length()) {
            val g = ga.getJSONObject(i)
            val id = g.getString("id"); val name = g.getString("name")
            val ia = g.getJSONArray("items")
            val items = List(ia.length()) { j ->
                val o = ia.getJSONObject(j)
                val ba = o.getJSONArray("b")
                Dua(
                    o.getString("n"), o.getString("ch"), o.getString("ar"),
                    List(ba.length()) { k -> val b = ba.getJSONArray(k); DuaBlock(b.getString(0)[0], b.getString(1)) },
                    o.getString("ref"), name,
                )
            }
            gs += DuaGroup(id, name, icons[id] ?: MIcon.FAVORITE, items)
        }
        val flat = gs.flatMap { it.items }
        byNumber = flat.associateBy { it.number }
        all = flat
        groups = gs
    }

    fun byNumber(n: String): Dua? = byNumber[n]

    /** Duas whose chapter, English or category holds every word typed. */
    fun search(q: String): List<Dua> {
        val words = q.lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return all.filter { d -> words.all { d.haystack.contains(it) } || d.arabic.contains(q.trim()) }.take(60)
    }

    /** What Copy and Share send: the Arabic, the English (and the transliteration if it is showing), and where it comes from. */
    fun shareText(d: Dua, translit: Boolean): String {
        val body = d.blocks.filter { it.kind != 't' || translit }.joinToString("\n\n") { it.text }
        return "${d.arabic}\n\n$body\n\n(Hisn al-Muslim ${d.number})"
    }
}
