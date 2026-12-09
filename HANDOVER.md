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
- The 16-line layout and IndoPak font found earlier had no stated licence: settle before using.
- No licence file chosen for the repository yet.

## The restart (owner's plan, 9 December 2026)
Once all the baseline features are done, the app restarts from zero, as Brief You did (its HANDOVER.md, "a full restart"):
version back to 1.0 and versionCode 1 (the CI build number restarts too), a clean first build, and a clean start for stored data
(settings keys, any database version) so nothing from the test builds is carried over. Plan for it while building: keep stored-data
names tidy and do not add migrations during the baseline. The owner gives the go-ahead for the restart.

## Daily content: where it comes from (Step 3)
- Verses (`assets/verses.json`, 325, rechecked and thinned): Arabic from Tanzil (Uthmani text), English from Saheeh International. Chosen by hand from themed lists, standalone verses only. One per day by date, so the same verse shows all day and it repeats after 325 days.
- Hadith (`assets/hadith.json`, 131, rechecked: duplicates and weak ones removed): Bukhari, Muslim and the Sunan (graded sahih or hasan by al-Albani) via hadith-api, Nawawi's Forty, Hadith Qudsi, and Riyad as-Salihin (from the hadith-json dataset, with the source Nawawi cites). Every one was read and picked, standalone sayings only, so each repeats about 2.8 times a year. Add more only after reading them.
- Arabic font: Scheherazade New (SIL Open Font Licence, `licenses/ScheherazadeNew-OFL.txt`).
- Still open: show these credits inside the app (Settings, About) before release.
