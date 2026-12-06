# Ultimate Alarm — Product & Engineering Specification

Status: living document. Owner: project maintainers. Last major revision: 2026-12-06.

Ultimate Alarm is an Android alarm clock that can only be dismissed by completing
real-world challenges. The headline challenges are **Color Hunt**, **OCR** and
**Activity**, backed by a library of classic challenges, smart snooze rules,
gentle-wake features and a wake-up check that makes sure the user actually stays up.

This document expands the project goal into testable requirements. Each
requirement has an ID (`R-xxx`) that tests, ADRs (`docs/DECISIONS.md`) and the
roadmap (`docs/ROADMAP.md`) refer to.

---

## 1. Scope and platform

| ID | Requirement |
|----|-------------|
| R-001 | Android first. Native Kotlin, Jetpack Compose UI, `minSdk 26`, `targetSdk`/`compileSdk` = latest stable API supported by the build toolchain (see ADR-002). |
| R-002 | Libraries: CameraX, ML Kit (on-device models only, bundled — no Play-services download path for text), Room, Hilt, kotlinx-serialization. |
| R-003 | Alarms are scheduled with `AlarmManager.setAlarmClock()` only. WorkManager, `setExact*` and inexact alarms are never used for the user-facing alarm. |
| R-004 | Fully offline, single user. No backend, no accounts, no third-party analytics or crash reporting SDKs. The app does not request the `INTERNET` permission. |
| R-005 | Camera frames are processed in memory only. They are never written to disk, logged, or transmitted. Only derived values (a color, recognised text, a barcode payload) may be stored, and only when the feature needs them. |
| R-006 | The repository is public. No secrets, keystores or signing passwords are ever committed. Release signing uses CI secrets. |
| R-007 | iOS (optional, phase 8) uses AlarmKit; a document lists which challenges iOS cannot support before the system alarm UI. |

## 2. Architecture overview

```
:domain  (pure Kotlin/JVM, no Android deps)
   schedule/   next-fire computation, snooze math, pre-alarm, wake-up check timing
   challenge/  Challenge contract, difficulty presets, chain/random composition,
               math, phrase, memory, shake counting, escape logic
   color/      sRGB↔CIELAB, CIEDE2000, score curve, palette, anti-cheat heuristics
   ocr/        text normalisation, Levenshtein, word-hunt rules, frame stabiliser
   activity/   step validation, accelerometer step detector, rep detectors
   audio/      volume policy (engaged vs idle), ramp curves
   stats/      streaks and aggregates
   backup/     backup document model + migration
:app     (Android) Room, Hilt, AlarmManager, receivers, foreground service,
         ringing activity, Compose screens, CameraX/ML Kit/sensor adapters
```

* Everything that decides *whether* or *when* something happens lives in `:domain`
  and is unit tested (≥ 90 % line coverage, enforced by Kover).
* Android adapters (camera, sensors, audio, alarm manager, clock) sit behind
  interfaces so tests can feed recorded frames, images and sensor traces.

## 3. Reliable alarm core (must ship before any challenge)

### 3.1 Next-fire computation (`:domain/schedule`)
| ID | Requirement |
|----|-------------|
| R-100 | An alarm has: local time (hour, minute), a set of repeat weekdays (empty = one-shot), enabled flag, optional `skipNextUntil` instant, optional snooze state, pre-alarm offset, and a reference time zone policy (wall-clock: always local zone of the device). |
| R-101 | One-shot alarm: fires at the next occurrence of `hh:mm` strictly after "now". After it fires and is dismissed it is disabled. |
| R-102 | Repeating alarm: fires at the next occurrence on an enabled weekday strictly after "now". |
| R-103 | Skip-next: the next occurrence is skipped exactly once; the one after it is returned. |
| R-104 | Snooze: while snoozed, the next fire is the snooze end instant, regardless of the schedule. |
| R-105 | DST gap (local time does not exist): fire at the first valid instant after the gap (e.g. 02:30 on a spring-forward day where 02:00→03:00 fires at 03:00). |
| R-106 | DST overlap (local time exists twice): fire once, at the **earlier** offset. |
| R-107 | Time-zone change: alarms are wall-clock; on `TIMEZONE_CHANGED` the next fire is recomputed in the new zone. |
| R-108 | Leap days and month boundaries are handled by `java.time` arithmetic; a property test asserts the result is always strictly after now, always within 8 days (repeating) or 1 day + DST shift (one-shot), always on an enabled weekday, and has local time equal to the alarm time unless in a DST gap. |
| R-109 | Pre-alarm (gentle wake) fires `preAlarmMinutes` before the main alarm, only if that instant is still in the future. |

