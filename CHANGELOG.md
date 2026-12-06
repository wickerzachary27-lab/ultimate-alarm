# Changelog

All notable changes. Versions come from git tags (`vX.Y.Z`); see docs/RELEASING.md.

## Unreleased
### Added
- Reliable alarm core: `setAlarmClock` scheduling, repeats, skip, snooze rules, DST/time-zone handling,
  rescheduling on boot, locked boot, time/zone change, app update and exact-alarm regrant.
- Ringing through DND with a fallback sound chain, volume ramp, lock-screen activity, wake lock only while ringing.
- Crash safety: a rescue alarm stays armed while ringing, so a killed process rings again.
- Challenges: Math, Color Hunt (CIEDE2000, anti-cheat on Hard), OCR (registered text and word hunt),
  QR/Barcode, Activity (steps, squats, jumping jacks), Shake, Type-a-phrase, Memory; single, chain or random set;
  Easy/Normal/Hard; in-place fallback when hardware is missing.
- Wake-up system: pre-alarm, sunrise screen, wake-up check, emergency escape.
- Extras: statistics with streaks, nap timer, bedtime reminder, home-screen widget, Quick Settings tile,
  JSON backup/restore.
