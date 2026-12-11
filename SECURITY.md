# Security policy

Tend stores notes about a vulnerable person, so security reports are taken seriously.

## Reporting a vulnerability

Please report privately through
[GitHub private vulnerability reporting](https://github.com/RevoltOfTheAtoms/tend/security/advisories/new).
Do not open a public issue.

Include what you found, how to reproduce it and the app version (Settings, at the bottom).
You'll get a reply within 7 days.

## Supported versions

Only the latest release receives fixes.

## What Tend does to protect data

- All data stays on the device; the app has no network permission and no account. Its only permissions
  are for reminders: notifications, exact alarms (optional) and starting after a restart.
- Every text input is sanitised on entry, on save and when read back; this code is fuzzed with ClusterFuzzLite and Jazzer.
- Releases are built in GitHub Actions from a tagged commit, signed, checksummed and carry a build provenance attestation.
