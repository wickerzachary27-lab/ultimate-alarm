# Changelog

All notable changes. Versions come from git tags (`vX.Y.Z`); see docs/RELEASING.md.

## 1.0.0 — to be tagged by the owner (docs/RELEASING.md)
First release. Android 8.0 (API 26) through API 37; offline, no accounts, no analytics.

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
- Accessible alternative for every challenge (R-200): with a screen reader or switch access, Shake and Activity
  become Math; large font scales keep Snooze and Emergency stop usable.
- Debug-only sensor trace recorder and owner documentation: DEMO.md, TRACES.md, RELEASING.md, PLAY_POLICY.md,
  a fresh-machine setup checklist.

### Reliability (final review)
- An alarm that fires while another rings is queued and rings next with its own challenge.
- Alarms dismissed before the first unlock are applied (one-shots disabled) at the next unlock; clock or zone
  changes no longer re-ring them.
- A snooze that cannot be stored or armed keeps the alarm ringing.
- If the ringing service cannot start, an insistent fallback notification plays the bundled tone and a rescue
  re-rings 30 s later; total audio failure still vibrates.
- A pre-alarm never plays over, or silences the vibration of, a ringing alarm; the sunrise screen opens through
  a full-screen intent.
- Rotating the ringing screen keeps chain progress.
- Alarms are re-armed after an Auto Backup restore and on every app start; opening the app during a ring goes to
  the ringing screen.
- Locked-boot reschedule no longer crashes reading credential-encrypted settings.

### Challenges (final review)
- Camera activity no longer counts as engagement, so the volume keeps rising until someone interacts.
- Squat and jumping-jack reps are vetoed while the phone is shaken or bounced.
- Easy Color Hunt palette has 14 colours; the result card shows ΔE.

### Final review on main (ADR-027)
- Snoozing an alarm that its wake-up check rang again, after a one-shot was dismissed, now arms the snooze
  instead of going silent.
- An alarm missed while the phone was off, or a ring cut off by a reboot, rings after the boot whether or not the
  user is already unlocked (once per boot; misses older than 6 h are dropped).
- Color Hunt's relaxed preset applies with switch access too, and draws its target from the Easy palette.

### Deferred items fixed (ADR-028)
- The wake-up check is armed also for an alarm dismissed before the first unlock.
- Deleting an alarm that waits behind another ring removes its queued ring; a ring that ends is never queued again.
- After a backup restore the re-arm uses an alarm clock, which standby buckets do not delay.
- The scan registration dialog says "Open settings" when the camera permission is permanently denied.

### Final review of #17–#38 (ADR-029)
- A missed alarm older than 6 h no longer rings after a locked boot; an old interrupted ring, or one of a deleted
  alarm, is no longer queued behind a later ring.
- Snoozing the wake-up check ring of an alarm that was switched off no longer switches it back on.
- Rotating the ringing screen keeps the Color Hunt target and a challenge's switch to its backup.
- Samsung Universal Switch counts as switch access for the accessible alternatives.
- "Open settings" appears only once the system remembers a permission denial.
- The countdown on the escape button uses ASCII digits in every locale.
- Other apps can no longer trigger the restore re-arm; debug builds' control receiver answers only adb.
- Release workflow: no secrets on pull-request runs, read-only by default.

### Ringing and chains (ADR-036)
- A ring cut off by a restart keeps sounding on Android 15 and newer. Android refused its foreground service, and Android 17
  then muted and stopped it.
- If Android stops the ringing service, the alarm rings again after 5 s. It stayed silent, and so did every later alarm.
- Lifting two fingers together on the last Memory tile no longer skips the next challenge of a chain.

### Upgrades (ADR-031)
- Kotlin 2.5.
- Baseline Profile for app start and the ring path.
- Strings audit for translation (`docs/STRINGS.md`); inline UI texts can only go down.
- Screenshot tests for the Math, Type-a-phrase and Memory screens, compared in CI.

### Camera screens (ADR-033)
- The camera picture stays inside its box. It hid the colour to find while Color Hunt was ringing and the
  instructions while registering a text or a code, and it ran behind the text and the button below.

### Known limitations
See "Deferred" in docs/ROADMAP.md.
