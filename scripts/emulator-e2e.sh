#!/usr/bin/env bash
# End-to-end alarm reliability checks on a running emulator (R-601):
#   1. alarm fires          2. fires in Doze          3. survives a time-zone change
#   4. survives a reboot in mid-ring: the ring comes back as a foreground service, and the next alarm is re-armed
#      by the BOOT/LOCKED_BOOT receivers and fires
#   5. killed while ringing (SIGKILL, like a low-memory kill or crash) → rings again (rescue / sticky restart)
# Requires a debug build installed (it contains the debug-only control receiver).
set -euo pipefail

PKG=com.ultimatealarm.app
LOG=/data/user_de/0/$PKG/files/logs/ultimate-alarm.log
API=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
echo "API level: $API"

diagnose() { # what the app log cannot show: crashes, the system's view of us, undelivered broadcasts
  echo "--- crash buffer"; adb logcat -d -b crash 2>/dev/null | tail -40 || true
  echo "--- processes"; adb shell ps -A 2>/dev/null | grep -E "$PKG|PID" || true
  echo "--- pending boot broadcasts"; adb shell dumpsys activity broadcasts 2>/dev/null | grep -B2 -A6 "BOOT_COMPLETED" | head -60 || true
  echo "--- app logcat"; adb logcat -d 2>/dev/null | grep -iE "ultimatealarm|AndroidRuntime|BroadcastQueue" | tail -60 || true
}
trap 'rc=$?; echo "e2e failed (exit $rc) at line $LINENO; app log tail:"; log | tail -60; diagnose; exit $rc' ERR

ctl() { adb shell am broadcast -a $PKG.debug.CONTROL -p $PKG --es cmd "$@" >/dev/null; }
log() { adb shell run-as $PKG cat "$LOG" 2>/dev/null | tr -d '\r' || true; }
count() { log | grep -c "$1" || true; }
wait_for() { # pattern, min count, timeout seconds
  local pat=$1 want=$2 timeout=$3 t=0
  while [ "$t" -lt "$timeout" ]; do
    if [ "$(count "$pat")" -ge "$want" ]; then return 0; fi
    sleep 5; t=$((t + 5))
  done
  echo "TIMEOUT waiting for '$pat' x$want"; log | tail -40; return 1
}
stop_ring() { ctl stop; sleep 3; }
protected() { # Is the ring a foreground service? Without it Android 17 mutes the alarm and Android may stop it.
  [[ "$(adb shell dumpsys activity services $PKG/.ring.RingingService 2>/dev/null)" == *isForeground=true* ]]
}
boot_id() { timeout 10 adb shell cat /proc/sys/kernel/random/boot_id 2>/dev/null | tr -d '\r' || true; }
wait_boot() { # old boot id, timeout seconds. Bounded: adb can lose an emulator across a reboot, and the unbounded
  # wait-for-device it replaces hung an API 26 run until the job timed out. A new boot id proves the reboot happened.
  local old=$1 timeout=$2 t=0 id
  while [ "$t" -lt "$timeout" ]; do
    id=$(boot_id)
    if [ -n "$id" ] && [ "$id" != "$old" ] &&
      [ "$(timeout 10 adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; then return 0; fi
    # A stale connection stays "offline" after the reboot; reconnecting it is what adb itself suggests.
    if [ "$t" -ge 60 ] && [ $((t % 30)) -eq 0 ]; then timeout 10 adb reconnect offline >/dev/null 2>&1 || true; fi
    sleep 5; t=$((t + 5))
  done
  echo "TIMEOUT waiting ${timeout}s for the emulator to finish booting"; adb devices -l || true; return 1
}
pids() { adb shell pidof $PKG 2>/dev/null | tr -d '\r' || true; }
kill_app() { # SIGKILL, like a low-memory kill. As root where the image allows it: on API 31 a run-as kill of the
  # app always failed ("kill: unknown pid") while it worked on API 37. Pid lookup and kill share one device shell.
  local old now p i
  old=$(pids)
  echo "app pids before kill: ${old:-none}"
  [ -n "$old" ] || { echo "FAIL kill: app not running while ringing"; return 1; }
  for i in 1 2 3; do
    adb shell "su 0 sh -c 'kill -9 \$(pidof $PKG)'" 2>/dev/null ||
      adb shell "run-as $PKG sh -c 'kill -9 \$(pidof $PKG)'" || true
    sleep 1
    now=" $(pids) "
    for p in $old; do case "$now" in *" $p "*) continue 2 ;; esac; done
    echo "killed; app pids now:${now% }"
    return 0
  done
  echo "FAIL kill: still running as $(pids)"; return 1
}

grant() {
  if [ "$API" -ge 33 ]; then adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true; fi
  if [ "$API" -ge 31 ]; then adb shell appops set $PKG SCHEDULE_EXACT_ALARM allow || true; fi
  if [ "$API" -ge 34 ]; then adb shell appops set $PKG USE_FULL_SCREEN_INTENT allow || true; fi
  adb shell pm grant $PKG android.permission.CAMERA || true
  adb shell dumpsys deviceidle whitelist -$PKG >/dev/null 2>&1 || true   # make sure we are NOT exempt from Doze
}

current_tz() { adb shell getprop persist.sys.timezone | tr -d '\r'; }

