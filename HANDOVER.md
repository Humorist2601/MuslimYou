# Handover

## The app
- Muslim You, Kotlin and Jetpack Compose. IDs `com.ay.muslimyou` and `com.ay.muslimyou.nightly`.

## How to work (the owner's rules, as for Brief You)
1. Ask before every commit.
2. Ask questions before building a feature; show a mock-up for anything visual.
3. Keep FEATURES.md updated in the same commit.
4. Watch every build to the end; on "commit and build", send the APK and list what to test.
5. Plain language.
6. Experiments go on a test branch (builds a Nightly); merging to `main` makes a release.
7. If something causes more issues, remove it entirely.

## Builds
GitHub Actions: `build.yaml` (main, release) and `test.yaml` (other branches, Nightly).

## Signing
Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`. The key is not in the repository.
Never lose it: without it, new builds cannot update installed copies.

## Open points
- The 16-line layout and the IndoPak font (from the Quran Revision Companion app, MIT code) have no stated font licence: now in use, so settle it before any sharing or release.
- No licence file chosen for the repository yet.

## The restart (owner's plan, 9 December 2026)
Once all the baseline features are done, the app restarts from zero, as Brief You did (its HANDOVER.md, "a full restart"):
version back to 1.0 and versionCode 1 (the CI build number restarts too), a clean first build, and a clean start for stored data
(settings keys, any database version) so nothing from the test builds is carried over. Plan for it while building: keep stored-data
names tidy and do not add migrations during the baseline. The owner gives the go-ahead for the restart.

## Daily content: where it comes from (Step 3)
- Verses (`assets/verses.json`, 325, rechecked and thinned): Arabic from Tanzil (Uthmani text), English from Saheeh International. Chosen by hand from themed lists, standalone verses only. One per day by date, so the same verse shows all day and it repeats after 325 days.
- Hadith (`assets/hadith.json`, 131, rechecked: duplicates and weak ones removed): Bukhari, Muslim and the Sunan (graded sahih or hasan by al-Albani) via hadith-api, Nawawi's Forty, Hadith Qudsi, and Riyad as-Salihin (from the hadith-json dataset, with the source Nawawi cites). Every one was read and picked, standalone sayings only, so each repeats about 2.8 times a year. Add more only after reading them.
- Arabic font: Digital Khatt IndoPak (used everywhere Arabic shows). Licence not yet confirmed: see `licenses/DigitalKhatt-IndoPak-NOTICE.txt`. The verse's Arabic is now looked up from the Quran reader's IndoPak text by surah and ayah (the Tanzil text in verses.json is only a fallback).
- Still open: show these credits inside the app (Settings, About) before release.

## The sky (Home)
- `SkyScene.kt` (`SkyRenderer`) draws the sky on bitmaps in the background about 24 times a second; `Sky.kt` shows the result. Frames are `assets/sky/{A,B,F,T}NN.webp`, NN = 00 to 59 (A sky, B all ridges with the lake as a hole, F ridges drawn over the mosque, T trees and foreground), made from "The 25th Hour" by Louis Coyle (see `licenses/25th-hour-NOTICE.txt`). Private use only; ask him before any sharing or release.
- The sky clock (sunrise 420, sunset 1020) comes from `Schedule.skyMinute`; the moon's age is the real one. `SkyTest` (Settings, "Test the sky") overrides both for testing and is not saved.
- The design was settled in the sky viewer (an HTML page); the Kotlin follows it. If a frame changes, re-export all four layers.

## The Quran reader (Quran.kt files: QuranData.kt, QuranReader.kt)
- `assets/quran/`: `indopak.txt` (6236 ayahs, words split by a space, ayah 0 = Bismillah of Al-Fatihah), `pages.txt` (548 pages, 16 rows each; each row is where it starts as `ayah:word`; ayah -1 is a surah banner, word -n means surah n, -999 a Bismillah row), `meta.json` (surah names, and the page each surah and para starts on). All taken from github.com/Waqar144/quran_memorization_helper (MIT), 16-line IndoPak.
- Rows are justified by widening the gaps between words; short rows are centred; the font size is fitted once to the width.
- Last page read is saved (`quran` preferences, key `page`). Not built yet: tap an ayah, translation, bookmarks, search.
- Check: the text and the page layout must be read against a printed 16-line mushaf by someone who knows it before relying on them.
