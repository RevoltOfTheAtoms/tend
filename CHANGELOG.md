# What's new in Tend

Each release of Tend, newest first. While Tend is in alpha, screens and stored data may still
change between versions.

Each version starts with a few short lines for the people using Tend; the app's *What's new* shows
only those. They name only what someone using Tend would notice, one short line each. A bug people ran
into gets its own line saying what now works ("Reminders now arrive after a restart"), and so does a
noteworthy improvement, saying what got better ("The Guide is tidier: the helpline shows once").
Smaller fixes share one "Bug fixes" line, only if the version has some. Changes nobody would notice
are left out. The sections under them have the full
detail, for the release notes.

## [0.4.1-alpha] - unreleased

- New in the Guide: going into hospital
- See a password as you type it
- Open a saved copy by tapping it
- See older notes in the Log
- Bug fixes

### Going into hospital

- A card in the Guide for every type of dementia: what to pack, what to tell staff, and what to ask while they're there.
  The advice comes from Dementia UK and the Alzheimer's Society.
- It links the form that helps staff get to know them: *This is me*, or *Getting to know me* in Scotland. Both are also in
  *Support near you*. Tend never keeps or sends the form.
- *The Herbert Protocol* now says that families in England and Wales can fill the form in online.

### Save a copy

- The password boxes have an eye to show or hide what you typed. Passwords start hidden.
- Tapping a copy in a file app opens Tend, which asks for the password and then whether to restore, the same as *Restore
  from a copy*. File apps differ, so if yours doesn't offer Tend, use *Restore from a copy*.
- A copy without a password is now saved as `.tend`, so it can be tapped too. Tend asks before opening one. It is still a
  plain zip: rename it to `.zip` to look inside. Older `.zip` copies restore as before.
- Opening a copy stops with a clear message before it could fill the phone.
- A routine item restored from a newer Tend, with an icon this version doesn't know, can be changed.

### Log

- The Log showed only the 14 most recent days with notes, so older ones couldn't be opened. *Show older notes* at
  the bottom now adds 14 more days at a time, and a day from another year shows the year.

### TalkBack

- Choices where you pick one, like *Morning*, *Afternoon* or *Evening* and the theme, are read as radio buttons, not
  check boxes.
- Switching *Evening check-in* or another setting off or on now says "Off" or "On".

## [0.4.0-alpha] - 2026-12-26

- Save a copy of everything, and restore it on any phone
- Lock a saved copy with a password if you like
- New in the Guide: what to do if they go missing
- Easier to see and use, also with large text or TalkBack

### If they go missing

- A card in the Guide for every type of dementia: what to do now, with the emergency number, then how to
  plan ahead. It takes over from *Getting lost*, which only showed for Alzheimer's.
- *The Herbert Protocol* explains the police form families fill in ahead of time: what to gather, where to
  keep it and where to get it. The link follows where they live: Police Scotland, PSNI in Northern Ireland,
  and Dementia UK for England and Wales, where each force has its own form. It is also in *Support near you*.
  Tend never keeps or sends the form.

### Easier to see and use

- Text boxes, choices, outlined buttons and the empty circles on Today have an outline you can see. It was too faint
  before. Red words are slightly darker.
- Large text: buttons grow with their words (*Share summary* cut them off), and the tour, the password questions and
  the panels for adding a note, a routine item or a person scroll, so *Save* is always in reach on a small phone.
- Screen readers now say which settings are on, which icon is chosen, what press and hold does, and what went wrong
  with a password. Text boxes keep their name once something is typed, and a person's name is read once, not twice.

### Clearer words

- *Sudden change* in the Guide said "a sudden drop in confusion" where it meant sudden confusion. It now says so.
- *About Tend* is rewritten, and now mentions *If they go missing* and saving a copy before changing phones.
- Its card in the Guide now says to get help today. A few other lines in the Guide, setup and Settings are plainer.

### Save a copy

- Settings, Your data: *Save a copy* writes every note, routine item, tick, person, photo and setting
  to one zip file wherever you choose. *Restore from a copy* checks the whole file first, says when it
  was saved and what it holds, and replaces this phone's data only once you agree.
