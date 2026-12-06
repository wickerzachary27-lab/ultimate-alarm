# shellcheck shell=bash
# Waits on the emulator shared by the emulator scripts. Sourced; tested by scripts/test/adb-wait-test.sh.

# Every adb call here is bounded: after "adb reboot" adb can lose the emulator ("device offline"), and an
# unbounded "adb wait-for-device" or getprop poll then waits until the CI job is cancelled, undiagnosed.
ADB_CALL_TIMEOUT=${ADB_CALL_TIMEOUT:-20}

wait_boot() { # timeout seconds: returns once sys.boot_completed is 1, reconnecting adb if it lost the device
  local deadline=$((SECONDS + $1)) out
  while [ "$SECONDS" -lt "$deadline" ]; do
    if out=$(timeout "$ADB_CALL_TIMEOUT" adb shell getprop sys.boot_completed 2>/dev/null); then
      [ "$(printf '%s' "$out" | tr -d '\r')" = "1" ] && return 0
    else
      timeout "$ADB_CALL_TIMEOUT" adb reconnect offline >/dev/null 2>&1 || true
    fi
    sleep 3
  done
  echo "TIMEOUT waiting $1 s for boot; adb sees:"
  timeout "$ADB_CALL_TIMEOUT" adb devices -l || true
  return 1
}
