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

## The Quran (QuranData.kt, QuranReader.kt, QuranHome.kt)
- Port of the 16-line IndoPak reader of github.com/Waqar144/quran_memorization_helper (MIT code), read in full: `lib/widgets/read_quran.dart`, `lib/quran_data/*`.
- `assets/quran/`: `indopak.txt` (6236 ayahs, words split by a space, ayah 0 = Bismillah of Al-Fatihah), `pages.txt` (548 pages, 16 rows each; a row is where it starts as `ayah:word`; ayah -1 is a surah banner, word -n means surah n, -999 a Bismillah row), `meta.json` (surah names and banner glyph codes, para names, page each surah/para starts on, rukus, quarter marks, last row of each surah), `ur.txt` (Urdu translation, Junagarhi via Tanzil, one ayah a line), `en.txt` (English, Saheeh International, one ayah a line, taken from the fawazahmed0/quran-api edition eng-ummmuhammad; checked against the surah and ayah counts).
- Row fitting is the reference's: text at a fixed 25 (34 on big screens); a line box of 1.4 em (the font itself is 2.2 em tall); unless it is the last row of a surah (or pages 1-3), the gaps between words are widened until the row is as wide as the page (`round(diff / spaces)`, diff over 10), else 2/1/0 by how far it overshoots; a row still too wide is scaled down. Rows are ruled, top-aligned, with a strip above (surah, page number, para).
- Marks: only the ayah circle is coloured (amber = end of a ruku, green = a quarter of a para, green wins); the first word of each para is blue. No box behind them. Where a ruku end is also a quarter, the quarter sign (¼ ½ ¾) replaces the ruku's ع on the circle (the ع is U+08D6 in the marker word). Printed mushafs put these in the margin (ع with three numbers, ربع/نصف/ثلاثة), which the 16-line reference replaces with colour.
- Banners use the calligraphy fonts `surah_names.ttf` (glyph code from meta.json, then U+E903) and `bismillah.ttf` (U+FDFD). Deviation from the reference: Al-Fatihah's banner has no Bismillah (the text has it as ayah 1).
- Quran tab: home page first (go-to box, Continue reading hero card with a line of the page and the surah calligraphy as watermark, a map of the 30 paras (done / now / to come, touch to open), Friday/night suggestion tiles, Recent, Bookmarks, Surahs/Paras), reader opens from it. The reader has no top bar: the strip above the page names surah, page and para; Back closes it; the progress line under the page (30 para segments, page 1 at the right; `ProgressStrip` in QuranReader.kt), swiping up, or touching an ayah, opens the sheet (QuranSheet.kt). The sheet has one bar with five places: Ayah (Arabic, Urdu translation, Copy/Share/Save page), Surahs (search), Paras (grid), Saved, Settings (colour the marks, ruled lines, keep screen on, translation Urdu/English/Both, translation size, clear recent pages). The bar is icons; the chosen one grows into a pill with its name. Bookmarks are pages (touch the page number). Stored in `quran` preferences: `page`, `recent`, `bm`, `marks`, `lines`, `keepon`, `trans`, `lang`.
- Not built yet: search inside the text, tafsir, audio, marking mistakes, font size setting.
- Check: text and layout must be read against a printed 16-line mushaf by someone who knows it; the Friday (Al-Kahf) and night (Al-Mulk) suggestions need their wording confirmed; Tanzil's terms (keep the text unchanged, credit tanzil.net) apply to the translation.

## Quran: later changes
- Rows are widened exactly to the page (the reference rounds and leaves them a few px short). The last row of a surah stays short.
- The touched ayah is one rounded band behind its words in each row (drawn in MushafRow), not a background on each word.
- The strip above the page is 22 dp with its own line box (the font is tall and was clipped). Banner and Bismillah texts also have a line box.
- Page colour setting (App, Cream, Paper, Sepia, Forest, AMOLED): `quranPal` in QuranHome.kt, stored as `theme`; applies to the Quran home, reader and sheet.
- Icons are Material Symbols paths in MIcons.kt (no icon library). Sheet uses the local ModalBottomSheet (PageBlur.kt) so the page blurs; do not import the material3 one.
- Long-press Share (ayah sheet, verse and hadith of the day) shares a picture made by ShareCard.kt (cache/share, FileProvider `${applicationId}.files`).
- Quran slides in from the right and uses the progressive back gesture (PredictiveBackHandler in QuranSection; manifest has enableOnBackInvokedCallback). Search on the home page folds sections and animates results.

