<p align="center">
  <img src="docs/icon.svg" width="96" height="96" alt="Tend icon">
</p>

<h1 align="center">Tend</h1>

<p align="center">
  A shared notebook for families looking after someone with dementia.
</p>

<p align="center">
  <a href="https://github.com/RevoltOfTheAtoms/tend/actions/workflows/ci.yml"><img src="https://github.com/RevoltOfTheAtoms/tend/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/RevoltOfTheAtoms/tend/actions/workflows/codeql.yml"><img src="https://github.com/RevoltOfTheAtoms/tend/actions/workflows/codeql.yml/badge.svg" alt="CodeQL"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-356857" alt="License: GPL-3.0"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-356857" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/status-alpha-6E6558" alt="Status: alpha">
</p>

<p align="center">
  <img src="docs/screenshots/today.png" width="19%" alt="Today: the day's routine with a progress ring">
  <img src="docs/screenshots/log.png" width="19%" alt="Log: one-tap notes on what happened">
  <img src="docs/screenshots/guide.png" width="19%" alt="Guide: calm advice for hard moments">
  <img src="docs/screenshots/people.png" width="19%" alt="People: family and friends to look through together">
  <img src="docs/screenshots/today-dark.png" width="19%" alt="Today in dark mode">
</p>

Tend is for the family, not the person with dementia. It keeps the day's routine, what you notice,
advice for hard moments and the people in their life in one calm place.

> [!NOTE]
> Tend is in alpha (0.1.0-alpha). It works day to day, but screens and stored data may still change
> between versions.

## What it does

- **Today**: a gentle daily routine for medication, meals, drinks and fresh air. Tick items as they're done; it starts fresh each morning.
- **Log**: tap what happened, like a repeated question, a confused moment or a good afternoon, and add a few words.
- **For the doctor**: turns the last 30 days of notes into counts and dated examples you can share before an appointment.
- **Guide**: short, practical steps for agitation, not being recognised, late-afternoon confusion and more, tailored to the type of dementia, or to *Not sure yet*.
- **People**: photos and things to talk about, to look through together.

Everything stays on the phone. There is no account and nothing is uploaded.

Tend's guidance is general caregiving support, not medical advice. If you're worried about someone's health, speak to their doctor.

## Install

Download the APK from [Releases](https://github.com/RevoltOfTheAtoms/tend/releases) on an Android 8.0+ phone and open it.
Each release lists SHA-256 checksums and a build provenance attestation:

```bash
gh attestation verify Tend-v0.1.0-alpha.apk --repo RevoltOfTheAtoms/tend
```

## Build

Requires JDK 25 and the Android SDK (platform 37.2).

```bash
./gradlew assembleDebug          # runs unit and fuzz tests, then builds
scripts/check.sh                 # the full local gate: scans, lint, tests, build
```

Built with Kotlin, Jetpack Compose, Material 3 and Room. See [RELEASING.md](RELEASING.md) for the
CI pipeline, security gates and release process.

## Privacy and security

Every text field is sanitised as you type, when it's saved and when it's read back. All input
handling is fuzz-tested on every build. See [SECURITY.md](SECURITY.md) to report a vulnerability.

## Licence

[GPL-3.0-or-later](LICENSE). Figtree font: [SIL Open Font License](licenses/Figtree-OFL.txt).

Written by [Claude](https://claude.com/claude-code).
