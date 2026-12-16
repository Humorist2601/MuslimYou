package com.ay.muslimyou

import android.content.Context
import org.json.JSONObject

/** One piece of a dua's text: [kind] 't' is transliteration, 'e' the English, 'n' a note about how to say it. */
class DuaBlock(val kind: Char, val text: String)

/** One dua. [number] is its number in the printed Hisn al-Muslim (some carry a letter), [chapter] the chapter heading it sits under. */
class Dua(val number: String, val chapter: String, val arabic: String, val blocks: List<DuaBlock>, val reference: String, val group: String) {
    /** The names people know it by (Ayatul Kursi, Dua-e-Istikhara...), first one shown; empty for most. See DuaData.NAMES. */
    var names: List<String> = emptyList(); internal set
    /** Set for the duas of a chapter that holds several (the 25 of "In the morning and evening"): the first words of the dua, so each has its own title. */
    var distinct: String? = null; internal set
    val title: String get() = names.firstOrNull() ?: distinct ?: chapter
    /** The Arabic without the narrator's introduction ("Jabir said: ...") when the dua itself is quoted after it; else unchanged. */
    val arabicShort: String by lazy { DuaData.trimArabic(arabic) }
    /** The transliteration and English without lines such as "The Prophet (ﷺ) used to say:"; never empty. */
    val blocksShort: List<DuaBlock> by lazy { DuaData.trimBlocks(blocks) }
    /** The English only, for searching and a one-line preview. */
    val english: String by lazy { blocks.filter { it.kind == 'e' }.joinToString(" ") { it.text } }
    internal val haystack: String by lazy { (chapter + " " + names.joinToString(" ") + " " + english + " " + group).lowercase() }
    internal val squashed: String by lazy { (names.joinToString(" ") + chapter).lowercase().filter { it.isLetterOrDigit() } }
}

class DuaGroup(val id: String, val name: String, val icon: MIcon, val items: List<Dua>)

/** A situation ("Worried", "In debt"): duas gathered from several chapters, each still tagged with its own chapter. */
class DuaSituation(val id: String, val name: String, val icon: MIcon, val items: List<Dua>, val keys: String = "")

/** One row on the Dua home: a category, or two small ones joined (home and wudu, travel and Hajj). */
class DuaEntry(val name: String, val icon: MIcon, val items: List<Dua>)

/** A heading on the Dua home and the rows under it. */
class DuaShelf(val title: String, val entries: List<DuaEntry>)

/**
 * The duas: Hisn al-Muslim ("Fortress of the Muslim", compiled by Sa'id ibn Wahf al-Qahtani), 268 duas in 132 chapters, which the app groups
 * into 13 categories. assets/dua/duas.json is built from the public Hugging Face dataset M-AI-C/hisnulmuslim (Arabic with diacritics,
 * transliteration, English and the references, as printed). The dataset declares no licence, and the English and transliteration are the
 * translators' work: see HANDOVER.md before this app is ever shared.
 */