## Home rail (Brief You style)
- MainActivity holds one HorizontalPager with three pages: Namaz (HomeScreen), Quran (QuranSection with embedded = true) and Hadith (HadithPage.kt). The floating bar (FloatingBar in Cards.kt, tabs in BAR_TABS) lives above the pager; its pill follows the swipe (nearest page), ticks on a change, and tapping a tab scrolls to it. Qibla is only the button at the top right of Namaz (the Qibla tab is no longer in the bar).
- While the Quran reader is open the bar slides away and the rail will not scroll (`onReader`). Back on Quran or Hadith goes to Namaz first. The reader still slides in from the right with the progressive back gesture; the Quran page's own leave animation is only used when `embedded` is false.
- Quran rows scale only by width (a tall word used to shrink its whole row). Pages 1 and 2 (Al-Fatihah, the start of Al-Baqarah) keep natural word gaps and centred rows, as in the reference app. The circle that ends an ayah is glued (3 dp) to the last word of its own ayah (it used to be glued to the first word of the next ayah, which looked wrong) and takes no part in the spreading; Al-Fatihah's banner also carries the Bismillah calligraphy.
- A quarter's sign (¼ ½ ¾) is drawn small and green above the ayah circle (MushafRow), in place of the circle's own small mark (ruku ع, U+08D6, or stop sign, U+06D9, stripped in QuranData.lines).
- The Quran page colour setting applies only inside the reader (and its sheet); the Quran home page always uses the app's colours.

## Bar, search and lists (0.1.47 work)
- The bottom bar (NavBar.kt) is a port of Brief You's BriefFilterBar: the pill follows swipes, can be dragged along the bar with ticks, wobbles when it settles, names grow as the pill nears, icons turn outline to filled, and the row is drawn twice (bar colours and pill colours clipped to the pill). Icons are Material Symbols paths (MIcon.MOSQUE, MENU_BOOK, ARTICLE). NavPill.kt is Trainable's movement maths via Brief You and is GPL-3.0: fine for a private app, but Muslim You must be GPL-3.0 if it is ever shared.
- The Quran search is Brief You's text field style (ChipSearch in QuranHome.kt): tonal rounded box, label that rises onto the top edge as an accent chip, springs on the outline.
- Surah and para lists are rounded tiles (ListTile) with a number badge, detail line and calligraphy; the one you are reading is tinted.
- The reader keeps the app's accent in every page colour (quranPal only changes the page, text and container colours). The strip above the page is 28 dp (names, then 6 dp of air) and its page number is in the app's sans.


## 0.1.48 notes
- `BackPreview.kt`: back gesture constants/easings from Brief You; `QuranSection` drives reader and home layers from `phase/prog/settle`.
- `PillBar` (NavBar.kt) is the generic bar; `FloatingBar` wraps it with the pager, `QuranSheet` uses it with `pagerState = null`.
- `EdgeFade.kt`: S-curve brush; fades are overlays in MainActivity, hidden on the Namaz page and in the reader.
- Pager keeps all 3 pages composed (`beyondViewportPageCount = 2`) with a `pal.bg` background: fixes the black flash returning to Namaz.
- Nothing compiled locally; CI only.

