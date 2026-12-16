# Muslim You: design basis

Approved mock-up: "Muslim You Home" (design canvas). Ask before changing anything approved here.

## Principles
Calm; say each thing once; honest states; Material 3 Expressive; Google Sans Flex.

## Home, top to bottom
1. **Sky** (full width): settings and calendar buttons, city and Hijri date, the countdown to the
   next prayer, a chip for the current prayer (red during makruh time), the sun or moon on an arc,
   and the city's mosque with its own backdrop.
2. **Prayer card**: five connected tiles ("Now", "Next", past ones muted), sunrise underneath.
3. **Verse** and **hadith** cards, same layout.
4. **Continue reading**.
5. Floating pill bar: Home, Quran, Hadith, Qibla. On scroll, a compact header with the countdown.

## Colours
By default the whole screen follows the sky; a setting follows the phone's light or dark instead.

| Part of day | Page | Card | Accent |
|---|---|---|---|
| Night (Isha to Fajr) | #0c1024 | #171c36 | #bcc5ff |
| Fajr | #17122b | #251e40 | #f3b9c9 |
| Sunrise to Asr | #f3f8fd | #e5eef8 | #14609d |
| Asr to Maghrib | #fdf6ea | #f5e9d4 | #87560a |
| Maghrib to Isha | #211320 | #32202f | #ffb597 |

## City scenes
Faisal (Islamabad, Rawalpindi), Badshahi (Lahore), Tooba (Karachi), Mahabat Khan (Peshawar),
Shahi Eid Gah (Multan), Jamia Masjid (Quetta), Al-Sadiq (Bahawalpur), a general mosque elsewhere.
The drawings were made from written descriptions and still need checking against photos.

## Shape
Corners 6 / 16 / 24 / 28 / 32; connected groups 24 outer, 6 inner, 3 dp gap; pills fully round.

## Prayer times
Changeable in settings. Default: University of Islamic Sciences, Karachi, with Hanafi Asr.

## Makruh times (defaults, adjustable; not a ruling)
Sunrise to 20 minutes after; 10 minutes before Dhuhr; 20 minutes before sunset until sunset.

## Tokens (0.1.91)
- Corners: 6 (inside a joined group), 16 (small cards, fields), 24 (cards, group outside), 32 (sheets, big tiles), full round (buttons, pills).
- Text: 12 small line, 14 secondary, 16 body and row titles, 20 reader titles (weight 600), 26 page titles on the home pages, 34 wide Settings title, 44 clock.
- Round buttons are 44 dp; the edge gutter is 20 dp.
- Press: `pressClick` squeezes to 0.9 on round buttons and 0.96-0.98 on rows.
- Settings rows: icon on a cookie shape (accent, neutral or reminder tint), 16 sp title, 14 sp live line.
