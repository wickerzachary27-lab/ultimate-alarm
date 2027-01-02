#!/usr/bin/env python3
"""Fill the debug build's database with example alarms and a month of wake-ups. Needs `adb root`.

  seed.py list        six alarms of every kind (weekdays, one-shot, off, skipped, long name, camera challenge)
  seed.py stats       wake-ups of the last 30 days: passed, snoozed, wrong answers, one emergency stop
  seed.py one JSON    one alarm; JSON overrides columns, e.g. '{"hour":7,"planJson":"{...}"}'
  seed.py clear       no alarms, no wake-ups
"""
import json
import subprocess
import sys
import tempfile
import time

P = "com.ultimatealarm.app"
DB = f"/data/data/{P}/databases/ultimate-alarm.db"
KIND = "com.ultimatealarm.domain.challenge.ChallengePlan."


def plan(*types, random=False):
    if random:
        return json.dumps({"kind": KIND + "RandomOf", "types": types})
    return json.dumps({"kind": KIND + "Chain", "types": types} if len(types) > 1 else {"kind": KIND + "Single", "type": types[0]})


BASE = dict(hour=7, minute=0, repeatMask=0, enabled=1, label="", skipUntilMillis=None, snoozedUntilMillis=None,
            snoozeCount=0, preAlarmMinutes=0, sunrise=0, difficulty="NORMAL",
            planJson=plan("MATH"), backupChallenge="MATH",
            snoozeJson='{"maxSnoozes":3,"lengthsMinutes":[10,7,5],"challengeToSnooze":false}',
            wakeUpCheckJson='{"enabled":false,"delayMinutes":5,"confirmWindowSeconds":60}', rampSeconds=30,
            vibration="STANDARD", soundUri=None, registeredText=None, registeredCode=None, registeredCodeFormat=None,
            ocrMode="WORD_HUNT", activityMode="STEPS", activitySteps=None)


def sql(value):
    return "NULL" if value is None else str(value) if isinstance(value, (int, float)) else "'" + value.replace("'", "''") + "'"


def insert(table, row):
    return f"INSERT INTO {table} ({','.join(row)}) VALUES ({','.join(map(sql, row.values()))});"


def run(statements):
    with tempfile.NamedTemporaryFile("w", suffix=".sql") as f:
        f.write("\n".join(statements))
        f.flush()
        subprocess.run(["adb", "push", f.name, "/data/local/tmp/seed.sql"], check=True, capture_output=True)
    subprocess.run(["adb", "shell", "am", "force-stop", P], check=True)
    print(subprocess.run(["adb", "shell", f"sqlite3 {DB} < /data/local/tmp/seed.sql"], capture_output=True, text=True))


def device_ms():
    return int(subprocess.run(["adb", "shell", "date", "+%s"], capture_output=True, text=True).stdout) * 1000


def main(a):
    now = device_ms()
    day = 86_400_000
    if a[0] == "clear":
        run(["DELETE FROM alarms;", "DELETE FROM wake_events;", "DELETE FROM color_history;"])
    elif a[0] == "one":
        run(["DELETE FROM alarms;", insert("alarms", {**BASE, **json.loads(a[1])})])
    elif a[0] == "list":
        rows = [
            dict(hour=6, minute=30, repeatMask=31, label="Work", planJson=plan("COLOR_HUNT"), preAlarmMinutes=10, sunrise=1),
            dict(hour=7, minute=15, label="Dentist"),
            dict(hour=9, minute=0, repeatMask=96, label="Weekend run with the neighbours and the dog", planJson=plan("ACTIVITY")),
            dict(hour=5, minute=45, repeatMask=127, enabled=0, label="Early flight", difficulty="HARD"),
            dict(hour=8, minute=0, repeatMask=127, label="Medicine", skipUntilMillis=now + day, planJson=plan("MEMORY")),
            dict(hour=22, minute=45, repeatMask=31, planJson=plan("MATH", "SHAKE")),
        ]
        run(["DELETE FROM alarms;"] + [insert("alarms", {**BASE, **r}) for r in rows])
    elif a[0] == "stats":
        rows = []
        for d in range(29, 0, -1):
            if d % 7 == 3:
                continue
            at = now - d * day
            ms = 25_000 + (d * 37 % 11) * 9_000
            rows.append(dict(alarmId=1, firedAtMillis=at, dismissedAtMillis=at + ms + (d % 3) * 420_000,
                             dismissReason="ESCAPE_LONG_PRESS" if d == 9 else "CHALLENGE", challengeMillis=ms, snoozes=d % 3,
                             challengeTypes="COLOR_HUNT" if d % 2 else "MATH", failures=d % 4,
                             wakeCheckPassed=None if d % 5 else 1))
        colors = [dict(atMillis=now - d * day, targetHex=h, targetName=n, sampledHex=f, percent=c, deltaE=100 - c, passed=int(c > 79))
                  for d, h, n, f, c in ((1, "#1E88E5", "Blue", "#2A7FD0", 91), (3, "#43A047", "Green", "#5E8F57", 74),
                                        (3, "#43A047", "Green", "#47A04B", 95), (5, "#FDD835", "Yellow", "#F3CF4A", 88))]
        run(["DELETE FROM wake_events;", "DELETE FROM color_history;"] + [insert("wake_events", r) for r in rows]
            + [insert("color_history", c) for c in colors])


if len(sys.argv) < 2:
    sys.exit(__doc__)
main(sys.argv[1:])
