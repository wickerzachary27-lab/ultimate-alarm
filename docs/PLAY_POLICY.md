# Play policy justifications

## Exact alarms (`USE_EXACT_ALARM`, API 33+; `SCHEDULE_EXACT_ALARM`, API 31–32)
Ultimate Alarm is an alarm clock: its core function is to ring at the exact time
the user chose. This is an explicitly permitted use case for `USE_EXACT_ALARM`
("alarm clock apps"). Alarms are scheduled with `setAlarmClock()`, which shows
the system's next-alarm indicator.

## Full-screen intent (`USE_FULL_SCREEN_INTENT`)
Used only to show the ringing alarm over the lock screen, which is the permitted
use ("alarm clock and calling apps"). On Android 14+ we check
`canUseFullScreenIntent()` and guide the user to settings if it was revoked.
The same permission opens the optional sunrise (gentle-wake) screen a few minutes
before an alarm the user configured with a pre-alarm; it is part of the alarm.
If the full-screen intent is unavailable, the alarm still rings (notification
with sound, and the app routes to the ringing screen when opened).

## Camera (`CAMERA`)
Used only while a camera challenge runs (Color Hunt, OCR, QR/Barcode) and to
register text/codes at setup. Frames are processed in memory on device and never
stored or transmitted. Declared as optional hardware (`required="false"`); devices
without a camera fall back to the Math challenge.

## Activity recognition (`ACTIVITY_RECOGNITION`)
Used only during the Activity challenge to read the step detector/counter.
Requested at alarm setup with an explanation, never at ring time.

## Foreground service (`mediaPlayback`, `systemExempted`)
The alarm sound is played by a foreground service so it keeps sounding while the
user completes a challenge. The service runs only while an alarm rings.
It runs as `mediaPlayback`. Only if Android refuses that, as Android 15+ does for
a short time after a restart, it runs as `systemExempted`, which Android allows
for apps that hold `USE_EXACT_ALARM` and keep an alarm going (ADR-035). Google's
foreground service policy exempts `systemExempted` from its criteria; it does not
say whether the Play Console form asks for it, so check the form at submission.

## Data safety form
No data collected, no data shared. No network permission (CI verifies the merged
manifests of debug and release builds contain no `INTERNET`). Camera frames are
processed in memory and never stored, logged or transmitted. Android Auto Backup
may copy alarms and settings to the user's own Google backup; this is user-controlled
and is not collection by the developer. Diagnostic logs are excluded from backup.