## 0.1.49 notes
- `LocalPageActive` (PageActive.kt): off-screen home pages stop the sky renderer, clock tick and turning patterns (battery).
- Bar keeps its card background and shadow; fades are single soft S-curves (top: status bar + 64 dp, bottom: 150 dp), no solid slab.
- `onReader` is false from the moment the back gesture is let go, so the bar returns while the Quran home grows back.
- Back gesture now follows Brief You's BackPreview.kt line by line: `backPre`/`backPlace`/`backDim` in BackPreview.kt are its `preCommit`/`placement`/`dimFade`. Raw progress goes through the system curve at drawing time; the dim is full strength from the first frame (backdrop dimmed too); the screen behind sits at -96 dp from the start; commit is a linear 450 ms with the emphasized curve applied in the maths (the leaving page fades in the first 20% of linear time); corners are the display's own radius.
- Opening the reader is the reverse of the back gesture's end (home slips -96 dp and dims, reader grows from 92% and slides in from +96 dp, fading in over the first quarter; 450 ms emphasized). The app bar returns only when the home has nearly grown back (settle >= 0.6) so it never sits out of line with the home.
- Fades as Brief You: Quran header draws a 28 dp S-curve over the list below it; the bottom fade is 94 dp + nav inset on every page incl. Namaz; Hadith has a top fade under the status bar.
- Closing: the one-frame glitch after closing (home shifted left and dimmed) was the opening animation's state outliving the reader by a frame; now cleared in the same step as `reader = null`, and the home only uses it while a reader is open. Page-you-leave fade is back at Brief You's 0.2. Quran home list runs to the screen bottom (nav-bar padding made a hard rectangle); its bottom padding includes the nav inset.
- Quran hero card: bar and arrow centred on one line, the go button is a 9-bump cookie; PressFeel.kt is Brief You's press feel (squeeze to 98%, corners 36 -> 20 dp, cookie turns one bump, arrow leans 4 dp).
- Hero card verse: ellipsis at the end (left) instead of no-wrap, so the start of the line is never cut off at the right. Quran list has 24 dp top padding so the search chip's label sits below the header fade at rest.
- Reader: swiping up 56 dp anywhere on the page opens the sheet (Surahs tab) like a tap on the progress line (the old pill is gone, 0.1.58). Swipe lag Namaz -> Quran: the Quran text is now loaded at start in the background, and pages rest (sky, clock, patterns) while the rail is being swiped (`LocalPageActive` also needs `!pager.isScrollInProgress`). Not measured on a device: if it still lags, next suspects are the first draw of the Surahs list's calligraphy tiles and the sky bitmap upload.
- Reader sheet: every tab fades at its top and bottom (`sheetFade`, 18 dp S-curve, with 14 dp top padding so the rest state is clear); Surahs search is `ChipSearch(compact = true)` (same box and rising chip as the Quran page, 46 dp); the Paras grid runs right to left (para 1 top right), each card keeps LTR text. Hero chevron leans 8 dp while held and 8 dp more on open.

## 0.1.58 (not yet built)
- Hero card no longer flashes the old verse on closing: `QuranSection` holds `lastPage`, the reader reports each settled page (`onPage`), and the recent list is refreshed at the start of the close (`recentTick`).
- Reader: slight progress line (`ProgressStrip`) replaces the pill; tap it or swipe up to open the sheet. Not seen on a device.
- Home top buttons now draw Material Symbols (MIcon.TUNE for settings, new MIcon.EXPLORE for Qibla) instead of the hand-drawn SettingsIcon/QiblaIcon (now unused). Card top corners flatten (28 dp to 0) as the card meets the compact header, and the sunrise chip fades out before it reaches it (was showing as a ghost behind the countdown). Not seen on a device.

- Hero chevron: the lean was sideways in the turned cookie's frame (it drifted down-right while pressed); now compensated so it moves straight right. Not seen on a device.
- Makruh chip: it now rises exactly with the page once the Sunrise chip touches it (was 30 dp over the morph, so the Sunrise chip rode over it) and fades a little sooner. Not seen on a device.
- Hero chevron stays centred in the cookie (no lean, glyph centred); the cookie still turns while pressed. Supersedes the lean in 0.1.56-0.1.59.

