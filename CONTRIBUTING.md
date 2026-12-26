# Contributing to Tend

Thanks for helping. Tend is used by families looking after someone with dementia, so changes aim
to be calm, clear and private: nothing leaves the phone.

## Before you start

- For anything bigger than a small fix, open an issue first so we can agree on the approach.
- Security problems go to a [private advisory](https://github.com/RevoltOfTheAtoms/tend/security/advisories/new),
  never a public issue. See [SECURITY.md](SECURITY.md).

## Making a change

1. Branch from `dev`, not `main`. `main` only holds released versions.
2. Enable the checks once per clone: `git config core.hooksPath .githooks`
3. Make the change, following the rules below, with unit tests in `app/src/test` for new features
   and bug fixes. Then run `scripts/check.sh` (Git Bash on Windows) until it passes.
4. If a screen changed, look at its pictures in `app/build/screens` (light, dark and the largest text), which
   the checks draw. Then try it on a phone or emulator, for what pictures can't show.
5. Open a pull request into `dev` and fill in the checklist. CI runs the same checks again.

## Rules for the code

These keep Tend private, safe and readable. They apply to everyone, people and AI agents alike.

- **Match what's there.** Screens live in `ui/<feature>`. Colours only through `Palette`, text
  styles through `MaterialTheme.typography`, icons through `iconFor`. `Palette.Outline` goes round what people
  tap or type in, `Palette.Line` round cards.
- **Clean every input.** Each new text field uses `limitInput(...)` as people type, and
  `cleanLine` or `cleanText` when it's saved (all in `model/Input.kt`). Each new stored field is
  cleaned again when it's read, in `data/Sanitize.kt`. New cleaning logic gets unit tests with
  hostile input, and a fuzz target in `.clusterfuzzlite/fuzzers`.
- **Use established tools for security,** never home-made ones: fuzzing, scanning and encryption come
  from well-known open-source projects.
- **Write non-ASCII characters as `\uXXXX` escapes** in source. The hidden-character scan rejects
  invisible characters, and editors can silently swap escapes for real ones.
- **No personal details or local paths in the repo.** The checks block absolute paths and the
  names listed in `.git/info/forbidden-words`.
- **Prefer plain code.** If a person would need an AI to follow it, make it simpler, even if it's a
  few lines longer. Comments say *why*, not *what*.
- **Advice needs a source.** Anything about health, safety or emergencies must match the NHS or a
  recognised charity, linked where it's shown.
- **Write the way you'd talk to a worried relative.** Short, plain words in the app, no jargon or slogans.
  Leave lines that already read well.
- **Nothing is read from the phone.** No location, SIM, contacts or locale guessing: families choose.

## How the code is laid out

Everything is in one module, `app`, under `app/src/main/java/app/tend`:

| Folder | Holds |
|---|---|
| `MainActivity.kt`, `TendApp.kt` | Start-up: the theme, the database, Delete everything |
| `ui/TendRoot.kt` | Which screen shows: the tabs, plus About, Support, setup and the tour |
| `ui/<feature>` | One folder per screen (`today`, `log`, `guide`, `people`, `settings`, ...). A screen's `ViewModel` sits at the top of its file |
| `ui/Components.kt`, `ui/theme` | Shared building blocks, and `Palette` for colours |
| `data` | `Db.kt` (the Room database: tables, queries, upgrades), `CareProfile.kt` (settings), `Sanitize.kt` (cleaning on read) |
| `model` | Plain Kotlin with no Android: `Input.kt` (cleaning), `Content.kt` (Guide and Log text), `Support.kt` and `support/` (helplines), `WhatsNew.kt` |
| `reminders` | Scheduling alarms, showing notifications, and rescheduling after a restart or clock change |

A tap travels like this: a screen calls its `ViewModel`, which cleans the input and writes through
`TendDao` in `data/Db.kt`. Room then updates a `Flow`, and the screen redraws. Database changes
need a new version and a migration in `Db.kt`; Room writes each version's schema to `app/schemas`.

Tests in `app/src/test` mirror these folders; `app/src/testDebug` has the ones that run the whole app. The debug-only `DemoDataActivity` (in `app/src/debug`)
loads the demo profile that `scripts/screenshots.sh` uses for README screenshots.

## What's new

Anything people can see also updates `README.md` and `CHANGELOG.md`. The website takes its words from `README.md`
(see `site/README.md`), so it needs no edit of its own. The next version's section
opens with a few short lines for families, only what they would notice (for example "Phone numbers
now say if they're free to call"). A bug people ran into gets its own line saying what now works, and
so does a noteworthy improvement, saying what got better. Smaller fixes share one "Bug fixes" line,
only if there are some; changes nobody would notice are left out. The detail goes in the `### ` sections below. `WhatsNewTest` holds them to at most 5 lines of 60 characters.
README screenshots come only from `scripts/screenshots.sh`, which uses a fixed demo profile, so
nobody's own data ever appears in one.

## Support services for your country

Tend doesn't give medical advice. Instead, *Support near you* points families to helplines and
health services where they live. Only the UK is covered so far, and local knowledge from anywhere
else is very welcome.

1. Copy `app/src/main/java/app/tend/model/support/UnitedKingdom.kt` to a file named after your
   country, and fill in its regions and services.
2. Give each region an [ISO 3166-2](https://en.wikipedia.org/wiki/ISO_3166-2) code, such as `GB-ENG` or `IE`.
3. Include at least an urgent phone number and a dementia helpline, and give every number a `cost`. Use the organisations' own
   websites, `https://` links only, and note the date you checked them.
4. Optionally, add charities for one type of dementia with `need = FOR_TYPE` and its `types`; they
   show only when the family picked that type. A helpline for every type can link its own page about
   each type with `typePages`; the Guide shows it above that type's cards.
5. Add your list to `REGIONS` in `model/Support.kt`. `SupportTest` checks the rest.

## Trying out an idea

For a design idea that needs to be felt on a phone before deciding. Small or obvious changes go
straight to `dev` as usual.

1. Branch `exp/<idea>` from `dev`. The first commit message opens with the one question the
   experiment answers, such as "Is one type dropdown clearer than six buttons?"
2. Build it with `./gradlew assembleDebug -PexpBuild=<idea>`. It installs as *Tend exp*, next to Tend
   and Tend dev with its own data, and Settings shows the idea in its version (`0.3.2-exp.<idea>`).
   Tend exp holds one experiment at a time, so try them one after another.
3. Compare it with Tend dev, both loaded with the demo profile rather than real data:
   `adb shell am start -n app.tend.exp/app.tend.DemoDataActivity` (and `app.tend.dev/...` for Tend dev).
4. Decide within about a week, before the branch drifts from `dev`:
   - **Keep**: it merges into `dev` once the current PATCH release is out, and ships in the next MINOR.
   - **Drop**: delete the branch and add a line under *Dropped ideas* saying why, so it is not tried again by accident.

Dropped ideas: none yet.

[RELEASING.md](RELEASING.md) covers the checks, dependencies, dev test builds and releases in full.

By contributing you agree that your work is licensed under the project's
[GPL-3.0-or-later](LICENSE) licence and that you follow the [Code of Conduct](CODE_OF_CONDUCT.md).
