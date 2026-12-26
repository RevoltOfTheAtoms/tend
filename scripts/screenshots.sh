#!/usr/bin/env bash
# Retakes the README and website screenshots from the agreed demo profile (app/src/debug/.../DemoDataActivity.kt),
# so nothing typed in while testing ever reaches GitHub. Your own Tend data is backed up first and put back after.
# Needs: a 720x1600 emulator with the debug build installed. Usage: scripts/screenshots.sh [serial]
set -euo pipefail
cd "$(dirname "$0")/.."

S="${1:-emulator-5554}"; A() { adb -s "$S" "$@"; }
out=site/img
backup="${TMPDIR:-/tmp}/tend-data-$(date +%s).tar"

A shell run-as app.tend true || { echo "Install the debug build first."; exit 1; }
A shell wm size | grep -q 720x1600 || { echo "Needs a 720x1600 screen."; exit 1; }

A shell am force-stop app.tend
A exec-out run-as app.tend tar -cf - databases shared_prefs files 2>/dev/null > "$backup" || true
echo "Your Tend data is backed up at $backup"
restore() {
  A shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null
  A shell am force-stop app.tend
  # Push before wiping, so a failed push leaves the demo data rather than nothing. `//` stops Git Bash rewriting the path.
  A push "$backup" //data/local/tmp/tend-data.tar >/dev/null || { echo "Restore failed; your data is still in $backup"; return; }
  A shell "run-as app.tend rm -rf databases shared_prefs files && cat /data/local/tmp/tend-data.tar | run-as app.tend tar -xf - && rm /data/local/tmp/tend-data.tar" \
    && { rm -f "$backup"; echo "Your Tend data is back."; } || echo "Restore failed; your data is still in $backup"
}
trap restore EXIT

A shell cmd uimode night no >/dev/null
demo() { A shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
A shell settings put global sysui_demo_allowed 1
demo enter; demo clock -e hhmm 1000; demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4 -e fully true; demo network -e mobile hide; demo notifications -e visible false

A shell am start -n app.tend/.DemoDataActivity >/dev/null; sleep 3
shot() {
  A exec-out screencap -p > "$out/$1.png"
  # Some system icons ignore demo mode; paint that strip of status bar over with its own background.
  powershell.exe -NoProfile -Command "Add-Type -AssemblyName System.Drawing; \$p=(Resolve-Path '$out/$1.png').Path; \
    \$b=New-Object Drawing.Bitmap(\$p); \$c=\$b.GetPixel(300,66); \$g=[Drawing.Graphics]::FromImage(\$b); \
    \$g.FillRectangle((New-Object Drawing.SolidBrush \$c),135,35,365,65); \$g.Dispose(); \$m=New-Object Drawing.Bitmap(\$b); \$b.Dispose(); \$m.Save(\$p); \$m.Dispose()"
  echo "Saved $out/$1.png"
}
tap() { A shell input tap "$1" "$2"; sleep 2; }
# Finds the words on the screen, so a card that moves doesn't break it.
tap_text() {
  local b
  b=$(A exec-out uiautomator dump //dev/tty | grep -o "text=\"$1\"[^>]*" | head -1 | sed -n 's/.*bounds="\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]".*/\1 \2 \3 \4/p') || true
  [ -n "$b" ] || { echo "Can't find \"$1\" on the screen."; exit 1; }
  read -r x1 y1 x2 y2 <<< "$b"
  tap $(((x1 + x2) / 2)) $(((y1 + y2) / 2))
}
shot today
tap 213 1472; shot log
tap 360 1472; shot guide
tap_text "Support near you"; shot support
A shell input keyevent KEYCODE_BACK; sleep 1; tap 507 1472; shot people
