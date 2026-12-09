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