## 0.1.61 (not yet built): Dua page
- Fourth tab `Dua` (`BAR_TABS`, icon VOLUNTEER_ACTIVISM; pager page 3 = `DuaSection`). Files: `DuaData.kt` (loader for `assets/dua/duas.json`), `DuaPage.kt` (home + reader), `ReaderHost.kt` (reusable back-gesture/opening host, same maths as QuranSection's copy, which was left untouched).
- Data: Hisn al-Muslim, 268 duas / 132 chapters grouped into 13 categories, built from the Hugging Face dataset `M-AI-C/hisnulmuslim` (diacritised Arabic, transliteration, English, references). **The dataset states no licence and the English/transliteration are third-party work: confirm before sharing the app.** Wording and references have not been checked by a person. Builder script was in /tmp (not kept): schema is `groups[].items[] {ch, ar, b:[[t|e|n, text]], ref, n}`.
- Home: search (chapter, English, category), time-of-day card (morning before 12:00, evening from 15:00, simple hour windows), Saved duas row (prefs `dua`/`bm`), connected category rows. Reader: one dua per page, transliteration toggle and Arabic size (tune button), Save/Copy/Share, Previous/Next.
- The counter is a free tap counter (hold to reset), not a target like 3/33: the dataset has no structured repeat counts. Counts reset when the reader closes.
- Not compiled locally, not seen on a device.

## 0.1.62 notes
- Dua reader: bar now hides correctly (ReaderHost read `readerOpen` once inside `derivedStateOf`; now read directly). Settings moved out of the header into `DuaSheet.kt`, a bottom sheet like the Quran's (tabs: Duas list of the category, Categories, Saved, Settings), opened by the round list button bottom right. Switching category or opening a saved dua rebuilds the reader (`key(open)`), so the counters reset. Not compiled locally, not seen on a device.

## 0.1.63 notes
- Dua names: `DuaData.NAMES` maps Hisn numbers to the names people search by (Ayatul Kursi, Dua-e-Istikhara, Teen Qul, Sayyid-ul-Istighfar, Durood-e-Ibrahim, Iftar ki dua, Safar ki dua...). The first name (now English, e.g. "Before eating", "Breaking the fast"; the Roman Urdu names like Khane se pehle ki dua stay after it for search only) replaces the chapter title as a dua's heading; search matches names ignoring spaces and dashes. The dua text is untouched. Some Pakistani versions differ from the Hisn one (Qunoot is "Allahumma ihdini", not the Hanafi "Allahumma inna nasta'inuka"; Iftar is the Hisn one, not "Allahumma inni laka sumtu"; Janaza is the Hisn adult dua): the name points to the nearest dua in this book. Names are my mapping, not checked by a person.

## 0.1.64 notes
- Dua reader redesigned (mockup "Dua reader redesign mockup.png"): Arabic defaults to 24 (was 28); the pink chapter pill became a plain heading (dua name, with the chapter under it when it has a common name); the card runs to the bottom edge and fades under one floating bar (list button, Previous, slim tap counter, Next in the accent colour). Not compiled locally, not seen on a device.
- Open: dua 74 (Istikhara) and similar carry the hadith narration in the Arabic before the dua itself; splitting it needs a person to check, so it is not done.

## 0.1.65 notes
- Dua reader bar is 290 dp wide, centred (was full width); counter shows just the count and "tap" at zero.
- Haptics in the Dua page: list button, Save/Copy/Share, category rows, and one tick each time a dua settles (swipe or Previous/Next); counter ticks as before, hold = stronger.
- Dua Share works as in the Quran: tap shares the text, hold shares a picture made with ShareCard (no surah calligraphy; English as the translation; footer "name · Hisn al-Muslim N"). Long Arabic (e.g. Istikhara with its narration) shrinks to fit down to a minimum size and may still overflow: not seen. Not compiled locally.

## 0.1.67 notes
- Dua counter haptics: a crisp click (ContextClick) the moment the finger lands, a Confirm buzz on every 33rd count, LongPress on reset. Previously only a faint TextHandleMove on release. Not felt on a device yet.

## 0.1.68 notes
- Dua home reworked: a "How are you feeling?" row of 7 situations (Worried, Afraid, In debt, Unwell, Doubts in faith, Seeking forgiveness, Travelling) that open the reader on duas gathered from several chapters; the 13 categories are shown under four headings (Every day, Worship, Hard times, Life and journeys), with home+wudu and travel+Hajj each joined into one row. Search lists matching situations first.
- Data: DuaData.build() picks each situation's duas by Hisn number (chosen by me from the chapter titles, not checked by a scholar or any person: verify before sharing). Missing numbers are skipped so counts are real.
- Not built from the mockup: the separate situation page (tapping a situation opens the reader; its list button shows the duas). The Names pages and the list-button-on-the-right redesign are still unbuilt.
- New icons: SENTIMENT_DISSATISFIED, PAYMENTS, HEALING.

## 0.1.69 notes
- Dua reader bar is now Previous | counter | Next | list (list button on the right). The list tab of the sheet has a search field, a "N duas · M saved" header, and richer rows (number badge, name, one line of English, the first Arabic words on the right, an orange bookmark if saved); it opens scrolled to the current dua.
- Names pages: two tiles under the time-of-day card open a reader (Allah's 99 names, and the Prophet's names). Same shape as the dua reader: progress line, Arabic in a rounded panel, how it is said, meaning, source; bar is Previous | Copy | Next | list; the list is a sheet. A small ﷺ follows النبي only in the Arabic of the Prophet's tile (Mehr Nastaliq, the one app font that has the sign).
- NamesData.kt: the 99 names follow the usual Tirmidhi-style list (printed lists differ in a few names); meanings are my own short renderings. The Prophet's list holds only names with a source (Qur'an, or hadith in Bukhari 3532 and Muslim 2354-2355), 16 of them, not the longer popular lists. Nothing here is checked by a scholar: verify before sharing. The tile count is the real count (99 and 16).
- "Hide the narration" (Dua settings tab, on by default): trimArabic cuts the narrator's introduction before the first quote or bracket when the Arabic opens with said/used to/from; trimBlocks drops introducing lines ("...by saying:") and cuts "X said:" prefixes from transliteration and English. Heuristic, so some duas may still show a little narration, or lose a lead-in: check Istikhara (74), 146, 218, 224. Copy and Share follow the setting.
- Fix: opening a dua from search now closes the keyboard first (before, the keyboard stayed up, and closing it with Back also left the reader).

