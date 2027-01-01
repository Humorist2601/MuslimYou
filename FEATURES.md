# Features

## Done
- Smaller app: the main font is trimmed to the styles the app uses (about 1.1 MB less)
- Sharing or copying a verse keeps the ayah number at the end of the Arabic
- Reminders: cards appear and leave to the minute; the "fast today" card stays until Maghrib
- Notifications: a tap on the Friday one opens al-Kahf; Friday's Dhuhr is called Jumu'ah; al-Kahf comes a minute after sunrise; the evening fasting notice comes a minute after Isha; the six days of Shawwal are told once, on the 2nd
- Notifications no longer missed: the last third of the night when alarms are set again after midnight, and rare reminders (Eid and the like) when no other is on
- New 365 daily verses (some are short passages, shown as 3:133–135) and 365 daily hadith from Bukhari and Muslim, text from HadeethEnc.com; a tap on the hadith opens it in the book
- Home on a Friday before sunrise now says "Sunrise in", not "Jumu'ah in"
- A bulb beside Share on the verse and hadith of the day opens a sheet with the explanation (Al-Mukhtasar) or the lessons (HadeethEnc), over the blurred page; works offline
- Back gesture in the Quran reader like Brief You / Android's own: the page shrinks to 90%, follows the finger, rounded corners, the Quran home sits behind (smaller, dimmed) and grows back on release
- Quran sheet bar uses the same pill bar as the bottom bar (drag, wobble, outline-to-filled icons)
- Top and bottom fade on the Quran and Hadith pages (Brief You's S-curve)
- Hadith: eight full collections; open a collection to its books, then read like the Duas; search, go-to number, continue card, saved, grade chip
- Verse and hadith of the day open on press (hero-card squeeze); both translations are centred
- Long press on any Share button shares a picture (now also tafseer and hadith)
- Quarter signs in Google Sans; page number centred on the strip
- Prayer times worked out on the phone (no internet): Fajr, Dhuhr, Asr, Maghrib, Isha, sunrise
- Countdown to the next prayer or sunrise, with "Now" and "Next" on the five tiles
- Makruh chip during the three makruh windows (sunrise, noon, sunset), margins adjustable
- Settings: city list (22 Pakistani cities) and "Use my location", calculation method, Asr (Hanafi or Shafi'i), makruh minutes, Hijri date shift, colours follow the sky or the phone
- Hijri date under the city name (Umm al-Qura, shiftable by up to 2 days)
- Rounded Google Sans Flex font, as in Brief You
- Sky test (Settings, "Test the sky"): a bar on Home to set the time of day, play a whole day in 10 to 600 seconds, and pick the moon age; not saved
- The live sky, from the sky viewer: the 25th Hour landscape (60 frames) with a mosque, sun, moon with its real phase and face, twinkling stars, shooting stars, drifting clouds, mist across the landscape, midday lens flare, lit windows at night and the lake's reflections, timed to the real prayer times
- Header collapse: as you scroll, the big countdown shrinks and slides into a compact header line (it morphs, not fades); the sky stays put
- Countdown digits keep their natural widths, so the time sits in the centre; a digit that changes rolls to the new one (like Brief You's hero card), in the big countdown, while it shrinks and in the header
- Friday: after Isha the prayer boxes go by tomorrow (Dhuhr again on Friday night, Jumu'ah on Thursday night), and the Friday card goes away at Maghrib
- "Phone's light or dark" colours still change with the time of day (light and dark versions of each part of the day)
- About in Settings: credits for the landscape (Louis Coyle), verses, hadith and the Arabic font

- App icon: the Nur star (two squares make the eight-point mushaf star, crescent and star in the centre), with a themed version
- Sky mode switches dark and light sharply; every page recolours each minute; prayer times round to the safe side (Fajr and sunrise down, Maghrib and Isha up)
- Fasting reminders for Arafah, Ashura and the six days of Shawwal; a fresh location is fetched when the stored one is over a day old
- Quran page: only an upward swipe opens the sheet; Hadith search, saved list, tafseer and the verse of the day load in the background

- Animated splash in the app's colours: the star builds itself, then its diamond becomes a see-through window onto the live Namaz page

## Next
- Continue reading card

## Later, one at a time
- Other city mosques (every city shows Faisal Mosque for now)
- Azan alerts
- Qibla
- Quran: 16-line page view and verse-by-verse translation

- Sky: midnight (23:59 to 00:00) now blends smoothly into the next day; the faint ground line under the lake is gone; countdown label, number and chip are evenly spaced

- Home: Dhuhr, Asr and Maghrib have a soft accent-tinted background; countdown label, number and chip have equal gaps
- App colours fade smoothly from one part of the day to the next (about 50 sky minutes around each change) instead of switching; eight parts of the day: night, Fajr, sunrise, morning, midday, afternoon, sunset, dusk
- Home: countdown shows just "Fajr in" and a big number (a pill appears only for Makruh time); each prayer cell has a sun/moon icon and a line saying Next, Now, Passed, or how long until it
- Home: sunrise shows as a small pill just above the prayer card (the "Sunrise at" line inside the card is gone)
- Home: More times lists Tahajjud, Ishraq, Duha, Zawal, Awwabin and Islamic midnight; each has an arrow that slides the tile to the middle of the list, blurs the page and opens a box saying what the time means (meanings need checking)
- Home: verse and hadith cards have a faint star pattern turning slowly in a bottom corner (verse right, hadith left)
- Home: More times opens with a soft spring and its tiles pop in one after another
- Home: the countdown now waits until the sunrise pill touches it before shrinking into the header; tapping a time slides it to the left of its own row
- App colours are worked out from the sky itself at every minute (hue and richness), so they follow the real sky from Fajr rose to noon blue-green to sunset amber to ink-blue night, instead of eight fixed sets
- Home: in Ramadan the Fajr and Maghrib cells are renamed Sehri and Iftar, and on Fridays Dhuhr becomes Jumu'ah (with a mosque icon); each renamed cell has its own soft tint, and the countdown says Sehri ends in, Iftar in or Jumu'ah in. Settings has switches to pretend it is Ramadan or Friday
- Home: on Fridays a green card under the prayer times shows one reminder at a time (swipe for the next; 4 reminders, and the al-Kahf one has an Open button that opens the surah in the Quran) with the slow star pattern; the countdown uses the wide font (reminder wording needs checking)
- Qibla button at top right opens a bottom sheet with a live compass dial, bearing and distance to the Kaaba (Qibla.kt); the Qibla tab opens it too
- Qibla sheet redesigned: star-pattern cookie dial that calms and turns green when facing the Qibla, big degrees-to-turn, fixed height (no jump)
- Quran tab opens a full-page reader: the 16-line IndoPak mushaf (548 pages), swiped like a book (page 1 on the right), with surah banners, a Go to sheet (surahs and paras) and the last page remembered. Needs checking against a printed mushaf
- All Arabic in the app (reader, daily verse, daily hadith) now uses the IndoPak font; the daily verse takes its Arabic from the reader's text
- Quran marks: only the ayah circle is coloured (amber for ruku, green for a para quarter); the first word of each para is blue
- Quran home page: hero Continue reading card, map of the 30 paras, go-to box (surah, page, or 2:255), Continue reading card with progress, Friday (Al-Kahf) and night (Al-Mulk) suggestions, recent pages, bookmarked pages, and the surah and para lists; the reader opens from it
- Quran reader rewritten as a port of the reference app: ruled rows, words spread to the page width, calligraphy surah banners, quarter and ruku marks, strip with surah, page and para; touch an ayah for a sheet with its Urdu translation and a bar to move around (Ayah, Surahs, Paras, Bookmarks)
- Quran reader has no top bar (a slight progress line under the page, one segment per para, opens the sheet; so does swiping up); the sheet is redesigned with five places (Ayah, Surahs with search, Paras grid, Saved, Settings) and a sliding bar
- Quran reader settings: colour the marks, ruled lines, keep screen on, Urdu translation size, clear recent pages
- English translation (Saheeh International) in the ayah sheet; Settings chooses Urdu, English or Both
- Sheet bar redesigned: round icons, the chosen place grows into a pill with its name
- Quran: rows fill the page width; one highlight band for the touched ayah; page colours (cream, paper, sepia, forest, AMOLED); Material icons; blur behind the sheet
- Hold Share on an ayah, the verse of the day or the hadith of the day to share a picture card
- Quran slides in from the right with the progressive back gesture; animated search
- Where a ruku end is also a quarter, the quarter sign replaces the ruku ع
- Home is now a rail of four pages (Namaz, Quran, Hadith, Dua) you swipe between; the floating bar follows your finger
- Quran rows no longer stop short when a word has tall marks; pages 1 and 2 are centred at natural width like the reference; ayah circles sit against the next word; Al-Fatihah's banner has the Bismillah
- Bottom bar works like Brief You's: drag the pill along it, it wobbles and ticks, names grow as it arrives
- Quran search box like Brief You's text fields; surah and para lists as tiles with the current one tinted
- Reader uses the app's accent in every page colour; the page number is in the app font and the names sit clear of the first line

- Dua page: Hisn al-Muslim in 13 categories with Arabic, transliteration and English; search, time-of-day card, saved duas, a tap counter, copy and share; categories (no "How are you feeling?" row any more); Names of Allah (99) and of the Prophet (99, the sourced ones first); a searchable dua list with the list button on the right; an option to hide the narration lines. Categories, Saved and the time-of-day card open a list of their duas first; tap one to read it, Back returns to the list

- Namaz page: a fasting reminder card (Monday and Thursday, white days); Quran page: swipe row of tiles (Al-Kahf on Fridays, Ayat al-Kursi after prayer, Al-Mulk, As-Sajdah and Baqarah 285-286 at night); Settings can show each of them

- Quran: a Page by page / Verse by verse switch on the Quran home. Verse by verse reads one ayah a card (Arabic, Urdu, English) like the dua reader, with Ibn Kathir tafseer in Urdu and English in a sheet, a go-to list of ayahs and surahs, and Save, Copy and Share.

- Switches are in the page's colours instead of Android's purple; a long press on a top bar glides smoothly to the top; tapping the bottom-bar icon of the page you are on does the same

- Settings is now a page of rows, one page each for Namaz, Quran, Hadith and Dua (plus Colours, Sky animation, Haptics, Sources and Developer): 12 or 24 hour clock, hide any Namaz card, Quran text size and tiles, Hadith language (Arabic, English or both), text size, grade and keep-screen-on, Dua keep-screen-on, clear saved. The reading sheets keep sizes and a "More in Settings" link
- Settings is a page of its own (search, attention card for location, joined cards with cookie icons, a page each for Namaz, Quran, Hadith, Dua, Colours and sky, Sources, Developer).
- Press feel on back buttons, list rows and Settings rows.
- Settings: Cards on Namaz page, slide and fade between screens, predictive back, haptic ticks.
- Quran reading mode (page by page or verse by verse) is chosen in Settings; the Quran page now starts with search then the hero card, like Dua and Hadith.
- Quran home: the reading mode switch sits under the hero card; Hadith sheet has a Settings tab; Names sheet has a text size switch; Settings title collapses into the top bar and the list fades at top and bottom.
- Hadith: Riyad as-Salihin (1,896) and Forty Hadith Qudsi (40) added; the daily hadith from them now opens in the reader.
- Settings dialogs (blurred background): City (about 95 cities by country, search, use my location), Calculation method with the angles, Asr, Sky animation, and confirmation before clearing saved hadith, duas or the Continue card. About page like Brief You's with the turning logo, version, source code and sources and licences. Developer tools are hidden until the logo is tapped seven times, and stay until turned off on the Developer page, which also puts every test switch back.
- Settings: fine-tune each prayer by minutes, a rule for far north and south (where Fajr or Isha cannot be worked out), and Reset settings.
- Prayer reminders: a notification at each prayer time (Fajr, Dhuhr, Asr, Maghrib, Isha, and Sunrise if you turn it on), silent or with a vibration, a few minutes before if you like; with the azaan too: the first two takbirs (Allahu akbar, Allahu akbar), the same for every prayer. The notification shows the time and city, and opened out the next prayer. An early reminder counts down live, and a Snooze 5 min button shows it again. With the azaan, the whole azaan plays at the time (not at sunrise or on an early reminder) from a small service, and the notification has a Stop button; if Android will not start the service the notification plays the azaan as its own sound instead. Sources and licences page lists every source with its licence or "Not confirmed".
- Azaan for prayer reminders: one recording for the prayers and a separate one for Fajr (both CC0).
- Clear saved items: Quran settings now has Clear recent pages and Clear bookmarks, like Hadith and Dua; every clear or reset dialog uses the error colour. The city list animates as you search. The About logo is a random shape that melts into a circle while held, as in Brief You.
- The Dua card changes with the time of day: morning adhkar, the duas after the prayer, evening adhkar, and the duas before sleep.
- Listen to the azaan from Prayer reminders, with a play and stop button.

- Reminder cards on the Namaz page are all the same height on every page. Friday card: 4 pages (al-Kahf, get ready for Jumu'ah, salawat, the hour of acceptance). Fasting card: the reminder of the day, then three tips (suhoor, break the fast on time, guard the tongue). Seven new cards of 4 or 2 pages, each with its own switch in Settings, Cards on Namaz: last third of the night, Duha, morning and evening adhkar (Open button goes to the Dua page), witr, first nine days of Dhul Hijjah, odd nights of the last ten of Ramadan, Eid. Settings, Developer has a switch for each to show it at any time.

- Each reminder card names itself like the Friday one (Fasting reminder, Tahajjud reminder, Duha reminder, and so on). The adhkar Open button now reaches the Dua page. The slowly turning card patterns keep their angle while you swipe instead of starting again. The Hadith book name on the Continue card is drawn solid, without dark seams.

- Settings, Backup and reset: save everything (settings, bookmarks, saved duas, where you stopped) to a JSON file you pick, restore from one (asks first, then restarts the app), and Reset settings (moved here from the main page). The prayer icons in Prayer reminders (Times) and Fine-tune times match the Namaz page. The azaan preview button goes back to Play when the clip ends.

- Hijri calendar: tap the Hijri date under the city name on the Namaz page. It grows out of the date (the card fades in, widens first and then drops open, one spring, the page behind blurs and dims), showing the month with Gregorian dates under each day, today filled, small dots on sunnah fast days (Monday and Thursday, Arafah, Ashura and the 9th of Muharram), a band on the white days, the Friday column tinted, and a panel for the day you tap. Swipe or use the arrows for other months (the month slides in the direction you go, the title slides with it, and the days pop in one after another with a small tick), Today jumps back, swipe down or press Back to close. Uses the Hijri shift from Settings.

- Every search box is a fully rounded pill (Quran, Hadith, Dua, their lists, Settings search, the city dialog, the hadith number box); the floating label on the Quran, Hadith and Dua searches sits further in to follow the pill's flat edge.

- Daily notifications (Settings, Daily notifications): a notification for the verse of the day (20 minutes after Fajr), the hadith of the day (20 minutes after Dhuhr) and each of the nine reminder cards (Friday, Fasting, Last third, Duha, Adhkar, Witr, Dhul Hijjah, Laylat al-Qadr, Eid), each with its own switch; Friday and Fasting are on by default. A reminder says what its card's first page says. Tapping the verse or hadith opens it; the adhkar one opens the adhkar. Asks for notification permission when a switch is turned on.
- The reminder cards on the Namaz page sit together as one joined list (thin gap, big corners at the ends of the group, small where two meet).
- The status-bar icon for prayer notifications is the Nur star filling its square (it was tiny); an early reminder disappears at the prayer time so its countdown never goes below zero.

- Quran page-by-page themes (reader settings, Page colour): App, Light, Dark, Sepia, Sepia dark, AMOLED (Light, Dark and Sepia dark are new; Cream, Paper and Forest were replaced). The progress line under the page keeps one thickness; the para you are in is only brighter.

- Settings tidied: one Notifications page (prayer alerts, a link to Reminders, "Next notification", "Send a test notification" for a prayer, the verse, the hadith or Friday, and a shortcut to the phone's battery setting); one Reminders and cards page where each of the 11 reminders has a Card switch (Namaz page) and a Notify switch; one Adjust times page (minutes for each prayer, makruh minutes, far north and south, Hijri date); one Keep the screen on while reading switch in the App section; Dua text size; the Quran "Translation" is now "Language" like Hadith; every Clear saved items row is in Backup and reset. The Nightly build has its own launcher icon (night sky), so it can sit beside the normal one.

- Reminders and cards is now four cards like Brief You's Feeds page (Every day, Through the week, Night and day, Special days). Each reminder is a row with two round chips (card, bell; filled is on) and a tap opens a small dialog with its Show the card and Send a notification switches, when it comes, and a test. The status-bar icon for notifications is a crescent and star. The prayer test notification has no Snooze button.

- Reminders page like Brief You's Feed settings: filter chips (All, Notifying, Cards), an All reminders row, and a 44 dp round button for the card and one for the notification on each reminder that switch with one tap; each reminder shows when it comes under its name, and tapping the name opens its times and a test. Snoozing a reminder whose time is more than 20 minutes off now only dismisses it (it showed "Fajr in 628 min" after snoozing a test).

- Dua tab now follows the Hisnul Muslim app's own 10 categories (Illness, Daily Life, Travel, Morning/Evening, Prayer, Wellbeing, Trials, Hajj/Umrah, Qur'anic Duas, Azkar) with its chapter names, and each chapter opens as cards, one for each part (the line before it, Arabic, transliteration, English, "Say 7 times", Save, Copy, Share). Each part can be saved on its own. The notification icon is the app icon's own crescent and star.
- Mosque scene flash fixed (the sky keeps one renderer and draws into four spare pictures), and joined reminder cards show one turning pattern, top right of the first card.
- Colours follow Material 3: the whole palette is generated from the sky's horizon colour (Tonal Spot, 2025), so hero cards are flat primary container, the nav pill, Before sleep and verse cards secondary container, and reminder cards tertiary container. This replaces the hand-made colours described above.
- Reminder cards (and reminder icons in Settings) use the darker 2021 Material tertiary container, so they no longer glare at night and still change with the sky.
- Home: the turning shape is bottom left on Verse of the day and bottom right on Hadith of the day.
- Notifications: the verse, the hadith and the reminders have their own Android channels, and prayer times no longer bundle with them.
- Early prayer reminders vibrate once (nothing in Silent); at the time a new notification says it is now that prayer's time, with three vibrations or the azaan.
- The faint Arabic titles on the Quran and Hadith hero cards no longer show lines where letters join.
- Home: on Fridays the Jumu'ah cell takes the reminder card's colour (the Now and Next highlights still apply).
- More times has an Open clock button that opens the phone's clock app on its alarms.
- Notifications: each prayer time can have its own alert (azaan, vibrate, silent, or the same as the rest).
- Vibrate at prayer time (off by default): sets the ringer to vibrate for a while and puts it back, with separate start and length for Jumu'ah. Needs Do Not Disturb access.
- Hijri calendar: months slide across in one move, the card fits its contents, and "Month's prayer times" lists every day's times for that Islamic month and shares them as a picture.
- Zakat calculator (Settings, Tools): savings less debts against the silver or gold threshold. In Ramadan a card in the Hadith card's colours is last on Home. Figures stay on the phone and are not in the backup.
- Settings, Prayer alerts (was Notifications): general choices on top, then each time with a round bell; no separate main switch. Vibrate at prayer time has its own page. Verse, hadith and other reminders are only under Reminders and cards.
- Open clock works with the standard Android clock; Background activity shows Android's allow box; zakat has Clear all amounts; the month's times share as a picture like the verses.
- The azaan plays at the alarm volume, and stays quiet when the phone is on silent, vibrate or Do Not Disturb. With azaan chosen, Send a test plays it after 10 seconds.
- Alert with has an "Azaan, even on silent" choice. The azaan preview, next notification, test and battery limit are on the Check that it works page.
- Settings: App is one row (theme, haptics, screen on, zakat, backup); About is joined under it at the end. No tip on Reminders and cards.
- Reminders and cards has a card-only Zakat row for the Ramadan card.
- Vibrate alerts: at prayer time three rising waves, each stronger, then a tap (strengths from Android 15); the early warning uses the phone's normal vibration.
- Quran reader: the page bar follows the accent colour in Light, Dark and AMOLED; the لا stop sign stays on quarter-marked circles, with ¼ ½ ¾ beside it.
- Daily verse and hadith: 365 of each, one a day for a year. The added hadith are Bukhari and Muslim only (Riyad as-Salihin and Nawawi's Forty).
