package com.ay.muslimyou

import android.content.Context
import org.json.JSONObject

/** One piece of a dua's text: [kind] 't' is transliteration, 'e' the English, 'n' a note about how to say it. */
class DuaBlock(val kind: Char, val text: String)

/** One dua. [number] is its number in the printed Hisn al-Muslim (some carry a letter), [chapter] the chapter heading it sits under. */
class Dua(val number: String, val chapter: String, val arabic: String, val blocks: List<DuaBlock>, val reference: String, val group: String) {
    /** The names people know it by (Ayatul Kursi, Dua-e-Istikhara...), first one shown; empty for most. See DuaData.NAMES. */
    var names: List<String> = emptyList(); internal set
    val title: String get() = names.firstOrNull() ?: chapter
    /** The English only, for searching and a one-line preview. */
    val english: String by lazy { blocks.filter { it.kind == 'e' }.joinToString(" ") { it.text } }
    internal val haystack: String by lazy { (chapter + " " + names.joinToString(" ") + " " + english + " " + group).lowercase() }
    internal val squashed: String by lazy { (names.joinToString(" ") + chapter).lowercase().filter { it.isLetterOrDigit() } }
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
        flat.forEach { d -> NAMES[d.number]?.let { d.names = it } }
        byNumber = flat.associateBy { it.number }
        all = flat
        groups = gs
    }

    /**
     * Names people look duas up by, mostly as said in Pakistan, keyed by the Hisn al-Muslim number. The first is the one shown.
     * Matched by number against the dataset, so the text of the dua is unchanged. A few common versions in Pakistan differ from the
     * Hisn al-Muslim one (Qunoot, Janaza, Iftar): the number points to the nearest one in this book, see HANDOVER.md.
     */
    private val NAMES: Map<String, List<String>> = mapOf(
        "74" to listOf("Dua-e-Istikhara", "Istikhara", "Istikharah", "Istekhara"),
        "75" to listOf("Ayatul Kursi", "Ayat al-Kursi", "Ayat-ul-Kursi"),
        "100" to listOf("Ayatul Kursi", "Ayat al-Kursi", "Ayat-ul-Kursi", "Sone se pehle"),
        "71" to listOf("Ayatul Kursi", "Ayat al-Kursi", "Ayat-ul-Kursi", "Namaz ke baad"),
        "76" to listOf("Teen Qul", "Char Qul", "Surah Ikhlas Falaq Nas", "3 Quls"),
        "99" to listOf("Teen Qul", "Char Qul", "Surah Ikhlas Falaq Nas", "Sone se pehle"),
        "70" to listOf("Teen Qul", "Char Qul", "Surah Ikhlas Falaq Nas", "Namaz ke baad"),
        "79" to listOf("Sayyid-ul-Istighfar", "Syed ul Istighfar", "Sayyidul Istighfar"),
        "78" to listOf("Subah shaam ki dua", "Allahumma bika asbahna"),
        "116" to listOf("Dua-e-Qunoot", "Dua Qunut", "Witr ki dua"),
        "57" to listOf("Dua-e-Masura", "Dua Masura", "Allahumma inni zalamtu"),
        "53" to listOf("Durood-e-Ibrahim", "Durood Ibrahimi", "Darood Sharif", "Durood Shareef"),
        "54" to listOf("Durood Sharif", "Darood Shareef"),
        "52" to listOf("Attahiyat", "At-Tahiyyat", "Tashahhud", "Tahiyat"),
        "28" to listOf("Sana", "Subhanaka Allahumma", "Thana"),
        "29" to listOf("Dua-e-Tawajjuh", "Inni wajjahtu"),
        "25" to listOf("Azan ke baad ki dua", "Dua after Azan", "Allahumma rabba hadhihi"),
        "176" to listOf("Iftar ki dua", "Roza kholne ki dua", "Dhahaba dh-dhama"),
        "178" to listOf("Khane se pehle ki dua", "Bismillah before eating"),
        "180" to listOf("Khane ke baad ki dua"),
        "1" to listOf("Uthne ki dua", "Neend se jagne ki dua"),
        "105" to listOf("Sone ki dua", "Neend ki dua", "Allahumma bismika amutu wa ahya"),
        "102" to listOf("Sone ki dua", "Neend ki dua", "Bismika Rabbi wada'tu janbi"),
        "16" to listOf("Ghar se nikalne ki dua"),
        "18" to listOf("Ghar mein dakhil hone ki dua", "Ghar mein dakhil honay ki dua"),
        "10" to listOf("Bathroom jane ki dua", "Washroom ki dua", "Istinja ki dua"),
        "11" to listOf("Bathroom se nikalne ki dua", "Ghufranak"),
        "12" to listOf("Wudu se pehle ki dua", "Wazu ki dua"),
        "13" to listOf("Wudu ke baad ki dua", "Wazu ke baad", "Kalima Shahadat"),
        "14" to listOf("Wudu ke baad ki dua", "Wazu ke baad", "Allahummaj alni minat tawwabin"),
        "206" to listOf("Sawari ki dua", "Gari mein baithne ki dua"),
        "207" to listOf("Safar ki dua", "Travel dua"),
        "128" to listOf("Hasbunallahu wa ni'mal wakeel", "Hasbunallah"),
        "83" to listOf("Hasbiyallahu la ilaha illa huwa", "Hasbi Allah"),
        "124" to listOf("Dua-e-Yunus", "Dua Younus", "La ilaha illa anta subhanaka"),
        "120" to listOf("Pareshani ki dua", "Gham ki dua"),
        "121" to listOf("Pareshani ki dua", "Gham ki dua", "Fikr aur gham"),
        "122" to listOf("Pareshani ki dua", "Musibat ki dua"),
        "136" to listOf("Qarz utarne ki dua", "Qarz ki dua", "Loan dua"),
        "188" to listOf("Chheenk ki dua", "Sneezing dua"),
        "175" to listOf("Chand dekhne ki dua", "New moon dua"),
        "156" to listOf("Janaza ki dua", "Namaz-e-Janaza"),
        "165" to listOf("Qabristan ki dua", "Qabar ki ziyarat ki dua"),
        "235" to listOf("Rabbana atina fid dunya hasana", "Rabbana atina"),
        "66" to listOf("Allahumma antas salam", "Namaz ke baad ki dua"),
        "69" to listOf("Tasbih-e-Fatima", "Tasbeeh Fatima", "33 Subhanallah"),
        "106" to listOf("Tasbih-e-Fatima", "Tasbeeh Fatima", "33 Subhanallah"),
        "250" to listOf("Astaghfirullah", "Istighfar"),
        "254" to listOf("Subhanallahi wa bihamdihi", "Tasbih"),
        "256" to listOf("Subhanallahi wa bihamdihi subhanallahil azeem", "Kalimatan khafifatan"),
        "244" to listOf("Nazar ki dua", "Buri nazar ki dua"),
        "140" to listOf("Salat-ut-Tawbah", "Tauba ki namaz"),
        "33" to listOf("Ruku ki tasbih", "Subhana Rabbiyal Azeem"),
        "38" to listOf("Qauma ki dua", "Sami Allahu liman hamidah"),
        "41" to listOf("Sajde ki tasbih", "Subhana Rabbiyal A'la"),
        "48" to listOf("Jalsa ki dua", "Rabbighfirli"),
    )

    fun byNumber(n: String): Dua? = byNumber[n]

    /** Duas whose chapter, English or category holds every word typed. */
    fun search(q: String): List<Dua> {
        val words = q.lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val sq = q.lowercase().filter { it.isLetterOrDigit() }
        val named = all.filter { it.names.isNotEmpty() && sq.length >= 3 && it.squashed.contains(sq) }
        val rest = all.filter { d -> d !in named && (words.all { d.haystack.contains(it) } || d.arabic.contains(q.trim())) }
        return (named + rest).take(60)
    }

    /** What Copy and Share send: the Arabic, the English (and the transliteration if it is showing), and where it comes from. */
    fun shareText(d: Dua, translit: Boolean): String {
        val body = d.blocks.filter { it.kind != 't' || translit }.joinToString("\n\n") { it.text }
        return "${d.arabic}\n\n$body\n\n(Hisn al-Muslim ${d.number})"
    }
}
