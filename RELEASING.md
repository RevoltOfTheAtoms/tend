# Developing and releasing Tend

Every change goes through the same gates, on your machine and in CI. Nothing is published without a person approving it.

## The gates

| Gate | Catches | Where |
|---|---|---|
| Hidden-character scan | Bidi overrides, zero-width and control characters that disguise code | `scripts/check.sh`, CI |
| gitleaks | Keys, tokens and passwords in any commit | `scripts/check.sh`, CI |
| actionlint | Broken or unsafe workflow files | `scripts/check.sh`, CI |
| Android lint | Platform, accessibility and correctness issues | every build |
| Unit tests | Logic bugs; known hostile input to every sanitizer | every APK build |
| Screen tests (Robolectric) | Screens that crash or can't be reached, in light, dark and the largest text; a save, delete and restore from start to finish (`app/src/testDebug`) | every APK build |
| ClusterFuzzLite (Jazzer) | Coverage-guided fuzzing of input cleaning, reading a saved copy and the What's new parser (`.clusterfuzzlite`) | pull requests (5 min), weekly (30 min) |
| lychee | Dead links in *Support near you* (`model/support`) and the pages the Guide's advice comes from (`model/Content.kt`); opens a *Broken support links* issue | pull requests touching it, weekly |
| Dependency verification | Tampered or swapped libraries (`gradle/verification-metadata.xml`) | every Gradle run |
| Gradle wrapper validation | A tampered `gradle-wrapper.jar` | CI |
| Dependency review | New dependencies with known vulnerabilities | pull requests |
| CodeQL (security-extended) | Security flaws in Kotlin code | pushes, pull requests, weekly (paused, see below) |
| Dependabot | Outdated libraries and actions | weekly pull requests |
| Debug-key refusal | A release accidentally signed with the debug key | release |
| Provenance attestation | Proves an APK was built by this repo's workflow; the signed bundle is attached to the release | release |
| OpenSSF Scorecard | Weak spots in the repository's security practices; rating shown in the README | pushes to `main`, weekly |

All third-party actions are pinned to full commit SHAs, and downloaded tools are checked against published SHA-256 sums.

## Branches

| Branch | Holds | Changes by |
|---|---|---|
| `dev` | The latest work, tested but not released | pushes that pass the checks |
| `main` | Released versions only | a pull request from `dev`, when a release is ready |

On `dev`, `tendVersion` is the next release (for example `0.2.1-alpha`) and its `CHANGELOG.md` section
collects what's new as it lands, with `unreleased` in place of the date. The pre-push hook refuses
a direct push to `main`.

## Setting up a machine

On Ubuntu or Debian (x86_64), WSL included:

```bash
scripts/setup.sh          # JDK, Android SDK, gitleaks, actionlint and the pre-push checks
scripts/check.sh          # builds and tests Tend, to prove it works
```

On Windows and macOS, install these yourself, set `JAVA_HOME` and `ANDROID_HOME`, and run
`git config core.hooksPath .githooks` once per clone:

