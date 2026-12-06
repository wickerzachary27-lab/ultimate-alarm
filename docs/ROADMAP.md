# Roadmap

Checklist of open items. `[x]` = done and merged, `[~]` = in progress, `[ ]` = open.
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
- [~] Emulator tests: fires, reboot, Doze, timezone on API 26/31/34/37 (R-601) — workflow added, verifying in CI
- [ ] Phase 1 review pass

## Phase 2 — Color Hunt (R-300…R-310)
## Phase 3 — OCR + QR/Barcode (R-320…R-325, R-363)
## Phase 4 — Activity + Shake (R-340…R-344, R-362)
## Phase 5 — Wake-up system + Type-a-phrase + Memory (R-400…R-404, R-361, R-364)
## Phase 6 — Extras (R-500…R-504)
## Phase 7 — Release hardening
## Phase 8 — (Optional) iOS via AlarmKit

## Needs a human
- [ ] Real-device demos of every challenge + wake-up check, screenshots in PR
- [ ] Release keystore created and its secrets added to the repo (see docs/RELEASING.md)