- Saving asks whether to lock the copy with a password, and says what each choice risks before you pick. A locked copy is a standard
  [age](https://age-encryption.org) file (password mode: scrypt, ChaCha20-Poly1305), written by the
  open-source [kage](https://github.com/android-password-store/kage) library, so age or rage on a
  computer can open it too. Restoring a locked copy asks for the password. A forgotten password can't
  be recovered, and the dialog says so. A copy saved without one is a plain zip, and Tend says so.
- A locked copy's name ends in `.tendlocked`, so it's easy to find and to tell from a `.zip`. Only the name is
  Tend's own: rename it to `.age` for other tools. Restoring goes by what is inside, never the name.
- A copy from a newer Tend is refused with a note to update first, never half-read.
- Before restoring, Tend says if any photos are missing from a copy or damaged in it.
- Restoring on a new phone asks for what reminders need there, so timed items remind you straight away.
- A copy being opened is kept apart from Tend's own data, and anything unfinished is cleared the next time Tend starts.
- Settings shows when a copy was last saved, and suggests a new one after three months. It never sends a
  notification about it.
- Reading a copy is fuzzed like Tend's other input, with broken files and with real-looking copies full of odd values.
- Setting up a new phone offers *Restore from a copy* straight away, on the *Who are you looking after?* screen.
- Saving and restoring finish even if you leave the screen, and a save that fails removes its unfinished file.
- Saving over an older copy leaves the older one alone until the new one is ready to take its place.

## [0.3.3-alpha] - 2026-12-25

- For the doctor now lists every written note
- Editing an old note now keeps its date

### For the doctor

- The screen showed at most 8 written notes and the shared summary at most 15; both now list every
  note with words in it, newest first, each with its date, time and type.
- "Last 30 days" now means today and the 29 days before it. It used to reach back 31 days.
  The count on the Log tab follows the same rule, so the two always match.
- The list is called *Written notes* (was *Examples*). Notes saved without words still count in
  *How often* but have nothing to list.

### Log

- Changing the words of a note more than a year old no longer moves its date to a year ago.

## [0.3.2-alpha] - 2026-12-14

- Large text fits better across the app
- Removed routine items no longer leave their reminder showing
- Bug fixes

### Large text

- The bottom bar labels shrink to fit instead of breaking mid-word ("Peopl-e") at large text sizes.
- Phone numbers on call buttons keep to one line (non-breaking spaces), so "0800 888 / 6678" no longer splits.
- At the largest text size (2x) the Log tiles go one to a row, so words like "something" no longer break.
- Settings, Theme: the three buttons wrap onto a second line instead of pushing "Light" and "Dark" off the card.

### Support links

- The link check also skips Care Information Scotland, which refuses GitHub's servers (403) but opens
  in a browser; it joins NHS 24 and NHS inform in the hand-check before a release.

### Fixes

- Removing a routine item clears its posted reminder; Delete everything clears all of Tend's notifications.
  Before, a stale reminder stayed, and its Done button pointed at an item that no longer existed.
- Changing a person's photo deletes the old photo only after the new row is saved, and a failed save
  removes the new copy instead. Deleting a person removes the row before the photo.

### Project

- A one-page website in `site/`, published to GitHub Pages from `main` by the *Website* workflow.
- *Tend exp*, a separate build for trying an idea on a phone (`-PexpBuild=<idea>`), and the steps
  for experiments in `CONTRIBUTING.md`.
- The project's rules moved into `CONTRIBUTING.md` for people and agents alike; `CLAUDE.md` keeps
  only what is specific to agents.
- The Room database schema is exported to `app/schemas`, so future migrations can be checked.

## [0.3.1-alpha] - 2026-12-12

- **Getting a break**: a new Guide card on respite care
- Each type of dementia links to your nation's NHS page
- Phone numbers now say if they're free to call
- The Guide is tidier: the helpline shows once, at the top

### Support links

- The weekly link check skips NHS 24 and NHS inform, which refuse GitHub's servers (403) but open
  in a browser; they are checked by hand before a release, like the phone numbers.
- ClusterFuzzLite is now a required check for merging into `main`, alongside CI.
- GitHub's allowed actions now include lychee, which the link check needs.

### Development

- `gradle/verification-metadata.xml` drops 31 entries for old build-tool versions nothing uses any
  more (older Guava, Bouncy Castle, jose4j, Commons Lang, httpclient and
  JDOM). Scorecard counted them as known vulnerabilities. Nothing in the app changes.
- Lint and Kotlin warnings now fail the build. The lint warnings are fixed: the Android 12 alarm
  settings are marked as such, and older Android is told explicitly not to back up. Lint's "newer
  version available" checks are off, as Dependabot proposes updates.
- CONTRIBUTING and the pull request checklist ask for unit tests with new features and bug fixes.
- Tend has the OpenSSF Best Practices passing badge, shown in the README.
- What's new is kept app-store short: `WhatsNewTest` allows at most 5 lines of 60 characters for
  the version being built, naming each notable fix or improvement, and smaller fixes in one "Bug fixes" line.

### Guide and support

- `Service.typePages` holds a service's own page about each type; the Guide links the first one once,
  above that type's cards, named by `org`. The UK uses each nation's NHS information service, and
  leaves a type out where that nation has no page on it.
- New `Need.BREAKS` groups each nation's carer-breaks page: NHS, Care Information Scotland, Carers
  Wales and nidirect. The Getting a break card follows the NHS page on carers' breaks.
- All pages and phone numbers checked against each site on 2026-12-11. `SupportTest` checks type
  pages are https and that Not sure yet has none.

## [0.3.0-alpha] - 2026-12-11

- **Support near you**: choose where you live, and Tend lists who to call: emergency and urgent
  numbers, dementia helplines, support for you and trusted health information. England, Scotland,
  Wales and Northern Ireland to start. Open it from the Guide or Settings. For Lewy body and
  frontotemporal dementia it also lists the charity that specialises in them.
- Each Guide card now ends with the right helpline to call.
- More private: Tend shows blank in the recent-apps screen, and reminders show only "Tend reminder"
  on the lock screen when your phone hides sensitive notifications.
- Every button on the Log tab is now the same size.
- **Hide on lock screen** in Settings keeps reminders off the lock screen altogether. They still
  sound; unlock to see them.

### Support near you

- Services live in one file per country under `model/support`; `SupportTest` checks every entry has
  a name, a description and a valid number or `https` link, and every region an urgent number and a
  dementia helpline. CONTRIBUTING explains how to add a country.
- *Sudden change* now says to get medical help today (the urgent number, or emergency services if
  they're very unwell or hard to wake), in line with NHS advice on sudden confusion, instead of
  contacting their doctor the same day. Where Tend has no services for the family's country yet,
  urgent cards say to call the local emergency number instead.
- `GuideCard.need` picks which Support lines a Guide card shows (default: dementia specialists).
  *Looking after you* shows support for you; *Getting lost* shows urgent numbers and gains a step on
  calling emergency services when someone is missing (checked 2026-12-11 against UK police advice
  on people with dementia who go missing: brief search, then 999 at once, no waiting period).
  `SupportTest` checks every region has lines for every need a card uses.
- A service can be limited to some types of dementia (`types`, under *For this type of dementia*);
  it shows only when the family picked that type in Settings. The UK lists the Lewy Body Society and
  Rare Dementia Support (frontotemporal), each as a website, as neither runs a helpline.
- The region is only what the family picks. Tend reads nothing from the phone to guess it.
- Calls open the phone's dialer with the number filled in; links open the browser. Tend still has
  no internet permission.

### Screenshots

- `scripts/screenshots.sh` retakes the README screenshots from a fixed demo profile in a debug-only
  activity, then puts the emulator's own test data back. Release and dev builds don't contain it.

### Support links

- lychee checks every link in `model/support` each week and on pull requests that change it, and
  opens a *Broken support links* issue when one stops working. Tend itself still never goes online.
  Phone numbers are checked by hand against each organisation's site before a release.

### Privacy hardening

- `data_extraction_rules.xml` excludes everything from cloud backup and device-to-device transfer;
  Android 12+ ignores `allowBackup="false"` for the latter.
- `setRecentsScreenshotEnabled(false)` on Android 13+. Not `FLAG_SECURE`, so families can still take
  screenshots of their own data.
- Notifications are `VISIBILITY_PRIVATE` with a public version that names no one, or
  `VISIBILITY_SECRET` when the family turns on Hide on lock screen (off by default).
- `RescheduleReceiver` ignores any action that isn't one of its protected system broadcasts.
- Delete confirmations use `DeleteButton`, which sets `filterTouchesWhenObscured` on the dialog.

### Fuzzing

- Fuzzing moved to ClusterFuzzLite, Google's OSS-Fuzz tooling for a single repository, with Jazzer
  targets in `.clusterfuzzlite`. It runs coverage-guided on every pull request (5 minutes) and weekly
  (30 minutes), and OpenSSF Scorecard recognises it. The in-house random fuzzer and its Gradle and
  check-script settings are gone; the known hostile examples it covered stay as plain unit tests.

### Development

- **Build tools** updated: Bouncy Castle 1.87, Guava 33.8.0, Commons Lang 3.22.0 and jose4j 0.9.7. Nothing changes
  in the app.

## [0.2.1-alpha] - 2026-12-04

- **What's new** in *About* is shorter, and opens with a tap.

### Development

- **A `dev` branch** for the latest changes; `main` only takes releases.
- **Test builds** of `dev` from a button in Actions, published as one *Tend dev* pre-release that
  each new build replaces. They install next to Tend, with their own data.
- **Release notes** with install and verify steps, and a link to the full changelog.
- **Signed provenance** attached to every release, and an **OpenSSF Scorecard** rating in the README.
- **Contributor guide**, code of conduct and Discussions, and pull requests go to `dev`.

## [0.2.0-alpha] - 2026-12-02

- **Reminders**: give a routine item a time and Tend reminds you, with *Done* and *Snooze* right on
  the notification.
- **A second nudge** 15 minutes later if it still isn't ticked.
- **Evening check-in** at 20:00 with what's left for the day.
- **Change things after the fact**: edit routine items, and fix a note or when it happened.
- **Settings** has its own tab.

### Reminders

- **A time for any routine item.** Press and hold an item, then *Add a time*. It moves into the
  right part of the day, and timed items sort by time.
- **A notification at that time**, even with Tend closed and after the phone restarts. Items
  already ticked stay quiet.
- **Done and Snooze 10 min**, right on the notification.
- **One more nudge** 15 minutes later if the item still isn't ticked.
- **Evening check-in at 20:00**: how many items are left, and whether anything was logged today.
  Turn it off in *Settings*.

### Today

- **Edit routine items**: press and hold one to change its name, icon, part of the day or time,
  or to remove it.

### Log

- **Edit notes**: tap a note to change what it says or when it happened, up to a year back.
  Handy when there was no time to write it down there and then.

### Settings

- **Its own tab**, instead of a cog on Today.
- **Reminders**: whether notifications are on, whether reminders arrive on the minute (without
  this, Android can send them up to 10 minutes late), and the evening check-in switch.
- **Version and build**, shown as `0.2.0-alpha (#1a2b3c4)`, so a screenshot says exactly which
  build is installed.

### Privacy

- **Google backup is off.** Nothing leaves the phone, not even to your Google account.
- **Photos on Android 8 to 10** use the system photo picker too, so Tend only sees the photos
  you choose.
- **New permissions**, all for reminders: *notifications*, *alarms and reminders* (optional, for
  on-the-minute timing) and *run at startup* (to set reminders again after a restart). Tend still
  has no internet access.

### Tour and About

- Updated to cover reminders and editing.

## [0.1.0-alpha] - 2026-12-02

The first alpha.

- **Today**: a daily routine for medication, meals, drinks and fresh air, with a progress ring.
- **Log**: one-tap notes on what happened, with a 30-day summary to share with the doctor.
- **Guide**: calm, practical steps for hard moments, by type of dementia.
- **People**: family and friends with photos and things to talk about.
- Light and dark themes. Everything stays on the phone.

[0.4.0-alpha]: https://github.com/RevoltOfTheAtoms/tend/compare/v0.3.3-alpha...dev
[0.3.3-alpha]: https://github.com/RevoltOfTheAtoms/tend/compare/v0.3.2-alpha...v0.3.3-alpha
[0.3.2-alpha]: https://github.com/RevoltOfTheAtoms/tend/compare/v0.3.1-alpha...v0.3.2-alpha
[0.3.1-alpha]: https://github.com/RevoltOfTheAtoms/tend/compare/v0.3.0-alpha...v0.3.1-alpha
[0.3.0-alpha]: https://github.com/RevoltOfTheAtoms/tend/compare/v0.2.1-alpha...v0.3.0-alpha
[0.2.1-alpha]: https://github.com/RevoltOfTheAtoms/tend/compare/v0.2.0-alpha...v0.2.1-alpha
[0.2.0-alpha]: https://github.com/RevoltOfTheAtoms/tend/compare/v0.1.0-alpha...v0.2.0-alpha
[0.1.0-alpha]: https://github.com/RevoltOfTheAtoms/tend/releases/tag/v0.1.0-alpha
