package com.ay.muslimyou

/** One name: the Arabic, how it is said, what it means, and where it comes from (blank when not given). */
class NameEntry(val arabic: String, val say: String, val meaning: String, val source: String = "")

/**
 * The names read on the Dua tab. The 99 Names of Allah follow the list usually printed from the hadith in al-Tirmidhi; printed lists
 * differ in a few names, and the English meanings are short renderings written for this app. The Prophet's names are only those with a
 * source (the Qur'an, or the hadith of Jubayr ibn Mut'im and Abu Musa in Bukhari and Muslim), not the longer popular lists, which differ.
 * None of this has been checked by a scholar: see HANDOVER.md before the app is shared.
 */
object NamesData {
    private fun n(ar: String, say: String, meaning: String, src: String = "") = NameEntry(ar, say, meaning, src)

    val allah: List<NameEntry> = listOf(
        n("الرَّحْمَٰنُ", "Ar-Rahman", "The Most Gracious"), n("الرَّحِيمُ", "Ar-Rahim", "The Most Merciful"),
        n("الْمَلِكُ", "Al-Malik", "The King"), n("الْقُدُّوسُ", "Al-Quddus", "The Most Holy"),
        n("السَّلَامُ", "As-Salam", "The Source of Peace"), n("الْمُؤْمِنُ", "Al-Mu'min", "The Granter of Security"),
        n("الْمُهَيْمِنُ", "Al-Muhaymin", "The Guardian"), n("الْعَزِيزُ", "Al-Aziz", "The Almighty"),
        n("الْجَبَّارُ", "Al-Jabbar", "The Compeller"), n("الْمُتَكَبِّرُ", "Al-Mutakabbir", "The Supreme"),
        n("الْخَالِقُ", "Al-Khaliq", "The Creator"), n("الْبَارِئُ", "Al-Bari'", "The Evolver"),
        n("الْمُصَوِّرُ", "Al-Musawwir", "The Fashioner"), n("الْغَفَّارُ", "Al-Ghaffar", "The Perpetual Forgiver"),
        n("الْقَهَّارُ", "Al-Qahhar", "The Subduer"), n("الْوَهَّابُ", "Al-Wahhab", "The Bestower"),
        n("الرَّزَّاقُ", "Ar-Razzaq", "The Provider"), n("الْفَتَّاحُ", "Al-Fattah", "The Opener"),
        n("الْعَلِيمُ", "Al-Alim", "The All-Knowing"), n("الْقَابِضُ", "Al-Qabid", "The Withholder"),
        n("الْبَاسِطُ", "Al-Basit", "The Expander"), n("الْخَافِضُ", "Al-Khafid", "The Abaser"),
        n("الرَّافِعُ", "Ar-Rafi'", "The Exalter"), n("الْمُعِزُّ", "Al-Mu'izz", "The Giver of Honour"),
        n("الْمُذِلُّ", "Al-Mudhill", "The Giver of Dishonour"), n("السَّمِيعُ", "As-Sami'", "The All-Hearing"),
        n("الْبَصِيرُ", "Al-Basir", "The All-Seeing"), n("الْحَكَمُ", "Al-Hakam", "The Judge"),
        n("الْعَدْلُ", "Al-Adl", "The Utterly Just"), n("اللَّطِيفُ", "Al-Latif", "The Subtle, the Most Gentle"),
        n("الْخَبِيرُ", "Al-Khabir", "The All-Aware"), n("الْحَلِيمُ", "Al-Halim", "The Forbearing"),
        n("الْعَظِيمُ", "Al-Azim", "The Magnificent"), n("الْغَفُورُ", "Al-Ghafur", "The Forgiving"),
        n("الشَّكُورُ", "Ash-Shakur", "The Appreciative"), n("الْعَلِيُّ", "Al-Ali", "The Most High"),
        n("الْكَبِيرُ", "Al-Kabir", "The Most Great"), n("الْحَفِيظُ", "Al-Hafiz", "The Preserver"),
        n("الْمُقِيتُ", "Al-Muqit", "The Nourisher"), n("الْحَسِيبُ", "Al-Hasib", "The Reckoner"),
        n("الْجَلِيلُ", "Al-Jalil", "The Majestic"), n("الْكَرِيمُ", "Al-Karim", "The Most Generous"),
        n("الرَّقِيبُ", "Ar-Raqib", "The Watchful"), n("الْمُجِيبُ", "Al-Mujib", "The Responsive"),
        n("الْوَاسِعُ", "Al-Wasi'", "The All-Encompassing"), n("الْحَكِيمُ", "Al-Hakim", "The All-Wise"),
        n("الْوَدُودُ", "Al-Wadud", "The Most Loving"), n("الْمَجِيدُ", "Al-Majid", "The Glorious"),
        n("الْبَاعِثُ", "Al-Ba'ith", "The Resurrector"), n("الشَّهِيدُ", "Ash-Shahid", "The Witness"),
        n("الْحَقُّ", "Al-Haqq", "The Truth"), n("الْوَكِيلُ", "Al-Wakil", "The Trustee"),
        n("الْقَوِيُّ", "Al-Qawi", "The All-Strong"), n("الْمَتِينُ", "Al-Matin", "The Firm"),
        n("الْوَلِيُّ", "Al-Wali", "The Protecting Friend"), n("الْحَمِيدُ", "Al-Hamid", "The Praiseworthy"),
        n("الْمُحْصِي", "Al-Muhsi", "The Counter"), n("الْمُبْدِئُ", "Al-Mubdi'", "The Originator"),
        n("الْمُعِيدُ", "Al-Mu'id", "The Restorer"), n("الْمُحْيِي", "Al-Muhyi", "The Giver of Life"),
        n("الْمُمِيتُ", "Al-Mumit", "The Taker of Life"), n("الْحَيُّ", "Al-Hayy", "The Ever-Living"),
        n("الْقَيُّومُ", "Al-Qayyum", "The Self-Subsisting"), n("الْوَاجِدُ", "Al-Wajid", "The Finder"),
        n("الْمَاجِدُ", "Al-Majid", "The Noble"), n("الْوَاحِدُ", "Al-Wahid", "The One"),
        n("الْأَحَدُ", "Al-Ahad", "The Unique"), n("الصَّمَدُ", "As-Samad", "The Eternal Refuge"),
        n("الْقَادِرُ", "Al-Qadir", "The Capable"), n("الْمُقْتَدِرُ", "Al-Muqtadir", "The All-Powerful"),
        n("الْمُقَدِّمُ", "Al-Muqaddim", "The Expediter"), n("الْمُؤَخِّرُ", "Al-Mu'akhkhir", "The Delayer"),
        n("الْأَوَّلُ", "Al-Awwal", "The First"), n("الْآخِرُ", "Al-Akhir", "The Last"),
        n("الظَّاهِرُ", "Az-Zahir", "The Manifest"), n("الْبَاطِنُ", "Al-Batin", "The Hidden"),
        n("الْوَالِي", "Al-Wali", "The Governor"), n("الْمُتَعَالِي", "Al-Muta'ali", "The Self-Exalted"),
        n("الْبَرُّ", "Al-Barr", "The Source of Goodness"), n("التَّوَّابُ", "At-Tawwab", "The Ever-Accepting of Repentance"),
        n("الْمُنْتَقِمُ", "Al-Muntaqim", "The Avenger"), n("الْعَفُوُّ", "Al-Afuww", "The Pardoner"),
        n("الرَّءُوفُ", "Ar-Ra'uf", "The Compassionate"), n("مَالِكُ الْمُلْكِ", "Malik-ul-Mulk", "Owner of All Sovereignty"),
        n("ذُو الْجَلَالِ وَالْإِكْرَامِ", "Dhul-Jalali wal-Ikram", "Lord of Majesty and Generosity"), n("الْمُقْسِطُ", "Al-Muqsit", "The Equitable"),
        n("الْجَامِعُ", "Al-Jami'", "The Gatherer"), n("الْغَنِيُّ", "Al-Ghani", "The Self-Sufficient"),
        n("الْمُغْنِي", "Al-Mughni", "The Enricher"), n("الْمَانِعُ", "Al-Mani'", "The Preventer"),
        n("الضَّارُّ", "Ad-Darr", "The Distresser"), n("النَّافِعُ", "An-Nafi'", "The Benefactor"),
        n("النُّورُ", "An-Nur", "The Light"), n("الْهَادِي", "Al-Hadi", "The Guide"),
        n("الْبَدِيعُ", "Al-Badi'", "The Incomparable Originator"), n("الْبَاقِي", "Al-Baqi", "The Everlasting"),
        n("الْوَارِثُ", "Al-Warith", "The Inheritor"), n("الرَّشِيدُ", "Ar-Rashid", "The Guide to the Right Path"),
        n("الصَّبُورُ", "As-Sabur", "The Patient"),
    )

