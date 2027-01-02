# Architecture Decision Records

Short ADRs. Newest at the bottom. Status is Accepted unless noted. Where the status names a task, the decision
stands and the code follows with that task (`docs/plan/`).

## ADR-001 — Two Gradle modules: `:domain` (pure Kotlin) and `:app` (Android)
Everything that decides *whether* or *when* something happens (scheduling, snooze
math, ΔE scoring, OCR matching, step/rep validation, challenge logic) lives in a
JVM-only module with no Android dependencies, so it is fast to test and Kover can
enforce ≥ 90 % line coverage. Android adapters (AlarmManager, CameraX, ML Kit,
sensors, audio, Room) live in `:app` behind interfaces declared in `:domain`.
More modules can be split out later; two keep the build simple for now.

## ADR-002 — Toolchain: AGP 9.5, Gradle 9.9, Kotlin 2.4, compileSdk 37.2, targetSdk 37
Hilt 2.61 requires AGP ≥ 9 and current AndroidX (Compose BOM 2026.12) requires
compileSdk ≥ 37.1, so we use the current stable toolchain rather than pin old
libraries. AGP 9 has built-in Kotlin, so the `org.jetbrains.kotlin.android`
plugin is not applied. `targetSdk = 37` is the latest stable API level.
detekt is on `2.0.0-alpha` because detekt 1.23.x cannot analyse Kotlin 2.4 code;
we will move to 2.0.0 stable when released (Dependabot).

## ADR-003 — `setAlarmClock()` only, one pending intent per event kind
`AlarmManager.setAlarmClock()` is exempt from Doze and shows the alarm icon, which
is what a user-facing alarm needs. We never use WorkManager or inexact alarms for
alarms. Each alarm has distinct request codes for main / pre-alarm / snooze /
wake-up-check so they can be replaced and cancelled independently.

## ADR-004 — Foreground service type for ringing
Android 14+ requires a declared foreground service type. Alarm ringing plays
audio, so `RingingService` declares `mediaPlayback` (plus `camera` is *not*
needed because the camera runs in the visible activity, not the service).
Since Android 15 restricts starting `mediaPlayback` FGS from the background
except for exempt cases, the service is started from the `setAlarmClock()`
broadcast, which grants a temporary allowlist and the "alarm clock" exemption.
`USE_EXACT_ALARM` holders are additionally exempt from FGS background-start
restrictions. If the start is still refused, the receiver falls back to posting
the full-screen notification directly and playing from the activity (R-144).
Right after a restart `mediaPlayback` is refused even so: see ADR-036.

## ADR-005 — Wall-clock alarms; DST gap → first valid instant, overlap → earlier offset
Alarms follow the device's current time zone (users expect "7:00" to stay 7:00
after travel). In a spring-forward gap the alarm fires at the first instant after
the gap (`ZonedDateTime.of` semantics shift forward); in a fall-back overlap it
fires once at the earlier offset (`withEarlierOffsetAtOverlap`).

## ADR-006 — Color score curve
`S(ΔE) = 100 − 2ΔE` for ΔE ≤ 5, `90·((40 − ΔE)/35)^1.2` for 5 < ΔE < 40, `0`
beyond. Linear near zero keeps small errors intuitive (each ΔE unit = 2 %), the
power tail spends most of the range where real phone cameras land (ΔE 5–20).
Thresholds: Hard 93 % ≈ ΔE 3.5, Normal 85 % ≈ ΔE 6.6, Easy 70 % ≈ ΔE 11.6.

## ADR-007 — No Robolectric (amended by ADR-031: allowed for `:app` screenshot tests only)
Robolectric's native-runtime artifact can't be fetched in our sandboxed build
environment and the project keeps logic in `:domain` anyway. Android-specific
behaviour is covered by instrumented tests on emulators in CI.

Changed by ADR-044 (T07).

## ADR-008 — Local logs only
A tiny rotating file logger (`files/logs/ultimate-alarm.log`, 2 × 256 KiB) records
the ringing path for debugging. No PII, no frames, never uploaded. Excluded from
Auto Backup.

## ADR-009 — License: MIT
The repository is public; MIT is permissive and simple. The owner can change it.

## ADR-010 — Main branch bootstrap
The repository started empty. The spec commit was pushed as the initial `main`
so pull requests have a base branch; all further work lands via PRs.

## ADR-011 — ktlint_official code style, 140-char lines
ktlint's Android Studio style disallows trailing commas and fought detekt's
defaults. We use `ktlint_official` with 140-character lines in both ktlint and
detekt. `./gradlew ktlintFormat` fixes almost everything automatically.

## ADR-012 — Emulator end-to-end tests via a debug-only control receiver
Reboot, Doze and time-zone tests need orchestration outside the app process
(`adb reboot`, `dumpsys deviceidle`, `cmd alarm set-timezone`). A receiver that
exists only in the debug source set (`app/src/debug`) lets
`scripts/emulator-e2e.sh` create alarms and dump state over adb; the script
asserts on the local log in device-protected storage (`run-as`). Release builds
do not contain the receiver. In-process behaviour (fires, keeps ringing, Doze)
is also covered by instrumented tests in `app/src/androidTest`.
Boot broadcasts are delivered in order and can wait behind system receivers,
so the reboot step accepts either boot trigger within 4 minutes and sets its
alarm 6 minutes out. On any failure the script prints the crash buffer, the
app's processes, pending boot broadcasts and filtered logcat, so a failure
shows its cause instead of only the app log. (That output found a real bug: the
locked-boot reschedule crashed opening credential-encrypted preferences.)
The kill-while-ringing step looks the pid up and kills it inside one device
shell as root where the image allows it (on API 31 a `run-as` kill of the app
failed every time while it worked on API 37), then checks that every old pid
is gone.

Changed by ADR-046 (T09).

## ADR-013 — The receiver does no I/O before starting the ringing service
`AlarmReceiver` is not Hilt-injected and does not touch Room: it acquires the wake
lock and starts `RingingService`, which starts the default sound *before* loading
the alarm (with a 2 s timeout). Storage problems can therefore delay the custom
sound/challenge but never the noise itself (R-143, R-144).

## ADR-014 — Network permissions stripped from the merged manifest
ML Kit's bundled models still depend on `datatransport`, which merges `INTERNET`
and `ACCESS_NETWORK_STATE` into the app manifest. The app manifest removes both
with `tools:node="remove"` (R-004), and `:app:verify<Variant>NoNetworkPermission`
fails the build if any network permission reappears in a merged manifest. CI runs
it for debug and release.
## ADR-015 — Color Hunt anti-cheat heuristics
Hard mode must resist pointing the camera at another phone showing the target or
grading the bedside table. All checks run on the in-memory analysis frame:
- **Emissive:** patch luminance ≥ 2.5× the *surround* (outer 15 % border band)
  with saturation > 0.25. The surround, not the whole-frame mean, is used because
  a screen held to the lens fills most of the frame and would hide its own glow.
- **Moiré:** mean |Laplacian| / mean luma around the reticle > 0.18 (pixel grid).
- **Flicker:** over 12 frames, ≥ 2/3 of successive luminance differences change
  sign and their mean magnitude exceeds 6 % of the mean (PWM dimming).
- **Scene change:** the 8×8 L* thumbnail at lock-in differs from the one taken
  after AE/AWB lock by ≥ 8 L* on average.
A rejection only shows a message; the alarm keeps ringing and the user retries
(R-204). Thresholds are conservative and documented in `AntiCheat`; real-device
tuning is part of the device demo.

Changed by ADR-048 (T10) and ADR-058 (T26).

## ADR-016 — Reticle geometry
The analysis stream is 320×240 in sensor orientation. In portrait the square
preview (`FILL_CENTER`) shows the 240 px side across its width, so the 24 px
sampled patch is drawn as exactly 10 % of the preview width, centred. What the
user aims at is what gets graded (R-301).

Changed by ADR-064 (T39).

## ADR-017 — Synthetic sensor traces, real ones welcome
The motion detectors are tested on accelerometer traces (CSV `t_ms,x,y,z`, m/s²,
50 Hz). Without a device in CI, `scripts/gen_traces.py` generates them
deterministically from simple physical models (walking with the phone in a pocket
or hand, hand shaking at 2 and 5 Hz, fast bouncing, squats, jumping jacks,
stillness, strong shakes). They pin down the intended behaviour; thresholds may
need tuning against real recordings, which can be dropped into the same folder
and asserted in `TraceTest`.

Design choices the traces enforce:
- Steps are rejected while the *observed* cadence (all events) exceeds 4/s, so a
  cheater earns nothing rather than 4 steps/s.
- Linear acceleration is split along the tracked gravity vector; walking is
  vertical-dominant at 1.4–2.6 Hz, hand shaking is horizontal-dominant or > 3.5 Hz.
  The classifier also vetoes hardware step-detector events.
- One shake is a back-and-forth (peak, then an opposing peak), so the count does
  not depend on shaking speed.

## ADR-018 — Event request codes, reminders, and one-off events
- PendingIntent request codes are `alarmId × 16 + kind.ordinal`. The stride used to be
  `AlarmEventKind.entries.size`, so appending a kind re-keyed every existing pending
  intent and cancellation would miss them. 16 leaves room to grow; a test pins it.
- The bedtime reminder is a notification, not an alarm. It uses
  `setAndAllowWhileIdle` so it neither needs the exact-alarm permission nor shows up
  as the system's "next alarm". It is not mirrored: a reminder missed while the
  phone was off is not shown late. Everything that *rings* still uses
  `setAlarmClock` only (ADR-003).
- Nap and test alarms are one-offs outside any stored alarm (negative ids). They are
  kept in the direct-boot mirror across reschedules (`retainedOneOffs`) so they are
  re-armed after a reboot before unlock.
- The widget and Quick Settings tile read the mirror, not Room, so they work before
  first unlock; the coordinator refreshes them after every change.

Changed by ADR-070 (T48).

## ADR-019 — Backup format
JSON backups (`format: "ultimate-alarm-backup"`, `version: 1`) hold alarms without
database ids or transient state (snooze, skip) plus settings as string pairs.
Unknown keys are ignored (forward-compatible); newer versions are refused. An invalid
alarm is skipped and counted rather than failing the whole import, and alarms that
already exist (same time, days, label, challenges, difficulty) are not duplicated.
Registered OCR text and QR payloads are included because the user chose to export
them; the file only goes where the user saves it (no network, R-004).

Changed by ADR-042 (T06) and ADR-071 (T49).

## ADR-020 — Release confidence: R8 e2e and a ringing watchdog
- **R8.** Shrinking and obfuscation can break kotlinx.serialization, Hilt or
  manifest-referenced classes in ways debug builds never show. PR CI assembles the
  release build, and an `r8Test` build type (release config, debug-signed,
  debuggable for `run-as`, plus the debug control receiver) runs the same
  end-to-end script on the API 34 emulator.
- **Watchdog.** `START_STICKY` alone is not enough: restarts after a kill can be
  delayed or blocked from the background. While ringing, the service keeps a
  `RESCUE` alarm-clock event 90 s ahead and re-arms it every 60 s; a clean stop
  cancels it. If the process dies, the rescue fires and the alarm rings again with
  its challenge. The event is mirrored, so it also survives a reboot mid-ring. The e2e
  suite kills the process with SIGKILL while ringing and requires a second ring.

Changed by ADR-038 (T02) and ADR-046 (T09).

## ADR-021 — Review pass: restart, stalls and neutral days
- **Ringing record.** The service writes the ringing event to device-protected
  storage when a ring starts and clears it on a clean stop. A sticky restart (null
  intent) resumes that event, so the right alarm rings and is later disabled. A stop
  clears *every* mirrored rescue, not only the current ring's.
  The record keeps the ring's start time and stats event, so a resumed ring keeps
  full volume and writes to the same wake-up row instead of adding one.
- **Mirror writes** go through one process-wide lock (`DirectBootStore.mutate`),
  because the service, receivers and coordinator each hold an instance. One-off
  schedule/cancel pairs and the reschedule's re-arm of retained one-offs run under
  the same lock (`locked`), so a reschedule cannot revive a rescue or wake-up
  deadline cancelled at the same moment.
