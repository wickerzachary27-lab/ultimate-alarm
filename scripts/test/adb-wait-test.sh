#!/usr/bin/env bash
# Tests scripts/lib/adb-wait.sh against a fake adb. Run: bash scripts/test/adb-wait-test.sh
set -uo pipefail

here=$(cd "$(dirname "$0")" && pwd)
lib="$here/../lib/adb-wait.sh"
fails=0

# A fake adb driven by FAKE_ADB_MODE.
fake=$(mktemp -d)
trap 'rm -rf "$fake"' EXIT
cat > "$fake/adb" <<'ADB'
#!/usr/bin/env bash
calls=$(( $(cat "$FAKE_ADB_STATE/calls" 2>/dev/null || echo 0) + 1 )); echo "$calls" > "$FAKE_ADB_STATE/calls"
echo "$*" >> "$FAKE_ADB_STATE/log"
case "$FAKE_ADB_MODE:$*" in
  offline:wait-for-device|hang:wait-for-device) sleep 3600 ;;  # adb lost the emulator: never returns
  *:wait-for-device) ;;
  *:reconnect*) echo reconnect >> "$FAKE_ADB_STATE/reconnects" ;;
  *:devices*) echo "List of devices attached" ;;
  offline:shell*) echo "error: device offline" >&2; exit 1 ;;
  hang:shell*) sleep 3600 ;;                                  # a shell that never answers
  recovers:shell*)
    if [ -f "$FAKE_ADB_STATE/reconnects" ]; then printf '1\r\n'; else echo "error: device offline" >&2; exit 1; fi ;;
  booting:shell*) if [ "$calls" -ge 4 ]; then printf '1\r\n'; else printf '0\r\n'; fi ;;
esac
ADB
chmod +x "$fake/adb"

# Runs wait_boot in a fresh shell with the fakes on PATH; the outer timeout catches a hang.
run() { # mode, wait_boot timeout
  local state; state=$(mktemp -d)
  FAKE_ADB_MODE=$1 FAKE_ADB_STATE=$state ADB_CALL_TIMEOUT=2 PATH="$fake:$PATH" \
    timeout 30 bash -c "source '$lib'; wait_boot $2" >/dev/null 2>&1
  local rc=$?
  rm -rf "$state"
  return $rc
}
check() { # name, expected rc ("0" or "fail"), mode, timeout
  run "$3" "$4"; local rc=$?
  if [ "$rc" -eq 124 ]; then echo "FAIL $1: hung"; fails=$((fails + 1)); return; fi
  if { [ "$2" = 0 ] && [ "$rc" -eq 0 ]; } || { [ "$2" = fail ] && [ "$rc" -ne 0 ]; }; then echo "ok   $1"
  else echo "FAIL $1: exit $rc, wanted $2"; fails=$((fails + 1)); fi
}

check "returns once the device has booted" 0 booting 15
check "reconnects a device left offline by the reboot" 0 recovers 15
# Regression: after "adb reboot" on API 26, adb lost the emulator and the e2e script waited
# forever, until GitHub cancelled the job at its 60-minute limit with no diagnosis.
check "gives up on a device that stays offline" fail offline 10
check "gives up on a shell that never answers" fail hang 10

if [ "$fails" -ne 0 ]; then echo "adb-wait: $fails failed"; exit 1; fi
echo "adb-wait: all passed"
