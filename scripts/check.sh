#!/usr/bin/env bash
# The one routine every change goes through, locally (pre-push hook) and in CI.
#   scripts/check.sh          quick: source scan, secrets, lint, unit tests, debug build
#   scripts/check.sh full     everything in quick, plus the release build
#   scripts/check.sh notes    only the scans; the pre-push hook uses it when nothing but notes changed
# Fuzzing runs in CI with ClusterFuzzLite (.clusterfuzzlite, .github/workflows/cflite.yml).
set -euo pipefail
export LC_ALL=C.UTF-8 # grep -P only understands \x{...} code points in a UTF-8 locale
cd "$(dirname "$0")/.."

# On Windows, winget installs each tool in its own folder that Git Bash doesn't see.
if [ -n "${LOCALAPPDATA:-}" ]; then
  for exe in "$(cygpath -u "$LOCALAPPDATA" 2>/dev/null)"/Microsoft/WinGet/Packages/*/{gitleaks,actionlint}.exe; do
    [ -f "$exe" ] && PATH="$PATH:$(dirname "$exe")"
  done
  export PATH
fi

mode="${1:-quick}"
step() { printf '\n==> %s\n' "$1"; }

step "Version"
version="$(sed -n 's/^tendVersion=//p' gradle.properties)"
if ! [[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.]+)?$ ]]; then
  echo "tendVersion '$version' in gradle.properties is not MAJOR.MINOR.PATCH"; exit 1
fi
# RELEASE_TAG is set by the release workflow and by the pre-push hook when a tag is pushed.
# Test builds have no tag: they run from Actions > Release > Run workflow on dev.
if [ -n "${RELEASE_TAG:-}" ] && [ "$RELEASE_TAG" != "v$version" ]; then
  echo "Tag $RELEASE_TAG does not match the app version $version. Update tendVersion or retag."; exit 1
fi
if [ -n "${RELEASE_TAG:-}" ] && ! grep -qE "^## \[$version\] - [0-9]{4}-[0-9]{2}-[0-9]{2}$" CHANGELOG.md; then
  echo "CHANGELOG.md: give '## [$version]' its release date (YYYY-MM-DD) before tagging."; exit 1
fi
if ! grep -qF "## [$version]" CHANGELOG.md; then
  echo "CHANGELOG.md has no '## [$version]' section. Add what's new in $version."; exit 1
fi
echo "$version${RELEASE_TAG:+ (tag $RELEASE_TAG)}"

step "Hidden or control characters in source"
# Bidi overrides, zero-width and other invisible characters can disguise code (CVE-2021-42574).
# Judge by output, not exit status: grep exits 2 when a listed path is missing, even after finding matches.
hits=$(grep -rnP '[\x{00AD}\x{200B}-\x{200F}\x{202A}-\x{202E}\x{2060}-\x{2064}\x{2066}-\x{2069}\x{FEFF}]|[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]' \
    --include='*.kt' --include='*.kts' --include='*.xml' --include='*.toml' --include='*.yml' --include='*.md' \
    app/src app/build.gradle.kts build.gradle.kts settings.gradle.kts gradle .github scripts .githooks 2>/dev/null || true)
if [ -n "$hits" ]; then
  printf '%s\n' "$hits"
  echo "Found hidden characters above. Replace them with \\uXXXX escapes."; exit 1
fi
echo "clean"

step "Local paths and private names"
# Absolute paths from someone's machine must never reach the repo.
leaks=$(git grep -n -I -E '[A-Za-z]:[\\/](Users|Documents and Settings)[\\/]|/c/Users/|/home/[a-z_][a-z0-9_-]*/|/Users/[A-Za-z][^/ ]*/' -- . ':!gradle/verification-metadata.xml' ':!scripts/check.sh' || true)
# Private words to block live in .git/info/forbidden-words (one per line), which git never commits.
if [ -f .git/info/forbidden-words ]; then
  while IFS= read -r word; do
    [ -z "$word" ] && continue
    found=$( { git grep -n -I -i -F -- "$word"; git log --all --format='%H %s%n%b' | grep -i -F -- "$word"; } || true)
    [ -n "$found" ] && leaks="$leaks"$'\n'"blocked word found (see .git/info/forbidden-words):"$'\n'"$found"
  done < .git/info/forbidden-words
fi
# Personal email addresses never go public: every author and committer must use a no-reply address.
exposed=$(git log --all --format='%h %ae%n%h %ce' | grep -v -E ' ([0-9]+\+)?[A-Za-z0-9-]+@users\.noreply\.github\.com$| noreply@anthropic\.com$| noreply@github\.com$| [0-9]+\+(dependabot|github-actions)\[bot\]@users\.noreply\.github\.com$' | sort -u || true)
[ -n "$exposed" ] && leaks="$leaks"$'\n'"commits with a non no-reply email (set: git config user.email <id>+<login>@users.noreply.github.com):"$'\n'"$exposed"
if [ -n "${leaks//[$'\n']/}" ]; then
  printf '%s\n' "$leaks"; echo "Remove these before committing."; exit 1
fi
echo "clean"

step "Secrets"
if command -v gitleaks >/dev/null 2>&1; then
  gitleaks git . --no-banner --redact
else
  echo "gitleaks not installed here; CI runs it on every push"
fi

step "Workflow files"
if command -v actionlint >/dev/null 2>&1; then
  actionlint
else
  echo "actionlint not installed here; CI runs it on every push"
fi

step "Website"
# Windows has a python3 that only opens the Store, so try running it rather than looking for it.
python=""
for name in python3 python; do "$name" -c "" 2>/dev/null && { python="$name"; break; }; done
if [ -n "$python" ]; then
  "$python" scripts/site.py
else
  echo "Python not installed here; CI builds the site on every push"
fi

if [ "$mode" = "full" ]; then
  step "Lint, unit tests, debug build, release build (R8, release lint)"
  ./gradlew --no-daemon lintDebug assembleDebug assembleRelease # one run, so Gradle starts only once
elif [ "$mode" != "notes" ]; then
  step "Lint, unit tests, debug build"
  ./gradlew --no-daemon lintDebug assembleDebug
fi

printf '\nAll checks passed (%s).\n' "$mode"
