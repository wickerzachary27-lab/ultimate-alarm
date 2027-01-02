# T02 Two crashes in a row no longer silence the alarm

Status: open · Wave: 1 · Depends on: none · Size: large

Goal: If the app breaks while the alarm rings, it sounds again within about ten seconds, every time, and the ring goes
on with a small plain screen: Math and the emergency stop. No "keeps stopping" window covers it.

Answers: E-14, E-73. Requirements: R-142, R-144, R-146; it touches R-206 (the plain screen has an emergency stop).
Partly: A-01 (the screen still runs in the alarm's process; what 3D needs on top is T17's and T57's).

Design: none. The plain screen is not in `docs/design/spec.md`, and has nothing of the new look on purpose. ADR-038 has
the reasons for everything here.

T01 is merged before this starts; its functions for the scripts are used here.

**Measure first.** Layer 2 below rests on a behaviour of Android that was read in its code and not tried: Android marks
the *process* that crashed as bad, not the app. Nothing of layer 2 is built before the table in step 1 is full.

Three layers, each one the net under the one before:

1. Our own handler: an error in the app's code while an alarm rings never reaches Android. Sound again after about 5 s.
2. The rescue clock goes to a receiver in a process of its own, `:rescue`. It works after a crash in native code too,
   which no handler can catch. Sound again after 20 s at most, plus the start of the app.
3. The plain screen, so that whatever broke the normal one doesn't break the ring again.

Decided here:

- (heard) After an error in the app's own code there are up to 10 s of silence, after a crash in native code or a killed
  process up to 25 s. The clock can't be set closer than 5 s ahead, that is Android's limit, and 20 s ahead with a move
  every 10 s leaves a slow phone 10 s of room.
- (heard) If the ringing service doesn't start, the next try comes after 15 s (today 30), and from the second try on the
  audible notification sounds in between.
- (seen) The plain screen: black, light grey letters, Android's own font, large number keys. It shows the time, one sum
  at a time, what was typed, and "Emergency stop". It has no Snooze and no name of the alarm. It looks the same in light
  and dark and in each colour set.
- (seen) On Android 8 to 10 the plain screen also comes after a low-memory kill, if the ringing screen was open. These
  versions don't say why a process ended, so the careful answer wins.
- (seen) A crash during a ring doesn't show Android's window and isn't reported to Google Play. It is in the app's own
  log.
- (seen) A rescue that finds nothing to ring shows a silent notification, "Alarm", for less than a second. Android
  demands one from every service that is started this way.
- Turning down a rescue needs proof that the ring is over. Whatever can't be read counts as "still ringing".
- A mark that is missing, damaged or of another ring means the normal screen. A wrong mark costs the look, never the
  sound.
- A ring counts as heard once it has sounded for 8 s. Until then the number of the try isn't set back, or a start that
  crashes after a moment would begin again for ever without the audible notification.
- The plain screen ends a ring only through `RingingService.dismiss`. A crash is no way around the challenge.
- History counts a ring that ended on the plain screen as solved or stopped, without the number of mistakes. Writing
  that needs the database, and this screen stays away from everything that could have been the cause.

Change:

1. **The measurement, before anything else.** A throwaway build that is never committed: today's app, with
   `RescueReceiver` in `android:process=":rescue"`, which only writes `RESCUE_FIRE` to logcat and calls
   `startForegroundService` for RingingService with the kind RESCUE. The RESCUE clock goes to it, 20 s ahead, moved
   every 10 s. No handler of our own, so that Android really blocks the app.
   - API 26 and 37 first, then 31 and 34, three times each, with the screen off:
     1. `ctl alarm --ei minutes 2`, let it ring.
     2. `adb shell "su 0 sh -c 'kill -SEGV <pid>'"` with the pid from `adb shell pidof com.ultimatealarm.app`.
     3. Once it sounds again, the same a second time, within 60 s of the first.
     4. Leave "keeps stopping" open. The round counts only if `adb shell dumpsys activity processes` now lists the app
        under "Bad processes".
   - Then the same with `adb shell am crash <pid>` twice (the pid, not the package, because `:rescue` belongs to it
     too), and with "Close app" tapped in the window.
   - **It holds** if each time, within 25 s of the second crash: `RESCUE_FIRE` is in logcat, `startForegroundService`
     returned a name, the app has a new pid, and `adb shell dumpsys audio` has a `state:started` line of that pid with
     `USAGE_ALARM`. Android 8 writes `usage=4` there, so search with `ALARM_PLAYER` (T01), which knows both.
   - Control, once for each version: the same with the clock sent to `AlarmReceiver` stays silent. If it doesn't, the
     round proves nothing for that version: say so.
   - The table goes into the pull request and, word for word, under "Found on the way" in this brief, because T08 looks
     there. One row for each version: on Android's bad list (yes/no), clock arrived, service started, seconds until the
     sound, and in the last column **held** or **failed**.
   - **If every version says "held":** build all of this.
   - **If one says "failed":** stop layer 2. Build the handler, the plain screen and the times of step 5, and let the
     RESCUE clock go to `AlarmReceiver` as today: no `:rescue`, no RescueReceiver, no `onlyIfSet`. Open the pull request
     as a draft, with the version, the log, `dumpsys activity processes` and `dumpsys audio`, and tell the owner which
     of the two it is:
     - *The clock never arrived in `:rescue`:* T08 can't be built as planned.
     - *It arrived, but the service didn't start:* propose that on this version RescueReceiver posts the audible
       notification at its first call. That sounds without the app's process, and a tap on it starts the ring.

     T08 doesn't start before the owner has answered; T09, T10, T11, T12 and T16 may, once this is merged. Never pass
     over a version in silence.

2. `domain/src/main/kotlin/com/ultimatealarm/domain/model/CrashPolicy.kt`, new, as under "Provides". The rule:

   | Marks | How the process died | Screen |
   |---|---|---|
   | none, another ring, or another start of the phone | any | NORMAL |
   | `crashed` | any | PLAIN |
   | not `crashed` | CRASHED | PLAIN |
   | not `crashed`, `screenOpen` | UNKNOWN | PLAIN |
   | everything else | | NORMAL |

3. `app/src/main/kotlin/com/ultimatealarm/app/ring/CrashGuard.kt`, new.
   - **The file** `ring-marks.json` in `filesDir` of the device-protected storage, written with `AtomicFile`:
     `{"alarmId":3,"kind":"MAIN","startedAtMillis":…,"boot":12,"crashedAtMillis":null,"screenOpen":true}`, `boot` from
     `BootId.current`. Neither backup file names it, so it is in no backup; leave it that way.
   - **`ringOpened`** decides the ring's screen and keeps it until `ringClosed`. It reads the file, and only if that
     names this ring also Android's record, on a thread of its own, and waits 300 ms at most; later than that is NORMAL.
     It runs before the sound, so it must never wait for a storage that hangs. If this process has had the same ring
     open already (Android stopped only the service), the screen stays as it was.
   - **How it died:** `ActivityManager.getHistoricalProcessExitReasons(packageName, 0, 5)`, Android 11 and later: the
     newest entry whose `processName` is the package name and which is younger than the ring's start.
     `internal fun deathOf(reason: Int, status: Int): CrashPolicy.Death`: CRASHED for `REASON_CRASH`,
     `REASON_CRASH_NATIVE`, `REASON_ANR`, `REASON_INITIALIZATION_FAILURE`, and `REASON_SIGNALED` with a status other
     than 9; UNKNOWN for `REASON_UNKNOWN`; CLOSED for everything else. No entry, or an older Android: UNKNOWN.
   - **`ringSounds`** notes when the sound began, and writes the marks (`screenOpen` false) on a thread of its own,
     unless the file names this ring already. `internal val heard: Boolean`: a ring is open and has sounded for 8 s
     (`SystemClock.elapsedRealtime`).
   - **`screenOpened`** writes `screenOpen: true` and returns only when it is on disk. If it is there already, it does
     nothing. **`screenClosed`** writes false.
   - **`ringClosed`** deletes the file and forgets the ring.
   - **`screen`** for the open ring returns what was decided. Without an open ring it reads the file and asks
     CrashPolicy; `alarmId` null means the ring the file names. So it also works in `:rescue` and in a fresh process.
   - **`install`** keeps the handler that was there and puts its own in front. Uncaught error without an open ring: the
     old one gets it, as today. With one:
     1. A second error while the first is being handled does nothing.
     2. A helper thread ends the process after 2 s, whatever happens.
     3. In this order, each in its own `runCatching`: the RESCUE clock 5 s ahead, `crashedAtMillis` in the file,
        `RING_CRASH id=…` with the error in the log. The clock first, because it is the one that matters.
     4. `Process.killProcess(Process.myPid())` in `finally`. Keep the `finally`: a fault in here must not keep a dead
        app alive.
   - `internal var kill: () -> Unit` and `internal fun forget()` are for tests: the second clears what is in memory,
     like a new process.
   - Nobody else sets a default handler, now or later.

4. `app/src/main/kotlin/com/ultimatealarm/app/ring/RescueReceiver.kt`, new: RescueReceiver, RingCalls, RescueProcess.
   - **Order in `onReceive`**, each step in its own `runCatching`:
     1. A wake lock of its own, 30 s (`UltimateAlarm:rescue`). Not `WakeLocks`: that one belongs to the other process.
     2. Its own clock again with `AndroidAlarmScheduler.again`, 20 s ahead, with the next number. So there is a clock
        ahead even if everything below fails.
     3. Log `RESCUE_FIRE id=… kind=… attempt=…`.
     4. `attempt` 2 or more: `Notifications.postFallbackFullScreen(context, title, alarmId, kind)`, the one that sounds.
     5. `RingingService.ring(context, alarmId, kind, onlyIfSet = true)`. False or an exception: the same notification,
        once.
   - Without the notification permission that notification can't sound. The next try every 20 s is what is left then.
     Without the permission for exact alarms no clock can be set at all, as today; T11 warns about both.
   - It opens no DirectBootStore, no database, nothing from Hilt. Two processes can't share those preferences: each
     keeps its own copy in memory and would write the other's events away.
   - `RescueProcess.isCurrent()`: the process name ends in `:rescue`. `Application.getProcessName()` from Android 9 on,
     below it the text of `/proc/self/cmdline` up to the first zero byte.
   - **RingCalls** runs in the app's process, called by RingingService. `kindFor` with `onlyIfSet` false gives the kind
     back unasked. Otherwise a RESCUE is still set if the mirror has this alarm as `ringing`, in `queuedRings()` or as a
     RESCUE entry, if `ring-marks.json` names it with `crashedAtMillis`, if `lastBoot` is null, or if reading throws.
     None of it: null.

5. Times. `domain/src/main/kotlin/com/ultimatealarm/domain/model/RingWatchdog.kt`: `HEARTBEAT` 10 s, `RESCUE_DELAY` 20
   s. `domain/src/main/kotlin/com/ultimatealarm/domain/model/RingRecovery.kt`: `SERVICE_RETRY_DELAY` 15 s, so that it
   stays below `RESCUE_DELAY`. `STOPPED_RETRY_DELAY` stays 5 s. Both KDocs say what is true now.

6. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmScheduler.kt`
   - `operationIntent` gets a last parameter `attempt: Int = 1`. For RESCUE it names `RescueReceiver`, action
     `com.ultimatealarm.app.action.RESCUE`, and the extra `attempt`; id and kind as for the others. All other kinds stay
     with `AlarmReceiver`.
   - `schedule` for RESCUE: while `CrashGuard.heard` is false, a PendingIntent that exists is used again
     (`FLAG_NO_CREATE`), so its `attempt` stays. Otherwise `FLAG_UPDATE_CURRENT` with attempt 1. Comment why: see
     "heard" above.
   - New in `AndroidAlarmScheduler`: `fun again(alarmId: Long, kind: AlarmEventKind, at: Instant, attempt: Int)`, for
     RescueReceiver: always `FLAG_UPDATE_CURRENT` with this number. `schedule` won't do there: in `:rescue` nothing is
     ever heard, so it would keep the old number.
   - A RESCUE that is only moved writes no log line. Every 10 s would push everything else out of the 256 KB.
   - `cancel(id, RESCUE)` also cancels the one the last version may have set for `AlarmReceiver` (the same request code
     with the old component and action).

7. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt`. Inject `AlarmScheduler`.
   `calls = RingCalls(mirror, scheduler)`.
   - `ring(…)` as under "Provides". It calls `context.startForegroundService` itself, because `ContextCompat` doesn't
     pass on the answer. The extra is `only_if_set`.
   - A start for a ring: first `calls.kindFor`. Null: **refused**, and then `calls.refused(id, kind)` always comes, log
     `RESCUE_NOTHING id=…`. RescueReceiver has just set its clock again. Left alone, it would come back every 20 s, and
     from the second time on the audible notification would sound over the ring that is running.
   - Refused while nothing rings: before that `startForeground` with `Notifications.starting(context)`, after it
     `stopForeground(REMOVE)` and `stopSelf(startId)`. With the `startId`: a real alarm may have come in meanwhile, and
     `stopSelf()` would take it away.
   - Refused while something rings: the foreground again with the running ring's notification, nothing else. The ring
     goes on.
   - Otherwise the ring that is carried on is found first (as today, from the mirror), then
     `CrashGuard.ringOpened(record)`, then `goForeground`, because the notification needs the screen. Then as today:
     sound, session, `ringing`, watchdog.
   - `WakeLocks.acquire(this)` right after `goForeground`, at every start. Today only AlarmReceiver takes it, so a
     service that Android restarts rings without one (E-73).
   - After `player.start` came back without an exception: `CrashGuard.ringSounds()`, and
     `Notifications.cancelFallback(this)` unless this start has just posted the one of `goForeground`.
   - `watchdog`: the first time through `coordinator.scheduleOneOff`, as today. Every later time only
     `scheduler.schedule(alarmId, RESCUE, …)`: one call to AlarmManager, no write to the mirror. The entry there says
     that a rescue is set; its time isn't used.
   - After the first `watchdog`, so once the next clock is set: `calls.started(id)`. Also when the alarm that rings
     already is started again and merges. It does nothing yet; T08 fills it and has no business in this file.
   - Another alarm while one rings: after `enqueueRing` worked, or if it is a RESCUE: `calls.waiting(id)`. That alarm
     waits in the queue and comes after this ring. Without this its receiver would call every 20 s.
   - `stopEverything`: `CrashGuard.ringClosed()` and `calls.ended(id)`, which cancels the clock directly. A reschedule
     may have dropped the entry, and then `cancelAllRescues` doesn't find it.
   - `ringAgain` (Android stopped the service) doesn't call `ringClosed`: the ring isn't over.
   - `tryLaunchActivity` opens `CrashGuard.screen(this)`.

8. The screen is chosen in one place only. `app/src/main/kotlin/com/ultimatealarm/app/ring/Notifications.kt`
   (`ringingActivityIntent`, and the fallback with `CrashGuard.screen(context, alarmId)`) and
   `app/src/main/kotlin/com/ultimatealarm/app/RingRoute.kt` (`openRinging`) ask `CrashGuard.screen`. After this task
   `RingingActivity::class` stands in no Intent any more. New in Notifications:
   `fun starting(context: Context): Notification`: channel `ringing`, title `ringing_title`, `setSilent(true)`, no
   full-screen intent, no content intent.

9. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingActivity.kt`
   - Right after `super.onCreate`: if `CrashGuard.screen(this, id from the intent or null)` is another class, start that
     one with the same extras, `finish()`, return. Android may bring the crashed screen back by itself.
   - `CrashGuard.screenOpened()` right before `setContent`. `CrashGuard.screenClosed()` in `onDestroy`, unless
     `isChangingConfigurations`.
   - What starts the ring from the fallback notification (`startRingFromHere`, `localPlayer`, `SERVICE_WAIT_MS`) moves
     into `internal class RingFromScreen(private val activity: Activity) { suspend fun start(); fun stop() }` in the
     same file, without any other change, so that both screens have it.

10. `app/src/main/kotlin/com/ultimatealarm/app/ring/PlainRingingActivity.kt`, new, and
    `app/src/main/res/values/strings_plain.xml`.
    - `class PlainRingingActivity : Activity()`, with views built in code. No Compose, no AppCompat, no Hilt, no theme
      of the app (`android:theme="@android:style/Theme.Material.NoActionBar"`), no camera, no sensor, no database. Keep
      it that way: everything it shares with the normal screen is something that can break both.
    - From top to bottom: time (`TextClock`, 48 sp), the message (18 sp), the sum (40 sp), what was typed (32 sp), keys
      1 to 9, "Delete", 0, "OK", and at the bottom the emergency stop. Keys at least 56 dp high and 8 dp apart. All in a
      `ScrollView` with `fillViewport`. Padding from the window insets (bars and cutout), because Android 15 draws under
      them. Background `#000000`, letters `#E0E0E0`, keys `#2B2B2B`.
    - **Sums:** `MathChallenge(DifficultyPresets.math(Difficulty.NORMAL))`, so three. Uses only `problem` and what
      `submit()` returns. Done: `dismiss(CHALLENGE)`, for a ring of kind TEST `dismiss(TEST)`. The message starts as
      `plain_intro`, then it is the one from `submit()`. At most 4 digits. No minus key: no sum on Normal has a negative
      answer.
    - **Emergency stop,** with `EscapePolicy()` as today: held for 3 s it puts one easy sum (`escapeProblem`) in the
      sum's place, and the right answer is `dismiss(ESCAPE_LONG_PRESS)`; a wrong one says `plain_wrong` and keeps the
      sum. Lifting or leaving early does nothing. From 15 minutes after the ring's start (looked at every second) one
      tap is `dismiss(ESCAPE_TIMEOUT)`, and the button says so. A screen reader or a keyboard can't hold, so
      `performClick` opens the sum at once.
    - Each key calls `RingingSession.touch()`, so it gets quieter as on the normal screen.
    - After `dismiss` the keys are locked for 5 s, then free again if the ring still goes on. A second tap does nothing.
    - **Back** does nothing (`onBackPressed`, and from Android 13 on a callback in `onBackInvokedDispatcher`).
    - **Turned or resized:** challenge, typed digits and the open sum go through `onRetainNonConfigurationInstance`.
      Killed process: three new sums.
    - It shows over the lock screen and turns the display on, like `RingingActivity.showOverLockScreen`.
    - It closes when `RingingSession.state` is null or holds another ring; the service opens the next ring's own screen.
    - Opened without a ring: `RingRecovery.withoutSession` decides as in RingingActivity, and `RingFromScreen` starts
      it.
    - Before the first unlock it works as it is: it needs no alarm.

    | Name | Text |
    |---|---|
    | `plain_title` (label in the manifest) | Alarm |
    | `plain_intro` | Solve 3 sums to stop the alarm |
    | `plain_answer` (for a screen reader, before the digits) | Your answer |
    | `plain_delete` | Delete |
    | `plain_ok` | OK |
    | `plain_stop_hold` | Emergency stop: hold for 3 seconds |
    | `plain_stop_sum` | Solve this sum to stop the alarm |
    | `plain_stop_tap` | Emergency stop |
    | `plain_wrong` | Not right. Try again. |

11. `app/src/main/AndroidManifest.xml`: `.ring.RescueReceiver` (`directBootAware`, `exported="false"`,
    `android:process=":rescue"`), and `.ring.PlainRingingActivity` with the attributes of `.ring.RingingActivity`, but
    `taskAffinity="com.ultimatealarm.app.ringing.plain"`, its theme and its label. A task of its own, or Android could
    bring the crashed screen back on top of it.

12. `app/src/main/kotlin/com/ultimatealarm/app/UltimateAlarmApp.kt`. Order in `onCreate`:
    `if (!RescueProcess.isCurrent()) CrashGuard.install(this)`, `super.onCreate()`, `LocalLog.init(this)`,
    `if (RescueProcess.isCurrent()) return`, then as today. Whatever later tasks add goes below that line. Both
    processes write to one log file. Lines are short and appended whole; at worst one is lost when the file is changed
    over.

13. `app/src/main/kotlin/com/ultimatealarm/app/ring/WakeLocks.kt`: `acquire` no longer returns early while the lock is
    held, but takes the same lock again with its full 60 minutes. It isn't reference counted, so one `release` is still
    enough.

14. Scripts.
    - `scripts/e2e-lib.sh`, new, to be sourced. `PKG` (the app id), `CODE=com.ultimatealarm.app` (the classes) and
      `CONTROL=$CODE.debug.CONTROL` stay apart from the start, because T09 changes only the first. A component is
      `$PKG/$CODE.ring.RingingService`, never `$PKG/.ring…`. From T01, unchanged: `PLAYING`, `ALARM_PLAYER`,
      `sleep_phone`, `wait_for_sound`, `wait_for_ringing_screen`. From `emulator-e2e.sh`: `ctl`, `log`, `count`,
      `wait_for`, `stop_ring`, `grant`, `pids`, `kill_app`, `diagnose` with its trap. New ones as under "Provides".
      `emulator-e2e.sh` keeps its own copies until T09.
    - Who looks for a sounding alarm, or for none, in `dumpsys audio` uses `ALARM_PLAYER`. With `USAGE_ALARM` alone
      `expect_silence` would be green on Android 8 while the alarm sounds.
    - A crash goes to the pid that `app_pid` gives, never to the package, because `:rescue` belongs to the package too.
      T09 uses the same in `kill_app` where there is no root.
    - `scripts/emulator-ci.sh`: after the debug run of `emulator-e2e.sh`, each `scripts/e2e/*.sh` in the order of their
      names, from the root of the repo. Line 2 says where: `# API: all` or `# API: 31 34 37`; no such line fails. Each
      is stopped after 10 minutes, or after `n` with `# MINUTES: n` in line 3. One that fails doesn't keep the next from
      running, and the job fails at the end. Not for the R8 build: T09 adds that.
    - `scripts/e2e/crash.sh`, new, `# API: all`. Every step with the phone dark before, and `wait_for_sound` after it:
      1. `ctl alarm --ei minutes 1`, normal screen. `crash_app java`: sound within 10 s, plain screen. Again within 60
         s: the same.
      2. `adb shell dumpsys window` has no window "Application Error". It still sounds 25 s later, and RESCUE is set.
      3. `stop_ring`: no RESCUE set, no sound for 30 s, `RING_START` isn't written again.
      4. A new ring has the normal screen. `crash_app native` twice within 2 minutes: sound within 25 s each time, plain
         screen, and `adb shell dumpsys power` has a `PARTIAL_WAKE_LOCK` with `UltimateAlarm:ringing`.
      5. `stop_ring`, a new ring, `kill_app`: sound within 25 s, from API 30 on the normal screen, below it the plain
         one. `stop_ring`.
    - No `adb … | grep -q`: under `pipefail` that fails now and then. A `grep` that may find nothing ends in `|| true`.

Provides:

- For T08, T12, T16, T17, T19, T36, T52 and T56:

  ```kotlin
  // com.ultimatealarm.app.ring
  object CrashGuard {
      fun install(app: Application)
      fun ringOpened(ring: RingingRecord)     // RingingService, before its notification
      fun ringSounds()                        // the ring has been heard: here after `start`, from T12 on when the player really plays
      fun ringClosed()                        // at the end: from here a crash is Android's business again
      fun screenOpened();  fun screenClosed() // RingingActivity: before the first frame of each ring; when it closes
      fun screen(context: Context, alarmId: Long? = null): Class<out Activity>   // the only way to choose a ringing screen
  }
  object RescueProcess { fun isCurrent(): Boolean }
  class RescueReceiver : BroadcastReceiver()                                     // process ":rescue"
  class RingCalls(mirror: DirectBootStore, scheduler: AlarmScheduler) {          // T08 makes the first a ScheduleMirror
      fun kindFor(alarmId: Long, kind: AlarmEventKind, onlyIfSet: Boolean): AlarmEventKind?   // what it rings as; null: nothing is set
      fun started(alarmId: Long)                         // it sounds. Empty here, T08 fills it
      fun waiting(alarmId: Long)                         // it is in the queue behind another ring: its RESCUE goes
      fun ended(alarmId: Long)                           // its RESCUE goes, whatever the mirror says
      fun refused(alarmId: Long, kind: AlarmEventKind)   // that clock goes; the fallback too, if no other alarm rings or waits
  }
  class PlainRingingActivity : Activity()
  RingingService.ring(context: Context, alarmId: Long, kind: AlarmEventKind, onlyIfSet: Boolean = false): Boolean  // false: Android said null; it still throws
  Notifications.starting(context: Context): Notification
  // com.ultimatealarm.domain.model
  object CrashPolicy {
      enum class Screen { NORMAL, PLAIN };  enum class Death { CRASHED, CLOSED, UNKNOWN }
      data class Ring(val alarmId: Long, val startedAtMillis: Long)
      data class Marks(val ring: Ring, val boot: Long, val crashed: Boolean, val screenOpen: Boolean)
      fun screenFor(ring: Ring, boot: Long, marks: Marks?, death: Death): Screen
  }
  ```

- `RingWatchdog.HEARTBEAT` 10 s, `RESCUE_DELAY` 20 s; `RingRecovery.SERVICE_RETRY_DELAY` 15 s. Actions
  `com.ultimatealarm.app.action.RESCUE` and, as today, `com.ultimatealarm.app.action.FIRE`. Log lines `RING_CRASH`,
  `RESCUE_FIRE`, `RESCUE_NOTHING`.
- `PlainRingingActivity` stays for good, and no later task changes it. T22 may change how `MathChallenge` keeps its
  state, as long as `problem` and the answer of `submit()` stay. T56 finds out from RingingService whether it is in
  front.
- For T17: an error that is caught on the thread of the 3D scene never gets here. Its marker for an open scene is a file
  of its own.
- From T52 on, when a new ring comes into the same RingingActivity: ask `screen(this)`, hand over if it is the plain
  one, and otherwise call `screenOpened()` before the new ring's first frame.
- For the scripts of T08, T09, T17, T19, T36, T51, T55 and T56, `scripts/e2e-lib.sh`: what step 14 lists, and

  ```bash
  app_pid                       # the pid of the app's own process, never ":rescue"
  crash_app java|native         # `am crash <pid>`, or `kill -SEGV <pid>` as root; waits until that pid is gone
  wait_for_plain_screen [s]     # like wait_for_ringing_screen, for ring\.PlainRingingActivity
  alarm_set <ACTION>            # true if `dumpsys alarm` has a clock ahead for …action.<ACTION>: RESCUE, FIRE, from T08 on SECOND_CALL
  expect_silence <s>            # for s seconds, each second: no `state:started` line in `dumpsys audio` fits $ALARM_PLAYER
  fail <text>                   # prints FAIL and the text, returns 1
  ```

Leave alone:

- `AlarmReceiver.kt`: what it does when Android answers "false" is T08's. `DirectBootStore.kt`, `AlarmCoordinator.kt`
  and `AppModule.kt` are T03's in this wave.
- The order at the end of a ring, saving first and silence after: T19. `AlarmPlayer.kt` and the volume: T12.
- `RingingScreen.kt` and everything Compose. `scripts/emulator-e2e.sh`.
- "Force stop" in Android's settings (R-514): Android takes every clock away then, and nothing of the app may run.

Tests first: `CrashGuardTest` and `PlainRingingScreenshotTest` with
`@RunWith(AndroidJUnit4::class) @Config(sdk = [35], application = Application::class)`.

- `domain/src/test/kotlin/com/ultimatealarm/domain/model/CrashPolicyTest.kt`, new: one test for each row of the table in
  step 2, each with a ring that began at 07:00 (`anotherRing`: the same alarm a day later; `anotherStartOfThePhone`:
  boot 13 against 12). Everything is new, so first with a `screenFor` that says NORMAL: the three PLAIN rows fail.
  (R-146)
- `domain/src/test/kotlin/com/ultimatealarm/domain/model/RingWatchdogTest.kt`, in place of today's test:
  `aLiveRingMovesItInTime`: twice `HEARTBEAT` is at most `RESCUE_DELAY`. `aDeadOneRingsSoon`: `RESCUE_DELAY` is at most
  20 s. Today 90 s, and twice 60 is more than 90: both fail. (R-144) `RingRecoveryTest.aFailedServiceStartIsRetriedSoon`
  stays as it is, a guard: it fails if step 5 forgets the 15 s.
- `app/src/test/kotlin/com/ultimatealarm/app/ring/CrashGuardTest.kt`, new. Ring: alarm 3, MAIN. `kill` only counts.
  - `aCrashSetsTheRescueAndEndsTheProcess`: `install`, `ringOpened`, then the default handler gets an error. Next clock
    in `ShadowAlarmManager` is 5 s ahead for RescueReceiver, the file has `crashedAtMillis`, `kill` was called once, and
    the handler that was there before wasn't. (R-144)
  - `theProcessEndsEvenIfNothingWorks`: `ring-marks.json` is a folder, so writing throws: `kill` is called all the same.
  - `withoutARingAndroidHearsOfIt`: no ring, and after `ringClosed`: the old handler gets the error, `kill` isn't
    called, no clock.
  - `afterACrashTheRingIsPlain`: crash, `forget()`, `ringOpened` with the same ring: `screen` is PlainRingingActivity,
    for the notification too. Then `ringClosed`, a new ring: RingingActivity. (R-146)
  - `aNewStartOfThePhoneIsNormal`: the same with `Settings.Global.BOOT_COUNT` one higher.
  - `marksThatCantBeRead`: `{` in the file, an empty file, no file: RingingActivity.
  - `theServiceCameBackInTheSameProcess`: `ringOpened`, `screenOpened`, `ringOpened` again: RingingActivity stays.
  - `howItDied`: `deathOf` for each reason above, SIGNALED with 9 and with 11, and with an entry of Robolectric's
    `ApplicationExitInfoBuilder` whose process is `…:rescue`: that one is skipped.
  - `theRescueSetsItsNextClockFirst`: `RescueReceiver().onReceive` with attempt 1 and a context whose
    `startForegroundService` throws: a clock 20 s ahead with attempt 2, and notification 1004. With one that returns a
    name: the service was started with `only_if_set` true, and no notification. With attempt 2: both.
  - `aStartThatNobodyHeardKeepsItsNumber`: a PendingIntent with attempt 3 is there; `schedule(3, RESCUE, …)` keeps 3;
    after `ringSounds` and 8 s on `ShadowSystemClock` it is 1.
  - `anOldRescueIsCancelledToo`: a clock set for AlarmReceiver with the RESCUE request code is gone after
    `cancel(3, RESCUE)`.
  - `aRescueOfASolvedRingRingsNothing`: a mirror with `lastBoot` 1 and nothing else: `kindFor(3, RESCUE, true)` is null.
    With `ringing`, with a place in the queue, with a RESCUE entry, without `lastBoot`: RESCUE each time. With
    `onlyIfSet` false: RESCUE. Log lines `RING_…` don't matter here.
  - `aRefusedRescueLeavesNoClock`: RescueReceiver has set (3, RESCUE) 20 s ahead with attempt 2, and 1004 is posted.
    `refused(3, RESCUE)`: `operationIntent` with `FLAG_NO_CREATE` is null, no clock is left in `ShadowAlarmManager`, and
    1004 is gone. With alarm 5 in `queuedRings()` 1004 stays.
  - `theWakeLockIsTakenAgain`: `WakeLocks.acquire` at 0 and at 50 minutes, still held at 70, and one `release` is
    enough. Today it is gone at 60. (R-142)
- `app/src/test/kotlin/com/ultimatealarm/app/ring/PlainRingingScreenshotTest.kt`, new, with the real activity and a ring
  in `RingingSession`:
  - Pictures `plain_sum`, `plain_sum_small_200` (`w320dp-h640dp`, font 2.0), `plain_sum_landscape`, `plain_stop_sum`,
    `plain_stop_after_15_minutes`.
  - `threeRightAnswersEndIt`: the service is asked for `DISMISS` with CHALLENGE, after the third and not before; a ring
    of kind TEST with TEST. `aWrongAnswerStopsNothing`: the message changes, nothing is sent. (R-146)
  - `holdingOpensOneSum`: 3 s, then the right answer: ESCAPE_LONG_PRESS. 2.9 s: nothing. `afterFifteenMinutesOneTap`: at
    14:59 a tap does nothing, at 15:00 ESCAPE_TIMEOUT. `aScreenReaderDoesntHold`: `performClick` opens the sum.
  - `turningKeepsTheCount`: one sum solved, `recreate()`: the message and the typed digits are still there, two more
    answers end it.
  - `noSnooze`: no view says "Snooze". `eachKeyMakesItQuieter`: `lastInteraction` is set. `aSecondTapDoesNothing`: two
    taps on "OK" send one DISMISS.
  - `theRingIsOver`: session null: the activity is finishing.
- `app/src/test/kotlin/com/ultimatealarm/app/ManifestExposureTest.kt`: `theRescueHasAProcessOfItsOwn`:
  `.ring.RescueReceiver` is not exported, `directBootAware`, and has `android:process=":rescue"`.
- `app/src/androidTest/kotlin/com/ultimatealarm/app/RingFallbackTest.kt`, on all four versions:
  `aRescueOfNothingDuringARingLeavesNoClock`: alarm −24 rings. `AndroidAlarmScheduler(context).again(-25, RESCUE, …)`
  60 s ahead, then `RingingService.ring(context, -25, RESCUE, onlyIfSet = true)`. Within 5 s `operationIntent` for it
  with `FLAG_NO_CREATE` is null, and −24 goes on sounding. Fails as long as this branch doesn't call `refused`. The
  mirror needs `lastBoot`, so the test sets it if it is null. −25 is in the list of `tearDown` already. (R-144)
- Guards that stay as they are: the other tests of `RingFallbackTest` and `AlarmFiresTest` on all four versions (a
  stopped service rings again, a queued alarm follows, no rescue is left after a stop), `RingRouteTest`,
  `HardcodedTextTest`.

Check by hand:

1. The measurement in step 1. Nothing else shows whether Android lets `:rescue` through.
2. `./scripts/emulator-ci.sh` runs `crash.sh` on API 26, 31, 34 and 37 in the pull request's jobs. Read the output even
   if it is green.
3. `crash_app java` while the normal screen is open and a PIN is set: the plain screen stands over the lock screen.
   Solve three sums. Again, and use the emergency stop. Put pictures of both into the pull request.
4. An alarm with "Are you up?" and a daily repeat, solved on the plain screen: the check comes, and tomorrow's ring is
   set (`adb shell dumpsys alarm`).
5. With a PIN set, `adb reboot`, don't unlock, let an alarm ring, `crash_app java`: it sounds within 10 s and the plain
   screen can be solved.
6. TalkBack on, or `uiautomator dump`: each key has its name, the sum is read, "Emergency stop" opens the sum with a
   double tap.
7. Ten minutes of ringing without touching it: in `adb shell dumpsys audio` the alarm's player (`USAGE_ALARM`, on
   Android 8 `usage=4`) stays `state:started`, and the log has no `RESCUE_FIRE` in that time.

What an emulator can't show: whether a phone maker's own battery manager keeps `:rescue` from starting. Nobody can check
that before 1.0 but the owner on a borrowed phone; T17's trial crashes the app on one.

Documents: only this brief, with the table of step 1 under "Found on the way". The same table goes into the pull request
for ADR-038, where T58 puts it. For T58 to collect, `CHANGELOG.md`: "If the app crashes while an alarm rings, the alarm
sounds again within seconds, however often it happens."

Done when:

- The table of step 1 has four versions with three rounds each, and the same table stands in this brief and in the pull
  request.
- `crash.sh` is green on API 26, 31, 34 and 37.
- Each test above was seen to fail for the reason it gives, or is named here as a guard.
- `grep -rn "RingingActivity::class" app/src/main` finds only `CrashGuard.kt` (RingingActivity compares with
  `javaClass`).
- `git grep -n "setDefaultUncaughtExceptionHandler"` finds only `CrashGuard.kt` and its test.
- The pictures of the plain screen in the references are the ones in the pull request.

Before merging: only if the table of step 1 in the pull request says "failed" for a version, the owner decides how that version is rescued and whether T08 is built. If all four say "held", this line doesn't apply.

Found on the way:
