# Roadmap

Checklist of open items. `[x]` = done, `[ ]` = open. Every open item is either **needs owner** (listed
under "Needs a human" at the end), **deferred** (listed under "Deferred", with the reason) or part of
the redesign for 1.0.
Requirement IDs refer to `docs/SPEC.md`.

## Phase 0 — Foundations + CI
- [x] Spec (docs/SPEC.md)
- [x] Gradle KTS + version catalog, `:domain` and `:app` modules
- [x] ktlint, detekt, Kover (≥ 90 % on `:domain`)
- [x] GitHub Actions CI (lint, detekt, unit tests, coverage, assembleDebug)
- [x] Dependabot, release workflow (signed AAB from tag via secrets)
- [x] README, CLAUDE.md, DECISIONS, ROADMAP, LICENSE, PRIVACY, PLAY_POLICY

## Phase 1 — Reliable alarm core + Math + challenge framework
- [x] Next-fire computation incl. DST/timezone/leap day, property tests (R-100…R-109)
- [x] Room storage, repository, scheduler (`setAlarmClock`) (R-120)
- [x] Reschedule receivers incl. locked boot + direct-boot mirror (R-121, R-122)
- [x] Permissions + exact-alarm/full-screen guidance, OEM battery guidance (R-123, R-130…R-132)
- [x] Ringing: receiver → FGS → full-screen activity, USAGE_ALARM, wake lock, fallback sound, crash-safe (R-140…R-145)
- [x] Challenge framework: single/chain/random, difficulty presets, volume policy, backup fallback (R-200…R-205)
- [x] Math challenge with large keypad (R-360)
- [x] Emergency escape (time limit or long-press + sum), logged (R-206)
- [x] Snooze rules, wake-up check, pre-alarm + sunrise plumbing (domain + app; full polish in phase 5)
- [x] Emulator tests: fires, reboot, Doze, timezone, killed while ringing on API 26/31/34/37 (R-601), green in CI
- [x] Phase 1 review pass: fixed request-code stride, one-offs dropped from / left in the mirror, e2e zone across reboot; added ringing rescue watchdog (ADR-018, ADR-020)

## Phase 2 — Color Hunt (R-300…R-310)
- [x] sRGB → XYZ (D65) → CIELAB, CIEDE2000; all 34 Sharma pairs to 4 decimals (R-303, R-304)
- [x] Score curve from ADR-006, monotone/bounded property tests (R-303)
- [x] 24×24 median reticle sampling, steady-hold lock-in (R-301, R-305)
- [x] Curated tiered palette (pairwise ΔE ≥ 10), 7-day no-repeat (R-307)
- [x] Session: unlimited retries, best-so-far, too-dark blocks lock-in (R-306, R-308)
- [x] Hard anti-cheat: emissive vs surround, moiré, flicker, scene change (R-309, ADR-015)
- [x] History rows + daily streaks (R-310)
- [x] CameraX adapter: RGBA analysis 320×240, AE/AWB lock after 1 s metering, torch; no ImageCapture (R-005, R-308)
- [x] Compose UI with reticle at true sample size, live swatch/%, result card; TalkBack mode uses the 55 % accessible preset with spoken match + nearest color name (R-207)
- [x] Falls back in place to the backup challenge on camera error or 20 s too dark (R-205)
- [x] Streak shown in stats screen (Phase 6 stats work)
- [x] Fixed: the camera picture stays inside its box, here and on the OCR/QR screens. It hid what is above ("Find: …",
      instructions) and ran behind what is below (ADR-033, regression tests in `CameraPreviewBoundsTest`)
