# Tend

Android app (Kotlin, Jetpack Compose, Room) for families supporting a relative with dementia.
Single `:app` module. All user data stays on the device; cloud sync is deliberately parked.

**Follow [CONTRIBUTING.md](CONTRIBUTING.md) first.** Its "Making a change", "Rules for the code",
"How the code is laid out" and "What's new" sections are the project's rules, for people and agents
alike. [RELEASING.md](RELEASING.md) covers checks, dependencies, dev builds and releases. This file
only adds what is specific to AI agents.

## For agents

1. Before editing, read the files you touch and match their patterns. Keep code plain enough that a
   person can maintain it without an AI.
2. Run `scripts/check.sh` (Git Bash on Windows) and fix everything it reports; `full` before a
   release. After changing anything in `.github/`, also run the CI job locally with act from WSL:
   `act push -j checks`.
3. Check the change on the emulator (adb-mcp: install `app/build/outputs/apk/debug/app-debug.apk`,
   drive it, screenshot), in light and dark theme.
4. Commit on `dev` with a message that says why. The version lives only in `gradle.properties`
   (`tendVersion`, MAJOR.MINOR.PATCH, `-alpha` until stable); each version gets a `## [<version>]`
   section in `CHANGELOG.md`. Never commit a keystore.
5. Commits Claude makes are authored and committed as Claude, overriding the repo identity, which
   belongs to the maintainer's own commits:
   `git -c user.name=Claude -c user.email=noreply@anthropic.com commit ...`
6. Take README screenshots only with `scripts/screenshots.sh`; change the demo profile there, never
   by hand on the emulator, so the maintainer's own test data never appears in one.

## Dependencies

`gradle/verification-metadata.xml` pins every library by SHA-256. After changing versions, regenerate it
with the command in `RELEASING.md` and review the diff before committing.

## Build notes

- JDK 25, Gradle 9.9 (wrapper), AGP 9.5, compileSdk 37.2. SDK at `%LOCALAPPDATA%\Android\Sdk`.
- `assembleDebug` runs the unit tests; `assembleRelease` also runs release lint.
- Release signing comes only from `TEND_KEYSTORE_*` environment variables (CI secrets).
