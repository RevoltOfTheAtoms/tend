# Developing and releasing Tend

Every change goes through the same gates, on your machine and in CI. Nothing is published without a person approving it.

## The gates

| Gate | Catches | Where |
|---|---|---|
| Hidden-character scan | Bidi overrides, zero-width and control characters that disguise code | `scripts/check.sh`, CI |
| gitleaks | Keys, tokens and passwords in any commit | `scripts/check.sh`, CI |
| actionlint | Broken or unsafe workflow files | `scripts/check.sh`, CI |
| Android lint | Platform, accessibility and correctness issues | every build |
| Unit + fuzz tests | Logic bugs; hostile input to every sanitizer | every APK build (3,000 inputs per test) |
| Deep fuzz | Rarer input bugs, fresh seed every run | CI (30,000), release (200,000) |
| Dependency verification | Tampered or swapped libraries (`gradle/verification-metadata.xml`) | every Gradle run |
| Gradle wrapper validation | A tampered `gradle-wrapper.jar` | CI |
| Dependency review | New dependencies with known vulnerabilities | pull requests |
| CodeQL (security-extended) | Security flaws in Kotlin code | pushes, pull requests, weekly (paused, see below) |
| Dependabot | Outdated libraries and actions | weekly pull requests |
| Debug-key refusal | A release accidentally signed with the debug key | release |
| Provenance attestation | Proves an APK was built by this repo's workflow | release |

All third-party actions are pinned to full commit SHAs, and downloaded tools are checked against published SHA-256 sums.

## Day to day

```bash
git config core.hooksPath .githooks   # once per clone: runs the quick checks before every push
scripts/check.sh                      # quick: scans, lint, tests + fuzz, debug build (~30s warm)
scripts/check.sh full                 # adds deep fuzz and the release build
```

On Windows run these from Git Bash. A failing fuzz test prints its seed; rerun it with
`FUZZ_SEED=<seed> scripts/check.sh full` or `./gradlew test -PfuzzSeed=<seed>`.

Run the GitHub workflows locally before pushing, with [act](https://github.com/nektos/act).
It needs Docker; on Windows both live inside WSL, so run it from a WSL shell in the repo folder
(`.actrc` already picks the runner image):

```bash
act -l                   # list every job
act push -j checks       # the CI job: scans, lint, tests, fuzz, release build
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

## CodeQL is paused

CodeQL cannot read Kotlin 2.5 yet, so its workflow is disabled in the repository settings
(the file stays). Support is tracked in [github/codeql#23328](https://github.com/github/codeql/pull/23328).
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
   - Settings, Branches: protect `main` and require the CI check (and CodeQL once it runs again).
2. Set the version in `gradle.properties` (`tendVersion`), using [semantic versioning](https://semver.org):
   MAJOR.MINOR.PATCH, plus a label such as `-alpha`, `-beta.2` or `-rc.1` before 1.0 is stable.
   This is the only place the version lives; the app's About and Settings screens show it with the commit.
   Add a `## [<version>]` section to `CHANGELOG.md` saying what's new for the people using Tend; the
   checks refuse a version without one, and the release uses it as its notes. Commit both.
3. Run `scripts/check.sh full` locally.
4. Tag and push: `git tag -s v0.2.0-alpha -m "Tend 0.2.0-alpha" && git push origin v0.2.0-alpha`
   (`-s` signs the tag; drop it if you have no signing key set up). The tag must be `v` plus
   `tendVersion` exactly: the pre-push hook and the release workflow both refuse a mismatch.
5. The release workflow runs the full checks with 200,000 fuzz iterations, waits for your approval,
   builds and signs the APK and app bundle, refuses a debug-signed build, writes `SHA256SUMS.txt`,
   attests provenance and opens a **draft** release with the changelog section as its notes, marked
   pre-release when the version has a label.
6. Install the APK from the draft on a real phone, then publish the release.
   Verify a download with `gh attestation verify Tend-v0.2.0-alpha.apk --repo <owner>/tend`.

Local builds without the secrets are signed with the debug key and are for testing only.
