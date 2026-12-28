# Security policy

Tend stores notes about a vulnerable person, so any way for someone else to read or change them
is a security problem.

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
- Nothing is backed up or copied to a new phone (`data_extraction_rules.xml`), and Tend shows blank in the
  recent-apps screen (Android 13+).
- Reminders show only "Tend reminder" on the lock screen when the phone is set to hide sensitive content,
  and none at all with Hide on lock screen turned on in Settings.
- Delete, remove and restore confirmations ignore taps while another app draws over the screen (tapjacking).
- Other apps can reach two things. The restart receiver acts only on system broadcasts that other apps can't send.
  The main screen accepts a file to open, so that tapping a copy works: Tend reads its first bytes and refuses
  anything that isn't a copy. It unpacks nothing before the password, or for an unlocked copy before the family
  says to open it, and replaces nothing before a yes.
- Every text input is sanitised on entry, on save and when read back; this code is fuzzed with ClusterFuzzLite and Jazzer.
- Releases are built in GitHub Actions from a tagged commit, signed, checksummed and carry a build provenance attestation.