- **Camera stalls.** A camera that binds but delivers no frame for 5 s, stops
  delivering, or whose recognizer fails 10 times in a row counts as unavailable and
  switches to the backup (`CameraWatchdog`). OCR/QR offer the backup after 60 s.
  The watchdog runs only while the activity is started and starts afresh each
  time, so turning the screen off is not a stall (and not a way to skip to the
  easier backup).
- **Color Hunt** stops grading once passed (`LockResult.Finished`).
- **Streaks.** Days without a finished, non-test ring are neutral; only a bad day
  (escape, or no challenge dismissal) breaks a run. Weekends without alarms and a
  ring still in progress no longer reset the streak. The "Are you up?" re-ring
  attaches to the morning's wake-up row: an escape there makes the day bad, and an
  earlier escape is never overwritten by a later challenge.
- **Backups** are decoded in two stages so one bad alarm is skipped, not fatal; a file
  without `format: "ultimate-alarm-backup"` is refused. Settings are read entry by
  entry; numbers are taken as text and nested values skipped.

## ADR-022 — CI runs once per change
Every check used to run twice: on push to `claude/**` and on the pull request.
Push now triggers CI and emulator tests only for `main` and `v*` tags; branches
are tested through their pull request. A concurrency group per ref cancels a
superseded run, so a new push to a pull request replaces its running checks.
The emulator job downloads everything in its build step, including the
connected-test runtime (`:app:prefetchConnectedTestDependencies`), retrying
only on a Maven Central HTTP 429. The emulator step then runs Gradle
`--offline`: an API 37 run had failed when `connectedDebugAndroidTest`
resolved JUnit Platform from Maven Central mid-run and got 429 three times.

Changed by ADR-047 (T09).

## ADR-023 — Ring bookkeeping before unlock, overlapping rings, failed snoozes
- **Deferred dismissal.** A ring that ends without its alarm loaded (before first
  unlock, or the 2 s load timed out and a 10 s retry at dismiss also failed) stores a
  `PendingDismiss(alarmId, dismissedAt)` in device-protected storage
  (`RingFinishPlan.DEFER`). A failed save of a loaded alarm's dismissal is stored the
  same way. The next unlocked `rescheduleAll` applies `RingTransitions.onDismissed`
  first, so a dismissed one-shot is disabled instead of re-armed for tomorrow
  (R-101). A failure there is logged and retried by the next reschedule; it never
  blocks re-arming. The wake-up check is not armed for a deferred dismissal.
  A ring that started locked but ends after the user unlocked mid-ring is treated
  as unlocked (`ringEndsLocked`): the unlock's reschedule already re-armed the
  alarm, so the dismissal is applied and rescheduled at once. A user's own save of
  an alarm drops its pending dismissal (`supersededDismissals`), so an older
  dismissal never disables what the user just set.
- **Locked rings consume their event.** With no reschedule before unlock, a dismiss
  drops the past mirrored event that rang (`consumeFired`). `rescheduleFromMirror`
  rings past events as missed only after a boot; on a clock or zone change a past
  event has already rung, so it is not re-armed (`mirrorRearm`).
- **Overlapping rings are queued, not dropped.** A ring for another alarm that fires
  while one rings is queued in device-protected storage (`MergedRingPlan.QUEUE`);
  the ringing alarm's own events and rescues still merge. When the ring ends
  (dismiss or snooze) the head of the queue is armed as a RESCUE of that alarm 2 s
  later and its rescue is kept through the stop. When it rings, the queue entry
  is claimed and the ring takes its original kind, with its own challenge, stats row
  and dismissal.
- **A ring cut short by a kill** (no sticky restart yet) is still recorded as ringing.
  If its alarm's rescue starts the next ring, that ring carries it on: same kind,
  start time and history event, so a locked dismiss consumes the event that rang
  (`RingStart.carriedOn`). If another alarm starts first, the interrupted ring is
  queued to ring after it instead of being overwritten (`RingStart.displaced`).
- **Snooze never silences on a storage failure** (`SnoozeOutcome`). If the snoozed
  alarm cannot be saved, the snooze is refused and the alarm keeps ringing. If it was
  saved but the reschedule failed, the SNOOZE event is armed directly; if that also
  fails, it keeps ringing.

Changed by ADR-054 (T19), ADR-062 (T36) and ADR-072 (T36, T51).

## ADR-024 — Never silent when the ringing path breaks
- **Service start fails** (e.g. `ForegroundServiceStartNotAllowedException`). The
  receiver now posts the fallback on its own channel (`ringing_fallback`), which has
  the bundled alarm tone (never the system default, which the user may have set to
  "None") on the alarm stream and vibration, and marks it insistent,
  so the notification itself keeps sounding until a ring starts or ends. The receiver
  also arms a RESCUE event 30 s ahead (`RingRecovery.retryAfterServiceStartFailure`),
  so the alarm rings again even if nobody touches the phone, and queues the alarm
  as the kind that fired (ADR-023's ring queue). So the rescue rings as that kind (a
  locked dismiss consumes the right mirror event), and if another alarm's ring is on
  when the rescue arrives (it merges there), this alarm still rings after it. The service's own
  fallback (FGS start failed inside the service) stays silent, because the service
  already plays.
- **Ringing screen without a session.** Opened from that fallback (intent extra) while
  the fallback is still posted, and not re-created, it starts the ring itself: the
  screen is in the foreground, so the service may start. Until a session appears it
  plays an `AlarmPlayer` of its own. Any other screen without a session still closes
  (`RingRecovery.withoutSession`). This is what ADR-004's "playing from the activity"
  promised.
- **Output chain.** `AlarmOutputChain` (domain) orders the player's work: vibration
  first, then each sound source. A failing last stage (ToneGenerator) is retried
  every 5 s instead of throwing, so a total audio failure still vibrates and cannot
  crash the main thread.
- **Pre-alarm vs a ringing alarm.** A pre-alarm that fires while another alarm rings
  does not play (`PreAlarmPolicy`); a pre-alarm that stops while an alarm rings does
  not cancel the vibrator, which would end the ringing alarm's vibration.
- **Sunrise.** A service may not start an activity from the background (API 29+), so
  the sunrise screen is opened through a full-screen intent on a silent,
  high-importance `sunrise` channel; the direct start remains for the foreground case
  and its failure is logged. The notification is silent through its channel only:
  `NotificationCompat.setSilent(true)` groups it with `GROUP_ALERT_SUMMARY`, and
  SystemUI (API 33+) suppresses the full-screen intent of such a child.
- **Re-created ringing screen.** The resolved challenges, chain index, failures and
  challenge-to-snooze mode live in `RingingSession` (`ChallengeRun`), resolved once per
  ring. Rotation no longer restarts a chain or re-rolls a RandomOf. We did not add
  `configChanges`: the camera challenges rely on re-creation to update the analysis
  rotation. If a finished challenge-to-snooze chain does not end the ring (the snooze
  could not be stored or was refused), `RingingSession.restartChallenges` starts the
  same challenges over with the Snooze button back, and the screen picks it up.
- **Tests.** JVM tests cover the decisions (`AlarmOutputChainTest`,
  `RingRecoveryTest`, `PreAlarmPolicyTest`, `ChallengeRunTest`); the Android side is
  in the instrumented `RingFallbackTest`.

Changed by ADR-038 (T02), ADR-056 (T22) and ADR-066 (T43).

## ADR-025 — Platform and accessibility review fixes
- **Permanently denied permissions.** A runtime permission asked before that has
  no rationale to show is permanently denied: the system answers "denied" with no
  dialog. `PermissionFlow.action` then turns the button into "Open settings"
  (notification settings for notifications, app details otherwise). Which
  permissions were asked is kept in device-local prefs (`permissions_asked`, not
  backed up). The scan-registration dialog uses the same rule for the camera.
- **A ringing alarm is always reachable.** With notifications denied (API 33+) the
  full-screen intent never shows and the service's background `startActivity` is
  blocked. `MainActivity` now opens `RingingActivity` whenever it is resumed while
  `RingingSession` holds a ring (`RingRoute`), so the challenge and the emergency
  escape are one tap on the launcher icon away. Onboarding warns about this while
  notifications are off; it is not a hard gate, so setup can still finish.
- **Re-arm after restore.** Auto Backup restores the alarms DB at install time and
  no re-arming broadcast follows. `RestoreBackupAgent` (`fullBackupOnly`, so the
  backup itself is unchanged) asks `RescheduleReceiver` for `ACTION_REARM` 5 s
  after `onRestoreFinished`, through an inexact `AlarmManager` alarm: the restore
  process has no Hilt application to reschedule in. `UltimateAlarmApp` also runs
  the idempotent `rescheduleAll("app_start")` on every start once the user is
  unlocked (the coordinator is injected lazily so the DB is never opened during
  direct boot). A restored app that is never opened may stay in the stopped state,
  in which no broadcast reaches it; opening it once arms everything.
- **R-200 accessible alternative.** `ChallengeType.accessibleAlternative()` in
  `:domain` declares one per challenge: Math, Phrase and Memory are already
  accessible (`SameChallenge`), Color Hunt is `Relaxed` (high-tolerance preset), OCR
  and QR use `SpokenGuidance`, and Shake and Activity are `Substitute(MATH)`.
  `ChallengeHost` applies it when a screen reader (touch exploration) or a switch
  access service is on, and says so on screen. Other accessibility services
  (password managers, automation) do not count, so they cannot be used to swap a
  hard challenge for an easier one. The substitute is still a challenge: failing
  it never dismisses. The notice and the challenge sit in one `Column` inside
  `ChallengeHost`, because the ringing screen hosts the challenge in a `Box` and
  the notice would otherwise be drawn over the top of the challenge.
- **Large fonts on the ringing screen.** Snooze and Emergency stop have a minimum
  height of 56 dp instead of a fixed one, and from font scale 1.5 they stack at
  full width, so the label, the "or tap in" countdown and the hold progress fit
  at 200 %.

## ADR-026 — Challenge review fixes: engagement, rep anti-cheat, Easy palette, ΔE
- **Engagement is user input only (R-203).** `ChallengeInput` in `:domain` lists what
  happens on a challenge screen and whether it counts as engagement. Taps, "Lock in"
  and the torch do; steady-hold progress, auto lock-ins, recognized OCR text and a QR
  code in view do not. A phone lying still with the camera on a static scene used to
  keep the alarm at 30 % volume forever. Hands-free aiming without a tap now returns
  to full volume after 30 s, which is what R-203 asks for.
- **Rep anti-cheat (R-343).** `RepCounter` runs `HandShakeClassifier` and vetoes a
  candidate squat or jumping jack while it reports shaking or fast bouncing. A squat
  also needs ≥ 350 ms from dip to rise, and a quicker cycle is discarded. Walking in a
  pocket no longer earns squats. Walking with the phone flat in the hand can still
  earn a few (≤ 3 in 40 steps on the synthetic trace). Jumping jacks also go through
  a `CadenceGuard` on every impact (counted or not, 200 ms debounce): more than 2
  impacts a second vetoes them. Bouncing the phone at 2.5–3.5 Hz passes the shake
  classifier (vertical, below 3.5 Hz) and earned ~1.5 jacks/s; no one does jumping
  jacks that fast. Vertical pumping at ≤ 2 Hz still looks like jumping jacks to an
  accelerometer; that limit is accepted.
- **Easy palette has 14 colors (R-307).** With 7, two Easy hunts a day ran out of fresh
  targets by day 4. Seven findable household colors were added, each ΔE2000 ≥ 12 from
  every other entry. More than two Easy hunts a day can still repeat a target inside
  7 days (least-recently-used fallback). Targets stay recorded per screen, including
  abandoned ones, so a re-ring shows a different color.
- **Result card shows ΔE (R-306).** `ColorHuntText` formats the result message,
  e.g. "Match 62 % · ΔE 7.4 — need 70 %", with a locale-independent decimal point.

