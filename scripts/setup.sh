#!/usr/bin/env bash
# Installs what Tend needs to build on Ubuntu or Debian (WSL and cloud machines included). Safe to run again.
#   scripts/setup.sh          JDK 25, Android SDK, gitleaks, actionlint, and the pre-push checks
#   scripts/setup.sh cloud    adds act, the adb-mcp server, the humanizer skill, a Maven Central mirror, and the paths in ~/.bashrc
# Windows and macOS: see "Setting up a machine" in RELEASING.md.
set -euo pipefail
cd "$(dirname "$0")/.."

mode="${1:-local}"
case "$mode" in local|cloud) ;; *) echo "Usage: scripts/setup.sh [cloud]"; exit 1 ;; esac
command -v apt-get >/dev/null && [ "$(uname -m)" = x86_64 ] || {
  echo "This script needs Ubuntu or Debian on x86_64. See 'Setting up a machine' in RELEASING.md."; exit 1; }

ci=.github/actions/setup/action.yml # versions and checksums come from here, so this machine matches CI
bin="$HOME/.local/bin"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$bin"

step() { printf '\n==> %s\n' "$1"; }
# download <url> <sha256> <file>: stops the script if the checksum differs.
download() {
  curl -sSfL --retry 3 -o "$tmp/$3" "$1"
  echo "$2  $tmp/$3" | sha256sum -c --quiet -
}
# from_ci <tool>: installs a tool from the link and checksum the CI setup uses.
from_ci() {
  local url sum
  url="$(grep -oE "https://[^ ]+/$1_[^ ]+\.tar\.gz" "$ci")"
  sum="$(grep -oE "[0-9a-f]{64}  $1\.tgz" "$ci" | cut -d' ' -f1)"
  download "$url" "$sum" "$1.tgz"
  tar -xzf "$tmp/$1.tgz" -C "$bin" "$1"
}

step "JDK 25"
if [ ! -x "$JAVA_HOME/bin/javac" ]; then
  sudo=""; [ "$(id -u)" = 0 ] || sudo=sudo
  $sudo apt-get update -qq || true # an unrelated broken source shouldn't stop the install below
  $sudo apt-get install -y -qq openjdk-25-jdk-headless unzip curl >/dev/null
fi
"$JAVA_HOME/bin/javac" -version

step "gitleaks and actionlint"
from_ci gitleaks
from_ci actionlint

step "Android SDK"
manager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
if [ ! -x "$manager" ]; then
  download https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip \
    c71a5ad028f8cd0ed744b0876beb0007f93d082a7ba3e215685bb2b6420da9d3 sdk.zip
  unzip -q "$tmp/sdk.zip" -d "$tmp"
  mkdir -p "$ANDROID_HOME/cmdline-tools/latest"
  cp -r "$tmp/cmdline-tools/." "$ANDROID_HOME/cmdline-tools/latest/"
fi
read -ra packages <<< "$(sed -n 's/^ *packages: "\(.*\)"$/\1/p' "$ci")"
(yes || true) | "$manager" --licenses >/dev/null 2>&1 || true # a real problem shows in the next step
if ! "$manager" "${packages[@]}" >"$tmp/sdk.log" 2>&1; then
  cat "$tmp/sdk.log"
  echo "The Android SDK did not install. It downloads from dl.google.com: check this machine can reach it."; exit 1
fi
ls "$ANDROID_HOME/platforms" "$ANDROID_HOME/build-tools"

step "Checks before every push"
git config core.hooksPath .githooks

if [ "$mode" = cloud ]; then
  step "Cloud extras"
  download https://github.com/nektos/act/releases/download/v0.2.99/act_Linux_x86_64.tar.gz \
    244abf6b011257ae959be907d618a8243863991020190c9107e151b545e32cdd act.tgz
  tar -xzf "$tmp/act.tgz" -C "$bin" act
  download https://github.com/iksnerd/adb-mcp/releases/download/v0.25.1/adb-mcp_v0.25.1_linux_amd64.tar.gz \
    2e3b70750a23194c91dfe1767b8798959760ccdd4323f0c66e6bdae6f6f51d7e adb-mcp.tgz
  tar -xzf "$tmp/adb-mcp.tgz" -C "$bin" adb-mcp
  # The writing skill CLAUDE.md asks agents to use on Tend's words.
  download https://raw.githubusercontent.com/blader/humanizer/772ddef05eaca885ea74a24eb3ff56c96a200a3b/SKILL.md \
    c9eeeb780531b412312b4649be974920306daa8676568e1be7ba7fddf33cb5d5 humanizer.md
  mkdir -p "$HOME/.claude/skills/humanizer"
  cp "$tmp/humanizer.md" "$HOME/.claude/skills/humanizer/SKILL.md"
  # Maven Central limits shared cloud addresses, so Gradle uses Google's mirror of it on this machine.
  # Every download is still checked against gradle/verification-metadata.xml.
  mkdir -p "$HOME/.gradle/init.d"
  cat > "$HOME/.gradle/init.d/central-mirror.gradle" <<'EOF'
def mirror = { repo ->
    if (repo instanceof MavenArtifactRepository && repo.url.host in ['repo.maven.apache.org', 'repo1.maven.org'])
        repo.url = uri('https://maven-central.storage-download.googleapis.com/maven2/')
}
settingsEvaluated { settings ->
    settings.pluginManagement.repositories.all(mirror)
    settings.dependencyResolutionManagement.repositories.all(mirror)
}
EOF
fi

paths="export JAVA_HOME=$JAVA_HOME ANDROID_HOME=$ANDROID_HOME PATH=$JAVA_HOME/bin:$bin:$ANDROID_HOME/platform-tools:\$PATH"
if [ "$mode" = cloud ]; then
  grep -qxF "$paths" "$HOME/.bashrc" 2>/dev/null || echo "$paths" >> "$HOME/.bashrc"
  printf '\nReady. Open a new shell, then run scripts/check.sh\n'
else
  printf '\nReady. Add this line to your ~/.bashrc, open a new shell, then run scripts/check.sh\n%s\n' "$paths"
fi
