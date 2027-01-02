# Architecture Decision Records

Short ADRs. Newest at the bottom. Status is Accepted unless noted.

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

## ADR-016 — Reticle geometry
The analysis stream is 320×240 in sensor orientation. In portrait the square
preview (`FILL_CENTER`) shows the 240 px side across its width, so the 24 px
sampled patch is drawn as exactly 10 % of the preview width, centred. What the
user aims at is what gets graded (R-301).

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

## ADR-019 — Backup format
JSON backups (`format: "ultimate-alarm-backup"`, `version: 1`) hold alarms without
database ids or transient state (snooze, skip) plus settings as string pairs.
Unknown keys are ignored (forward-compatible); newer versions are refused. An invalid
alarm is skipped and counted rather than failing the whole import, and alarms that
already exist (same time, days, label, challenges, difficulty) are not duplicated.
Registered OCR text and QR payloads are included because the user chose to export
them; the file only goes where the user saves it (no network, R-004).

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
  used. An error or a wait of more than a second switches it off for that ring, and after a crash the next ring starts without it.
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
