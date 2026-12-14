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
| ClusterFuzzLite (Jazzer) | Coverage-guided fuzzing of input cleaning and the What's new parser (`.clusterfuzzlite`) | pull requests (5 min), weekly (30 min) |
| lychee | Dead links in *Support near you* (`model/support`); opens a *Broken support links* issue | pull requests touching it, weekly |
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

## Day to day

```bash
git config core.hooksPath .githooks   # once per clone: runs the quick checks before every push
scripts/check.sh                      # quick: scans, lint, unit tests, debug build (~30s warm)
scripts/check.sh full                 # adds the release build
```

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
attestation and the draft release) only run on GitHub.

## Changing dependencies

Dependency verification fails the build on any library it has not seen. After changing
`gradle/libs.versions.toml` (or merging a Dependabot PR), regenerate and review the diff:

```bash
./gradlew --write-verification-metadata sha256 --no-configuration-cache \
  lintDebug lintRelease testDebugUnitTest assembleDebug assembleRelease bundleRelease :app:dependencies
git diff gradle/verification-metadata.xml
```

Gradle only records the artifacts the current machine downloads. Some ship per operating system
(for example `aapt2-<version>-linux.jar` / `-osx.jar` / `-windows.jar`), so after regenerating on
Windows run `act push -j checks` before pushing: it builds on Linux and names anything still missing.

Dependabot's Gradle PRs get this done for them: the *Dependency checksums* workflow regenerates the
file on Linux and commits it to the PR. GitHub then holds that commit's checks: press *Approve
workflows to run* on the PR, and review the commit's diff like any other before merging. Dependabot
stops rebasing a PR once another commit is on it; comment `@dependabot recreate` to start it afresh.

## CodeQL is paused

CodeQL cannot read Kotlin 2.5 yet, so its workflow is disabled in the repository settings
(the file stays). Support is merged in [github/codeql#23328](https://github.com/github/codeql/pull/23328)
but not yet in a release: CodeQL 2.27.6 (December 2026) still stops at Kotlin 2.4.2.
Once a CodeQL release supports Kotlin 2.5 and Dependabot has bumped `github/codeql-action`:

1. Run `gh workflow enable codeql.yml`, then push a commit to start it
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
   - Settings, General: allow merge commits only. Squash or rebase would give `main` copies of the
     `dev` commits under new IDs, and the next pull request from `dev` would show them again.
   - Settings, Rules: a tag ruleset on `refs/tags/v*` blocking deletion and updates, so a published
     version always points at the code it was built from.
   - Settings, Pages: set Source to *GitHub Actions*, then in Settings, Environments limit
     `github-pages` to `main`. The *Website* workflow publishes `site/` whenever a release changes it.
2. Bug sweep on `dev`, before anything else. Install a Tend dev build (see *Test builds* below)
   and go through every screen in light and dark theme: setup, Today, Log, Guide, People,
   Settings, About and the tour. Then retest whatever changed since the last release, plus the
   reminders: with the app closed, after a restart, after changing the clock, after editing an
   item's time. Check each phone number in `model/support` against the organisation's own site,
   open the NHS 24, NHS inform and Care Information Scotland links in a browser (lychee checks the rest, but those sites refuse
   it), and update the checked date at the top of each file. Fix what turns up on `dev`, with a line for
   families in `CHANGELOG.md`.
3. Open a pull request from `dev` into `main`, merge it once CI passes, and tag `main` from then on.
   Set the version in `gradle.properties` (`tendVersion`), using [semantic versioning](https://semver.org):
   MAJOR.MINOR.PATCH, plus a label such as `-alpha`, `-beta.2` or `-rc.1` before 1.0 is stable.
   Most releases bump PATCH (fixes and small changes); MINOR waits for a release with enough new
   to be worth it, and only the maintainer decides that.
   This is the only place the version lives; the app's About and Settings screens show it with the commit.
   Add a `## [<version>] - YYYY-MM-DD` section to `CHANGELOG.md` saying what's new for the people
   using Tend; the checks refuse a version without one (and a release tag while it still says
   `unreleased`), and the release uses it as its notes. Commit both on `dev` before the pull request.
4. Run `scripts/check.sh full` locally.
5. Tag `main` and push: `git switch main && git pull && git tag -s v0.2.1-alpha -m "Tend 0.2.1-alpha" && git push origin v0.2.1-alpha`
   (`-s` signs the tag; drop it if you have no signing key set up). The tag must be `v` plus
   `tendVersion` exactly: the pre-push hook and the release workflow both refuse a mismatch.
6. The release workflow runs the full checks, waits for your approval,
   builds and signs the APK and app bundle, refuses a debug-signed build, writes `SHA256SUMS.txt`,
   attests provenance and opens a **draft** release with the changelog section as its notes, marked
   pre-release when the version has a label.
7. Install the APK from the draft on a real phone, then publish the release.
   Verify a download with `gh attestation verify Tend-v0.2.1-alpha.apk --repo <owner>/tend`.
   The draft stays hidden until you publish it, so it can wait while dev builds go out.
8. Bring `dev` level with `main` so the merge commit isn't left behind:
   `git switch dev && git pull && git merge --ff-only origin/main && git push`
   (if `dev` has moved on, use `git merge origin/main` instead).

Local builds without the secrets are signed with the debug key and are for testing only.

## Test builds

To put the current `dev` on a phone before a release: on GitHub, open **Actions > Release > Run
workflow**, choose `dev`, and run it (or `gh workflow run release.yml --ref dev`). No tag is needed.

The workflow refuses to start unless CI has already passed on that commit. It then runs the quick
checks (every security gate), waits for
the same approval, and replaces the single **Tend dev** pre-release (tag `tend-dev`). The Releases
page therefore lists each version once, plus one current test build.

Its APK installs as *Tend dev* (`app.tend.dev`), next to Tend and with its own data, so testing
never touches the real app. It is titled *Tend dev 0.3.0* and its version shows as `0.3.0-dev`; a
hidden build code still rises with every run, so a newer one installs as an update. The notes are
what `CHANGELOG.md` has for `0.3.0-alpha` so far. Nothing is built for ordinary pushes.

Locally: `./gradlew assembleRelease -PdevBuild=true` (or `assembleDebug`).
