#!/usr/bin/env bash
# Owner demo screenshots for docs/DEMO.md (SPEC "Definition of done" item 4).
#
#   scripts/screenshot.sh <name> [more names...]   capture the phone screen to docs/screenshots/<name>.png
#   scripts/screenshot.sh --list                    print every checklist name (same order as DEMO.md)
#   scripts/screenshot.sh --check                   verify this list and DEMO.md's checklist table match
#
# Names may be given with or without ".png". Only names in NAMES below are accepted.
# Set ADB_SERIAL to pick a device when more than one is connected (see `adb devices`).
# Screenshots show only what is on screen; the app itself never saves camera frames (R-005).
set -euo pipefail

ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
DEMO="$ROOT/docs/DEMO.md"
OUT="$ROOT/docs/screenshots"

# Keep identical to the checklist table at the end of docs/DEMO.md (`--check` enforces it).
NAMES=(
  00-onboarding-permissions
  00-alarm-list
  01-color-hunt-target
  01-color-hunt-match
  01-color-hunt-pass
  02-color-hunt-easy-pass
  03-color-hunt-hard-screen-rejected
  03-color-hunt-hard-same-scene
  03-color-hunt-hard-pass
  04-color-hunt-too-dark
  04-color-hunt-torch-on
  04-color-hunt-dark-backup
  05-ocr-register-text
  05-ocr-registered-scan
  06-ocr-word-hunt
  07-qr-register
  07-qr-wrong-code
  07-qr-scan
  08-activity-steps
  08-activity-too-fast
  09-activity-squats
  10-activity-jumping-jacks
  11-shake
  12-math-wrong
  12-math
  13-phrase
  14-memory
  15-chain-list
  15-chain-step-2
  16-random-list
  16-random-ring
  17-snooze-button
  17-snooze-shrinking
  17-snooze-limit-reached
  17-snooze-challenge
  18-pre-alarm-notification
  18-sunrise
  19-wake-check-notification
  19-wake-check-rering
  20-escape-hold
  20-escape-math
  20-escape-timeout
  20-escape-stats
  21-camera-fallback-math
  22-talkback-color-hunt
  22-large-text-ringing
  22-large-text-edit
  23-reboot-locked-ring
  24-doze-ring
  25-backup-export
  25-backup-import
  26-stats
)

usage() { sed -n '2,10p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; }

in_list() {
  local n
  for n in "${NAMES[@]}"; do [ "$n" = "$1" ] && return 0; done
  return 1
}

# Names in DEMO.md's checklist table: rows after the "## Checklist" heading, file names in backticks.
demo_names() {
  [ -f "$DEMO" ] || { echo "missing $DEMO" >&2; return 1; }
  awk '/^## /{inlist = ($0 ~ /^## Checklist/)} inlist && /^\|/' "$DEMO" |
    grep -oE '`[0-9]{2}-[a-z0-9-]+\.png`' | tr -d '`' | sed 's/\.png$//' || true
}

check() {
  local rc=0 n doc
  doc=$(demo_names)
  [ -n "$doc" ] || { echo "no screenshot names found in the Checklist table of $DEMO" >&2; return 1; }
  while IFS= read -r n; do
    in_list "$n" || { echo "in DEMO.md but not in script: $n" >&2; rc=1; }
  done <<<"$doc"
  for n in "${NAMES[@]}"; do
    grep -qxF "$n" <<<"$doc" || { echo "in script but not in DEMO.md: $n" >&2; rc=1; }
  done
  local dups
  dups=$(sort <<<"$doc" | uniq -d)
  [ -z "$dups" ] || { echo "listed twice in DEMO.md: $dups" >&2; rc=1; }
  [ "$rc" -eq 0 ] && echo "OK: ${#NAMES[@]} names match docs/DEMO.md"
  return "$rc"
}

capture() {
  local name=$1 file tmp
  file="$OUT/$name.png"
  tmp="$file.part"
  mkdir -p "$OUT"
  local adb=(adb)
  [ -n "${ADB_SERIAL:-}" ] && adb+=(-s "$ADB_SERIAL")
  "${adb[@]}" exec-out screencap -p >"$tmp"
  if [ ! -s "$tmp" ]; then rm -f "$tmp"; echo "screencap returned nothing for $name" >&2; return 1; fi
  mv "$tmp" "$file"
  echo "saved docs/screenshots/$name.png"
}

[ $# -gt 0 ] || { usage; exit 2; }
case "$1" in
  --list) printf '%s\n' "${NAMES[@]}"; exit 0 ;;
  --check) check; exit $? ;;
  -h | --help) usage; exit 0 ;;
esac

for arg in "$@"; do
  name=${arg%.png}
  in_list "$name" || { echo "unknown screenshot name: $arg (see --list)" >&2; exit 1; }
done
command -v adb >/dev/null || { echo "adb not found: install Android platform-tools" >&2; exit 1; }
for arg in "$@"; do capture "${arg%.png}"; done