- [ ] Real-device demo + screenshots — **needs owner**
## Phase 3 — OCR + QR/Barcode (R-320…R-325, R-363)
- [x] NFKC normalisation, Levenshtein similarity, best-window match of registered text among other print (R-320, R-325)
- [x] Word-hunt rules per difficulty, tested to be findable in everyday packaging text (R-321)
- [x] 3-frame stability tracker; own-UI strings excluded from matches (R-323, R-324)
- [x] ML Kit Text v2 + barcode (bundled models) on a CameraX YUV stream; frames closed after analysis (R-002, R-005)
- [x] Recognised-text boxes over the preview with FILL_CENTER mapping (R-322)
- [x] Setup dialogs: register text (central words, ≤ 6) or a code; camera permission requested at setup
- [x] Spoken "Seeing: …" feedback when TalkBack is on (R-207); camera failure falls back to the backup (R-205)
- [ ] Real-device demo + screenshots — **needs owner**
## Phase 4 — Activity + Shake (R-340…R-344, R-362)
- [x] Step sources in priority: step detector → step counter deltas (batch-capped) → `AccelStepDetector` (R-341)
- [x] Anti-cheat: observed cadence > 4/s over 2 s rejects steps; gravity-split hand-shake classifier vetoes even hardware step events (R-343)
- [x] Squat and jumping-jack rep counters; shake counter counting back-and-forths with hysteresis (R-342, R-362)
- [x] Deterministic sensor traces in `domain/src/test/resources/traces` from `scripts/gen_traces.py`; detectors tested on them (ADR-017)
- [x] Per-alarm activity mode and custom step target (30–500); Room v2 auto-migration with instrumented `MigrationTest`
- [x] Progress ring UI; 20 s idle window while Activity is shown (R-344); missing sensors fall back to the backup (R-205)
- [ ] Add real recorded traces from devices — **needs owner** (same CSV format, docs/TRACES.md)
- [ ] Real-device demo + screenshots — **needs owner**
## Phase 5 — Wake-up system + Type-a-phrase + Memory (R-400…R-404, R-361, R-364)
- [x] Snooze limits / shrinking lengths / no-snooze / challenge-to-snooze, pre-alarm, sunrise, wake-up check, ramp + vibration (landed with the Phase 1 core)
- [x] Type-a-phrase: length scales with difficulty, case-sensitive on Hard, whitespace-tolerant, paste rejected, live prefix progress (R-361)
- [x] Memory: 3×3 grid, length 4/6/8, mistake restarts with a new sequence, free "Show again", tiles announced for TalkBack (R-364)
- [x] Fixed: two fingers lifted together on the last Memory tile skipped the next challenge of a chain (ADR-036, regression
      test `ChainStepOnceTest`)
- [x] Phrase and Memory are offered as backups alongside Math (no hardware needed)
- [ ] Real-device demo + screenshots — **needs owner**
## Phase 6 — Extras (R-500…R-504)
- [x] Bedtime reminder: `next alarm − target sleep − 15 min`, reminder (not alarm-clock) scheduling, settings screen (R-500)
- [x] Nap timer 5–90 min (presets), rings like an alarm, survives reboot via the mirror (R-501)
- [x] Home-screen widget (Glance) and Quick Settings tile showing the next alarm from the device-protected mirror (R-501)
- [x] Stats: streaks, wake-ups, average challenge time, failed tries, snoozes, escapes, wake-up checks, 14-day bars, Color Hunt history + streak (R-502)
- [x] JSON export/import via SAF: versioned format, per-alarm validation, duplicate skipping, settings included; Auto Backup covers settings (R-503)
- [x] Onboarding permissions + "Test my alarm" (landed in Phase 1, R-504)
- [x] Fixed: request codes now use a fixed stride; one-off events (nap/test) are no longer dropped from the mirror on reschedule (regression tests in `AlarmEventKindTest`)
- [ ] Real-device demo + screenshots — **needs owner**
## Phase 7 — Release hardening
- [x] R8 release build in PR CI; minified `r8Test` build runs the full emulator e2e suite on API 34 (ADR-020)
- [x] Crash safety: rescue alarm-clock event re-armed every 60 s while ringing; e2e kills the process mid-ring (ADR-020)
- [x] Fixed: a ring cut off by a restart went silent on Android 15+, and a ring whose service Android stopped stayed silent
      together with every later alarm (ADR-036; e2e reboots mid-ring, regression tests in `RingFallbackTest`)
- [x] Release workflow also runs app unit tests and the release no-network check before signing
- [x] Privacy policy (`PRIVACY.md`), Play policy notes (`docs/PLAY_POLICY.md`), CHANGELOG
- [ ] First signed tag build — **needs owner** (keystore secrets, docs/RELEASING.md)
## Phase 8 — (Optional) iOS via AlarmKit
- [x] Design notes: `docs/IOS.md` (re-arm loop instead of blocking Stop, KMP `:domain`, platform mapping)
- [ ] Implementation — **deferred** (optional per SPEC; design notes in docs/IOS.md; ADR-030)

## Review pass (phases 1–7)
- [x] Direct-boot crash: settings read lazily, bedtime skipped while locked
- [x] Sticky restart resumes the ringing alarm; dismiss clears every rescue
- [x] Atomic mirror updates; retained one-offs re-armed on reschedule
- [x] Chain steps of the same type get fresh state
- [x] Camera stall watchdog (Color Hunt, OCR, QR); torch and "use backup" for OCR/QR; recognizer failures count
- [x] Color Hunt: one lock-in per steady hold, no shared frame buffer, abandoned targets recorded
- [x] Backup import skips single bad alarms; `format` required
- [x] Streaks skip days without a ring; missed wake-up checks recorded
- [x] Registered OCR text needs ≥ 4 letters/digits