| Tool | Needed for |
|---|---|
| JDK 25 | every build |
| Android SDK: `platform-tools`, `platforms;android-37.2`, `build-tools;37.0.0` | every build |
| [gitleaks](https://github.com/gitleaks/gitleaks) and [actionlint](https://github.com/rhysd/actionlint) | the scans in `scripts/check.sh`, which skips them when they're missing |

The Gradle wrapper downloads Gradle itself. `.github/actions/setup/action.yml` sets the versions of
everything above; `scripts/setup.sh` reads them from there, so change them only in that file.

Some jobs need a little more: an emulator or phone to try a change, the [GitHub CLI](https://cli.github.com)
for `scripts/release.sh`, and Docker with [act](https://github.com/nektos/act) to run CI locally.
`scripts/screenshots.sh` needs Windows (it uses PowerShell) and a 720x1600 emulator.

### Cloud machines

`scripts/setup.sh cloud` also sets up a cloud machine, such as a Claude Code cloud session. It adds act,
the adb-mcp server, the humanizer skill and the paths in `~/.bashrc`.

- Allow the host `dl.google.com`. The Android SDK and Google's libraries come only from there.
- To prepare every new Claude Code session, use this as the environment's setup script:
  `if [ -f tend/scripts/setup.sh ]; then bash tend/scripts/setup.sh cloud; fi`
- Maven Central limits shared addresses, cloud machines and GitHub's included, answering 429 or a false 404. So
  `settings.gradle.kts` tries Google's mirror of it first. If Gradle still says it could not find a library that
  exists, or that a checksum is missing, run it again later. Don't regenerate `gradle/verification-metadata.xml`
  to get past that.
- `scripts/release.sh` doesn't work in a Claude Code cloud session: `gh pr` is refused there, and so is
  pushing a tag. Run it on your own computer.
- The emulator needs hardware virtualisation (`/dev/kvm`), which these machines usually lack. Its software
  mode took 8 minutes to start and crashed when Tend was installed, so don't spend time on it. Look at the
  screens as `ScreensTest` draws them instead (see *Seeing the screens without a phone*), and try the change on
  a phone with a test build before a release (see *Test builds*).

## Day to day

```bash
git config core.hooksPath .githooks   # once per clone: runs the quick checks before every push
scripts/check.sh                      # quick: scans, lint, unit tests, debug build (~30s warm)
scripts/check.sh full                 # adds the release build
```

The hook skips building and testing the app when only `.md` files changed, except `CHANGELOG.md`, which the app shows.
The scans always run, and CI still runs everything.

On Windows run these from Git Bash. To run the fuzzers locally (Docker, from WSL), use OSS-Fuzz's helper
from a clone of google/oss-fuzz: `python infra/helper.py build_fuzzers --external <path to tend>` then
`python infra/helper.py run_fuzzer --external <path to tend> CleanInputFuzzer`. A crash it finds is
saved as a file that `reproduce` replays.

Optionally, run the GitHub workflows locally before pushing, with [act](https://github.com/nektos/act).
You can skip this: the same checks run on every pull request. It is most useful after changing
`.github/` or dependencies, to catch problems before CI does.
It needs Docker; on Windows both live inside WSL, so run it from a WSL shell in the repo folder
(`.actrc` already picks the runner image):

```bash
act -l                   # list every job
act push -j checks       # the CI job: scans, lint, tests, release build
```

Jobs that talk to GitHub's own services (dependency review, dependency graph, CodeQL upload,
attestation and the release itself) only run on GitHub.

act can't show what only GitHub decides: who started a run, which runs wait for approval, what a
bot's commit triggers, what counts as a pull request's check. A workflow change that depends on any
of that isn't done until it has worked once on a real pull request.

## Changing dependencies

Dependency verification fails the build on any library it has not seen. After changing
`gradle/libs.versions.toml` (or merging a Dependabot PR), regenerate and review the diff:

```bash
./gradlew --write-verification-metadata sha256 --no-configuration-cache \
  lintDebug lintRelease testDebugUnitTest assembleDebug assembleRelease bundleRelease :app:dependencies
git diff gradle/verification-metadata.xml
```

Then prove it on an empty cache, as CI does, with `GRADLE_USER_HOME=$(mktemp -d) scripts/check.sh full`. Gradle
leaves out some `.pom` files that this machine already has, and only a clean one misses them. Compare each file it
names with its checksum on Maven Central, then add it by hand. Keep the entries already marked as added this way.

Gradle only records the artifacts the current machine downloads. Some ship per operating system
(for example `aapt2-<version>-linux.jar` / `-osx.jar` / `-windows.jar`), so after regenerating on
Windows run `act push -j checks` before pushing: it builds on Linux and names anything still missing.

Dependabot's PRs need none of this: the *Dependabot* workflow regenerates the file on Linux for its
Gradle PRs, commits it to the PR, and merges every Dependabot PR into `dev` once CI passes. The next
Tend dev build then tests them like any other change. Until one checksum commit has been
merged, GitHub holds its checks: press *Approve workflows to run* on the PR. Dependabot stops rebasing a PR
once another commit is on it; comment `@dependabot recreate` to start it afresh.

## Seeing the screens without a phone

Every `scripts/check.sh` walks through Tend with the demo profile and leaves a picture of each screen in
`app/build/screens` (`light`, `dark` and `large`, the largest text on a small phone). `./gradlew testDebugUnitTest --tests '*ScreensTest*'`
draws just those. Look through them after changing a screen, and add a new screen to the walk. Nothing compares the pictures: the test only fails if a
screen crashes or can't be reached, if something you can tap has no words for a screen reader, or if a panel's button
can't be scrolled to. `ContrastTest` checks that the colours in `Palette` are easy to see.

It runs the real app on Robolectric, which is Android's own code running on the computer. It can't show what
belongs to the phone: the file picker, notifications arriving, the keyboard, or one maker's quirks. Robolectric's
Android is a library in `gradle/libs.versions.toml`, so its checksum is checked too; a new Robolectric may want
a different one, and the error names the file.

## CodeQL is paused

CodeQL cannot read Kotlin 2.5 yet, so its workflow only runs by hand (disabling it in the
settings didn't stick). Support is merged in [github/codeql#23328](https://github.com/github/codeql/pull/23328)
but not yet in a release: CodeQL 2.27.6 (December 2026) still stops at Kotlin 2.4.2.
Once a CodeQL release supports Kotlin 2.5 and Dependabot has bumped `github/codeql-action`:

1. Put the push, pull request and weekly triggers back in `codeql.yml` (its header lists them)
2. Put the CodeQL badge back in `README.md` and make `Analyze Kotlin` a required check on `main`

## Releasing

1. One-time GitHub setup:
   - Create an upload key: `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000`.
     Keep it out of the repo (`*.jks` is ignored) and back it up somewhere safe.
   - Add repository secrets: `TEND_KEYSTORE_BASE64` (`base64 -w0 upload.jks`), `TEND_KEYSTORE_PASSWORD`,
     `TEND_KEY_ALIAS`, `TEND_KEY_PASSWORD`.
   - Settings, Environments: create `release` and add yourself as a required reviewer.
   - Settings, Branches: protect `main` and `dev` and require the CI check (and CodeQL once it runs
     again). On `main` also require ClusterFuzzLite and a pull request, and apply the rules to admins too. `dev` lets
     admins push directly, since a new commit has no CI result until after the push.
   - Settings, Actions, General: require approval for first-time contributors (not all outside
     contributors), so the Dependabot workflow's commits run CI without a click once one has merged.
   - Settings, General: allow merge commits only. Squash or rebase would give `main` copies of the
     `dev` commits under new IDs, and the next pull request from `dev` would show them again.
   - Settings, Rules: a tag ruleset on `refs/tags/v*` blocking deletion and updates, so a published
     version always points at the code it was built from.
   - Settings, Pages: set Source to *GitHub Actions*, then in Settings, Environments limit
     `github-pages` to `main`. The *Website* workflow fills `site/` in from `README.md` and publishes it with each release.
2. Bug sweep on `dev`, before anything else. Install a Tend dev build (see *Test builds* below)
   and go through every screen in light and dark theme: setup, Today, Log, Guide, People,
   Settings, About and the tour. Then retest whatever changed since the last release, plus the
   reminders: with the app closed, after a restart, after changing the clock, after editing an
   item's time. Check each phone number in `model/support` against the organisation's own site,
   open the NHS 24, NHS inform and Care Information Scotland links in a browser (lychee checks the rest, but those sites refuse
   it), and update the checked date at the top of each file. Fix what turns up on `dev`, with a line for
   families in `CHANGELOG.md`.
3. Set the version in `gradle.properties` (`tendVersion`), using [semantic versioning](https://semver.org):
   MAJOR.MINOR.PATCH, plus a label such as `-alpha`, `-beta.2` or `-rc.1` before 1.0 is stable.
   Most releases bump PATCH (fixes and small changes); MINOR waits for a release with enough new
   to be worth it, and only the maintainer decides that.
   This is the only place the version lives; the app's About and Settings screens show it with the commit.
   Add a `## [<version>] - YYYY-MM-DD` section to `CHANGELOG.md` saying what's new for the people
   using Tend; the checks refuse a version without one (and a release tag while it still says
   `unreleased`), and the release uses it as its notes. Commit both on `dev` and push.
4. Run `scripts/release.sh` on `dev` (Git Bash on Windows). It refuses to start on a dirty or
   unpushed `dev`, without a dated changelog section, or when the tag already exists. Then it opens
   the pull request from `dev` into `main`, merges it once its checks pass, tags `main` with
   `v<tendVersion>` and brings `dev` level with `main` again.
5. Approve the release run (the script prints the link). It runs the full checks, builds and signs
   the APK and app bundle, refuses a debug-signed build, writes `SHA256SUMS.txt`, attests provenance
   and publishes the release with the changelog section as its notes, marked pre-release when the
   version has a label. Verify a download with `gh attestation verify Tend-v<version>.apk --repo <owner>/tend`.

Local builds without the secrets are signed with the debug key and are for testing only.

## Test builds

To put the current `dev` on a phone before a release: on GitHub, open **Actions > Release > Run
workflow**, choose `dev`, and run it (or `gh workflow run release.yml --ref dev`). No tag is needed.

It runs the quick checks (every security gate), waits for the same approval, and replaces the single **Tend dev** pre-release (tag `tend-dev`). The Releases
page therefore lists each version once, plus one current test build.

Its APK installs as *Tend dev* (`app.tend.dev`), next to Tend and with its own data, so testing
never touches the real app. It is titled *Tend dev 0.3.0* and its version shows as `0.3.0-dev`; a
hidden build code still rises with every run, so a newer one installs as an update. The notes are
what `CHANGELOG.md` has for `0.3.0-alpha` so far. Nothing is built for ordinary pushes.

Locally: `./gradlew assembleRelease -PdevBuild=true` (or `assembleDebug`).