## ADR-027 — Final review fixes on main

An independent review of `main` after all phase merges checked reliability, challenges vs
SPEC, lifecycle on API 26–37, privacy, backup and accessibility. Each finding was checked
by a separate verifier that tried to refute it. Confirmed findings are fixed here, one
small PR each, each with a regression test.

- **A snooze always re-enables the alarm (R-104).** Dismissing a one-shot disables it,
  but its wake-up check can still ring it again. Snoozing that ring saved
  `snoozedUntil` on a disabled schedule. `NextFireCalculator.nextFire` returns nothing
  for a disabled schedule, so no snooze was armed. Both the save and the reschedule had
  succeeded, so the ring stopped and the alarm went silent. `RingTransitions.onSnoozed`
  now sets `enabled = true`, and the final dismissal disables the one-shot again.
- **Rings missed at boot ring whether or not the user is locked (R-120, R-122).** Before
  this fix, only the locked-boot path rang a missed event. On a boot where the user is
  already unlocked (no secure lock screen, or a late LOCKED_BOOT dispatch), and on every
  app start, `rescheduleAll` armed only future events and rewrote the mirror. An alarm
  missed while the phone was off, or a ring cut off by a reboot, was dropped. Unlocking
  within the 5 s grace also replaced the missed MAIN with the next occurrence, because both
  use the same PendingIntent. Now the first reschedule of each boot, locked or not, turns
  the missed events into a rescue and queued rings (`missedRings`). The boot is identified
  by `Settings.Global.BOOT_COUNT`, kept as `lastBoot` in the device-protected mirror. Rings
  already queued or rescued survive every later reschedule, each alarm rings once, oldest
  first, and a ring cut off by the reboot resumes first (`RingStart.carriedOn`). The first
  run of this version only records the boot: at that point nothing tells a past event
  apart from one that already rang. A ring missed more than 6 h ago is dropped. A
  force-stopped app gets no boot broadcast, so its first reschedule after a reboot can
  come days later, when the user opens it, and must not start a days-old alarm then.
- **Color Hunt's relaxed mode follows any assistive tech (R-200, R-207).** Color Hunt
  checked only touch exploration, so switch-access users got the full preset even though
  `assistiveTechOn` counts them. It now receives ChallengeHost's `assistive` flag and asks
  `AccessibleAlternatives.colorParams`. Spoken feedback stays screen-reader-only. The
  preset's `tier` was never read, so the accessible preset (tier 1) still drew Normal or
  Hard targets. `ColorParams.paletteDifficulty` now chooses the palette.

Changed by ADR-067 (T44).

## ADR-028 — Working the deferred list

Every item under "Deferred" in ROADMAP was either fixed (test first, one small PR each)
or kept as a known limitation with the reason written here.

- **detekt on src/debug: fixed.** The plain `detekt` task skips `src/debug` (the trace
  recorder and the debug control receiver). `:app:detektDebug` now runs in CI next to
  `detekt`, after `kspDebugKotlin` (its classpath includes KSP output). It analyses main
  and debug together with type resolution: limited to `src/debug`, main's types did not
  resolve and calls into main were misreported. Its rules found 16 issues in main that
  plain detekt cannot see. One was a small display bug: the escape countdown formatted
  seconds with the default locale but minutes without, mixing digit scripts in some
  locales (now `Locale.ROOT`). The rest were safe as written: `!!` inside `runCatching`
  or behind `enabled = c != null` (now `checkNotNull` and explicit null checks),
  `?: ""` (now `orEmpty()`) and a shadowed `it`. Like `LongMethod`, `LongParameterList`
  now ignores composables, which take one callback per action. `InjectDispatcher` is
  off: framework-created receivers, activities and services have nothing to inject a
  dispatcher into.
- **Wake-up check after a dismissal before first unlock (R-403): fixed.** A ring that
  ends before the first unlock cannot read its alarm from the credential-encrypted
  database, so `applyDismiss` never ran and no "Are you up?" was armed: exactly the
  sleepy, still-locked user the check exists for. Every reschedule now mirrors each
  alarm's wake-up check delay into device-protected storage (`wakeCheckMinutes`), and a
  dismissal whose alarm was not loaded arms `WAKE_CHECK` from it
  (`deferredWakeCheckAt`). The WAKE_CHECK and deadline paths already worked from the
  mirror alone. A test ring never arms it; a corrupt stored delay is clamped to
  1–60 minutes rather than thrown. An alarm whose delay was never mirrored (the first
  locked ring after updating to this version) still gets no check until its next
  reschedule.
- **Ring queue: a deleted alarm no longer rings from the queue: fixed.**
  `AlarmCoordinator.delete` now also removes the alarm's queued ring (its rescue was
  already cancelled with every other event kind), so an alarm deleted while it waits
  behind another ring does not ring once more with a fallback challenge.
- **Ring queue: a claim that is not stored: reduced, the remaining repeat is kept.**
  A queued ring is claimed when it starts ringing. If that write is lost (the process
  dies before SharedPreferences reaches disk), the entry used to come back when the ring
  ended and the alarm rang a second time. The ring's end now drops the finished alarm's
  own entry and never picks it as the next ring (`nextQueuedRing`). If even that is
  lost, the alarm rings again: a repeat is the safe failure, a silently dropped ring
  is not (R-144), so no path removes a queued ring that has not rung.
- **Dismiss-time reload may ring up to 10 s longer: kept.** This only happens when the
  alarm did not load within 2 s at ring start and the database is still slow at
  dismissal. Stopping the sound before the dismissal is applied would add a "silent
  but still ringing" state that a hung write could leave behind. The delay is bounded
  by `RELOAD_TIMEOUT_MS` and errs toward sound.
- **Re-arm after a restore: fixed, with a documented limit.** A restored app has never
  been opened, so it starts in the NEVER standby bucket, which may hold back an inexact
  alarm until the app is opened, possibly after the restored alarms were due.
  `RestoreRearm.request` now uses `setAlarmClock` 5 s ahead, which standby never defers,
  whenever exact alarms are allowed (always below API 31; `USE_EXACT_ALARM` on 33+).
  This is a re-arm trigger, not an alarm: it briefly shows as the next alarm clock and
  then reschedules every alarm with `setAlarmClock` as usual. Only when exact alarms are
  denied (API 31–32 with `SCHEDULE_EXACT_ALARM` revoked) does it fall back to the
  inexact alarm. In that case the alarms themselves cannot be armed either, and the first
  app start, which reschedules everything and shows the exact-alarm banner, is the
  recovery. A force-stopped or never-opened app also gets no `BOOT_COMPLETED`, so a
  reboot before the re-arm runs leaves the alarms unarmed until the app is opened.
- **Scan registration dialog label: fixed.** The camera button already opened the
  app's settings once the permission was permanently denied, but still said "Allow
  camera". It now uses `PermissionAction.labelFor` ("Allow camera" / "Open settings"),
  and the action is kept in state, recomputed after each permission result and on
  resume, so the label changes as soon as a denial becomes permanent.
- **R-307 no-repeat window: SPEC amended to best effort.** No finite palette avoids
  every repeat within 7 days at any hunt rate (the Easy tier has 14 colours, enough for
  two hunts a day). A wider Easy palette only moves the limit and adds colours that are
  harder to find at home, which Easy exists to avoid. `PaletteSelector` already falls
  back to the least recently used target. A property test now pins the guarantee: at
  any rate, a target comes back only after 7 days, or after every other colour of its
  tier has come up.
- **R-309 anti-cheat configuration: SPEC amended to "configured through difficulty".**
  Anti-cheat is on for Hard and off for Easy, Normal and the accessible preset, as
  `DifficultyPresets.color` defines. Difficulty is already the alarm's strictness
  setting: Hard also raises the pass threshold and uses the subtle-tint tier, and
  anti-cheat is what makes that threshold meaningful against a screen. A separate
  per-alarm switch would need a Room schema version and backup format change just
  before release, for a combination (anti-cheat with an easier pass) that SPEC does not
  ask for. It can be added later as a nullable override, the way `activitySteps`
  overrides the step preset.
- **Slow pumping counted as reps, and `HandShakeClassifier` false positives: kept until
  real traces exist, made ready to retune.** Both are threshold questions, and the
  traces are synthetic (ADR-017). A synthetic "slow pumping" trace would only teach the
  detectors to reject the generator's own waveform, and lowering the shake classifier's
  sensitivity on synthetic jumping jacks risks letting real hand shaking through (the
  worse failure). Every threshold now lives in `MotionTuning`, and the detectors take
  their defaults from it, so a retune is one file that `TraceTest` re-checks against
  every trace. The classifier's 20 % flag rate on jumping jacks is pinned by a ratchet
  test (below 0.25), so a retune cannot make it worse. docs/TRACES.md says which real
  traces to record first.

Changed by ADR-054 (T19).

## ADR-029 — Final review of #17–#38

