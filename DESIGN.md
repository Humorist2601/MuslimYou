# Muslim You: design basis

Approved mock-up: "Muslim You Home" (design canvas). Ask before changing anything approved here.

## Principles
Calm; say each thing once; honest states; Material 3 Expressive; Google Sans Flex.

## Home, top to bottom
1. **Sky** (full width): settings (a gear) alone on the left, one button on the right for the Qibla and tasbih (a compass whose circle is finished by three beads), city and Hijri date (tap the date for the calendar),
   the countdown to the next prayer or sunrise, a chip only during makruh time, and the living sky with
   the sun or moon and one mosque.
2. **Prayer card**: a sunrise chip just above it, five connected tiles ("Now", "Next", past ones muted)
   and "More times". Reminder cards sit under it as one joined group.
3. **Verse** and **hadith** cards, same layout. A bulb beside Share opens a full-height-capable sheet with only the
   explanation or lessons, in joined boxes of the card colour (approved 31 December 2026).
4. Floating pill bar: Home, Quran, Hadith, Dua. On scroll, a compact header with the countdown. The countdown's digits are proportional so it centres, and a changed digit rolls.

## Colours
By default the whole screen follows the sky; a setting follows the phone, or stays light or dark. The roles are under "Colour (Material 3)" below.

## Mosque
Every city shows the same mosque. A different one for each city is not built.

## Shape
Corners 6 / 16 / 24 / 28 / 32; connected groups 24 outer, 6 inner, 3 dp gap; pills fully round.

## Prayer times
Changeable in settings. Default: University of Islamic Sciences, Karachi, with Hanafi Asr.

## Makruh times (defaults, adjustable; not a ruling)
Sunrise to 20 minutes after; 10 minutes before Dhuhr; 20 minutes before sunset until sunset.

## Tokens (0.1.91)
- Corners: 6 (inside a joined group), 16 (small cards, fields), 24 (cards, group outside), 32 (sheets, big tiles), full round (buttons, pills).
- Text (Latin): 12 small line, 14 secondary, 16 body and row titles, 20 titles, 26 page titles on the home pages, 34 wide Settings title, 44 clock. No other sizes. Arabic and Urdu sizes are separate (the reader's size setting).
- Round buttons are 44 dp. Side margins are 16 dp on every screen (the Brief You rule); text that lines up with a card's text sits 4 to 8 dp in from that.
- Press: `pressClick` squeezes to 0.9 on round buttons and 0.96-0.98 on rows. The press mark is in the text colour (`LocalRippleConfiguration` in MainActivity) and is clipped to the shape.
- A choice between two or three things is always `SlideSwitch`: a pill whose accent glides to the one you tap, with a small buzz. The Reminders filter chips are the one exception (as in Brief You).
- Settings rows: icon on a cookie shape (accent, neutral or reminder tint), 16 sp title, 14 sp live line.

## Object sheets: tasbih and Qibla (approved 2 January 2027)
- One sheet for both. It opens on the Qibla every time; the common `SlideSwitch` under the handle (Qibla, Tasbih) and the object slides over. No swipe between them, as a sideways pull moves the beads.
- On the plain page colour, with one object, one big number and joined chips at the foot. No hero card, no live sky (Home already has it), nothing shiny or metallic.
- The title is 20 sp at the left, with a pill or the city at the right. Chips are 64 dp high and fill completely with the accent from the left.
- Tasbih: counted beads in the accent, waiting ones in the container colour, a slim divider after each 33, and the string fades at both edges.
- Qibla: a scalloped dial that becomes a smooth disc in the accent with a tick when you face the Qibla. A dot marks where the phone points, and a line runs from it to the Kaaba.

## Page by page, sideways
Two whole pages side by side, odd page on the right, no scrolling. The letters follow the row height and each page is only as wide as suits them. The system bars and the progress line are hidden (swipe up still opens the sheet). A turn of the phone keeps your page.

## Readers (Dua, Hadith, Verse by verse, Names)
- The title sits on the page (20 sp, weight 700), then one 28 dp card for each thing you read (22 dp across, 20 dp down, 10 dp between cards, 16 dp from the screen edge): the Arabic, a thin 10% line, then the translation(s), all in the same card; a dua with several parts has one card per part. Save, Copy and Share sit at the foot of the card. Tafseer is its own card after it.
- The header holds the list's name (20, 600), "n of N" (12) and a 3 dp progress line. It does not change height while you swipe.
- The progress line grows opposite to the swipe for "next": Dua (next is a swipe left) fills from the left; Names, Hadith, Verse and Quran (next is a swipe right) fill from the right.
- A thin scroll thumb shows on the right while a long page scrolls (`Modifier.scrollThumb`).

## Colours that do not follow the sky (Tint.kt)
Bookmark orange, partial-on orange, makruh red, error red (light and dark) and the notification purple (the app icon's #7859CC) are each written once in `Tint`.

## Lists (ListRow.kt)
Every list of things to open uses `ListRow`: a joined card (24 dp ends, 6 dp between rows, 3 dp gap, 7% fill, 16 dp from the screen edge, press squeeze), a 44 dp rounded tile (16 dp corners) with the number or an icon, a title (16, 600, up to two lines) with a line under it (12, 500, muted), what belongs at the end (calligraphy, count, bookmark, or a round cross on saved lists), and a chevron when nothing else sits at the end. The row you are on is tinted and its tile filled. This holds on the home lists and in the jump sheets alike (surahs, Names, hadith sections, duas, saved lists). Search results with a quote show it at 14, up to three lines. Settings has its own joined groups and is not part of this.

## Edge fades (Fades.kt, EdgeFade.kt)
Every scrolling list fades into the page at an edge that has more to scroll to, with the one S-curve: sheets 18 dp at both ends (`sheetFade`); home lists 28 dp under the header; readers (Dua, Hadith, verse, Names, Tafseer) 28 dp under the header once the page has scrolled, and 170 dp at the bottom under the controls; dialog lists 24 dp top and bottom only while there is more that way; sideways chip and card rows 20 dp at the start and end only while there is more that way. A fade that would sit on top of a list's first or last lines is not drawn while the list is at that end. Search boxes (`FadingField`) fade their own text over 20 dp at the left and right while more of it is hidden that way.

## Labels
Small labels over cards and sections use `CapLabel` (12 sp ExtraBold, 0.12 em, capitals, accent), as Brief You does. Titles, names, buttons and tabs stay in normal case.

## Colour (Material 3)
The whole palette is generated in `Phase.kt` (`schemeFor`) with MaterialKolor, Tonal Spot, 2025 spec, from the sky's horizon colour. Never hand-tune a colour; pick the Material role:
- Page: surface; list rows and trays: surface container (`bg`, `card`).
- Hero cards, About logo, the Now tile: primary container (`cont`).
- Selected toggles, switches, main buttons, hero arrow, the Next tile: primary (`pri`).
- Nav pill, Before sleep and verse cards: secondary container (`sec`).
- Reminder cards: tertiary container (`rem`), taken from the 2021 spec (the 2025 one glares on a dark page). This is the only role not from the 2025 scheme.
- The Quran reading page themes keep their own fixed colours.

## More times and the calendar (approved 2 January 2027)
- More times: the six times are one joined group (24 dp at its four ends, 6 dp inside, 3 dp gap), like the prayer boxes above them. Open clock is a button, so it is a full pill.
- Calendar: Today and Prayer times are a joined pair. Today is in the accent only when another day or month is chosen. The Hijri shift is named only when it is not 0.