## 0.1.70 notes
- The Prophet's names are now 99: the sourced ones first (Qur'an, or Bukhari 3532 and Muslim 2354-2355, source shown on the page), then names from the popular lists marked "From the popular list of 99; printed lists differ, and this one has no single source". I wrote this list myself from commonly printed names (a web page of 99 could not be copied, and had errors); it is unchecked by a scholar, so verify before the app is shared. Some printed lists run to 200.
- Fixes: the ﷺ on the Prophet's tile is now its own text to the left of the Arabic (it overlapped the ي inside one text run); the Arabic in the Names list and the Dua list sheets is right-aligned (TextAlign.End in right-to-left text means left, so it is now Right).

## 0.1.71 notes
- Names readers (Allah, Prophet) now run right to left like the Arabic: the pager uses reverseLayout, so swiping left to right gives the next name, and the bar is Next | Copy | Previous | list with the arrows flipped (DuaRound has a new flip parameter). The Dua reader is unchanged.
- The progress line in the Names readers now fills from the right.
- Blank sky for a moment on returning to the Namaz page (reported, not reproduced here): the pager keeps only 2 pages beyond the view, so from the Dua tab (page 3) the Namaz page is dropped and rebuilt, and its Sky had no picture until the first one was drawn. Sky.kt now keeps the last picture and colour and starts from them. If it still flashes, the next step is beyondViewportPageCount = 3 in MainActivity (all four pages kept, at a memory cost).

## 0.1.73 notes
- Names readers now have Save, Copy and Share under each name (same DuaAction buttons; Share tap = text, hold = picture). Saved names are kept in the "dua" prefs (StringSet nbm, ids like PROPHET:12) and show an orange bookmark in the names list; there is no separate saved-names page yet. The bar is Next | Random | Previous | list (Random = shuffle icon, jumps to another name at random; no counter and no Copy button in the bar: Copy is under the name). New icon: SHUFFLE.

## 0.1.74 notes
- Friday card on the Namaz page: 4 reminders (al-Kahf, ghusl and fragrance, go early, salawat). The al-Kahf reminder has an Open button: it sets QuranOpen.pending (QuranOpen.kt), MainActivity moves the rail to the Quran page, and QuranSection opens its reader at that surah once the page is on screen. Back from that reader lands on the Quran page, not the Namaz page. The reminder wording and the "last hour" saying are unchecked by a scholar; verify before sharing. - The whole reminder row (not only the small Open pill) opens its surah too.
- Dua list first: `DuaOpen.start == -1` means list page (`DuaListFirst` in DuaPage.kt, reuses `DuaListTab`); a tapped row sets `chosen` and shows `DuaReader`; an inner `BackHandler` returns to the list. Search results and in-reader category switches pass start >= 0 and open the reader directly.

