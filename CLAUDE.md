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
6. Use the `humanizer` skill on any words people will read: the app, What's new, the README and the website. Change only
   what's unclear, stiff or repetitive, and leave good lines alone. Advice keeps its meaning and its source.
7. Take README screenshots only with `scripts/screenshots.sh`; change the demo profile there, never
   by hand on the emulator, so the maintainer's own test data never appears in one.

## Picking up the work

Start here in a new session, or when taking over from someone:

1. `git fetch && git switch dev`: the latest work is there, not on `main`.
2. `tendVersion` in `gradle.properties` is the next release, and its `CHANGELOG.md` section says what is
   in it so far. If there is no `v<tendVersion>` tag, it hasn't been released.
3. `git log origin/main..origin/dev` lists unreleased commits. Their messages say why each was made.
4. Look at the open pull requests and issues, then at the parked work below.

Not yet checked in 0.4.0, which the maintainer chose to release first (remove each line once done):

- Open the Herbert Protocol link for England, Scotland and Northern Ireland and check it matches Tend's words;
  those sites were blocked when it was written. Then drop the note about it in `model/support/UnitedKingdom.kt`.
- On a phone: save a locked copy, restore it on a fresh install, turn the phone while it asks, and check that a
  restored reminder arrives.
- With TalkBack on, add a routine item, change it with press and hold, and switch *Evening check-in* off and on.

README screenshots don't hold up a release: retake them once the screens settle, on a machine with an emulator.
`scripts/screenshots.sh` now finds *Support near you* by its words, which hasn't been tried.

Parked for 0.4.1, nothing written yet:

- Two rare problems the 0.4.0 review found. A restored routine item with an icon this version doesn't know can't be
  edited: `TodayViewModel.save` drops the change. And reading a copy has no limit on its total unpacked size
  (`data/Backup.kt`, `data/Lock.kt`), so a file made to do harm could fill the phone.
- Opening Tend by tapping a `.tendlocked` file.
- A show password icon on the password boxes (`PasswordField` in `ui/settings/Copies.kt`), with words for screen readers.
- A Guide page for going into hospital. Like the Herbert Protocol page, it says what to pack and tell staff and
  links to the form, *This is me* (Alzheimer's Society) or *Getting to know me* (Alzheimer Scotland). Read those
  pages and Dementia UK's hospital advice before writing any of it.

Parked for a later minor version, nothing written yet:

- An optional app lock, off by default, that asks Android for the phone's own fingerprint, face or PIN, so Tend never
  keeps a PIN of its own and nobody can be locked out by forgetting one. Emergency numbers and *If they go missing*
  stay open without it.
  Defaults: locks when Tend is closed or after a minute away, with no setting for the time; turning it on or off asks
  first; left out of saved copies; opens normally if the phone has no screen lock; reminders still arrive. Use Android's
  own `BiometricPrompt` (Android 11+) and `KeyguardManager` (8 to 10), not a new library. It must not lose half-typed
  notes, and Settings says that anyone who knows the phone's PIN can still open Tend.
  Agreed look: a *Lock Tend* switch first under *Your data*. The locked screen has the leaf icon, "Tend is locked", an
  *Unlock* button and, under "Open without unlocking", *Emergency numbers* (for the chosen region) and *If they go
  missing*; it never shows the person's name. Android's prompt opens by itself. With no phone lock, the switch explains
  that and offers the phone's settings. Rename *Hide on lock screen* to *Hide reminders on lock screen* alongside it.

To consider once other people test Tend dev, not agreed yet:

- A second website page at `/tend/dev/`, built from `dev` with `scripts/site.py`: labelled as a test version, linking to
  the Tend dev download and hidden from search engines. The `github-pages` environment only lets `main` publish, which
  protects the real page, so work out how to keep that before letting `dev` in.

Keep this list current: add a line when work is parked, and remove it when the work lands or is dropped.

## Skills and plugins

`humanizer` is required for wording (rule 6). The others suit Tend; use them when the task fits:

| Skill | Use it for |
|---|---|
| `adb-mcp:driving`, `adb-mcp:getting-started` | Trying a change on the emulator |
| `adb-mcp:crash-triage` | Finding the real cause of a crash in logcat |
| `design:accessibility-review` | Contrast, tap targets, large text and screen readers on a new or changed screen |
| `humanizer` | Every new or changed line people read, so it sounds like a person wrote it |
| `design:ux-copy` | Wording in the Guide, reminders, dialogs and errors |
| `code-review` | Any change bigger than a small fix, before it is pushed |
| `security-review` | Changes to input cleaning, stored data, permissions or anything that reads a file |

- `code-review` and `security-review` come with Claude Code. *adb-mcp* and *Design* are plugins in the
  Anthropic plugin directory.
- The adb-mcp plugin also needs its server program, `adb-mcp`, on the `PATH`; without it the skills
  load but the tools don't. `scripts/setup.sh cloud` installs it; elsewhere, get it from
  [its releases](https://github.com/iksnerd/adb-mcp/releases).
- [humanizer](https://github.com/blader/humanizer) is one file, `SKILL.md`, that goes in `~/.claude/skills/humanizer`.
  `scripts/setup.sh cloud` puts it there.
- Advice from a skill never overrides `CONTRIBUTING.md`. Health wording still needs an NHS or charity source.

## Cloud sessions

- If the tools are missing, run `scripts/setup.sh cloud`. Read "Cloud machines" in `RELEASING.md` before
  treating a failed download or checksum as a problem in the repo.
- Start from `dev`: a cloud session may open on `main`, which only holds released versions.
- There is no usable emulator. Look at the pictures `scripts/check.sh` draws in `app/build/screens` ("Seeing the screens
  without a phone" in `RELEASING.md`); say plainly that a change hasn't been tried on a phone.

## Dependencies

`gradle/verification-metadata.xml` pins every library by SHA-256. After changing versions, regenerate it
with the command in `RELEASING.md` and review the diff before committing.

## Build notes

- JDK 25, Gradle 9.9 (wrapper), AGP 9.5, compileSdk 37.2. SDK at `%LOCALAPPDATA%\Android\Sdk`
  on Windows, or wherever `ANDROID_HOME` points.
- `assembleDebug` runs the unit tests; `assembleRelease` also runs release lint.
- Release signing comes only from `TEND_KEYSTORE_*` environment variables (CI secrets).