object DuaData {
    var groups: List<DuaGroup> = emptyList(); private set
    var all: List<Dua> = emptyList(); private set
    var situations: List<DuaSituation> = emptyList(); private set
    var shelves: List<DuaShelf> = emptyList(); private set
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
        build(gs)
        groups = gs
    }

    /**
     * Which duas sit under each situation was chosen from the chapter titles (by Hisn number), not by a scholar: see HANDOVER.md.
     * A number the dataset lacks is skipped, so the counts shown are always what is really there.
     */
    /** The first words of the English of a dua, ended at a word, for a title of its own. */
    private fun gist(d: Dua): String {
        var t = d.blocksShort.firstOrNull { it.kind == 'e' }?.text ?: d.english
        t = t.replace(Regex("""\s+"""), " ").trim().trimStart('"', '\u201C', '\'', '(', '[', ' ').replace(Regex("""^\[?\d+\]?\s*"""), "")
        val end = t.indexOfFirst { it == '.' || it == '!' || it == '?' || it == ':' }.let { if (it in 12..60) it else -1 }
        if (end > 0) return t.substring(0, end).trim()
        if (t.length <= 52) return t.trimEnd(',', ';', ' ')
        val cut = t.lastIndexOf(' ', 52).let { if (it < 20) 52 else it }
        return t.substring(0, cut).trimEnd(',', ';', ' ', '-') + "\u2026"
    }

    private fun build(gs: List<DuaGroup>) {
        // a chapter with several duas has one title for all of them: give each its own, from its first words
        for (g in gs) for ((_, same) in g.items.groupBy { it.chapter }) {
            if (same.size < 2) continue
            val used = HashMap<String, Int>()
            for (d in same) {
                if (d.names.isNotEmpty()) continue
                val base = gist(d).ifBlank { d.chapter }
                val n = (used[base] ?: 0) + 1; used[base] = n
                d.distinct = if (n == 1) base else "$base ($n)"
            }
        }
        fun nums(vararg n: Any): List<Dua> = n.flatMap { if (it is IntRange) it.toList() else listOf(it as Int) }.mapNotNull { byNumber[it.toString()] }
        fun g(id: String) = gs.first { it.id == id }
        situations = listOf(
            DuaSituation("worried", "Worried", MIcon.SENTIMENT_DISSATISFIED, nums(120..125, 139), "anxious anxiety sad sadness grief sorrow stress distress depressed worry"),
            DuaSituation("afraid", "Afraid", MIcon.SHIELD, nums(113, 126..130, 132), "fear scared enemy afraid"),
            DuaSituation("debt", "In debt", MIcon.PAYMENTS, nums(136, 137), "loan money debtor"),
            DuaSituation("unwell", "Unwell", MIcon.HEALING, nums(147..154), "sick ill illness health sickness"),
            DuaSituation("doubt", "Doubts in faith", MIcon.CLOUD, nums(133..135), "faith waswasa shaytan"),
            DuaSituation("forgive", "Seeking forgiveness", MIcon.FAVORITE, all.filter { it.chapter.contains("Seeking forgiveness", true) }, "repent tawbah istighfar sin forgive"),
            DuaSituation("travel", "Travelling", MIcon.FLIGHT, g("travel").items, "journey safar trip"),
        ).filter { it.items.isNotEmpty() }
        fun e(vararg ids: String, name: String? = null): DuaEntry {
            val gg = ids.map { g(it) }
            return DuaEntry(name ?: gg[0].name, gg[0].icon, gg.flatMap { it.items })
        }
        shelves = listOf(
            DuaShelf("Every day", listOf(e("morning"), e("sleep"), e("home", "wudu", name = "Home, clothing, wudu"), e("food"))),
            DuaShelf("Worship", listOf(e("prayer"), e("dhikr"))),
            DuaShelf("Hard times", listOf(e("worry"), e("illness"))),
            DuaShelf("Life and journeys", listOf(e("travel", "hajj", name = "Travel, Hajj and Umrah"), e("family"), e("weather"))),
        )
    }

    /**
     * Names people look duas up by, mostly as said in Pakistan, keyed by the Hisn al-Muslim number. The first is the one shown.
     * Matched by number against the dataset, so the text of the dua is unchanged. A few common versions in Pakistan differ from the
     * Hisn al-Muslim one (Qunoot, Janaza, Iftar): the number points to the nearest one in this book, see HANDOVER.md.
     */
    private val NAMES: Map<String, List<String>> = mapOf(
        "74" to listOf("Istikhara (asking for guidance)", "Dua-e-Istikhara", "Istikhara", "Istikharah", "Istekhara"),
        "75" to listOf("Ayat al-Kursi", "Ayatul Kursi", "Ayat-ul-Kursi"),
        "100" to listOf("Ayat al-Kursi before sleeping", "Ayatul Kursi", "Ayat al-Kursi", "Ayat-ul-Kursi", "Sone se pehle"),
        "71" to listOf("Ayat al-Kursi after prayer", "Ayatul Kursi", "Ayat al-Kursi", "Ayat-ul-Kursi", "Namaz ke baad"),
        "76" to listOf("The Three Quls", "Teen Qul", "Char Qul", "Surah Ikhlas Falaq Nas", "3 Quls"),
        "99" to listOf("The Three Quls before sleeping", "Teen Qul", "Char Qul", "Surah Ikhlas Falaq Nas", "Sone se pehle"),
        "70" to listOf("The Three Quls after prayer", "Teen Qul", "Char Qul", "Surah Ikhlas Falaq Nas", "Namaz ke baad"),
        "79" to listOf("Sayyid al-Istighfar", "Sayyid-ul-Istighfar", "Syed ul Istighfar", "Sayyidul Istighfar"),
        "78" to listOf("Morning and evening: we have reached the morning", "Subah shaam ki dua", "Allahumma bika asbahna"),
        "116" to listOf("Qunut in Witr", "Dua-e-Qunoot", "Dua Qunut", "Witr ki dua"),
        "57" to listOf("Dua before the salam", "Dua-e-Masura", "Dua Masura", "Allahumma inni zalamtu"),
        "53" to listOf("Salawat on the Prophet (Ibrahimiyya)", "Durood-e-Ibrahim", "Durood Ibrahimi", "Darood Sharif", "Durood Shareef"),
        "54" to listOf("Salawat on the Prophet", "Durood Sharif", "Darood Shareef"),
        "52" to listOf("Attahiyat", "At-Tahiyyat", "Tashahhud", "Tahiyat"),
        "28" to listOf("Sana", "Subhanaka Allahumma", "Thana"),
        "29" to listOf("Opening dua of prayer", "Dua-e-Tawajjuh", "Inni wajjahtu"),
        "25" to listOf("After the adhan", "Azan ke baad ki dua", "Dua after Azan", "Allahumma rabba hadhihi"),
        "176" to listOf("Breaking the fast", "Iftar ki dua", "Roza kholne ki dua", "Dhahaba dh-dhama"),
        "178" to listOf("Before eating", "Khane se pehle ki dua", "Bismillah before eating"),
        "180" to listOf("After eating", "Khane ke baad ki dua"),
        "1" to listOf("On waking up", "Uthne ki dua", "Neend se jagne ki dua"),
        "105" to listOf("Before sleeping: in Your name I die and live", "Sone ki dua", "Neend ki dua", "Allahumma bismika amutu wa ahya"),
        "102" to listOf("Before sleeping: in Your name I lay my side", "Sone ki dua", "Neend ki dua", "Bismika Rabbi wada'tu janbi"),
        "16" to listOf("Leaving the home", "Ghar se nikalne ki dua"),
        "18" to listOf("Entering the home", "Ghar mein dakhil hone ki dua", "Ghar mein dakhil honay ki dua"),
        "10" to listOf("Entering the bathroom", "Bathroom jane ki dua", "Washroom ki dua", "Istinja ki dua"),
        "11" to listOf("Leaving the bathroom", "Bathroom se nikalne ki dua", "Ghufranak"),
        "12" to listOf("Before wudu", "Wudu se pehle ki dua", "Wazu ki dua"),
        "13" to listOf("After wudu", "Wudu ke baad ki dua", "Wazu ke baad", "Kalima Shahadat"),
        "14" to listOf("After wudu: among the repentant", "Wudu ke baad ki dua", "Wazu ke baad", "Allahummaj alni minat tawwabin"),
        "206" to listOf("Riding a vehicle", "Sawari ki dua", "Gari mein baithne ki dua"),
        "207" to listOf("Setting out on a journey", "Safar ki dua", "Travel dua"),
        "128" to listOf("Hasbunallahu wa ni'mal wakeel", "Hasbunallah"),
        "83" to listOf("Hasbiyallahu la ilaha illa huwa", "Hasbi Allah"),
        "124" to listOf("Dua-e-Yunus", "Dua Younus", "La ilaha illa anta subhanaka"),
        "120" to listOf("Worry and distress", "Pareshani ki dua", "Gham ki dua"),
        "121" to listOf("Anxiety and grief", "Pareshani ki dua", "Gham ki dua", "Fikr aur gham"),
        "122" to listOf("Hardship and calamity", "Pareshani ki dua", "Musibat ki dua"),
        "136" to listOf("Repaying a debt", "Qarz utarne ki dua", "Qarz ki dua", "Loan dua"),
        "188" to listOf("When sneezing", "Chheenk ki dua", "Sneezing dua"),
        "175" to listOf("Seeing the new moon", "Chand dekhne ki dua", "New moon dua"),
        "156" to listOf("The funeral prayer", "Janaza ki dua", "Namaz-e-Janaza"),
        "165" to listOf("Visiting the graves", "Qabristan ki dua", "Qabar ki ziyarat ki dua"),
        "235" to listOf("Rabbana atina fid dunya hasana", "Rabbana atina"),
        "66" to listOf("Allahumma antas salam", "Namaz ke baad ki dua"),
        "69" to listOf("Tasbih of Fatima after prayer", "Tasbih-e-Fatima", "Tasbeeh Fatima", "33 Subhanallah"),
        "106" to listOf("Tasbih of Fatima before sleeping", "Tasbih-e-Fatima", "Tasbeeh Fatima", "33 Subhanallah"),
        "250" to listOf("Astaghfirullah", "Istighfar"),
        "254" to listOf("Subhanallahi wa bihamdihi", "Tasbih"),
        "256" to listOf("Subhanallahi wa bihamdihi subhanallahil azeem", "Kalimatan khafifatan"),
        "244" to listOf("Protection from the evil eye", "Nazar ki dua", "Buri nazar ki dua"),
        "140" to listOf("Prayer of repentance", "Salat-ut-Tawbah", "Tauba ki namaz"),
        "33" to listOf("In ruku", "Ruku ki tasbih", "Subhana Rabbiyal Azeem"),
        "38" to listOf("Rising from ruku", "Qauma ki dua", "Sami Allahu liman hamidah"),
        "41" to listOf("In sujood", "Sajde ki tasbih", "Subhana Rabbiyal A'la"),
        "48" to listOf("Between the two sujood", "Jalsa ki dua", "Rabbighfirli"),
    )

    fun byNumber(n: String): Dua? = byNumber[n]

    private val marks = Regex("[\u064B-\u0652\u0670]")
    private val narrator = Regex("^\\s*(و?قال|و?كان|عن)")
    private val sayColon = Regex("^[^:]{0,300}?\\b(?:say|says|said|saying|stated)\\s*:\\s*")
    private val cues = listOf("Prophet", "Messenger", "(RA)", "(ﷺ)", " he ", "He ", " us ", " him", "anyone", "Whoever")

    /** Cuts the narration before the first quotation mark or bracket; only when the text opens with a narrator (said, used to, from). */
    internal fun trimArabic(ar: String): String {
        val plain = ar.replace(marks, "")
        if (!narrator.containsMatchIn(plain)) return ar
        val i = ar.indexOfFirst { it == '"' || it == '“' || it == '(' || it == '«' }
        return if (i in 1..300) ar.substring(i).trim() else ar
    }

    internal fun trimBlocks(blocks: List<DuaBlock>): List<DuaBlock> {
        val out = ArrayList<DuaBlock>()
        blocks.forEachIndexed { idx, b ->
            if (b.kind == 'n') { out += b; return@forEachIndexed }
            var t = b.text.trim()
            // an introducing line, such as "...used to seek Allah's protection by saying:"
            if (t.endsWith(":") && idx < blocks.lastIndex && t.length < 300 && cues.any { t.contains(it) }) return@forEachIndexed
            var n = 0
            while (n < 3) {
                val m = sayColon.find(t) ?: break
                if (cues.none { m.value.contains(it) } || m.range.last + 1 >= t.length) break
                t = t.substring(m.range.last + 1).trim(); n++
            }
            out += if (t == b.text.trim()) b else DuaBlock(b.kind, t)
        }
        return if (out.isEmpty()) blocks else out
    }

    /** Situations whose name holds every word typed. */
    fun searchSituations(q: String): List<DuaSituation> {
        val words = q.lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return situations.filter { s -> words.all { w -> (s.name + " " + s.keys).lowercase().contains(w) } }
    }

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
    fun shareText(d: Dua, translit: Boolean, short: Boolean = false): String {
        val body = (if (short) d.blocksShort else d.blocks).filter { it.kind != 't' || translit }.joinToString("\n\n") { it.text }
        return "${if (short) d.arabicShort else d.arabic}\n\n$body\n\n(Hisn al-Muslim ${d.number})"
    }
}
