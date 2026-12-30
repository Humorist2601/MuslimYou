package com.ay.muslimyou

/** One thing the app uses that someone else made. [state]: 0 licence confirmed (or made for this app), 1 not confirmed. */
class Source(val name: String, val what: String, val licence: String, val state: Int, val note: String? = null)

/** What Settings, Sources and licences lists. Update this list with every new text, font, picture or recording the app takes in. */
val SOURCES = listOf(
    Source("Sky landscape", "\"The 25th Hour\" by Louis Coyle, port by Ju1-js", "MIT", 0),
    Source("Quran text and page layout", "Quran Revision Companion (IndoPak, 16 lines)", "Code MIT", 0, "The text and layout are used with the app's code licence."),
    Source("Google Sans Flex", "The app's letters", "OFL 1.1", 0),
    Source("Azaan recording", "The first 16 seconds (the opening takbirs), cut from an azaan by Mohamed Tarek (a commercial release, used privately in this app only)", "Not confirmed", 1, "Private use only: take it out before the app is shared"),
    Source("Material Symbols", "The icons, by Google", "Apache 2.0", 0),
    Source("MaterialKolor", "Makes the app's colours from the sky (Material 3), by Jordon de Hoog", "MIT", 0),
    Source("Navigation bar movement", "From Brief You (Trainable's maths)", "GPL-3.0", 0, "If the app is ever shared, the whole app must be GPL-3.0."),
    Source("Names of Allah and of the Prophet", "Written for this app from the usual lists; meanings are short renderings", "Own work", 0),
    Source("IndoPak font", "Digital Khatt", "", 1, "No font licence found yet."),
    Source("Surah names and Bismillah", "Calligraphy fonts", "", 1),
    Source("Mehr Nastaliq", "Urdu font", "", 1),
    Source("Urdu translation", "Junagarhi, from Tanzil", "", 1, "Check Tanzil's terms."),
    Source("English translation", "Saheeh International", "", 1),
    Source("Tafseer Ibn Kathir", "Urdu and English, via tafsir_api", "", 1, "Packaging is MIT; the texts come from quran.com and Darussalam."),
    Source("Hadith collections", "Bukhari, Muslim, the Sunan, Muwatta, Nawawi's Forty and Hadith Qudsi, from hadith-api; grades by al-Albani", "", 1),
    Source("Riyad as-Salihin", "From the hadith-json dataset", "", 1),
    Source("Hadith of the day", "Text, grading, lessons and English translation from HadeethEnc.com (Translation Center, Rabwah), unchanged. Retrieved 30 December 2026.", "Free with credit", 0, "Their terms: keep the text unchanged, credit them and give the date."),
    Source("Verse of the day explanation", "Al-Mukhtasar in interpreting the Noble Quran (Tafsir Center for Quranic Studies), English, via tafsir_api. Footnote numbers removed.", "Not confirmed", 1, "Private use only: confirm it or replace it before the app is shared"),
    Source("Hisn al-Muslim", "The Hisnul Muslim app's categories, chapters, Arabic, transliteration and English, taken from that app (a compiled work, not licensed to this app)", "Not confirmed", 1, "Private use only: take it out or replace it before the app is shared"),
)
