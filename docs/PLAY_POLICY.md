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

## Camera (`CAMERA`)
Used only while a camera challenge runs (Color Hunt, OCR, QR/Barcode) and to
register text/codes at setup. Frames are processed in memory on device and never
stored or transmitted. Declared as optional hardware (`required="false"`); devices
without a camera fall back to the Math challenge.

## Activity recognition (`ACTIVITY_RECOGNITION`)
Used only during the Activity challenge to read the step detector/counter.
Requested at alarm setup with an explanation, never at ring time.

## Foreground service (`mediaPlayback`)
The alarm sound is played by a foreground service so it keeps sounding while the
user completes a challenge. The service runs only while an alarm rings.

## Data safety form
No data collected, no data shared. No network permission.