## Final review fixes
- [x] A one-shot dismissed before first unlock (or when its load timed out) is disabled at the next unlocked reschedule
- [x] A locked ring's event is consumed on dismiss; clock/zone changes no longer re-ring past mirrored events
- [x] An alarm that fires during another ring is queued and rings next with its own challenge
- [x] A snooze that cannot be stored or armed keeps the alarm ringing
- [x] A locked ring dismissed after a mid-ring unlock is applied at once; a user's save supersedes a pending dismissal
- [x] Service start failure: audible insistent fallback notification (bundled tone, never the possibly-silent system default) and a RESCUE re-ring 30 s later; the fallback screen starts the ring instead of closing (`RingRecoveryTest`, `RingFallbackTest`)
- [x] Total audio failure still vibrates and never throws; the tone is retried (`AlarmOutputChainTest`)
- [x] A pre-alarm never plays over, or cancels the vibration of, a ringing alarm (`PreAlarmPolicyTest`)
- [x] Sunrise screen opened through a full-screen intent, not a blocked background start (`RingFallbackTest`)
- [x] Rotating the ringing screen keeps the resolved challenges and chain progress (`ChallengeRunTest`)
- [x] Permanently denied runtime permission: the button becomes "Open settings" (permissions screen and scan dialog)
- [x] Opening the app while an alarm rings goes to the ringing screen (no notification permission, no full-screen intent)
- [x] Alarms re-armed after an Auto Backup / device-transfer restore (`RestoreBackupAgent`) and on every app start
- [x] R-200 `accessibleAlternative()` for every challenge; Shake/Activity become Math with a screen reader or switch access
- [x] Ringing screen Snooze/Emergency stop grow with the text and stack at large font scales (R-207)
- [x] Camera activity (hold progress, auto lock-in, OCR text, QR in view) no longer counts as engagement (R-203)
- [x] Squat/jumping-jack reps vetoed while shaking or bouncing; pocket walking no longer counts as squats (R-343)
- [x] Easy Color Hunt palette 14 colors: no repeat within 7 days at two hunts a day (R-307)
- [x] Color Hunt result card shows ΔE (R-306)

