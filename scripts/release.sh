#!/usr/bin/env bash
# Ships the tested dev to main as release v<tendVersion>, in one go:
# pull request dev -> main, merge once its checks pass, tag main, bring dev level with main.
# The release workflow then waits for your approval on GitHub and publishes. See RELEASING.md.
#   scripts/release.sh
set -euo pipefail
cd "$(dirname "$0")/.."
die() { echo "release: $1" >&2; exit 1; }

version="$(sed -n 's/^tendVersion=//p' gradle.properties)"
tag="v$version"

[ "$(git branch --show-current)" = dev ] || die "switch to dev first"
[ -z "$(git status --porcelain)" ] || die "commit or stash your changes first"
git fetch -q --tags origin
[ "$(git rev-parse dev)" = "$(git rev-parse origin/dev)" ] || die "dev differs from GitHub: push or pull first"
grep -q "^## \[$version\] - [0-9]" CHANGELOG.md || die "CHANGELOG.md needs a dated '## [$version] - YYYY-MM-DD' section"
! git rev-parse -q --verify "refs/tags/$tag" >/dev/null || die "$tag already exists: raise tendVersion in gradle.properties"

pr="$(gh pr list --base main --head dev --json number --jq '.[0].number // empty')"
if [ -z "$pr" ]; then
  gh pr create --base main --head dev --title "Tend $version" --body "Release $version. Notes: CHANGELOG.md." >/dev/null
  pr="$(gh pr list --base main --head dev --json number --jq '.[0].number')"
fi
echo "Pull request #$pr: merging once its checks pass (usually under 10 minutes)..."
gh pr merge "$pr" --merge --auto >/dev/null
while :; do
  state="$(gh pr view "$pr" --json state --jq .state)"
  [ "$state" = MERGED ] && break
  [ "$state" = CLOSED ] && die "#$pr was closed without merging"
  sleep 30
done

git fetch -q origin
git tag -a "$tag" origin/main -m "Tend $version"
git push origin "$tag"
git merge -q --ff-only origin/main
git push -q origin dev

echo
echo "Tagged $tag. Approve the release run, and it publishes itself:"
echo "  https://github.com/$(gh repo view --json nameWithOwner --jq .nameWithOwner)/actions/workflows/release.yml"