### 3.2 Scheduling & rescheduling (`:app`)
| ID | Requirement |
|----|-------------|
| R-120 | Exactly one `setAlarmClock()` per pending event (main, pre-alarm, snooze, wake-up check); the show-intent opens the app's alarm list. |
| R-121 | Reschedule all alarms on `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`, and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`. |
| R-122 | Direct boot: a minimal, device-protected copy of the schedule (next fire instants, alarm sound, backup challenge) is mirrored to device-protected storage so the alarm fires before first unlock. Before unlock the alarm rings and offers the Math challenge (camera/ML may be unavailable). |
| R-123 | If exact-alarm permission is missing, the app shows a blocking banner and guidance; it never silently falls back to inexact alarms. |

### 3.3 Permissions
| ID | Requirement |
|----|-------------|
| R-130 | `SCHEDULE_EXACT_ALARM` (API 31–32) / `USE_EXACT_ALARM` (API 33+), `POST_NOTIFICATIONS` (33+), `USE_FULL_SCREEN_INTENT` (checked with `NotificationManager.canUseFullScreenIntent()` on 34+; guide to settings if denied), `CAMERA`, `ACTIVITY_RECOGNITION` (29+), `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`/`MEDIA_PLAYBACK` per ADR. |
| R-131 | Runtime permissions are requested during onboarding or alarm setup with an explanation screen — never at ring time. |
| R-132 | Battery-optimisation prompt (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` via settings intent) plus OEM guidance pages for Samsung, Xiaomi, OnePlus, Huawei. |

### 3.4 Ringing
| ID | Requirement |
|----|-------------|
| R-140 | `AlarmReceiver` → starts `RingingService` (foreground, Android 14+ type declared per ADR-004) → posts a full-screen-intent notification → `RingingActivity` (`showWhenLocked`, `turnScreenOn`, keeps screen on). |
| R-141 | Audio uses `AudioAttributes.USAGE_ALARM`, so it plays through DND and silent mode. Volume is driven by the alarm stream. |
| R-142 | A partial wake lock is held only while ringing (acquired in the receiver with a timeout, transferred to the service, released on stop). |
| R-143 | If the chosen ringtone fails to load or play, a bundled fallback sound (`res/raw/fallback_alarm`) plays; if even that fails, `ToneGenerator` on the alarm stream plus vibration. **An alarm is never silent.** |
| R-144 | Crash-safe path: every step (receiver, service start, notification, activity launch, player) is wrapped; on failure it falls back to the next most basic mechanism and writes a local-only log entry (`files/logs`, rotated, no PII, never uploaded). |
| R-145 | The camera works from the lock screen without unlocking (activity shown over keyguard; camera permission granted at setup). |

## 4. Challenge framework

| ID | Requirement |
|----|-------------|
| R-200 | `Challenge` contract: `type`, `config` (difficulty-tuned parameters), `start()`, observable `progress` (0..1 + human text), terminal `Success`/`Failure(reason)`, `requirements` (camera, step sensor, light, …) and an `accessibleAlternative()` config. |
| R-201 | Per alarm the challenge plan is one of: `Single(type)`, `Chain(list)` (all in order), `RandomOf(set)` (one picked at ring time, uniformly, deterministic given a seed for tests). |
| R-202 | Difficulty presets `EASY`, `NORMAL`, `HARD` per alarm, mapped to each challenge's parameters in one table (`DifficultyPresets`). |
| R-203 | While a challenge runs the alarm keeps sounding: reduced volume (30 % of target) while the user is actively engaged; back to full volume after 30 s without an interaction event. Activity challenge uses a 20 s idle window. |
| R-204 | Failing a challenge never silences or dismisses the alarm. The user may retry indefinitely. |
| R-205 | If a requirement is unmet at ring time (camera permission denied, no camera, no step sensor, too dark, ML model unavailable, direct-boot locked), the configured **backup challenge** runs instead (default Math). Never silent dismissal. |
| R-206 | Emergency escape: after `escapeAfterMinutes` (default 15) of ringing, or via long-press (3 s) on the escape button followed by a simple math problem, the alarm can be dismissed. Every escape is recorded in stats. |
| R-207 | Every challenge declares an accessible alternative (e.g. high-tolerance Color Hunt, OCR with spoken feedback, Math with large keypad). TalkBack labels on all controls, support for 200 % font scale, WCAG AA contrast. |