## Final review on main (ADR-027)
Independent multi-angle review of `main` after every phase merge: reliability and never silent, challenges
vs SPEC, lifecycle and permissions on API 26–37, privacy, backup/restore, accessibility. Each finding was
checked by a verifier that tried to refute it. Two findings were refuted: R-308's whole-frame darkness check
showed no failing case, and the PreAlarmService stop/start ordering cannot happen with serial manifest
broadcasts. The confirmed ones:
- [x] Snoozing a wake-up-check re-ring of a dismissed one-shot arms the snooze (#22)
- [x] Alarms missed at boot ring when the user is already unlocked; an unlock within the grace no longer replaces them (#23)
- [x] Color Hunt relaxed preset for switch access; the palette follows the preset tier (#24)

## Final review of #17–#38 (ADR-029)
Independent review of the code changed since ADR-027 (ring and scheduling, challenges and accessibility,
platform and build), each finding checked by a verifier that tried to refute it:
- [x] Missed rings: 6 h cap on every boot path; stale ring records dropped at boot and on delete (#39)
- [x] Snoozing never re-enables a switched-off alarm; failure reports cannot block the sound; Universal Switch (#40)
- [x] Color Hunt target and backup choice survive rotation; "Open settings" only after a remembered denial (#41)
- [x] Re-arm receiver not exported; debug receiver adb-only; e2e reboot check; release secrets and permissions (#42)
- [x] e2e hangs bounded: post-reboot wait and a 28 min cap per run (#36, #38)
- [x] Jumping-jack cadence veto and action SHA pinning: kept, reasons in ADR-029

## Owner kit
- [x] `docs/DEMO.md`: real-device script for every challenge, chains, snooze, wake-up check, escape, reboot, Doze, with a checklist
- [x] `scripts/screenshot.sh`: captures into `docs/screenshots/` with the checklist's names; `--check` keeps both in sync
- [x] Debug-only sensor trace recorder (`TraceRecorderActivity`) writing fixture-format CSV; `docs/TRACES.md`
- [x] `docs/RELEASING.md`: keystore, the four secrets, `v1.0.0` tag, verifying the signed AAB
- [x] README fresh-machine setup checklist with expected timings

## Release readiness
- [x] Play listing draft: descriptions, permission rationale, data safety answers, screenshot slots (`docs/STORE.md`)
- [x] versionName 1.0.0 by default; versionCode and name from the tag in CI (`app/build.gradle.kts`)
- [x] Release workflow proven end to end as a debug-signed dry run: R8 AAB built, signature verified, artifact
      `app-release-aab-debug-signed-dry-run` uploaded (pull-request runs on #33, #35 and #42; manual dispatch works the same way)
- [x] Merged release and debug manifests have no INTERNET / ACCESS_NETWORK_STATE (`verify*NoNetworkPermission` in CI); the R8
      end-to-end pass runs on API 34 in CI

## Redesign for 1.0 (ADR-035)
- [x] Look picked: "Get up" with 3D digits, in three colour sets (`docs/design/look/`)
- [x] Prompts for the five sessions (`docs/prompts/`)
- [x] Session 1: review the app (`docs/review/findings.md`)
- [x] Session 2: design every screen (`docs/design/spec.md`, ADR-037)
- [x] Session 3: plan the work and write a brief for each task: 59 tasks in 10 waves (`docs/plan/plan.md`, briefs in
      `docs/plan/tasks/`, each with its own status)
- [ ] Session 4: build, one pull request per task
- [ ] Session 5: second review, and the verdict for 1.0 (`docs/review/second-review.md`)

## Deferred
The findings of the review that wait until after 1.0 are the ones marked `later` in `docs/review/findings.md` (81).

Found by the final review's fix reviewers and judged not release-blocking; each is a known limitation for v1.0.0.
- [x] ~~Ring queue: if storing the queue fails, the queued ring can be offered again~~ reduced: an ended ring drops its own leftover entry; a remaining repeat is kept by design (ADR-028)
- [x] ~~An alarm deleted while queued behind another ring still rings once (with Math), then is gone~~ fixed: deletion drops its queued ring (ADR-028)
- [x] Dismiss-time reload may ring up to 10 s longer while the next queued alarm loads — kept: errs toward sound (ADR-028)
- [x] ~~The wake-up check (R-403) is not scheduled for a dismissal that was deferred until first unlock~~ fixed: delays mirrored in device-protected storage (ADR-028)
- [x] ~~Re-arm after an Auto Backup restore uses an inexact alarm, which the NEVER standby bucket may delay until the app is opened~~ fixed: alarm clock when exact alarms are allowed; inexact fallback documented (ADR-028)
- [x] Slow, deliberate pumping of the phone can still count as squats or jumping jacks (cadence veto covers only shaking/bouncing) — kept until real traces; thresholds in `MotionTuning` (ADR-028)
- [x] `HandShakeClassifier` flags about 20 % of windows of the synthetic jumping-jack trace — kept until real traces; pinned by a ratchet test (ADR-028)
- [x] R-307: with more than two Easy hunts a day, colours can repeat within 7 days (14-colour palette) — SPEC amended: best effort with least-recently-used fallback, tested (ADR-028)
- [x] R-309: Color Hunt anti-cheat strength is fixed per difficulty, not separately configurable — SPEC amended: configured through difficulty (ADR-028)
- [x] ~~Scan registration dialog says "Allow camera" also when the permission is permanently denied and opens Settings~~ fixed: says "Open settings" (ADR-028)
- [x] ~~detekt does not analyse `src/debug`~~ fixed: `:app:detektDebug` (after `kspDebugKotlin`, main and debug with type resolution) runs in CI (ADR-028)
- [x] Jumping jacks at a brisk pace can be vetoed by the impact cadence guard — kept until real traces; threshold in `MotionTuning` (ADR-029)
- [ ] iOS (Phase 8), see above — kept out of v1.0.0: optional per SPEC, a separate app, needs Xcode and an iOS device (ADR-030)

## Upgrades (optional, ADR-031)
- [x] Kotlin 2.5 with Hilt 2.61 through `kotlin-metadata-jvm` on the KSP classpath (#45)
- [x] Baseline Profile for app start and the ring path, checked in the release AAB (#46)
- [x] Localization-ready strings audit (`docs/STRINGS.md`) with a ratchet on inline texts (#47)
- [x] Compose screenshot tests for the Math, Type-a-phrase and Memory screens (Robolectric + Roborazzi, #48)
- [x] Fixed: the Memory screenshot test failed on a busy machine. The screenshot tests now hold the clock still, so the
      speed of the machine no longer matters (ADR-034, regression test `ChallengeScreenshotTest.memory`)

## Emulator playtest fixes
- [x] Ringing screen: texts without an explicit color (e.g. the math problem) were black on the dark background —
      `RingingTheme` now wraps the screen in a Surface; `RingingThemeTest` pins it (screenshot tests add their own
      Surface, so they could not catch it)

## Needs a human
- [ ] Real-device demos of every challenge + wake-up check, screenshots in PR (follow `docs/DEMO.md`)
- [ ] Release keystore created and its secrets added to the repo, then tag `v1.0.0` (see docs/RELEASING.md)
- [ ] Time the README fresh-machine checklist on a clean machine
- [ ] Record real walking/shaking/squat traces and retune thresholds (see docs/TRACES.md)