One independent review, limited to code changed since the last one (#17–#38 and the
deferred-list work, `9f50d4c..74a7648`, plus the e2e backstops #36 and #38). Three
reviewers looked at three angles: ring and scheduling, challenges and accessibility,
platform and build. Each finding then went to a separate verifier that tried to refute
it. Confirmed findings are fixed test first, in one small PR per area; the rest are kept
with the reason below.

Ring and scheduling (#39, #40):
- **A missed alarm older than 6 h rang after a locked boot.** ADR-027 drops such rings,
  but only the unlocked path did. `mirrorRearm` now applies the same cap, which covers the
  locked boot, the reschedule fallback and the first run of a version.
- **A stale interrupted-ring record never expired.** A ring cut off by a long power-off
  was not rung, but its record stayed in the mirror. The next ring of another alarm
  then queued it, even if it had been deleted. A boot now drops a record older than the
  cap, and deleting an alarm drops its record. A force-stop without a reboot still gets
  the alarm queued by the next ring (anti-cheat, ADR-027).
- **Snoozing turned a switched-off repeating alarm back on.** ADR-027's
  `onSnoozed` set `enabled = true` so that the snooze of a dismissed one-shot's wake-up
  check would be armed. Snoozing the deadline ring of an alarm switched off in the
  meantime re-enabled it, and it rang the next morning. `onSnoozed` now leaves `enabled`
  alone, and `NextFireCalculator.nextFire` arms an active snooze whether or not the alarm
  is enabled; switching an alarm off still clears its snooze.
- **A failing failure report could keep the sound from starting.** This was latent, not
  reachable: `AlarmPlayer.failed` indexed the stage list with the vibration stage `-1`.
  `AlarmOutputChain` now treats reporting as best effort.

Challenges and accessibility (#40, #41):
- **Samsung Universal Switch was not recognised as switch access (R-200).** Detection
  now also matches `universalswitch`. It stays an allowlist, so other accessibility
  services cannot swap a hard challenge for an easier one.
- **Rotating re-rolled the Color Hunt target.** A user could rotate until an easy colour
  came up, and each roll used up a slot of the 7-day history (R-307). The target is now
  picked once per chain step and kept in the ring's `ChallengeRun`. A configuration
  change no longer records it as abandoned.
- **Rotating brought back a challenge that had switched to its backup.** The backup
  choice is now kept in `ChallengeRun` for every challenge with a backup.
- **"Open settings" appeared before the system remembered a denial.** Backing out of
  the permission dialog was recorded as a denial. `PermissionFlow.recordsDenial` now
  decides from the result and the rationale before and after it, and the flag moved to a
  new prefs file so pre-release flags do not carry over.
- **Jumping jacks at a brisk pace can be vetoed (kept until real traces).** The 2-per-second
  impact cadence guard (ADR-026) counts every impact above 1.8 g, and a real jack can have
  two landings plus push-offs. The only jack trace is synthetic, with one impact per
  jack, so any new threshold would be tuned to the generator rather than to people.
  Lowering the guard brings back phone bouncing at 2.5–3.5 Hz, which the guard exists to
  stop. The threshold lives in `MotionTuning`, `TraceTest` re-checks it against every
  trace, and docs/TRACES.md asks for real jumping-jack traces first. Until then a user who
  is vetoed is not stuck: slower jacks count, and the emergency escape is always there. A
  veto never dismisses or silences the alarm. This is a known limitation of v1.0.0
  (ROADMAP "Deferred").

Platform and build (#42):
- **The restore re-arm action was reachable from other apps.** `ACTION_REARM` was handled
  by the exported `RescheduleReceiver`, so any app could make Ultimate Alarm re-arm every
  alarm and write its log in a loop. The re-arm moved to `RearmReceiver`, which is not
  exported (ADR-028's restore path now targets it). `RescheduleReceiver` handles system
  broadcasts only.
- **The debug control receiver answered any app** in debug and r8Test builds. It now
  requires `DUMP`, which only the adb shell and the system hold, like the trace recorder.
- **The e2e reboot step could pass without a reboot or a fresh re-arm.** An empty old
  boot id let any boot id count as new, and a re-arm logged by an earlier boot satisfied
  the wait. The step now fails without a boot id and waits for a re-arm logged after
  this reboot.
- **Release secrets on pull-request runs: refuted as an escalation, hardened anyway.**
  Fork pull requests get no secrets and a read-only token, and a same-repository pull
  request already runs its own copy of the workflow, so the `pull_request` trigger gave
  nobody new access. The workflow now passes secrets only to non-pull-request runs,
  checks out without keeping the token, is read-only by default, and gives
  `contents: write` only to a tag-only job that attaches the AAB to the release.
- **Actions are pinned to major tags, not commit SHAs: kept.** A moved tag could change
  the runner before the keystore step of a tag build. Dependabot already updates every
  action, and the release runs only on the owner's tag, so the owner decides when to
  ship. SHA pins would add a weekly update stream for each action with no review
  improvement for a one-person repository. The owner can switch later; Dependabot keeps
  SHA pins current too.

Changed by ADR-059 (T28).

## ADR-030 — iOS stays out of v1.0.0

iOS (Phase 8, R-007) is the one item left under ROADMAP "Deferred". SPEC makes it
optional, and v1.0.0 is the Android app. It stays deferred because:
- It is a second app, not a port. AlarmKit (iOS 26+) always shows a system Stop button,
  so challenges are enforced by re-arming a follow-up alarm instead of blocking Stop
  (docs/IOS.md). That needs its own review of R-204 and R-206 on iOS, and its own
  real-device tests.
- Sharing `:domain` needs Kotlin Multiplatform. That would move the most tested module
  to a new build setup just before release. The module is already pure Kotlin with no
  Android imports, so the move stays open.
- It cannot be built or tested here: it needs Xcode, an Apple developer account and an
  iOS 26 device, which the CI and this repository do not have.

docs/IOS.md keeps the design (platform mapping, the re-arm loop, and the challenges iOS
cannot run before its system alarm UI, as R-007 asks), so the work can start from there.

## ADR-031 — Upgrades after v1.0.0 readiness

Step 5 of the plan: optional upgrades, each its own pull request, merged only once CI was green.
- **Kotlin 2.5 (#45).** Hilt 2.61, still the latest release, reads Kotlin metadata through a
  `kotlin-metadata-jvm` that cannot read 2.5 class files. The KSP classpath gets
  `kotlin-metadata-jvm` at the Kotlin version (`ksp(libs.kotlin.metadata.jvm)`), which Hilt
  picks up. Remove the line once a Hilt release supports Kotlin 2.5 on its own (Dependabot
  raises it). The signed-release dry run and the R8 end-to-end pass on API 34 cover the change.
- **Baseline Profile (#46).** A hand-written `app/src/main/baseline-prof.txt` covers app start
  and the ring path (scheduling, ring service, ringing and challenge UI, the domain code
  they call). A Macrobenchmark module needs an emulator per run to generate the profile, and the
  ring path cannot be driven from one without the debug receiver. `BaselineProfileTest`
  checks the rules, and the release workflow fails if the AAB has no `baseline.prof`.
- **Strings audit (#47).** `docs/STRINGS.md` lists the 95 inline UI texts and what
  translation needs (plurals, concatenation, 12/24 h, colour names). `HardcodedTextTest`
  ratchets the count: it may go down, never up. Moving texts to resources is post-1.0 work.
- **Screenshot tests (#48).** Robolectric + Roborazzi render the Math (light, dark, 200 %
  font), Type-a-phrase (100 % and 200 % font) and Memory screens on a JVM, and CI compares them
  with the references in `app/src/test/screenshots/`. This amends ADR-007, which ruled
  Robolectric out because its runtime could not be fetched in a sandboxed build. CI fetches
  and runs it, and that sandbox cannot run the Gradle build at all (no Google Maven), so
  the reason no longer holds for CI-run tests. The amendment is narrow: Robolectric is
  allowed only for `:app` screenshot tests. Logic stays in `:domain` with plain JVM tests,
  and Android behaviour is still tested on emulators. Camera, sensor and OCR screens need
  live input and stay covered by the instrumented tests and `docs/DEMO.md`. After an
  intended UI change, run `./gradlew :app:recordRoborazziDebug` and commit the new
  references; a CI failure uploads the diff images as the `screenshots` artifact.
- **Download failures (after #48).** The first main build after #48 failed: Maven Central
  answered 429 on Robolectric's native runtime jar, which the main branch's dependency cache did
  not hold yet. On a cold cache the checks job and four emulator jobs fetch everything at once,
  and some requests fail: a 429, or a plugin marker that Gradle reports only as "could not
  resolve plugin artifact" (#45's and #49's API jobs). Robolectric also downloads `android-all`
  at test time into `~/.m2`, outside Gradle's cache. Every Gradle step in CI and the release
  workflow now runs through `scripts/retry-on-download-failure.sh`. It reruns a command only
  when its log shows a failed download (up to four attempts with growing waits), never after
  a compile, lint or test failure. It replaces the emulator workflow's 429-only loop.
  `scripts/retry-on-download-failure-test.sh` runs first in CI, `~/.m2/repository/org/robolectric`
  is cached, and failed unit tests print their full exception chain, so a download error inside
  Robolectric reaches the log.
  Retrying was not enough for Robolectric's largest jars: Central answered every attempt for
  the 165 MB native runtime with 429, even a HEAD request from outside CI, while Google's mirror of
  Central (`maven-central.storage-download.googleapis.com`) served it with the same SHA-1. The
  `org.robolectric` group is therefore resolved only from that mirror (Gradle `exclusiveContent`),
  and Robolectric's test-time download of `android-all` uses it too
  (`robolectric.dependency.repo.url`, which checks the downloaded jar's checksum). The URL lives
  once in `gradle.properties`, and `RobolectricMirrorTest` checks the wiring. Every other group still
  comes from Maven Central and Google's Maven repository.

Changed by ADR-044 (T07) and ADR-053 (T18).

## ADR-033 — Camera pictures are clipped to their box

`PreviewView` (`FILL_CENTER`) scales the camera's 4:3 picture to the width of its square box,
so in portrait the picture is a third taller than the box. ADR-016 builds on that scale. Nothing
cut the rest off, because Compose's `AndroidView` does not clip the view it holds. The picture hid
what is drawn before it, above the box: the "Find: …" row while Color Hunt was ringing, and the
instructions while registering a text or a code. It ran behind what is drawn after it, below the
box: "Match N %", the status line and the top of the button.
- **Clip the box, keep the drawing mode.** Both boxes (`ColorHuntUi`, and `ScanPreview` for every
  OCR and QR screen) are clipped to their rounded corners. That cuts off the picture and the
  outlines of recognised text, also when CameraX draws on a `SurfaceView`, its default. So
  `ImplementationMode.COMPATIBLE` (a `TextureView`) is not needed. On an API 37 emulator frames
  still arrive at about 30 per second, and the aiming mark still outlines exactly the graded
  pixels (ADR-016).
- **Tested with a stand-in picture.** CI's emulators have no camera, so `CameraPreviewBoundsTest`
  puts a view of one colour, as large as the camera's picture, where CameraX puts its own. It
  looks at a screenshot of the whole device: a `SurfaceView` is not part of the app's window, so
  neither a screenshot of the Compose tree nor a JVM screenshot test (ADR-031) can see it.
  It closes system dialogs first. CI's Android 8.0 emulator has no navigation bar, and there System
  UI crashes when the ringing screen opens in an earlier test; its error dialog hid the picture.

## ADR-034 — Screenshot tests hold the clock still

The Memory screenshot test (ADR-031) failed now and then on a busy machine. The screen waits
700 ms before it lights its first tile. `captureRoboImage(path) { … }` shows the screen, starts
its effects and only then takes the picture, and meanwhile the 700 ms ran in real time. The
first test in a JVM used up 108–127 ms of them on a 14-core Mac, later ones 5–6 ms. A busy
machine can use up all 700, and then the picture shows the lit tile. With a one-second pause
before the picture the test failed every time.
- **A Compose test rule whose clock is held** (`mainClock.autoAdvance = false`). Delays and
  animations follow that clock and nobody moves it, so each picture is the screen's first
  frame, however long the machine takes. The app is unchanged. A picture of a later moment would
  move the clock itself (`mainClock.advanceTimeBy`).
- **For the whole class, not only Memory**, so that a delay or an animation added to another
  screen cannot bring the problem back. The reference pictures stay as they were: on one
  machine, the old and the new way give the same six files, byte for byte.
- **Regression test.** `memory` pauses for a second between showing the screen and taking its
  picture, longer than the 700 ms.

## ADR-035 — The look for 1.0: "Get up", in three colour sets

The app works but has no look of its own: eight theme colours, and Material's defaults for the
rest. Before 1.0 it is reviewed and redesigned in five sessions (`docs/prompts/`).
- **"Get up".** Three looks were drawn as playable mock-ups, each with and without 3D. The owner
  picked this one with 3D: the digits of the time sleep in a heap, tumble while the alarm rings,
  and stand up as the challenge is solved. So the look shows how far you are, instead of only
  decorating the screen.
- **Three colour sets instead of one.** The first colours, pink on red, were turned down: they
  should be masculine or unisex. Of the three replacements, Daybreak, Graphite and Cobalt, the
  owner took all. People choose one in the settings, and the app starts with Daybreak. A set is
  only a list of values for the same named colours, so each further one costs values and
  contrast checks, but no new screens.
- **The chosen set is kept in device-protected storage.** An alarm can ring before the phone is
  first unlocked (R-122), when `SettingsStore` cannot be read. If the choice cannot be read
  either, the alarm rings in Daybreak.
- **3D without a library.** One shader for OpenGL ES 3.0 draws the scene, so nothing is added
  to the app that needs a licence, updates or the network. Every screen has to work without it,
  because older phones, battery saver and reduced motion leave it out.
- **Nothing changes in the app yet.** `docs/design/look/` has the values, the scene and a
  mock-up. `Theme.kt` stays until the new screens replace the old ones.

## ADR-036 — A ring survives a restart and a stopped service, and a step counts once

Three bugs found while reviewing #50 and #60. They are older than both, and all three were reproduced on Android 17.
- **After a restart the ring asks for a second service type.** For a while after `BOOT_COMPLETED` (20 s in Android 15's
  code), Android 15+ refuses `mediaPlayback`. A ring that the restart had cut off came back in that time, so it played
  without a foreground service. Once the home-screen widget or the Quick Settings tile made Android rate the app again,
  Android 17 muted the alarm (after 27 to 47 s) and stopped the service (after 81 to 99 s). When `mediaPlayback` is
  refused, the service now asks for `systemExempted` (API 34+). Android has that type for apps that hold an exact-alarm
  permission and keep an alarm going, and accepts it after a restart too. `mediaPlayback` stays first: it says what the
  service does, and every other ring keeps it. `specialUse` would be accepted as well, but it is for uses that no other
  type covers, and Google Play reviews each of them.
- **A stopped service leaves no dead ring behind.** When Android stops the service but not the process, `onDestroy` ended
  the sound and left the ring open. Its rescue then counted as already ringing and every later alarm waited behind it,
  all without a sound. The ring now ends there, as it does when the process is killed, and a rescue 5 s later (the
  soonest Android delivers one) carries it on with its start time and history event (ADR-020). Its challenges start over.
- **A step moves the chain on once.** Two fingers lifted together on the last Memory tile reported that step twice, and the
  next challenge was skipped, or the alarm stopped without it. `ChainProgress.advance(step)` ignores a step that is not
  up. The check is in the chain, not in Memory, because every challenge reports through it. The ringing screen follows the
  chain in turn: when the phone is turned, the old screen can still report its step, and a new screen that kept to the
  finished step would have every later success ignored.
- **Tests.** The e2e reboot now happens in mid-ring, and the ring must come back as a foreground service.
  `RingFallbackTest` stops the service and waits for the sound of the same and of another alarm. `ChainStepOnceTest` lifts
  two fingers and reports a step late. The rules have unit tests (`RingPlansTest`, `RingRecoveryTest`,
  `ChallengeResolverTest`).

## ADR-037 — Every screen drawn, and the rules the drawings follow

`docs/design/spec.md` describes every screen and state of 1.0 in the look of ADR-035, with pictures, values, motion, sound and
contrast. The owner approved all of it on 31 December 2026. What applies to more than one screen:
- **A digit that stands is a step that is done.** The four digits follow the progress of every challenge and of a whole chain. In the
  list and after a snooze they lie asleep. Switches, permissions and the statistics chart use the same two shapes, standing and
  lying, so a state never depends on colour alone.
- **The digits rest.** While ringing they move for 2 s at the start and for about a second after each step, not all the time (Q-19).
  Endless movement would cost battery and heat for as long as nobody gets up.
- **Flat first, 3D after.** The time is text in the first picture and the flat digits come with it. 3D starts once the challenge can be
  used. An error or a wait of more than a second switches it off for that ring. After a crash while a 3D scene was open, on any
  screen, the phone stays flat until the next update of the app (ADR-051, T17).
  A-01 preferred digits rendered in advance; the live shader of ADR-035 stays, with every safeguard that A-01 asks for in that case.
- **Nothing adds a vibration while the alarm rings.** Android drops a short vibration while the alarm's own one runs, and the alarm's
  own must not stop. So the review's vibration for each squat or jumping jack (U-15) is left out.
- **Times follow the phone's 12- or 24-hour setting,** everywhere, also in the widget and in notifications.
- **A replacement challenge is offered** after 2 minutes without success wherever a camera or movement is needed, after 20 s of darkness
  in Color Hunt, and from the start with switch access. It is a challenge too, so it never becomes a way out.
- **The two ways out keep one place** on every ringing screen. When space runs out, digits, name and message give way first.
- **Screens after a ring close by themselves,** after 5 to 20 s, except the one after a test. With a screen reader on, they wait.
- **Launcher icon and start screen are the same for all three sets,** because Android shows them before the app can read the choice.
  The set itself is chosen under Settings, Colors.
- **Nothing changes in the app yet.** Each screen's part of the spec lists what it changes in `docs/SPEC.md`; those requirements change
  together with the code.

## ADR-038 — An alarm outlives crashes: our own handler, a rescue in a process of its own, a plain screen

Status: accepted, built by T02.

ADR-020 relies on a RESCUE event up to 90 s ahead. After a second crash within two minutes Android marks the app as bad and sends it
nothing in the background, so that event was lost.
- **Android doesn't hear of a crash while an alarm rings.** An uncaught error is written to the log, the rescue is set 5 s ahead, and
  the process ends itself. So no "keeps stopping" window covers the alarm, and nothing is held against the app. Outside a ring
  Android's own handler stays. The price: crashes while ringing don't appear in Google Play's reports. They are in the local log.
- **The rescue goes to a receiver in a process of its own, `:rescue`.** A crash in native code can't be caught. Android marks the
  process that crashed, not the app, so another one still gets the event and can start the service. It only holds a wake lock, sets
  its own clock again, starts the service and, if that fails, posts the fallback notification. It never opens the mirror, because two
  processes can't share those preferences safely. T02 measures it on API 26, 31, 34 and the latest before it builds on it; T58 adds
  the results here.
- **20 s ahead, moved every 10 s** (ADR-020: 90 and 60), and a failed start is tried again after 15 s (ADR-024: 30). Each move is one
  call to AlarmManager and no write to storage.
- **A ring that crashed goes on with the plain screen.** Whatever broke the normal one would break it again. The plain one uses nothing
  of it: no Compose, no camera, no 3D. It asks for a challenge, so a crash is no way out. A screen that was open when the process
  died counts as the cause, unless Android's record (Android 11 and later) says that the system or a person ended the app.
- **Turned down:** the sound in a process of its own (two processes would have to agree on every ring, and the one with the sound can
  die too); `START_STICKY` alone (after two crashes Android waited half an hour); a fixed number of tries (an alarm that gives up is
  silent).

## ADR-039 — Storing and arming are one piece that nobody can interrupt

Status: accepted, built by T03.

Storing an alarm and setting it at Android were two steps of a coroutine that ended with the page. Leaving at the wrong moment left an
alarm in the list, switched on, that never rang (E-04). If storing failed, the app crashed and the editor was already closed (E-41).
- **The coordinator closes the gap, for every caller.** `AlarmCoordinator.save` and `delete` can't be cancelled between their first and
  last step. A rule for callers alone was turned down: the next caller would forget it.
- **Changes start in a scope that lives as long as the app** (`@AppScope`, `keepGoing`). The page waits for the Result; if it is gone,
  only the answer is lost. WorkManager was turned down: it may run minutes later, and an alarm has to be set now.
- **The Result says whether it worked,** and the page acts on it: leave after success, otherwise stay and say so. If the alarm was
  stored but not set, the next try uses the same id, so it isn't there twice. Taking the stored row back was turned down, because that
  can fail as well.
- **The coordinator itself tries again to set the alarms:** at once, after 10 s and after 60 s, for every caller, also when the person
  has left. A message alone was turned down: whoever leaves after it would have an alarm in the list that isn't set.
- **Deleting removes the row first and then what is armed.** If something fails in between, a deleted alarm rings once more. The other
  way round, as before, an alarm could stay in the list without being set.
- **A missing permission for exact alarms is not a failed save.** The alarm is stored, and the list says that it won't ring (R-123).
- `ScheduleMirror` is an interface in front of `DirectBootStore`, so all this is tested in seconds with fakes. Its members have no
  default, so a new value can't be forgotten in the test double. What Android does with the alarms is still tested on emulators.

## ADR-040 — The theme keeps the phone still while an alarm rings

Status: accepted, built by T04.

ADR-037 says that nothing adds a vibration while the alarm rings. The same switches, buttons and fields stand on pages and on the
ringing screen, and ten tasks build with them at the same time.
- **The rule sits in the theme.** `LookTheme` is told which ground it is on. On the ringing grounds it hands out a haptic feedback that
  does nothing; everywhere else one that plays Android's own patterns, with the nearest older one where a phone doesn't know the new
  ones. A part vibrates without asking, and a new part can't forget to ask.
- **Motion comes from the same place.** One value says whether things may move. It follows "Remove animations", also while a screen is
  open.
- **Turned down:** a parameter on every part, because one forgotten call is enough; a check for "is an alarm ringing?", because a page
  under the ringing screen would fall silent too and pictures would need a service; no vibration at all, because outside a ring it
  helps (V-19).
- A `Dialog` has a window of its own and brings Android's feedback back. So `LookSheet` puts the theme around its content once more.

## ADR-041 — The digits are numbers, and only numbers

Status: accepted, built by T05.

The design page moves the digits in the browser's drawing code. The app draws them in two ways, flat with Compose and perhaps in 3D on
another thread, and both must show the same pose in the same moment.
- **Shapes, poses and springs stand once in `:domain`,** as plain numbers in the units of the design page. Whoever draws asks for the
  list of six bodies at a moment. So 3D can take over in the middle of a movement, and a test without a screen can say that no digit
  leaves its place.
- **Every movement has an end.** The page lets the digits sway for ever. Here each one fades out and lands exactly on its resting pose,
  and then says that it rests, so that nothing is drawn (ADR-037).
- **The same calls give the same numbers.** No clock, no random numbers, and springs in fixed steps of 1/240 s, so that pictures in
  tests are equal to the pixel and a phone with 120 pictures a second shows the same movement as one with 60.
- **Turned down:** Compose's own `Animatable` for each digit, because a second thread can't read it safely and it would exist twice with
  3D; ready-made films of each movement, because four digits, ten shapes and any share of progress give too many.

## ADR-042 — Stored names are fixed, and one unreadable alarm costs only itself

Status: accepted, built by T06.

Each alarm stores its challenge under the full name of a Kotlin class. Moving that class would have turned every stored challenge into
Math, and every alarm in an older backup file into an invalid one, without a word (E-33). One number out of range stopped all alarms
(E-69).
- **The names as 1.0.0 writes them are pinned with `@SerialName`,** class names included. They look odd. Shorter ones would need a
  migration of database and backup files and bring nothing anyone sees. ADR-019 fixed the field names of the file, but not these.
- **Samples written by 1.0.0 are test data** and are never changed. A later form gets a sample of its own.
- **Rows are read one by one, and none is left out.** Numbers out of range are brought back into it, because an alarm at a slightly wrong
  time is better than none. If a row still can't be read, its time, days, name and switch make an alarm with Math. Leaving it out would
  have been simpler, but someone would go to bed believing in an alarm that is gone. The log has it, and the list says below the alarm
  that part of it couldn't be read.
- **A ring stores only what it changes:** on or off, the skip, the snooze. So the unreadable part stays in the database for a later version
  that may read it, and the line in the list stays until someone has looked at the alarm and saved or switched it.
- **A chain keeps the challenges it knows.** Only if none is left, it is Math.

## ADR-043 — One draft for an alarm being edited

Status: accepted, built by T06.

The editor copied about twenty settings into the screen and back. A forgotten one would have been lost in silence (Q-05), turning the
phone lost them all, and the rules about skips and empty choices stood between drawing code (A-03).
- **`AlarmDraft` in `:domain` holds everything,** knows what is missing, and turns into an alarm. The screen shows a draft and returns a
  changed one.
- **It is serializable and kept in the saved state,** so it survives turning and a closed app. Storing half-finished alarms in the
  database was turned down: they could ring.
- **It remembers the time and days a skip was made for.** So the skip stays when only the name changes, goes when the day changes, and
  comes back when the change is undone.
- **One test holds it together:** an alarm in which no setting has its default has to come back unchanged. Who adds a setting extends
  that test.

## ADR-044 — Robolectric also for how the app behaves, not only for pictures

Status: accepted, built by T07.

ADR-007 ruled Robolectric out, ADR-031 let it in for pictures of screens only. So nothing held what a screen does: no test pressed a
button, and a ringing screen that ended the alarm after a wrong answer would have passed every check.
- **Allowed in `:app` for three things:** pictures of screens; the behaviour of a screen (press, type, hold, turn the phone); and the
  rules of storing and arming, with stand-ins for Android's services or a database in memory. They run with every pull request in
  seconds, on every developer's computer.
- **Not for what Android itself does.** Whether an alarm fires, sounds, comes over the lock screen, survives a restart or a killed
  process, and everything with camera and sensors is tested on emulators and on phones. Robolectric only imitates those parts, and an
  imitation that says "rings" proves nothing.
- **Decisions stay in `:domain`** with plain JVM tests. A test with Robolectric is no reason to move a rule into `:app`.
- **One rig, `ScreenRig`.** It sets size, text size, 12 or 24 hours and time zone, and holds the clock still (ADR-034). The same test
  class takes a screen's pictures and presses its buttons, so both always look at the same screen.
- **Turned down:** all screen tests on emulators (some minutes for each run on four Android versions, a second clock to hold still, and
  failures that come from the emulator); pictures alone, because a picture doesn't show what a button does.

## ADR-045 — A second alarm clock stands behind every ring

Status: accepted, built by T08.

Android drops an alarm that comes due while it backs the app up, and says nothing. The RESCUE event of ADR-020 exists only once the ring
has begun, so nothing stood behind the alarm itself.
- **Each MAIN and each SNOOZE gets a second clock 90 s later,** through `:rescue` (ADR-038), so that it also gets through when the app was
  blocked before the ring. 90 s is longer than a normal start, also on a slow phone, and short enough to be worth something in the
  morning.
- **It asks before it rings.** The mirror says which event it stands for and whether that one has been claimed. If the mirror can't be
  read, it rings as an ordinary alarm: once too often is better than never. An alarm that never rang is tried for up to 6 h, the same limit
  as for a missed ring (ADR-067).
- **A reschedule leaves it alone while it is open,** for at most 10 minutes. Starting the app's process is itself a reason to reschedule,
  and that would have moved the second clock to tomorrow in the very case it is there for. A later reschedule drops it and takes the ring up
  as missed in the same step (ADR-067).
- **Turned down:** switching the backup off (people would lose their alarms with a new phone, and other reasons to drop an alarm would
  remain); setting RESCUE in advance (each ring clears all rescues, so one alarm's end would have removed the other's second chance); a
  second clock for naps, tests and the wake-up check (they come while someone is awake, or have a rule of their own).

## ADR-046 — Test builds stand beside the real app, and the checks run the code that ships

Status: accepted, built by T09.

A test build had the id of the released app. It took its place on a phone, with its alarms, and the device tests work on the app's own
database. The build made to test R8 was debuggable, and for such a build the tools switch R8's work off, so the code that ships never
ran in a check.
- **Own id and name for debug and r8Test:** `com.ultimatealarm.app.debug`, "Ultimate Alarm (test)". The classes keep their package. The
  release keeps its id for good, since a new one would be another app for every phone.
- **r8Test is no longer debuggable.** It is the release code with two differences: the debug key and the debug control receiver. `run-as`
  no longer reaches its files, so the scripts read the log from logcat, where `LocalLog` writes the same lines. They kill the app as root
  where the image allows it, and make it crash where it doesn't. This corrects ADR-012 and ADR-020, which rely on `run-as`.
- **A release build signed with the debug key** (`-PsignForTesting=true`) for trying the real code on a phone. Without the property and
  without the key from the secrets, a release stays unsigned. A tag build never uses it.
- **Turned down:** a test id for the release build as well, to have both on one phone (then the code that was tried wouldn't be the one
  that ships); keeping r8Test debuggable and trusting the tools' warning (that is how it went unnoticed).

## ADR-047 — A release waits for the checks, takes its number from the tag, and may grow by 5 MB

Status: accepted, built by T09.

- **The release workflow calls the two others** (`ci.yml`, `emulator.yml`) for its tag, and attaches the AAB only when both are green.
  They no longer start by themselves on a tag, so each runs once (ADR-022). Turned down: asking GitHub whether the commit was green on
  `main`, because a run there may have been replaced or never have started.
- **Only runs of pull requests are cancelled by a newer one.** On `main` each merge is checked to the end, in a group of its own, because
  GitHub keeps only one waiting run per group. Before, two quick merges left the first one unchecked. This amends ADR-022.
- **`versionCode` from the tag:** major × 10000 + minor × 100 + patch. The old number, 1000 plus the run counter, would have started again
  at 1 with a renamed workflow, and Google Play refuses a smaller number. Minor and patch stay under 100; any other form of tag fails. A
  version that was uploaded once can't be sent again under the same tag: a mistake means a new patch version.
- **The APK may be at most 5 MB over the size in `app/apk-size.txt`,** measured before the redesign (67,638,195 bytes). Fonts, pictures
  and 3D come in many small steps, and no single one would be noticed. The number is raised only on purpose, in a pull request that says
  why.
- **Start time and smoothness aren't checked in CI.** An emulator there draws in software, so its numbers say nothing about a phone. They
  are measured by hand (`docs/TRIAL-3D.md`).

## ADR-048 — No challenge solves itself

Status: accepted, built by T10.

On an emulator with Android 17 an alarm stopped by itself 4 s after it began: a pale wall stood in front of the camera, and the colour to
find was light grey. A word hunt needed no touch either, so a phone in a dock could end its alarm at the sight of a bookshelf.
- **What succeeds by itself needs a sign of a person first.** The steady aim, a word, registered text and a code count only after a touch
  or after the phone was picked up since the ring began. One sign holds for the whole ring, because a chain that began with sums has
  already shown that somebody is there. A tap on "Lock in" is such a sign itself.
- **A touch is always enough.** Asking for movement alone was turned down: some phones have no accelerometer, and a phone on a stand is a
  good way to solve Color Hunt with one hand. Asking for a touch alone was turned down too: someone who holds the phone at a wall
  shouldn't have to learn why nothing happens. Picked up means turned by 30° for half a second. The alarm's vibration, a knock and a
  slide on the table stay below that. A phone that falls over can count; that is accepted, because it still has to see the right colour
  or word.
- **Two signs of a screen, not one (changes ADR-015).** Brightness alone refused 21 of 31 colours in a test with the right object on dark
  wood. Now two of brightness, pixel pattern and flicker are needed. So a picture on a second phone that shows neither pixels nor flicker
  can pass on Hard if it is taken somewhere else than where the alarm rang. That is the smaller harm: a refused real object keeps someone
  who is already up at a ringing alarm.
- **A try is counted only for a tap or for a new aim after the picture has moved.** Before, a picture that didn't change gave 375 tries in
  ten minutes in a test.

## ADR-049 — What counts as a problem, and which one the list shows

Status: accepted, built by T11.

The list warned about three permissions with one text. It said nothing when Do Not Disturb, a paused app, restricted battery use or the
volume would keep an alarm silent (E-05, E-06, E-12, E-17).
- **One list for everybody.** `Health.problems` decides, without an Android call, from one value that holds the phone's answers. List, nap
  page, settings, widget and tile all ask there, so they can't disagree.
- **The worst first, and only one card.** First what makes an alarm silent, then what only hides its screen, last the volume. Showing all
  of them was turned down: a wall of warnings gets dismissed unread, and after one is fixed the next one comes up by itself.
- **"Won't ring" only when it is certain.** That is so without exact alarms and while the app is paused. Do Not Disturb and battery use may
  have changed by the time the alarm is due, so they warn and take no time off the list.
- **No answer means no problem.** A phone that can't answer, or throws, shows nothing. A false warning every day would teach people to
  ignore the card. What we lose is a warning on phones we can't read.
- **Restricted battery use warns from Android 9 on, on newer versions as well.** From Android 13 on, such an app doesn't get the broadcast
  after a restart until it is opened again, so its alarms aren't set again.
- **Nothing is blocked.** An alarm can be saved and switched on with any of these problems; refusing would only leave people without an
  alarm.

## ADR-050 — Own parts on Android's behaviour, not Material's parts in new colours

Status: accepted, built by T13.

- **Drawn by us:** buttons, switch, segments, days, field, rows, sheet and short messages. The switch is a bar that stands or lies, a
  button shrinks by 3 % in place of a ripple, and a field carries its name inside the outline. Material's parts can't take these forms,
  and each update of Material may move a picture of every screen.
- **Not done by us:** what a finger, a keyboard, a screen reader and a switch do with them. The parts stand on `toggleable`, `selectable`,
  `BasicTextField` and `Dialog`, so Android says "on", "selected" and "expanded" in the phone's own language.
- **Material stays underneath.** `LookTheme` fills every one of its colour roles, so the marking of selected text and a part that is used
  after all never show Material's purple.
- **Turned down:** Material's parts in our colours (least work, but not the approved look); a library of parts (one more thing to keep
  current).
- The price: a visible outline for keyboards, the size to tap and the disabled state are ours to draw. `PartsBehaviourTest` holds them.

## ADR-051 — 3D digits: a marker on disk, and limits set before the trial

Status: accepted, built by T17.

ADR-035 chose a live shader for the digits, ADR-037 when it may run. It runs in the process that also makes the sound, and nobody knows
yet how fast or how warm it is on an ordinary phone.
- **Tried first, with limits set beforehand.** The digits are built in 3D early, switched off in every build, and measured on a borrowed
  phone of the last three or four years with a release build signed for testing. What counts as a yes stands in `docs/TRIAL-3D.md` and was
  set before anyone measured, so that the numbers decide and not the look. On a no all digits stay flat and the code goes. Every screen is
  built flat anyway.
- **Flat and 3D are compared in the same ring.** Both are measured with the same movements, because digits that rest cost next to nothing
  in either version. Battery and warmth are the difference between the two, not the whole.
- **The hard case first, a real ring second.** In the trial the digits move every 4 s, far more than in a real ring. If all limits hold
  there, the answer is yes. If only battery or warmth fails, flat and 3D are measured once more with a step every 20 s, and that result
  decides these two. The limits are meant for a real ring, where the digits rest. Frame time, key response, size and the crash limits get
  no second try.
- **A marker on disk before the first picture.** A crash in a graphics driver can't be caught, and nothing in the app runs after it. So an
  empty file is written before the first OpenGL call and removed after the last one. If it is still there when the app starts again, the
  phone stays flat.
- **Until the next update, not only for the next ring.** ADR-037 first said the latter. A driver that crashed once may crash again, and
  with the looser rule it would silence the alarm for some seconds at every second ring. A new version may bring a fix, so it gets a new
  try. A phone that is switched off or runs empty while 3D is open stays flat as well; that can't be told apart from a crash for certain,
  and flat harms nobody.
- **Behind one element.** Screens only say that their digits may be 3D. Whether they are is decided in one place, and no screen can depend
  on it.
- **Turned down:** Android's own record of why an app ended (`ApplicationExitInfo`), which exists only from Android 11 on and doesn't say
  that 3D was open; a process of its own for the 3D, which means another window above the ringing screen and a second thing that can fail
  while the alarm rings; a trial on the emulator alone, which draws with the computer's graphics chip and knows neither warmth nor battery.
- **Not tested.** A crash inside a real phone's graphics driver can't be provoked. On the emulator the process is killed from outside in
  the same moment.

## ADR-052 — One route for each page, and a page leaves once

Status: accepted, built by T18.

`MainActivity` held all pages, one view model for list and editor, and a bare `popBackStack()` for every way out. During the fade both
pages took taps, so a second tap on Save stored the alarm twice and emptied the app (U-01).
- **Each page has a route file** that owns its view model, its theme and its way out. Pages can change their look one by one, and no later
  page touches `MainActivity`, which keeps only the jump to a ringing alarm.
- **`leave(result)` is the only way out.** It asks whether the page is still the current one in the back stack. Asking for the lifecycle
  state "resumed" was turned down: it also swallows an early tap that is meant, while the page is still fading in.
- **A result goes to the list through the saved state of its back stack entry,** as plain values: saved, deleted or gone, with the alarm's
  id. It survives a killed process and is read once. A view model shared by list and editor was turned down, because then each page depends
  on what the other one needs.

## ADR-053 — Left to right until there is a translation

Status: accepted, built by T18.

`supportsRtl` was left on as preparation for a translation (`docs/STRINGS.md`, ADR-031). With English texts only, it mirrored sums, keys and
counters for people whose phone is set to Arabic, Hebrew or Persian, and swapped Snooze and the emergency stop (U-73). It is off now.
- **Turned down:** fixing the direction in each theme, because notifications, widget and tile would still turn round.
- Whoever adds such a translation switches it on again, together with the exceptions for sums, keys and counters that
  `docs/design/spec.md` lists.

## ADR-054 — Silence first, then saving

Status: accepted, built by T19.

ADR-028 let the alarm sound until its dismissal was stored, and counted on a limit of 10 s that covered only one of four steps. Someone who
had solved the challenge went on hearing the alarm, without an end if a save hung.
- **One small write, then silence, then everything else.** The write holds four things together: the dismissal still to be carried out,
  the end of the ringing record, the mark `ended`, and that the event that rang is no longer planned. It goes to device-protected storage and is waited for half a second at most. Saving
  the alarm, history and rescheduling come afterwards and have 5 s before the service leaves; they go on without it.
- **A killed process doesn't bring the alarm back.** A service that Android restarts finds `ended`, finishes the saving and stops. The last rescue
  stays set until everything is stored, for 5 s at most, or longer while an alarm that waits behind this one has no clock yet; if it fires, it finds nothing to ring and finishes the saving.
- **A dismissal is carried out in one place,** from the stored row as it is then. The ring no longer stores the copy it loaded at its start,
  which could overwrite a change made meanwhile.
- **A snooze goes the other way round:** first its ring is set, then it is quiet. After a dismissal a lost write costs an extra ring; after
  a snooze it would cost the alarm. A snooze that took longer than 5 s stores nothing any more; the alarm rings on.
- **The next ring doesn't depend on the database.** If it can't be read, the next ring is set from the alarm in memory (after a
  snooze from the row stored with it, or the snooze would be lost), and a full reschedule is asked for a minute later through AlarmManager, so that it survives the process.
- **The service stops only for its latest start** (`stopSelfResult`). Stopping without the number swallowed an alarm that came due in that
  instant.

## ADR-055 — A skipped day is a date

Status: accepted, built by T20.

- **A date, not a moment.** `skipUntil` held the instant of the skipped ring, and every ring up to that instant was skipped. After a flight
  to the west the same wall-clock time lies later than that instant, so the alarm rang on the day someone had skipped.
  `AlarmSchedule.skipDate` holds the local date. ADR-005 already says that an alarm means the local time of wherever the phone is; now a
  skip does too.
- **Equal, not "up to".** A day is skipped only if it is that date. If the phone crosses the date line, no second ring is lost. A date that
  is over does nothing, so nothing has to clear it and no ring end can clear it too early: an alarm solved before its time keeps today's
  date and doesn't ring again at its time.
- **Database version 3, written by hand.** A new column `skip_date` is filled from the old moment in the phone's zone, which an automatic
  migration can't do. The old column stays, empty: Room refuses a table with a column the entity doesn't name, and dropping it would mean
  copying the table that holds every alarm.
- **Bringing back a deleted alarm is an insert of its own.** We turned down letting `save` insert a row that isn't there. The ring saves the
  alarm when it ends, so an alarm deleted during its own ring would have come back by itself. `AlarmRepository.restore` is the only call
  that inserts an old id, and only the last deleted alarm, which is kept in memory.

## ADR-056 — The ring keeps the running challenge, the screen only shows it

Status: accepted, built by T22.

Android builds the ringing screen anew when the phone is turned or unfolded, when the window changes and when dark mode begins. What was
solved in the current challenge lived in the screen and was lost each time. ADR-024 and ADR-029 already keep the chain and the drawn colour
in the ring; now the challenge itself stays there too.
- **One interface in `:domain`.** A challenge has a state that can be followed, with its progress. The digits, the chain's bar, the offer of
  a replacement and the tests read the same value.
- **`ChallengeRun` holds the running challenge of each step,** and what is typed but not sent. Kept objects hold no camera, sensor or
  screen: a rebuilt screen hands them a new one.
- **Reported by the challenge, not by a redraw.** The end is read from the state directly, so it also comes through while the display is
  off, for example with the phone in a pocket. A step that is reported twice counts once (ADR-036).
- **Turned down:** locking the screen upright (large screens ignore it, and dark mode would still restart the challenge); handling the
  changes without a rebuild (`configChanges`), because every later change Android adds would bring the bug back; Android's saved state,
  which has room for texts, not for a sequence that is being played or a detector in the middle of a step. It would survive the end of the
  process, but then the ring starts its challenges over anyway (ADR-036).

## ADR-057 — The ways out belong to the ringing screen, not to the challenge

Status: accepted, built by T25.

Each of the eight challenges was drawn in the middle of one scrolling column, with snooze and the emergency stop after it. With large text
or an open keyboard they could be pushed off the screen, and they moved with every challenge.
- **RingingScreen draws clock, digits and both ways out itself,** around the challenge. A challenge hands over what it has: a message, a
  title, its keys or camera picture, and whether the ground is grey. It can't move, cover or remove a way out.
- **One exception:** while the phone's proximity sensor is covered during a movement challenge, no touch reaches anything (ADR-063).
- **The frame decides the layout** for upright, turned and low windows, so a challenge has no case of its own for them.
- **Turned down:** each challenge draws its own ways out from shared parts. That needs eight copies that must agree, and a challenge that
  fails while it is drawn takes the only other ways to stop the alarm with it. A scrolling page with the buttons at its end was turned down,
  because then they can be out of sight when someone needs them.
- **The price:** what a challenge wants to show outside its own place goes through one shared object, which is harder to follow than a call.

## ADR-058 — Color Hunt measures the light when someone is there

Status: accepted, built by T26.

The camera measured for one second when the alarm began to ring and then locked exposure and white balance for the whole hunt. At that
moment the phone mostly lies face down or in the dark, so the lock held a wrong brightness, and the picture after it was the starting scene
that Hard compares with (ADR-015). Every later picture differed from a black one.
- **Measure when it makes sense.** Measuring starts when someone has touched the screen or picked the phone up (ADR-048), and the picture
  isn't too dark. Until then the camera adjusts itself. A touch is always enough, so a phone without an accelerometer loses nothing.
- **Measure again** when dark turns to light, when the flashlight is switched and when the camera comes back after the screen was off or the
  phone was turned. Each new reason starts the second afresh. The lock is removed when the camera stops.
- **The starting scene is the first picture with light in it,** taken once more after the first measuring, because locking changes the
  brightness of the same scene. Turning the phone doesn't set a new one: it would be a way to start over at a better place.
- **Turned down:** no lock at all (with automatic exposure the same object gets lighter or darker with what is around it, and the match
  jumps by more than the step between Normal and Hard); measuring again every few seconds (the match would change while someone holds still,
  and the steady aim of 1.5 s (R-305) would break off).

## ADR-059 — A snoozed alarm changes only through its challenge

Status: accepted, built by T28.

- **The gap.** Snoozing and then switching the alarm off, or deleting it, ended it without the challenge. ADR-029 kept that on purpose
  ("switching an alarm off still clears its snooze"). That sentence no longer holds.
- **The way out is the ring itself.** The app asks, and "Solve the challenge" starts the alarm's real ring early, through the same service
  and screen. We turned down a challenge inside the list: it would be a second place that can end an alarm, without the watchdog, the
  fallback and the emergency stop of a ring. We also turned down simply refusing: nobody may be locked out of their own list.
- **First the sound, then the change.** The planned ring is taken back only after the early one has reported that it sounds. Each step can
  fail alone: if the start fails, the planned ring stays; if taking it back fails, the alarm rings once more. Neither is silent.
- **The wish belongs to the ring.** What was asked for (off, edit, delete) stands in the ring's own record on disk, and at its end in the
  pending dismissal, which carries it out together with the dismissal. Snoozing writes no dismissal, and every other ring has a record of its
  own, so a wish can't be left behind and carried out on the wrong morning.
- **One gate.** `AlarmCoordinator.save` and `delete` refuse the change with `SnoozedAlarmException`, so editor, list and a loaded file can't
  get round it. The ring writes past the gate, because it is what opens it. The gate is also shut while an alarm rings, waits behind another
  ring, or was cut off and is about to be brought back; a record that no planned event belongs to shuts nobody out.
- **An early ring starts at 30 %.** Whoever asked for it is awake and holds the phone. Without input it is at full volume after 30 s, like
  any ring.

## ADR-060 — "Are you up?": one answer, and a question that waits

Status: accepted, built by T29.

Each alarm had its own check with its own 60 seconds. With two alarms close together, answering one let the other ring again. A check that
fell due during another ring was asked beside it, unheard, and then rang. One that fell due while the phone was off was lost.
- **One answer counts for every open check.** Open is every check whose time is running, and every one due within the next minute. The
  question is whether the person is up, not which alarm woke them.
- **The question waits while anything rings,** and is put back by one minute each time. It is armed with `setAlarmClock` and mirrored like
  before, so there is never a moment in which nothing is armed. If a check's time runs out while another alarm rings, the question is asked
  anew. Ringing at once was turned down: the person is solving a challenge at that moment and could not have answered.
- **A check up to 30 minutes late is asked five seconds after a restart, an update or a changed clock.** Later than that the morning has gone
  on, and the question only startles. Nobody has confirmed anything in that case, so this is a check less than promised; it is accepted,
  because the alarm itself was solved. A check whose time had already begun to run is a ring, and keeps the six hours of ADR-027.
- **60 seconds, or 3 minutes with a screen reader or switch access.** The length is read from the phone when the question is asked, not
  stored with the alarm.
- **A new type of notification, "wake_check_2".** A type's sound can't be changed once it exists, and the old one was silent on a silent
  phone. What someone had set for the old type is lost once.
- **Turned down:** keeping the process alive to count the seconds in the notification. Android counts down in its header by itself; the
  sentence below is renewed only while the full screen is open.

## ADR-061 — The 15 minutes of the emergency stop run on a clock that can't be set

Status: accepted, built by T32.

After 15 minutes of ringing the emergency stop needs only a tap. This was the difference between the phone's clock and the start of the
ring. Setting the clock 15 minutes ahead opened it at once, and setting it back kept it shut.
- **What has passed is read from the phone's clock once,** when the screen first sees this ring. From then on only `elapsedRealtime` counts.
  The value is kept for the process, so turning the phone doesn't read it again.
- **Turned down:** storing the start as `elapsedRealtime` with the ring. It would also cover a changed clock before the screen opens, but it
  starts again at zero with every restart of the phone, and the ring is stored across restarts.
- **What stays open:** if the app's process ends and comes back during a ring, the phone's clock is read once more. This is accepted: at worst
  someone who sets the clock gets a way out early that they would get anyway by holding for 3 s and solving one sum.
- The plain ringing screen that opens after a crash (ADR-038) keeps the old calculation, because it has to work with as little as possible.

## ADR-062 — A locked phone computes the next ring itself

Status: accepted, built by T36.

- **A copy of the schedule, not only of the next event.** Before the first unlock the database is closed. The mirror held one event for each
  alarm, so after the first solved ring nothing was set any more. It now also holds a small copy of each alarm, and `NextFireCalculator` works
  on it exactly as on the real one.
- **One direction only.** Every reschedule writes the copies from the database, and nothing is read back, except when the database itself is lost
  (ADR-079). What happens while the phone is
  locked is kept as a pending dismissal (ADR-023), which the first reschedule after the unlock carries out. Two sources could otherwise
  differ for good. A test compares both for 1,000 random schedules.
- **No snooze is made from the copy.** Snoozing needs the unlock first; ADR-072 has the reasons and what the screen offers. A snooze from
  before the restart is in the copy and rings at its time. The copy also says how many snoozes are left, so that the button appears where
  there is one.
- **Names are readable before the unlock.** They were before, in the mirrored events; the screen now shows them. The copy holds no challenge,
  no registered text and no code. PRIVACY.md says so.

## ADR-063 — A covered phone ignores touches, but not for long

Status: accepted, built by T38.

Jumping jacks are done with the phone in a pocket, and there the cloth can press Snooze or hold the emergency stop.
- **While the proximity sensor is covered, no touch does anything,** the emergency stop included. Nobody taps a covered phone on purpose, and
  uncovered it works at once.
- **For at most 30 s after the last counted movement,** or after it was covered if nothing was counted since. A sensor can be dirty or broken,
  or a case can cover it. The screen must never stay locked while the alarm rings, so the limit runs on its own timer and not on the sensor's
  events.
- **Turned down:** a hold for every button (the emergency stop has one, and cloth can hold too); switching the display off (Android may then
  slow the sensors down); a vibration for each counted movement (ADR-037).

## ADR-064 — The square on the picture follows the picture's scale

Status: accepted, built by T39.

ADR-016 draws the square as 10 % of the preview's width. That is right only for a square box upright. The picture now takes the room that is
left, so it can be wide, low or tall. `FILL_CENTER` scales the analysis picture by the larger of the two ratios, width to width and height to
height, and the square is 24 picture pixels times that scale: 10 % of the width or 7.5 % of the height upright, whichever is more.
- What is graded stays 24 × 24 pixels in the middle, so results can be compared with earlier ones.
- `HuntPreviewBoundsTest` measures the square on a real preview, upright and turned.
- **Turned down:** a square box at every size. It would leave a third of a turned phone empty, or push the buttons off the screen (U-52, U-75).

## ADR-065 — The note about the setup stays on this phone

Status: accepted, built by T42.

Android's backup brought the note "setup was done" to a new phone together with the alarms. So the app opened on the list there, although the
permissions don't move along (U-13).
- **The note lies in device-protected storage,** with what else belongs to this phone alone, and is in no backup.
- **The old note is read once, and only on a phone where the app was updated.** After a fresh install it can only have come from a backup. We
  tell the two apart by the times of installation and last update. If the app is updated between the restore and the first start, the old note
  counts once more; then the list's own warning has to do.
- **With stored alarms, only the permissions page comes, without the welcome, and only if something is missing.** Its button always leads on,
  so nobody is kept out of their alarms (ADR-025 stays: setup is no hard gate).
- **Turned down:** leaving the note in the backup and comparing the permissions at every start, because then someone who chose to go without
  one would be asked every day.

## ADR-066 — The challenge may change once, as long as nothing is solved

Status: accepted, built by T43.

ADR-024 resolves the challenges once for each ring, so that turning the phone brings no easier one. If the database was slow, that one time
came before the alarm had been read, and the ring stayed with Math.
- **The ringing screen waits up to 2.5 s** and shows time, name and emergency stop meanwhile. Then Math comes, because a screen that only
  waits has no way out but the emergency stop.
- **If the alarm is read later, its own challenge replaces Math** while every challenge of the ring stands at zero. One solved sum is enough
  to keep what is there. The same holds after the first unlock (ADR-072).
- **Turned down:** waiting without an end (a broken database would leave nothing to solve); always replacing (it would throw away what someone
  has solved).

## ADR-067 — Missed is what never began, with or without a restart

Status: accepted, built by T44.

- **Without a restart too.** ADR-027 looks for missed rings once for each start of the phone. An update of the app, or a profile that was
  paused, drops alarms without one. Every reschedule now compares the mirror with the clock. A ring that is past and never began rings a few
  seconds later, with the same limit of 6 h.
- **What began is never missed.** An alarm that rings or has ended, waits in the queue, has a dismissal that still has to be stored, or still
  has an open second call (ADR-045) counts as begun. That its event has left the mirror isn't enough: the mirror may be older than the ring.
  Tests drive "rang, solved, app updated" and "rang, snoozed, app updated".
- **Too late to ring, but not silent about it.** An older one is reported with the likely reason, and a one-shot alarm is switched off, because
  it would otherwise ring a day later than anyone meant.
- **Stopping the app is an emergency stop.** A force stop is the one way to end a ring that the app can't prevent. It shows afterwards: a ring
  was left open, nothing rings, and the phone's next alarm clock isn't the rescue, which is never more than 20 s ahead. That a rescue seems to
  be set says nothing: on older versions its PendingIntent can outlive the clock. It counts as `STOPPED_OUTSIDE`, unless Android's record of
  ended processes (Android 11 and later) names the system. We turned down counting it always, because some phones stop apps by themselves, and nobody should lose a streak for
  that.

## ADR-068 — The alarm takes the audio focus and never obeys it

Status: accepted, built by T45.

- **It asks for temporary audio focus when it starts to sound** and gives it back at the end, so a podcast pauses and then goes on.
  `USAGE_ALARM` alone doesn't do that.
- **The listener only writes to the log.** An app that loses focus is expected to pause or get quieter. An alarm must not: any app could
  silence it that way. A refused request changes nothing either.
- **During a call it doesn't ask.** Android refuses the request then, and an internet call could be put on hold. It asks once the call is over.
- **The gentle wake asks for no focus.** It is meant to be slept through by others, and music that plays at that moment means that someone is
  awake.

## ADR-069 — A label or code is scanned twice before it is stored

Status: accepted, built by T47.

A label with several lines was kept as the six words nearest the middle, taken from different lines. The alarm compares only words that follow
each other, so such a label reached about 47 % where 80 to 90 % is needed, and nobody noticed before the first morning.
- **Whole printed lines.** Kept are the line nearest the middle and its neighbours in the same block, until there are 12 letters or digits, at
  most three lines, in the order in which the reader gives them. The matching reads them in the same order.
- **A second scan proves it,** with the limit of Hard (0.90), because the difficulty can be changed later without scanning again.
- **Nothing is stored before.** Whoever leaves halfway keeps the old label.
- **Same column, same backup field:** lines are joined by a line break, which the comparison already treats as a space. Labels from before stay
  valid, and an older version can read new ones.
- **Turned down:** changing the comparison so that it also finds words in another order (it would accept labels that only share common words,
  and old labels would match differently from one version to the next); keeping a photo of the label to compare with (camera pictures are never
  stored, R-005).

## ADR-070 — The bedtime reminder comes to the minute, and only mornings count

Status: accepted, built by T48.

Amends ADR-018, which set the reminder with `setAndAllowWhileIdle`, so that it needs no permission and isn't shown as the next alarm. Android
gives that call a window of one hour, so "15 minutes before it's time to sleep" could be 45 minutes after it.
- **`setExactAndAllowWhileIdle` where exact alarms are allowed,** the old call otherwise. It still shows no alarm clock. R-003 isn't touched: it
  is about what rings, and everything that rings still uses `setAlarmClock` only. The reminder has a function of its own in AlarmScheduler, so
  that nobody takes its call for an alarm.
- **Only the first alarm of a day between 3:00 and 12:00 counts.** Before, the very next alarm counted, whatever it was for. One for a medicine
  at 23:30 brought "Time to wind down" in the afternoon, and took the reminder away from the next morning.
- **The earliest reminder that is still ahead is set,** not the one of the next alarm, whose reminder may already be over.
- It still isn't mirrored and isn't made up for after a restart.
- **Turned down:** letting people choose for each alarm whether it counts. It is one more setting in an editor that is already long. Someone who
  works at night and sleeps by day gets no reminder; the settings say so.

## ADR-071 — Loading a file asks before it changes an alarm

Status: accepted, built by T49.

Amends ADR-019, which skipped every alarm with the same time, days, label, challenges and difficulty. So an alarm that was on in the file and
off on the phone stayed off and was called "already present", and of two alarms that differed only in their code one was lost (E-35).
- **Equal means everything but the id, a snooze and a skip.** Only then an alarm is "already here".
- **Same time, days and label, but other settings, means: ask.** One question for all of them, "Use the file's version?", and it names the alarms
  that would be switched off. Until the answer nothing of them changes; leaving the page means no.
- **Everything else is added.** Two alarms too many can be seen and deleted; one too few is noticed in the morning.
- **A snoozed alarm is left as it is,** because loading a file must not be a way out of the challenge (ADR-059).
- **The form of the file stays version 1.** It still holds registered texts and codes in readable form, and the page now says so.
- **Turned down:** always taking the file's version, because an old file could switch off tomorrow's alarm without a word; adding changed alarms
  as second ones, because then both ring.

## ADR-072 — Snooze before the first unlock needs the unlock

Status: accepted, built by T36 and T51.

After a restart the stored alarms can't be read until the phone is unlocked once. The owner decided on 1 January 2027 what the ringing screen
offers until then (R-170).
- **"Unlock to snooze" stands in place of Snooze.** After the unlock the snooze goes into the database like every other, with the alarm's own
  rules, and the alarm's own challenge comes back.
- **Math and the emergency stop work without unlocking.** Somebody else in the house, or a person whose PIN is blocked, must be able to end the
  noise. Unlocking alone ends nothing.
- **Turned down:** keeping the snooze in device-protected storage and carrying it over after the unlock (if that fails once, the reschedule
  removes the snoozed ring and the alarm stays silent); no way to snooze at all, as before.

## ADR-073 — "You're up" comes after the ring and keeps nothing running

Status: accepted, built by T52.

After an alarm the screen closed without a word, and nobody could tell a solved alarm from one that had crashed, or see when a snooze rings.
- **First silence, then the screen.** The service ends the sound and itself as before. Only then a separate state is shown by the activity that
  is open anyway. `RingingSession` already says that nothing rings.
- **It is never waited for.** Streak and next alarm come later, and a line that can't be read is left out. If the activity is gone, no such
  screen appears, and nothing is made up for later.
- **It is not stored.** After a restart or an ended process there is no "You're up" from earlier.
- **Turned down:** a state "over" inside the ringing session (everything that asks whether an alarm rings would have to know it, and one
  forgotten place would let the next alarm wait behind a screen); a notification instead, which nobody reads at that moment.

## ADR-074 — The ringing screen comes back through a second notification number

Status: accepted, built by T56.

Only Back was blocked. After Home the alarm went on sounding, but the challenge was gone from view, and the screen isn't among the recent apps
(E-56).
- **The app can't simply open its screen from the background.** Android lets it through only by the full-screen intent of a notification, and as
  far as known when this was written only for a notification that is new, not for one that is updated under the same number. This is measured
  first.
- **So the ring's service changes between two numbers,** 1001 and 1006, each time the screen has to come back. `startForeground` with the other
  number makes Android show a new notification and remove the old one, and the service never leaves the foreground. That matters: without the
  foreground, Android 17 mutes the alarm and every version may stop it (ADR-036).
- **20 seconds after leaving, at once when the display goes off,** and every 20 seconds until the screen is in front. Someone who looks at the
  time in another app isn't thrown out at once; someone who presses the power key half asleep is back at the challenge. While the phone's unlock
  page is open for a snooze (ADR-072), it waits.
- **While the screen is in front, the notification is on a type of its own without sound or banner,** because a type's importance can't be raised
  again by the app. If that type is switched off, nothing is lost.
- **Turned down:** leaving the foreground for a moment and posting again; a second notification beside the service's own, which shows the ring
  twice; the permission to draw over other apps, which is far more than an alarm needs.

## ADR-079 — A damaged alarm file is made good from the small copy

Status: accepted, built by T53 and T59.

If the database is damaged, for example after a sudden power loss, Android deletes the file and the app starts with an empty one. All alarms
were gone without a word (E-15). It is unlikely, but it takes everything at once. The owner first put it off until after 1.0 and moved it into
1.0 on 1 January 2027, because the copy that T36 writes for a locked phone already holds most of what is needed.
- **The alarms come back with time, days, name, sound, gentle wake, skip and snoozes, and ring with Math.** What matters is that they ring.
  The list says what happened and asks the person to choose the challenges again.
- **Inside the creation of the new file, in the same transaction.** Nobody ever sees the empty database, no new alarm can take an old id, and
  a killed process starts over. A mark on disk that a later step acts on would have needed an answer for each of these.
- **Only when the file is new, never because the list is empty.** An empty list is also what someone leaves who deleted every alarm.
- **Turned down:** a second copy with everything, challenges and all. The copy can be read before the phone is unlocked, and registered texts
  and codes don't belong there. Statistics and colour history aren't worth a copy either; they start over.

## ADR-080 — A usual bedtime for the evenings without an alarm

Status: accepted, built by T33, T48, T49 and T53.

With no alarm on, the approved pictures of the list show the current time in big digits, while the text beside them said that nothing stands
there. The owner decided on 1 January 2027: the current time, and how long it is until the next bedtime. The app knew a bedtime only as "sleep
before the next morning alarm" (ADR-070), and without an alarm there is none.
- **A time of its own in the settings,** off until someone sets it. It has nothing to do with the reminder: nothing rings, nothing is sent.
- **The current time stands there in words too.** Everywhere else the big digits are the time of an alarm, and a heap is hard to read.
- **For four hours after it the list says "past your bedtime".** "Bedtime in 23 h 12 min" at 23:18 would be right and of no use.
- **Turned down:** working it out from alarms that are off, because it would follow an alarm that someone switched off on purpose, and with no
  alarm at all there would still be nothing to show.