## 5. Headline challenges

### 5.1 Color Hunt
| ID | Requirement |
|----|-------------|
| R-300 | On ring: show a target color as a large swatch, its hex and a friendly name, e.g. `#3A7BD5 – Ocean blue`. |
| R-301 | The reticle samples a 24×24 px region at the preview centre (in analysis-image coordinates) and takes the per-channel **median**. |
| R-302 | Live readout: sampled swatch next to the target, live match %. |
| R-303 | Scoring: sRGB (gamma-decoded) → XYZ (D65) → CIELAB → **CIEDE2000 ΔE** (kL=kC=kH=1). Score curve `S(ΔE)`: monotone, `S(0)=100`, `S(5)=90`, `S(≥40)=0`. Curve (ADR-006): `100 − 2·ΔE` for ΔE ≤ 5; `90·((40 − ΔE)/35)^1.2` for 5 < ΔE < 40; `0` for ΔE ≥ 40. Continuous and strictly decreasing on [0, 40]. Reference points: ΔE 3.5 → 93 %, ΔE ≈ 6.6 → 85 %, ΔE ≈ 11.6 → 70 %. |
| R-304 | Verified against the 34 Sharma, Wu & Dalal (2005) CIEDE2000 reference pairs to 4 decimal places. |
| R-305 | Capture by tapping **Lock in** or holding the reticle steady (ΔE between successive samples < 2 for 1.5 s). |
| R-306 | Result card: both swatches, %, ΔE. Pass thresholds: Easy 70 %, Normal 85 %, Hard 93 %. Unlimited retries; best-so-far meter. |
| R-307 | Targets come from a curated palette of realistically findable colors, each tagged with a difficulty tier; no target repeats within 7 days (history-based) while the tier has an unused color (always at up to two Easy hunts a day); beyond that, the least recently used target is chosen, so a target repeats only after every other color of its tier (ADR-028). |
| R-308 | Camera: after an initial ~1 s metering pass lock AE and AWB (Camera2 interop `CONTROL_AE_LOCK`, `CONTROL_AWB_LOCK`); flashlight toggle; "too dark to grade" warning when sampled luminance Y < threshold, which blocks lock-in. |
| R-309 | Anti-cheat (configured through the alarm's difficulty: on for Hard, off for Easy, Normal and the accessible preset; ADR-028): reject samples that look emissive (very high luminance with saturated chroma), show temporal flicker (frame-to-frame luminance oscillation) or moiré (high-frequency periodic energy in the patch); require a scene change between ring and capture (mean-patch difference vs. the first frame above threshold). |
| R-310 | History of matched colors (target, sampled, %, time) and a daily streak counter. |

### 5.2 OCR challenge (ML Kit Text Recognition v2, bundled Latin model)
| ID | Requirement |
|----|-------------|
| R-320 | Mode A – registered text: at setup, scan text on an object; the normalised text is stored. To dismiss, scan again; pass when normalised Levenshtein similarity ≥ 0.85 (Hard 0.90, Easy 0.80). |
| R-321 | Mode B – word hunt: a random rule, e.g. starts-with letter, min length ≥ N, contains number N, ends-with, contains double letters. Any recognised word that satisfies it passes. |
| R-322 | Show recognised text with bounding boxes over the preview. |
| R-323 | Require a stable result across 3 consecutive analysed frames (same matching token / similarity above threshold). |
| R-324 | Ignore the phone's own UI: the ringing screen's own strings (target rule, buttons) are excluded from matches. |
| R-325 | Normalisation: Unicode NFKC, lowercase, collapse whitespace, strip punctuation. |

### 5.3 Activity challenge
| ID | Requirement |
|----|-------------|
| R-340 | N steps, configurable 30–500 (presets Easy 30, Normal 60, Hard 120). |
| R-341 | Sources in priority: `TYPE_STEP_DETECTOR`, then `TYPE_STEP_COUNTER` deltas, then a tested accelerometer step detector (`AccelStepDetector`). |
| R-342 | Optional rep modes: squats and jumping jacks, detected from accelerometer magnitude/axis patterns; tested on recorded traces in `domain/src/test/resources/traces`. |
| R-343 | Anti-cheat: reject cadence > 4 steps/s (over a 2 s window) and hand-shake patterns (high-frequency, low-amplitude vertical periodicity with dominant non-vertical axis). |
| R-344 | Live progress ring; volume ramps back to full after 20 s of no movement. |

## 6. Classic challenges
| ID | Requirement |
|----|-------------|
| R-360 | Math: Easy single-digit addition (3 problems), Normal two-digit +/− and single multiplication (3), Hard multi-step `a × b + c × d` (4). Default backup challenge. |
| R-361 | Type-a-phrase: type a random motivational sentence exactly (case-sensitive on Hard, case-insensitive otherwise; no paste). |
| R-362 | Shake: N shakes (Easy 20, Normal 40, Hard 70) with intensity threshold scaled by difficulty; debounced peak detector. |
| R-363 | QR/Barcode: register a code at setup (ML Kit Barcode via CameraX); scanning the same payload+format dismisses. |
| R-364 | Memory: repeat a tile sequence on a 3×3 grid; length Easy 4, Normal 6, Hard 8; a mistake restarts with a new sequence. |

## 7. Wake-up system
| ID | Requirement |
|----|-------------|
| R-400 | Snooze rules per alarm: max snooze count (0 = no snooze), snooze length list (e.g. 10 → 7 → 5 min; last value repeats), optional challenge required to snooze. |
| R-401 | Pre-alarm gentle wake: soft sound + light vibration X minutes before the main alarm, auto-stops after 60 s or at the main alarm. |
| R-402 | Sunrise screen: the last X minutes before the alarm the screen brightens gradually from deep red to warm white (requires the pre-alarm to show an activity). |
| R-403 | Wake-up check: N minutes after dismissal, post an "Are you up?" notification; if not confirmed within 60 s the alarm rings again with its challenge. |
| R-404 | Volume ramp-up (duration per alarm, 0–120 s) and vibration pattern per alarm. |

## 8. Extras
| ID | Requirement |
|----|-------------|
| R-500 | Bedtime reminder: notification at `nextAlarm − targetSleep − 15 min`. |
| R-501 | Home-screen widget (next alarm), Quick Settings tile (next alarm, tap opens app), one-off nap timer (5–90 min). |
| R-502 | Stats: wake-up history, average challenge time, Color Hunt history, streaks, snooze count, escape uses. |
| R-503 | Backup: Android Auto Backup rules (database + settings; excludes logs) and JSON export/import of alarms & settings via the Storage Access Framework. |
| R-504 | Onboarding requests each permission with an explanation; "Test my alarm" rings 10 s later. |

## 9. Engineering & pipeline
| ID | Requirement |
|----|-------------|
| R-600 | Gradle Kotlin DSL + version catalog; ktlint and detekt gates. |
| R-601 | GitHub Actions: lint + detekt + unit tests + Kover verify + assembleDebug on every PR and push; emulator job (reactivecircus/android-emulator-runner) on API 26/31/34/latest for alarm-fires, reboot, Doze (`adb shell dumpsys deviceidle force-idle`) and time-zone tests. |
| R-602 | Dependabot for Gradle and Actions. |
| R-603 | Release workflow on tag `v*`: R8, versionCode from tag/run number, signed AAB using keystore from CI secrets (base64), uploaded as artifact. |
| R-604 | Docs: README (dev running in < 10 min), CLAUDE.md, docs/DECISIONS.md (ADRs), docs/ROADMAP.md, LICENSE, PRIVACY.md, docs/PLAY_POLICY.md. |
| R-605 | Process: small PRs, CI green, no skipped tests, regression test before each bug fix, review pass at the end of each phase (correctness, reliability, privacy, accessibility). |

## 10. Definition of done
1. CI green on `main`.
2. `:domain` (scheduling, ΔE, OCR matching, step/rep validation, snooze rules) ≥ 90 % line coverage.
3. Emulator tests pass on API 26/31/34/latest: fires after reboot, in Doze, across a time-zone change.
4. Every challenge and the wake-up check demoed end-to-end on a real device, screenshots in the PR.
5. A signed release AAB builds from a tag.
6. README gets a new developer running in < 10 minutes.