set_tz() { # `cmd alarm set-timezone` is missing on older APIs and may exit 0 anyway, so verify and fall back.
  local tz=$1
  adb shell cmd alarm set-timezone "$tz" >/dev/null 2>&1 || true
  sleep 2
  if [ "$(current_tz)" != "$tz" ]; then
    echo "service call: $(adb shell service call alarm 3 s16 "$tz" 2>&1 | tr -d '\r')"   # IAlarmManager.setTimeZone
    sleep 2
  fi
  if [ "$(current_tz)" != "$tz" ]; then
    # Non-Play images (our API 26 target) allow su; the system broadcasts TIMEZONE_CHANGED as for a user change.
    echo "su service call: $(adb shell su 0 service call alarm 3 s16 "$tz" 2>&1 | tr -d '\r')"
    sleep 2
  fi
  echo "timezone now: $(current_tz)"
  [ "$(current_tz)" = "$tz" ] || { echo "FAIL could not set time zone to $tz"; exit 1; }
}

grant
ORIG_TZ=$(current_tz)
echo "original timezone: ${ORIG_TZ:-<unset>}"
ctl clear
adb shell am start -W -n $PKG/.MainActivity >/dev/null   # bring process up once so the log exists
sleep 2

echo "== 1. alarm fires"
before=$(count "RING_START")
ctl test --ei seconds 15
wait_for "RING_START" $((before + 1)) 90
stop_ring
echo "PASS fires"

echo "== 2. fires in Doze"
adb shell input keyevent KEYCODE_SLEEP || true
adb shell dumpsys battery unplug
adb shell dumpsys deviceidle force-idle
adb shell dumpsys deviceidle get deep | tr -d '\r'
before=$(count "RING_START")
ctl test --ei seconds 30
wait_for "RING_START" $((before + 1)) 120
adb shell dumpsys deviceidle unforce
adb shell dumpsys battery reset
adb shell input keyevent KEYCODE_WAKEUP || true
stop_ring
echo "PASS doze"

echo "== 3. time-zone change keeps wall-clock time"
set_tz Europe/Berlin
ctl clear
ctl alarm --ei minutes 120 --ez repeat true
sleep 3
ctl dump; sleep 2
wait_for "DEBUG_ALARM_SAVED" 1 30
want=$(log | grep "DEBUG_ALARM_SAVED" | tail -1 | sed -E 's/.*time=([0-9:]+).*/\1/')
before=$(count "RESCHEDULE reason=TIMEZONE_CHANGED")
set_tz America/New_York
wait_for "RESCHEDULE reason=TIMEZONE_CHANGED" $((before + 1)) 60
ctl dump; sleep 2
got=$(log | grep "DUMP" | tail -1 | sed -E 's/.*next_local=([0-9:]+).*/\1/')
zone=$(log | grep "DUMP" | tail -1 | sed -E 's/.*zone=(.*)$/\1/')
echo "alarm wall-clock $want, next local after change $got in $zone"
[ "$want" = "$got" ] || { echo "FAIL timezone: $want != $got"; exit 1; }
[ "$zone" = "America/New_York" ] || { echo "FAIL timezone: zone $zone"; exit 1; }
adb shell dumpsys alarm | grep -A3 "$PKG" | grep -i -m3 "alarmclock\|RTC_WAKEUP" || true
echo "PASS timezone"
# Restore the zone: the emulator resets it to the host zone on reboot, which would move step 4's
# wall-clock alarm by hours (correct per ADR-005, but not what step 4 is testing).
if [ -n "$ORIG_TZ" ]; then set_tz "$ORIG_TZ"; fi

echo "== 4. reboot in mid-ring: the ring comes back protected, the next alarm is re-armed and fires"
ctl clear
# 6 minutes: boot broadcasts are ordered and can queue behind slow system receivers for minutes on a loaded
# emulator, so the re-arm must have time to land before the alarm is due.
ctl alarm --ei minutes 6
sleep 3
before=$(count "RING_START")
ctl test --ei seconds 5   # the ring that the reboot interrupts
wait_for "RING_START" $((before + 1)) 60
echo "timezone before reboot: $(current_tz)"
old_boot=$(boot_id)
# Without the old boot id, an unchanged one would count as rebooted, and a missed reboot would pass the step.
[ -n "$old_boot" ] || old_boot=$(boot_id)
[ -n "$old_boot" ] || { echo "FAIL reboot: could not read the boot id before rebooting"; exit 1; }
# Count earlier boot triggers too (the log survives a reboot): only one logged after this reboot proves the re-arm.
boot_pat="RESCHEDULE_TRIGGER action=android.intent.action.[A-Z_]*BOOT_COMPLETED"
before_boot=$(count "$boot_pat")
timeout 60 adb reboot || true
wait_boot "$old_boot" 300
grant
echo "timezone after reboot: $(current_tz)"
# Either boot broadcast re-arms (LOCKED_BOOT from the device-protected mirror, BOOT from Room).
wait_for "$boot_pat" $((before_boot + 1)) 240
echo "re-armed after boot:"; log | grep -E "RESCHEDULE|SCHEDULE " | tail -5
wait_for "RING_START" $((before + 2)) 120
sleep 3
# Regression (ADR-035): Android 15+ refuses a mediaPlayback service right after BOOT_COMPLETED, and the ring that
# came back had no foreground service: Android 17 muted it within half a minute.
protected || { echo "FAIL reboot: the ring came back without a foreground service"; exit 1; }
stop_ring
wait_for "RING_START" $((before + 3)) 480
stop_ring
echo "PASS reboot"

echo "== 5. process killed while ringing rings again"
before=$(count "RING_START")
ctl test --ei seconds 10
wait_for "RING_START" $((before + 1)) 60
sleep 3
kill_app
sleep 2
wait_for "RING_START" $((before + 2)) 180
log | grep -E "RING_START|FIRE" | tail -4
stop_ring
echo "PASS killed"

echo "ALL E2E CHECKS PASSED (API $API)"
