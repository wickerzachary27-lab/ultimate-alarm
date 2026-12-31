# Set up an emulator with the debug build and make alarms ring on it. Source it from the repository's root (zsh or bash):
#
#   export ANDROID_SERIAL=emulator-5580      # your own emulator, never someone else's
#   . docs/review/tools/phone.sh
#   setup app/build/outputs/apk/debug/app-debug.apk
#   ring "{$(single MATH)}" && shot ringing-math-start && ui solve
#
# Start the emulator like this; CAMERA.png is what its camera sees and may be replaced while it runs (see words.py):
#   emulator -avd NAME -port 5580 -read-only -camera-back imagefile:CAMERA.png -no-window -no-audio -no-snapshot -gpu host
#
#   ui ...              ui.py (texts, tap, find, scroll, solve, wrong)
#   shot NAME           picture and list of elements in captures/, which git ignores
#   main                open the app
#   ring COLUMNS [SQL]  ring one alarm at 07:00 with the screen off; COLUMNS is JSON for the alarms table
#   single TYPE, chain TYPE...   the planJson column: MATH PHRASE MEMORY SHAKE COLOR_HUNT OCR QR_BARCODE ACTIVITY
#   hunt '#HEX'         SQL for `ring` that leaves this colour as the only one Color Hunt can pick
#   stopring            end a ring through the debug build
#   shake N             N shakes; acc X:Y:Z sets the acceleration for squats and jumping jacks
#   q SQL               run SQL on the app's database
P=com.ultimatealarm.app
TOOLS=docs/review/tools
export PATH=$ANDROID_HOME/platform-tools:$PATH
ui() { python3 $TOOLS/ui.py "$@"; }
shot() { mkdir -p captures; python3 $TOOLS/ui.py shot "$1" captures; }
q() { adb shell "sqlite3 /data/data/$P/databases/ultimate-alarm.db \"$1\""; }
main() { adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 1.5; }
setup() {
  adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 1; done; sleep 8
  adb root >/dev/null; sleep 2; adb wait-for-device; adb install -r -g "$1"; adb shell dumpsys deviceidle whitelist +$P >/dev/null
  adb shell wm density 320; adb shell wm size 780x1688; adb shell settings put system screen_off_timeout 1800000
  adb shell settings put global auto_time 0; main
}
stopring() { adb shell am broadcast -a $P.debug.CONTROL -p $P --es cmd stop >/dev/null; sleep 1; }
ring() {
  stopring; python3 $TOOLS/seed.py one '{"enabled":0}' >/dev/null; main
  adb shell date 010406592027.44 >/dev/null; sleep 0.6   # clock first, so that no alarm is jumped over
  python3 $TOOLS/seed.py one "$1" >/dev/null; [ -n "$2" ] && q "$2"; main
  adb shell input keyevent HOME; sleep 0.4; adb shell input keyevent SLEEP
  for i in $(seq 18); do adb shell dumpsys activity activities | grep -m1 topResumed | grep -q RingingActivity && break; sleep 0.7; done; sleep 1.5
}
PLAN=com.ultimatealarm.domain.challenge.ChallengePlan
single() { echo "\"planJson\":\"{\\\"kind\\\":\\\"$PLAN.Single\\\",\\\"type\\\":\\\"$1\\\"}\""; }
chain() { echo "\"planJson\":\"{\\\"kind\\\":\\\"$PLAN.Chain\\\",\\\"types\\\":[$(echo $* | sed 's/\([A-Z_]*\)/\\"\1\\"/g; s/ /,/g')]}\""; }
hunt() { python3 - "$1" <<'PY'
import re, sys
source = open("domain/src/main/kotlin/com/ultimatealarm/domain/color/Palette.kt").read()
print("delete from color_history;" + "".join(
    "insert into color_history(atMillis,targetHex,targetName,sampledHex,percent,deltaE,passed) "
    f"values((strftime('%s','now')*1000-3600000),'{h}','{n}','{h}',50,20,0);"
    for n, h in re.findall(r'NamedColor\("([^"]+)", "(#\w+)"', source) if h != sys.argv[1]))
PY
}
acc() { adb emu sensor set acceleration "$1" >/dev/null; }
shake() { for i in $(seq "$1"); do for a in 38:9.8:0 0:9.8:0 -38:9.8:0 0:9.8:0; do acc $a; sleep 0.03; done; done; }