    private const val H1 = "Hadith: Sahih al-Bukhari 3532, Sahih Muslim 2354"
    private const val H2 = "Hadith: Sahih Muslim 2355"

    val prophet: List<NameEntry> = listOf(
        n("مُحَمَّد", "Muhammad", "The Praised One", "Qur'an 47:2, 48:29; $H1"),
        n("أَحْمَد", "Ahmad", "The Most Praiseworthy", "Qur'an 61:6; $H1"),
        n("الْمَاحِي", "Al-Mahi", "The Eraser, by whom Allah erases disbelief", H1),
        n("الْحَاشِر", "Al-Hashir", "The Gatherer, at whose heels people are gathered", H1),
        n("الْعَاقِب", "Al-Aqib", "The Last, after whom there is no prophet", H1),
        n("الْمُقَفِّي", "Al-Muqaffi", "The Follower", H2),
        n("نَبِيُّ التَّوْبَة", "Nabi at-Tawbah", "The Prophet of Repentance", H2),
        n("نَبِيُّ الرَّحْمَة", "Nabi ar-Rahmah", "The Prophet of Mercy", H2),
        n("الرَّسُول", "Ar-Rasul", "The Messenger", "Qur'an 7:157"),
        n("خَاتَمُ النَّبِيِّين", "Khatam an-Nabiyyin", "The Seal of the Prophets", "Qur'an 33:40"),
        n("الشَّاهِد", "Ash-Shahid", "The Witness", "Qur'an 33:45"),
        n("الْمُبَشِّر", "Al-Mubashshir", "The Bearer of Good News", "Qur'an 33:45"),
        n("النَّذِير", "An-Nadhir", "The Warner", "Qur'an 33:45"),
        n("السِّرَاجُ الْمُنِير", "As-Siraj al-Munir", "The Shining Lamp", "Qur'an 33:46"),
        n("رَحْمَةٌ لِلْعَالَمِين", "Rahmatun lil-Alamin", "A Mercy to all the worlds", "Qur'an 21:107"),
        n("رَءُوفٌ رَحِيم", "Ra'uf Rahim", "Compassionate and Merciful", "Qur'an 9:128"),
    )
}
