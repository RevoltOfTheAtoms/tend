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
3. Make the change, with unit tests in `app/src/test` for new features and bug fixes, then run
   `scripts/check.sh` (Git Bash on Windows) until it passes.
4. Try it on a phone or emulator, in light and dark theme.
5. Open a pull request into `dev` and fill in the checklist.

Anything people can see also updates `README.md` and `CHANGELOG.md`. The next version's section
opens with a few short lines for families, only what they would notice (for example "Phone numbers
now say if they're free to call"). A bug people ran into gets its own line saying what now works, and
so does a noteworthy improvement, saying what got better. Smaller fixes share one "Bug fixes" line,
only if there are some; changes nobody would notice are left out. The detail goes in the `### ` sections below. `WhatsNewTest` checks the length.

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
