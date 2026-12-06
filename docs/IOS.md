# Phase 8 (optional) — iOS via AlarmKit: design notes

Status: **design only**, not implemented. Verify API details against Apple's current
AlarmKit documentation before building; this note records the plan and the
constraints that shape it.

## Why AlarmKit
Before iOS 26 a third-party app could not ring reliably: local notifications play
at most ~30 s of sound and respect silent mode and Focus. AlarmKit (iOS 26+) lets
an app schedule real alarms that break through silent mode and Focus, show the
system alarm UI on the lock screen, Dynamic Island and StandBy, and run App
Intents from their buttons. Users grant it once (`NSAlarmKitUsageDescription`,
`AlarmManager.requestAuthorization()`).

## The main constraint: the system Stop button
On Android the app owns the ringing screen, so only a solved challenge can stop
the sound (R-204). On iOS the AlarmKit alert always offers a system **Stop**. The
app cannot remove it. Ultimate Alarm therefore enforces challenges by
*re-arming*, not by blocking Stop:

1. The main alarm's secondary button is "Solve to stop" (`openAppIntent`), which
   opens the app straight into the challenge.
2. When an alarm fires, the app (from the alarm's intent, or at next launch) at
   once schedules a **follow-up alarm 1 min later**, and keeps one armed until the
   challenge is solved. Pressing Stop only silences it for a minute.
3. Solving the challenge cancels the follow-up and records the dismissal. The
   emergency escape (R-206) also cancels it and is logged.

This is the same idea as Android's crash-safety rescue event (ADR-020), used here
as the primary mechanism.

## What can be shared with Android
All decision logic already lives in the pure-Kotlin `:domain` module (scheduling,
snooze math, ΔE scoring, OCR matching, step/rep detection, stats, backup). Two
options:
- **Kotlin Multiplatform**: turn `:domain` into a KMP module (`commonMain` +
  `jvmMain`, `iosMain`), replacing `java.time` with `kotlinx-datetime` and
  `kotlin.random`-only code paths. The Swift app consumes it as an XCFramework.
  This keeps one tested implementation of the rules (preferred).
- **Port**: re-implement the rules in Swift against the same test vectors
  (Sharma CIEDE2000 pairs, sensor traces, DST cases), which are plain data files
  and can be shared as-is.

## Platform mapping
| Android | iOS |
|---|---|
| `setAlarmClock` + receivers + reschedule on boot | `AlarmManager.schedule` (system persists alarms across reboot) |
| Foreground service + `USAGE_ALARM` | AlarmKit system alert (sound via `AlertConfiguration`) |
| Lock-screen activity | Alert + Live Activity; challenge runs in the app after unlock |
| CameraX + ML Kit (bundled) | AVFoundation + Vision (`VNRecognizeTextRequest`, barcode detection), on device |
| Step detector / accelerometer | Core Motion (`CMPedometer`, `CMMotionManager`) |
| Room | SwiftData / SQLite |
| Glance widget, QS tile | WidgetKit widget, Control Center control |

## Differences to accept
- The camera challenge needs the phone unlocked (no camera over the lock screen
  from AlarmKit UI), so Face ID/passcode comes before the challenge.
- No "sunrise screen" takeover. The pre-alarm becomes a quiet AlarmKit alarm or a
  Live Activity countdown.
- Volume ramp and "quieter while engaged" (R-205) depend on what
  `AlertConfiguration` allows. If they can't be controlled, keep the system
  behaviour and play the in-app challenge sound with `AVAudioSession` while the app
  is in the foreground.

## Milestones (if pursued)
1. KMP-ify `:domain` and run its tests on JVM and iOS simulator.
2. Minimal app: create/edit alarms, AlarmKit scheduling, Math challenge, follow-up
   re-arm loop, emergency escape.
3. Camera challenges with Vision, then motion challenges, then extras.
4. TestFlight, App Store privacy labels ("Data Not Collected").