## 0.1.75 notes
- Fasting card on the Namaz page (Reminders.kt `fastReminders`, shown with the generic `ReminderCard` from FridayCard.kt): Monday and Thursday (today until 6 pm, the evening before from 3 pm) and the white days (13-15 of the Hijri month, plus "begin tomorrow" on the 12th; follows the Hijri day shift in Settings). Never shown in Ramadan, on 1 Shawwal or on 10-13 Dhul Hijjah (fasting not allowed). Sources found: Tirmidhi 745 and 747 (Monday/Thursday), Tirmidhi on the 13th-15th. Wording unchecked by a scholar.
- Quran page tiles are now a swipe row: Al-Kahf (Fridays), Ayat al-Kursi 2:255 (30 minutes after a prayer, from Schedule.moment), and at night (8 pm to 4 am) Al-Mulk, As-Sajdah and Baqarah 285-286. Sources: Bukhari 5009/Muslim 807 (last two ayat), Tirmidhi 3404 and 2891 (Sajdah and Mulk), Nasa'i / Ibn Hibban (Ayat al-Kursi after prayer). Al-Kahf's Friday virtue is disputed in grading: word it softly. Ya-Sin and Al-Waqi'ah left out on purpose (weak or fabricated narrations).
- Settings > Test Ramadan, Friday and reminders: switches for the fast card, the white days card, the night tiles and the Ayat al-Kursi tile (FastTest.kt).
- Namaz page: the prayer sheet has a minimum height (screen minus the top bar) so it can always scroll up to touch the top bar, however short the verse and hadith are.
- Dua: categories, situations, Saved and the time-of-day card open a list first (DuaListFirst); the list-to-dua change slides.
- Names bar: removed two stray shuffle buttons (it is Next | Random | Previous | list). Back buttons in the Dua and Names readers and the dua list page have a tinted circle.
- Cohesion: the Names reader now has the same bar as the Dua reader (290 dp, Next | Random in the counter's slot | Previous | list), and the Dua reader has the same progress line under its header (both fill from the right, as the Names one does). Duas that share a chapter title (176 duas in 40 chapters, 25 in "In the morning and evening") get a title of their own from the first words of their English (`Dua.distinct`, set in DuaData.build); the chapter name still shows under it in the reader. Titles come from the English text, so check a few for odd cuts.
- Verse by verse Quran (VerseReader.kt, Tafsir.kt): a "Page by page | Verse by verse" switch on the Quran home (prefs quran/verseMode). In verse mode every way into the reader (hero, tiles, Friday card, surah list, recent) opens VerseReader at the ayah (page -> first ayah of the page, or the saved ayah quran/verse if it is on that page). It reads one surah in a pager: header (back circle, surah, "Ayah n of N", glyph), progress line from the right, a card per ayah (IndoPak Arabic, Urdu Nastaliq, English Saheeh, a Tafseer row, Save/Copy/Share; Share hold = picture via ShareCard), and the Names-style right-to-left bar Next | surah:ayah pill | Previous | list (the pager is reversed, swipe right for the next ayah) (Next at the last ayah goes to the next surah). The list sheet has Ayahs / Surahs / Settings (Urdu and English on or off, Arabic size). Saved ayahs: prefs quran/vbm ("2:255"), no saved page yet. The tafseer sheet has Urdu | English tabs and a text size.
- Tafseer data (assets/tafsir/{ur,en}/<surah>.json, about 25 MB raw): Tafseer Ibn Kathir (Urdu) and Tafsir Ibn Kathir (abridged, English) from github.com/spa5k/tafsir_api (MIT covers the packaging only; the texts come from quran.com and the English abridged Ibn Kathir is a Darussalam work, so its licence for bundling is UNCONFIRMED; get permission or swap the source before sharing the app). Format {"g": [texts], "m": [index per ayah]} because Ibn Kathir explains ayahs in groups. Check APK size on the first build.
- Verse mode opens at the right ayah: surah rows, search results, tiles, the Friday card and para rows pass an ayah (QuranHome onOpenAyah, QuranOpen.pendingAyah) because a surah can start part way down its page; hero, recent, bookmarks and page chips still open the page's first ayah (or the saved ayah if it is on that page). Back circles in the readers are 38 dp; the reminder card rows are 70 dp so two-line notes fit; Quran tiles size to their text.
- Quran home: Recent ends with a Clear tile at the far end of its row (removes prefs quran/recent). Bookmarks shows saved ayahs (prefs quran/vbm) in verse mode and saved pages in page mode. The verse reader's list sheet has a Saved tab (tap to jump, bookmark to remove). In the page reader the bookmark mark beside the page number has a slot on each side, so the number no longer moves when a page is bookmarked.
- Tafseer is now a page of its own (TafsirPage.kt), opened from the verse reader's Tafseer row and from the ayah sheet in page mode ("Tafseer" row). English first, then Urdu (prefs tafsirLang2: 0 English, 1 Urdu). It shows the ayah (or the first three of a shared explanation), headings (short lines in the English text), Arabic quotations in their own block, and a bar Next | s:n-m pill | Previous | list, like the verse reader; the pill and the list open a sheet with Ayahs / Surahs / Settings (text size, line spacing, ayah on top, Copy, Share). TafsirPage sits in a ReaderHost (progressive back gesture) inside VerseReader and QuranReader; its back circle goes through the back dispatcher; the page reports where it ended with onMoved. In page mode the ayah sheet hides itself with its own slide before the tafseer opens. Page chips and the Recent Clear tile are 56 dp tall. Next/Previous move between explanations (Tafsir.range finds the ayahs that share one); closing returns the verse reader to the ayah you ended on. Urdu headings are not picked out (they run into the first sentence).
- Dua list to reader slide: solid slide (no fade; the fade made the two pages ghost into each other in a recording). Bottom sheets: the first row starts 20 dp down so the 18 dp top fade does not cover it at rest. Quran home: less space above the search box.

- Colour scheme (Phase.kt palAt): Material 3 roles coloured by the scene. Surfaces and text are low-chroma neutrals tinted by the top of the sky; primary (Next tile, nav pill, buttons) takes the horizon hue; secondary (cont/onCont: Now tile, verse card) the top of the sky; tertiary (Pal.rem/onRem, the reminder card in FridayCard.kt) the horizon hue + 60 degrees. Tones are HSL lightness approximating M3 tones (dark: surface 7, container 12, primary 78; light: surface 97.5, container 93, primary 38). Before, one hue averaged over the whole sky gave plum at Asr, and a fixed green over it went muddy. Unverified on a device.

- Direction rule for progress: anything that measures progress through Arabic text fills from the right (verse reader, tafseer, dua and names readers, the Quran page strip, and the Continue-reading card bar). The para number grid on the Quran home still runs 1 to 30 left to right (a decision is open). Sheets must use the project's ModalBottomSheet (PageBlur.kt, blurs the page behind), never import material3's: VerseReader, DuaSheet and NamesPage had imported the Material one and so had no blur until 0.1.84. First rows of sheet lists start 20 dp down (the top fade is 18 dp).

- Page-by-page sheet (FollowSheet.kt): the Quran reader's sheet is drawn in the window, not as a dialog, so that swiping up anywhere on the page pulls it up with the finger (draggable on the page column; SheetFollow.progress 0..1; lifting the finger settles it by velocity or the nearer end). Tapping an ayah or the progress strip animates it open. The page behind blurs through a graphicsLayer render effect (Android 12+) and the dim is drawn in the sheet. Pull down from its handle, or from a list that is scrolled to its top (nested scroll), to close; Back and a tap on the dim close it. Other sheets still use the dialog sheet (PageBlur.kt). Unverified on a device (written without a compiler).

- Recitation (parked by the owner, not started): mockup "Recitation mockup.png" was approved in outline only. Decisions so far: first reciter Yasser Ad-Dussary (EveryAyah folder Yasser_Ad-Dussary_128kbps, one mp3 per ayah, e.g. .../001001.mp3), stream and keep what is played, both readers. The app has no INTERNET permission and the owner wants it offline only, so the complete recitation must be inside the APK: plan = a separate CI job downloads all 6,236 ayah mp3s from EveryAyah, re-encodes mono Opus 32 kbps (about 180 MB, estimate; 48 kbps about 260 MB), publishes it as a release asset, and the normal build fetches it (cached) into assets with noCompress for opus; play with Media3 from asset:/// URIs. The owner said: do the recitation LAST. Licence of the EveryAyah recordings is unconfirmed.

- Hadith (HadithPage.kt, HadithData.kt, assets/hadith/): eight full collections (Bukhari 7,589, Muslim 7,563, Abu Dawud 5,274, Tirmidhi 3,998, Nasa'i 5,765, Ibn Majah 4,343, Muwatta Malik 1,858, Nawawi's Forty 42), Arabic and English, from fawazahmed0/hadith-api (editions eng-/ara-<id>.json, fetched with curl from raw.githubusercontent.com). Built by a one-off Python converter (not in the repo; pairs eng and ara by hadithnumber, groups by reference.book): assets/hadith/collections.json, <id>/index.json (name, count, books as [name, count, global start, first number, last number]) and <id>/<k>.json per book as [number, arabic, english, grade]. The reader pages over the whole collection by index (0..count-1), loading one book file at a time (LruCache of 8). Numbers are strings because some are fractional (402.2). Grades exist for the four Sunan and Malik (al-Albani); Bukhari and Muslim are stamped "Sahih" by the converter (the scholarly consensus on those two books; the source has no grade field for them). English "Narrated X:" is split off into a muted line. Home: search box (goto "bukhari 25" or an English word, 3+ letters, first 40 hits), Continue card (prefs "hadith" key "last" = id:index), collections grid (no hadith of the day here any more; hadith.json still feeds the Namaz home card). A collection opens on its list of books (HadithListFirst, same pattern as DuaListFirst), then the reader built like the Dua reader: header with back, name and n of N, right-to-left progress line, one card per hadith (title, grade chip, Arabic, narrator, English, reference, Save/Copy/Share) fading under the same pill bar (Previous, number, Next, list). The list button or the number opens the sheet (Books, Number, Saved). Riyad as-Salihin and Forty Qudsi are not here (no source with matching Arabic and English). Unverified: religious wording, licence of the hadith-api texts, and everything on a device (written without a compiler). APK grows by about 14 MB.

- Share rule: everywhere the app has a Share button, tap shares text and long press shares a picture (ShareCard). Tafseer's Share now does this too (first 700 characters, no Arabic ayah); Hadith's picture drops the Arabic when it is over 380 characters and cuts the English at 650.

- Daily cards open their content: the verse of the day (VerseCard) opens the Quran reader verse by verse at that ayah (QuranOpen.pending/pendingAyah, as the Friday card does); the hadith of the day (HadithCard) sets HadithOpen.pending to its source line, MainActivity moves to the Hadith page, which resolves it with HadithData.parseSource and opens the reader at that hadith. Riyad as-Salihin and Hadith Qudsi sources (not in the full collections) only bring up the Hadith page. Both cards use rememberPressFeel (squeeze 0.98, corners 28 to 18 dp) like the hero card. The numbers in hadith.json are assumed to match the hadith-api numbering: unverified, a mismatch would open a different hadith.

- Home pages match: Dua, Quran and Hadith homes share one layout (fixed title row 26 sp plus Arabic 22 sp with the 28 dp fade, list top 10 dp, 20 dp sides, section labels 14 sp muted at 24 dp, hero card 36 dp corners with press squeeze and cookie button, tiles 28 dp on on.copy(0.07) with the Arabic name and a round go button). Keep them in step when one changes.
- Hadith books: the source's "book 0" holds hadith it could not place (311 in Bukhari, 344 in Muslim, 82 in Nasa'i, 18 in Malik); the converter now puts it last as "Other hadith" instead of first as "Introduction".
- FollowSheet: only the handle strip drags the sheet; a list at its top pulls it down by scrolling, and a list's own flick never closes it (closing by flick needs 1,800 px/s on a pulled sheet). Before, any fast downward flick that ran out at the list's top closed it.
- Hadith books list (HadithBooks in HadithPage.kt) is one composable used both as the page before the reader and as the Books tab of the sheet, built row for row like DuaListTab (title and count line, compact search, 38 dp number circle, name, range, size at the right). The reader's middle pill is a 26 dp rounded box showing "No. <hadith number>", where the Dua reader shows its counter.
- List to page (DuaListFirst, HadithListFirst): the list is the "home" and the dua or hadith page the "reader" of a nested ReaderHost, so opening slips the list left and back follows the finger like the other readers (before, a fixed-time slide and a plain BackHandler). The inner host has priority for Back while its reader is open; the outer one (home to list) takes over after. When a page is opened straight from Continue, both slides play together.
- The verse of the day always opens verse by verse (QuranOpen.pendingVerse sets a temporary forceVerse in QuranSection for that reading; the saved page or verse mode is not changed).

## 0.1.89 notes
- Every switch now uses `AppSwitch(p, checked)` (Ui.kt, the Quran sheet's look in the page colours). Do not use material3 `Switch`: it shows Android's purple.
- Going to the top: `smoothToTop()` (LongPressTop.kt) is one steady glide for `LazyListState` and `ScrollState`; `animateScrollToItem(0)` jumped part of the way on long lists. A tap on the bottom-bar icon of the page you are on calls `ToTop.ask(page)` (PillBar `onReselect`); each home page listens with `LaunchedEffect(ToTop.tick)` and its own page number (0 Namaz, 1 Quran, 2 Hadith, 3 Dua).
- Agreed but not built yet: the settings pages (mockups "Settings page", "Settings move" and "Settings per page"), sharp dark/light switch in sky mode, minute colour refresh, background loading, compass fix, safe rounding, extra fasting reminders, fresh location, accessibility, DESIGN.md update, ayah numbering clean-up.
