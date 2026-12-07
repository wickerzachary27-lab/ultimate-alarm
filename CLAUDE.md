# CLAUDE.md — working notes for agents

## What this is
Ultimate Alarm: Android alarm clock dismissed only by real-world challenges.
Requirements live in `docs/SPEC.md` (IDs `R-xxx`); keep `docs/ROADMAP.md` and
`docs/DECISIONS.md` current with every change.

## Architecture
- `:domain` — pure Kotlin/JVM, no Android imports. All decision logic: `schedule/`
  (next fire, snooze, pre-alarm, wake-up check), `challenge/` (contract, presets,
  math/phrase/memory/shake), `color/` (CIELAB, CIEDE2000, score, palette,
  anti-cheat), `ocr/`, `activity/` (steps, reps), `audio/` (volume policy),
  `stats/`, `backup/`. Kover gate: ≥ 90 % line coverage.
- `:app` — Android adapters behind `:domain` interfaces: Room DB, Hilt modules,
  `AlarmScheduler` (setAlarmClock only), receivers (boot/locked boot/time/zone/
  package replaced/exact-alarm regrant), `RingingService` (FGS mediaPlayback),
  `RingingActivity` (show over lock screen), Compose UI, CameraX/ML Kit, sensors.

## Commands
- Everything CI runs: `./gradlew ktlintCheck detekt :domain:test :domain:koverVerify :app:testDebugUnitTest :app:verifyRoborazziDebug :app:lintDebug :app:verifyDebugNoNetworkPermission :app:verifyReleaseNoNetworkPermission :app:assembleDebug`
- Format: `./gradlew ktlintFormat`
- Screenshot references (after an intended UI change): `./gradlew :app:recordRoborazziDebug`, commit `app/src/test/screenshots/`
- Instrumented: `./gradlew :app:connectedDebugAndroidTest` (needs device/emulator; CI runs these on API 26/31/34/latest)

## Rules
- An alarm must never be silent and failing a challenge never dismisses it.
- Camera frames are never written to disk or logged. No INTERNET permission.
- No secrets in git (public repo). Signing only via CI secrets.
- Logic goes in `:domain` with unit tests; Android code stays thin.
- Each bug fix starts with a failing regression test.
- In sandboxed cloud sessions Maven Central may answer 429: build with `--max-workers=1` and retry.
