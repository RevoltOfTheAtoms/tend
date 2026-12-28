<p align="center">
  <img src="docs/icon.svg" width="96" height="96" alt="Tend icon">
</p>

<h1 align="center">Tend</h1>

<p align="center">
  A private notebook for families looking after someone with dementia.
</p>

<p align="center">
  <a href="https://github.com/RevoltOfTheAtoms/tend/actions/workflows/ci.yml"><img src="https://github.com/RevoltOfTheAtoms/tend/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/RevoltOfTheAtoms/tend/releases"><img src="https://img.shields.io/github/v/release/RevoltOfTheAtoms/tend?include_prereleases&sort=semver&filter=v*&label=release&color=356857" alt="Latest release"></a>
  <a href="https://scorecard.dev/viewer/?uri=github.com/RevoltOfTheAtoms/tend"><img src="https://api.scorecard.dev/projects/github.com/RevoltOfTheAtoms/tend/badge" alt="OpenSSF Scorecard"></a>
  <a href="https://www.bestpractices.dev/projects/18030"><img src="https://www.bestpractices.dev/projects/18030/badge" alt="OpenSSF Best Practices"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-356857" alt="License: GPL-3.0"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-356857" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/status-alpha-6E6558" alt="Status: alpha">
</p>

<p align="center">
  <img src="site/img/today.png" width="18%" alt="Today: the day's routine, with times, and a progress ring">
  &nbsp;
  <img src="site/img/log.png" width="18%" alt="Log: one-tap notes on what happened">
  &nbsp;
  <img src="site/img/guide.png" width="18%" alt="Guide: advice for hard moments">
  &nbsp;
  <img src="site/img/people.png" width="18%" alt="People: family and friends to look through together, with things to talk about">
  &nbsp;
  <img src="site/img/support.png" width="18%" alt="Support near you: emergency, NHS 111 and dementia helplines for England">
</p>

Tend is for the family doing the caring. Keep up with the day's routine, write down what you notice,
and find advice when things get hard, all on your Android phone.

> [!NOTE]
> Tend is in alpha. It works day to day, but screens and stored data may still change
> between versions. See [what's new](CHANGELOG.md).

## What it does

- **Today**: a daily routine of medication, meals, drinks and fresh air. Tick items off as they're done, and the list starts fresh each morning.
  Press and hold an item to change it or give it a time.
- **Reminders**: each item sends a notification at its time, even when Tend is closed, with *Done* and *Snooze 10 min* buttons. If it still isn't ticked 15 minutes later, you get one more.
  You can keep them off the lock screen in Settings.
- **Evening check-in**: at 20:00, Tend lets you know if routine items are still left or nothing was logged today.
- **Log**: tap what happened, such as a repeated question, a confused moment or a good afternoon, and add a few words if you like.
  Tap a note later to fix it or change when it happened.
- **For the doctor**: counts the last 30 days of notes by type and lists every written note with its date, ready to share before an appointment.
- **Guide**: short steps for agitation, not being recognised, late-afternoon confusion and getting a break, matched to the type of dementia. It also covers what to do if they go missing, and going into hospital.
  Not sure of the type yet? There's a choice for that. Each type links to your nation's NHS page about it, and a dementia helpline is one tap away at the top. *If they go missing* covers what to do first and explains the Herbert Protocol, the form the police use, with a link to get it. *Going into hospital* says what to pack and tell staff, and links the form that helps them get to know the person.
- **Support near you**: pick where you live to see who to call: emergency numbers, dementia helplines and support for carers. It covers England, Scotland, Wales and Northern Ireland so far.
  It also lists ways to get a break, trusted health information and, for Lewy body or frontotemporal dementia, the charity that specialises in it. Tap to call or open the website. Anyone can add another country.
- **People**: photos of family and friends, with things to talk about, to look through together.
- **Save a copy**: everything in Tend in one file you keep, locked with a password if you like, to restore on this phone or a new one.

*Settings* has the theme, reminders and the evening check-in, plus *What's new* and the exact version in *About*.

Everything stays on the phone. You don't need an account, nothing is uploaded and Google backup is off.
A copy only exists if you save one, and it goes where you choose.
Tend has no internet access, and its only permissions are the ones reminders need.

Tend's guidance is general caregiving support, not medical advice. If you're worried about someone's health, speak to their doctor, or use *Support near you*.

## Install

On an Android 8.0 or newer phone, open [Releases](https://github.com/RevoltOfTheAtoms/tend/releases),
download the APK under the newest *Tend* version and open it. *Tend dev* is a test build of
unfinished work, used to check changes before a release. It can break, and it installs as a
separate app.

Each release lists SHA-256 checksums and a build provenance attestation. To check a download:

```bash
gh attestation verify Tend-v<version>.apk --repo RevoltOfTheAtoms/tend
```

## Build

Requires JDK 25 and the Android SDK (platform 37.2).
`scripts/setup.sh` installs both on Ubuntu or Debian; for other systems see
[Setting up a machine](RELEASING.md#setting-up-a-machine).

```bash
./gradlew assembleDebug          # runs the unit tests, then builds
scripts/check.sh                 # the full local gate: scans, lint, tests, build
```

Built with Kotlin, Jetpack Compose, Material 3 and Room. See [RELEASING.md](RELEASING.md) for the
CI pipeline, security gates and release process.

## Privacy and security

Every text field is sanitised as you type, when it's saved and when it's read back. All input
handling is fuzzed by ClusterFuzzLite. A saved copy can be locked with a password: it is then a standard
[age](https://age-encryption.org) file, written by the open-source kage library, and a forgotten
password can't be recovered. Its name ends in `.tendlocked`; rename it to `.age` to open it with other age
tools. Without a password its name ends in `.tend` and it is a plain zip file (rename it to `.zip` to look inside),
so keep it somewhere private. Restoring checks every value
in a copy like any other input. See [SECURITY.md](SECURITY.md) to report a vulnerability.

## Feedback and contributing

- Found a bug or have an idea? [Open an issue](https://github.com/RevoltOfTheAtoms/tend/issues/new).
- Questions and general chat go in [Discussions](https://github.com/RevoltOfTheAtoms/tend/discussions).
- To change the code, or add support services for your country, see [CONTRIBUTING.md](CONTRIBUTING.md).

## Licence

[GPL-3.0-or-later](LICENSE). Figtree font: [SIL Open Font License](licenses/Figtree-OFL.txt).

Written by [Claude](https://claude.com/claude-code).
