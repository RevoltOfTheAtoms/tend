# Tend

Android app (Kotlin, Jetpack Compose, Room) for families supporting a relative with dementia.
Single `:app` module. All user data stays on the device; cloud sync is deliberately parked.

## Routine for every change

1. Before editing, read the files you touch. Match the existing patterns: screens in `ui/<feature>`,
   colours only through `Palette`, text through `MaterialTheme.typography`, icons through `iconFor`.
2. Every new text input uses `limitInput(...)` in `onValueChange` and `cleanLine`/`cleanText` at save
   (`model/Input.kt`). Every new stored field is cleaned on read in `data/Sanitize.kt`.
   New sanitizing logic gets unit tests for known hostile input and a Jazzer target in `.clusterfuzzlite/fuzzers`
   (ClusterFuzzLite runs them in CI). Security, fuzzing and integrity checks use established tools, never hand-rolled ones.
3. Write non-ASCII characters in source as `\uXXXX` escapes; the hidden-character scan fails on
   invisible ones and file tools can silently turn escapes into real characters.
4. Run `scripts/check.sh` (Git Bash on Windows) and fix everything it reports. Use `full` before a release.
   After changing anything in `.github/`, also run the CI job locally with act from WSL: `act push -j checks`.
   Never put absolute local paths or names from `.git/info/forbidden-words` in the repo; the check blocks both.
5. Check the change on the emulator (adb-mcp: install `app/build/outputs/apk/debug/app-debug.apk`,
   drive it, screenshot). Light and dark themes both matter.
6. Commit with a message that says why, on `dev`: `main` only takes released versions, through a
   pull request from `dev`. Releases and dev test builds follow `RELEASING.md`; never commit a keystore.
   The version lives only in `gradle.properties` (`tendVersion`, MAJOR.MINOR.PATCH, `-alpha` until stable); a release tag is `v` plus it.
   Each version gets a `## [<version>]` section in `CHANGELOG.md`. It opens with a few bullets for families
   on what they can now see or do, nothing under the hood: the app's What's new shows only these. Keep them
   app-store short: one short line per notable change, no how or why. A bug people ran into gets its own line
   saying what now works, and a noteworthy improvement says what got better; smaller fixes fold into one
   "Bug fixes" line only if that version has some, and changes nobody would notice are left out (`WhatsNewTest` enforces at most 5 lines of 60 characters). Full detail
   for developers goes in `### ` sections below them, which the GitHub release notes include.
   Any change people can see also updates `README.md` in the same push: the feature list and the
   screenshots in `docs/screenshots/`. Take them only with `scripts/screenshots.sh`: it loads the fixed
   demo profile (debug-only `DemoDataActivity`), captures, and restores the maintainer's own test data,
   which must never appear in a screenshot. Change the profile there, not by hand on the emulator.
   Commits Claude makes are authored and committed as Claude, overriding the repo identity, which belongs
   to the maintainer's own commits:
   `git -c user.name=Claude -c user.email=noreply@anthropic.com commit ...`

## Dependencies

`gradle/verification-metadata.xml` pins every library by SHA-256. After changing versions, regenerate it
with the command in `RELEASING.md` and review the diff before committing.

## Build notes

- JDK 25, Gradle 9.9 (wrapper), AGP 9.5, compileSdk 37.2. SDK at `%LOCALAPPDATA%\Android\Sdk`.
- `assembleDebug` runs the unit tests; `assembleRelease` also runs release lint.
- Release signing comes only from `TEND_KEYSTORE_*` environment variables (CI secrets).
