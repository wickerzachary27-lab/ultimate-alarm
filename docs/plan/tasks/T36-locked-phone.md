# T36 A locked phone knows the whole schedule, not just one time

Status: open · Wave: 5 · Depends on: T03, T06, T08, T09, T19, T20, T28 · Size: medium

Goal: A phone that restarts in the night and isn't unlocked rings on Monday, Tuesday and every day after, not just once. And when it is
unlocked while an alarm rings, the alarm's own settings are there at once.

Answers: E-13, Q-13. Requirements: R-122; of R-170 the part that reads the alarm. Decisions: ADR-062, ADR-072.
Partly: U-107 (the name is in `RingState` and in the notification; the ringing screen shows it with T43). R-170: the button "Unlock to
snooze" and the phone's unlock page are T51's; that the alarm's own challenge takes Math's place is T43's.

Design: none. Nothing on a screen changes but this: after the unlock the Snooze button is there. `docs/design/screens/ringing-before-first-unlock.png`
is drawn by T43 and T51.

Decided here:

- (heard) Before the first unlock the alarm's own sound plays, if Android lets the app read it. If not, the phone's alarm sound goes on, as today.
- (seen) The notification of a ring has the alarm's name before the first unlock too.
- (seen) After the unlock Snooze appears and Math stays, until T43.
- The copy says what an alarm is set to, never how it is solved. No challenge, no text, no code, because this storage can be read before the unlock.
- Nothing is read back from the copy into the database, and nobody but `rescheduleAll` writes it. What happened while the phone was locked stands in
  the pending dismissals, and both are read together. A copy that is changed after a ring would be a second truth. The one exception comes with T59:
  if Android has deleted a damaged database, the new one is filled from the copies while it is being created (ADR-079).
- Nothing about a snooze is decided or stored before the unlock (ADR-072). The copy only says how many are left, for T51's button.
- If the copies are missing, as right after the update, or can't be read, everything goes as before this task, with the events in the mirror.

Change:

1. New: `app/src/main/kotlin/com/ultimatealarm/app/scheduling/ScheduleCopy.kt`
   - `ScheduleCopy` as under "Provides". `of(alarm)`: `snoozes = alarm.snooze.maxSnoozes`, `snoozesUsed = alarm.snoozeCount`, `skipDate` as `2026-10-28`.
   - `toSchedule()` never throws: hour into 0..23, minute into 0..59, `preAlarmMinutes` into 0..120, days outside 1..7 are left out, a `skipDate`
     that isn't a date is no skip.
   - `snoozesLeft(kind)`: MAIN: `snoozes`, because a ring at its own time has all of them again (R-110). SNOOZE: `snoozes - snoozesUsed`, never below 0.
     Every other kind: 0.
   - `fun schedulesNow(copies: List<ScheduleCopy>, pending: List<PendingDismiss>): List<ScheduleCopy>`: an alarm with a pending dismissal has no snooze any more,
     and is off if it has no days, or if `then` is SWITCH_OFF or DELETE (T28). All others stay as they are.

2. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/ScheduleMirror.kt` and `app/src/main/kotlin/com/ultimatealarm/app/scheduling/DirectBootStore.kt`: `copies()` and `writeCopies(copies)`,
   key `schedules`, a JSON list. It is read entry by entry, like `events` since T08: one that can't be read is left out and logged.
   And `var alarmsRestored: Boolean`, key `alarms_restored`, missing = false. Nothing sets it yet: T59 does when it has brought the alarms back after damage to their file, and T53 takes it back.
   `app/src/test/kotlin/com/ultimatealarm/app/scheduling/FakeMirror.kt` gets all three.

3. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt`
   - `arm` (T03) writes the copies of all alarms, on or off, where it writes `wakeCheckMinutes`. An error is logged (`SCHEDULE_COPY_FAIL`) and stops nothing.
   - What `armNext` (T19) does under `mirror.locked` becomes `private fun setNext(alarmId, schedule, label): Boolean`, unchanged and without the `mutex`: it sets the next ring, then takes away what else is set for
     this alarm, also if there is no next ring, and is true only if Android holds the new one.
   - New `suspend fun armNextFromCopy(alarmId: Long): Boolean`: the copy of this alarm out of `schedulesNow(mirror.copies(), mirror.pendingDismissals())`, then
     `armNext(alarmId, copy.toSchedule(), copy.label)`. No copy: false, and nothing changes. Log: `ARMED_FROM_COPY id=… at=…`, `at` in milliseconds, or `none`.
   - `rescheduleFromMirror(reason, ringMissed)` keeps its name and both parameters, and doesn't touch the database:
     1. `recoverMissedRings()`, as today.
     2. For each alarm with a copy: `setNext`, with the same log line. Left out are two kinds, and point 3 brings their events back:
        - alarms that `mirrorRearm` rings in a few seconds because their MAIN or SNOOZE is past: both need the same clock, and their next ring is set when this one starts;
        - **alarms with a snooze that their copy doesn't know:** a SNOOZE ahead in the list, at another time than the copy's `snoozedUntilMillis`. T19 sets a snooze with `armNext`, and only the reschedule after it writes the copies. If the phone restarts
          in between, that reschedule can't read the database, or the copies couldn't be written, then the list is right and the copy is old. `setNext` would set tomorrow's ring and take the snooze away.
          This doesn't hold if a pending dismissal of the alarm was made less than `SnoozePolicy.MAX_LENGTH_MINUTES` (60) before the end of that snooze: then it was solved after it was snoozed, and `setNext` is right.
     3. Everything else through `mirrorRearm` as today: naps, tests, rescues, wake-up checks, open second calls, all events of alarms without a copy, and the SNOOZE of point 2. That one goes through `armRing` (T08) as every SNOOZE, so its second call comes with it.
   - The same function is the way out of `RescheduleReceiver` when the database can't be read after the unlock. It gets better there too, and nothing else has to be done for it.
   - The series of T03 ends with it as well: after `ARM_GIVEN_UP` comes `rescheduleFromMirror("given_up", ringMissed = false)`. A database whose file was lost under a running app stays closed until
     the app is started anew (T59). Without this line a daily alarm would ring once more in such a process and then never again.

4. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingSession.kt`
   - `RingState` gets `copy`, `label`, `time` and `unlockToSnooze`, and `locked` is live from now on (KDoc: `Whether the phone hasn't been unlocked since its restart. Becomes
     false during the ring.`).
   - `fun RingState.unlocked(alarm: Alarm?): RingState` = `copy(alarm = alarm ?: this.alarm, locked = false)`. The alarm and the unlock arrive in **one** step. In two, the place of the
     Snooze button would be empty in between, and the buttons below would jump under a finger.
   - `currentRun()` goes. It has no caller since T22.

5. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt`. The numbers are the steps of a ring's start in T19.
   - In step 4 `RingState.copy` is filled from the mirror. That is after the sound, because nothing that reads a file may come before it. If there is a name, `goForeground` is called again with it. Titles use
     `RingState.label` only; `titleFor(alarm)` goes.
   - In step 7, before the first unlock: `player.start(copy.soundUri, VibrationPattern.STANDARD)` if the copy has a sound (the old one plays until the new one does, T12), and
     `coordinator.armNextFromCopy(id)` in place of `rescheduleAll("fired")`. An alarm that is read after the unlock changes the sound only if its sound or vibration is another one.
   - A ring that starts before the first unlock registers a receiver for `Intent.ACTION_USER_UNLOCKED` with `ContextCompat.registerReceiver(…, RECEIVER_NOT_EXPORTED)`, in step 6, and then asks
     `isUserUnlocked` once more, because the unlock may have come in between. `private fun onUnlocked()` runs once for each ring: read the alarm (2 s at most), `RingingSession.update { it.unlocked(alarm) }`,
     then its own sound, the history with the ring's own start time, and `rescheduleAll("unlocked")`. Log: `RING_UNLOCKED id=… alarm=true|false`.
   - Alarm not there after 2 s: `unlocked(null)`, and the tries every 5 s of T19 go on. They also call `onUnlocked()` if Android never sends the broadcast.
   - The receiver goes when the ring ends, and in `onDestroy`. Nothing in `onUnlocked` stops, snoozes or starts a ring.

6. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingEnd.kt` (T19). Before the first unlock its step 5 is `consumeFired` and then `armNextFromCopy(id)`, **but only if `ended.reason` isn't SNOOZE.** After a snooze nothing is set or taken away there, as T19 has it. `finishSaving()` comes
   there after a snooze too, if the phone restarted right after it. The snooze is set by then and its copy may not know it, as in step 3: `armNextFromCopy` would take it away, and it would be silent until the next day. The pending dismissal is written before, in step 1, so a one-time
   alarm is off by then, and what was set for tomorrow at the start of its ring goes. Whether the phone is locked is asked at the end, with `ringEndsLocked(ring.locked, isUnlocked())`: someone may unlock and solve within the same second.

7. New: `scripts/e2e/locked.sh`, line 2 `# API: all`, line 3 `# MINUTES: 12`. It uses `scripts/e2e-lib.sh` and needs root for the clock, as `kill_app` does.
   - If `adb shell getprop ro.crypto.type` isn't `file`, a restart locks nothing: it says `SKIPPED, no locked storage on this image` and ends well. Write under "Found on the way" on which versions it really ran.
   - Clean-up with `trap … EXIT`, also after a failure. First `stop_ring`, whether something rings or not: enabling AlarmReceiver would end the app in the middle of a ring, and `ctl clear` refuses an alarm that rings (T28). Then AlarmReceiver enabled, `auto_time` 1, phone unlocked, `locksettings clear --old 1234`, `ctl clear`, `expect_silence 30`. If the PIN is still there, the script fails and says so.
   - Set the PIN (`locksettings set-pin 1234`), `auto_time` 0, `ctl alarm --ei minutes 10 --ez repeat true`, `reboot_phone 300`, don't unlock. Wait for `RESCHEDULE_TRIGGER action=.*LOCKED_BOOT_COMPLETED unlocked=false`.
   - First and second day: read `at` from the last `ARMED_FROM_COPY`, set the clock to 20 s before it (`date @…`), and within 60 s require `RING_START … locked=true`, `wait_for_sound` and the name "e2e" in `dumpsys notification
     --noredact`. Then `stop_ring`. The new `at` must be 24 h later.
   - Third day: AlarmReceiver is disabled as in `scripts/e2e/second-call.sh`, so the first clock is lost. Within 150 s: `SECOND_CALL_RING`, and the ring as before.
   - It still rings: wake the phone, `wm dismiss-keyguard`, `input text 1234`, Enter; twice if need be. From `dumpsys user` showing `RUNNING_UNLOCKED` on, `RING_UNLOCKED … alarm=true` must be there within 5 s. 10 s later it
     still sounds, and `RING_START` and `RING_STOP` have the same counts as before.

Provides:

```kotlin
// com.ultimatealarm.app.scheduling
@Serializable data class ScheduleCopy(val alarmId: Long, val hour: Int, val minute: Int, val days: List<Int>, val enabled: Boolean,   // 1 = Monday … 7
    val skipDate: String? = null, val snoozedUntilMillis: Long? = null, val preAlarmMinutes: Int = 0, val label: String = "",
    val soundUri: String? = null, val snoozes: Int = 0, val snoozesUsed: Int = 0) {
    val time: LocalTime;  fun toSchedule(): AlarmSchedule;  fun snoozesLeft(kind: AlarmEventKind): Int
    companion object { fun of(alarm: Alarm): ScheduleCopy } }
ScheduleMirror.copies(): List<ScheduleCopy>;  ScheduleMirror.writeCopies(copies: List<ScheduleCopy>)
ScheduleMirror.alarmsRestored: Boolean      // var, for T59 and T53; missing = false
suspend fun AlarmCoordinator.armNextFromCopy(alarmId: Long): Boolean
// com.ultimatealarm.app.ring, RingState
val copy: ScheduleCopy? = null
val label: String              // the alarm's name, or the copy's; "" = none, and for a nap or a test
val time: LocalTime?           // what the alarm is set to, likewise; null for a nap or a test
val unlockToSnooze: Boolean    // computed: locked && alarm == null && copy has a snooze left for this kind
```

- T43: takes the name from `RingState.label`, and lets the alarm's own challenge replace Math when `alarm` arrives. T51: draws "Unlock to snooze" while `unlockToSnooze` is true. T56: `label` and `time` for "Alarm 06:30 · Work".
- T44 and T45 read name and time from `copies()` where the database may still be closed. `events`, their labels and `nextRinging` stay as they are, for the widget and the tile (T50).
- T34 says in the privacy text that names and times of alarms can be read before the first unlock.

Leave alone: `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt` (T43); `app/src/main/kotlin/com/ultimatealarm/app/ring/RingPlans.kt` and `mirrorRearm` (both stay as they are); `PRIVACY.md` (T34). The light of the
sunrise before the unlock (T55): the copy doesn't say whether an alarm has one. `PlainRingingActivity` (T02) has no Snooze, locked or not.

Tests first. `SchedulingRig` starts on Tuesday, 27 October 2026, 06:30 UTC. "Locked" means: after the first `rescheduleAll`, `rig.dao.fail = true`, so that every look into the database fails the test.

- New: `app/src/test/kotlin/com/ultimatealarm/app/scheduling/ScheduleCopyTest.kt`
  - `theCopyRingsLikeTheAlarm`: 1,000 schedules from `Random(36)`: time, days, on or off, skip within ±3 days, snooze, gentle wake; a moment within a week around the two clock changes of 2026; zones Berlin, New York, Lord Howe, Kathmandu,
    Santiago. The copy goes through its JSON. `nextFire` and `nextPreAlarm` are the same as for the alarm.
  - `numbersThatCantBeAreLimited`: hour 99, days 0, 3 and 12, skip "x": 23 o'clock, Wednesday, no skip.
  - `snoozesLeft`: 3 allowed, 1 used: MAIN 3, SNOOZE 2; 3 used: MAIN 3, SNOOZE 0; NAP, TEST, RESCUE, WAKE_CHECK_DEADLINE 0. JSON without the two fields: 0.
  - `whatWasSolvedWhileLocked`: one-time alarm off; daily alarm on, without its snooze; with SWITCH_OFF and with DELETE off; with EDIT on; another alarm unchanged.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinatorTest.kt`
  - `everyDayWhileLocked` (E-13): every day 07:00, gentle wake 10 min; `rescheduleFromMirror("LOCKED_BOOT_COMPLETED", true)`. On three days in a row at 07:00 `armNextFromCopy`, at 07:05 `mirror.endRing` with a pending dismissal, `consumeFired` and
    `armNextFromCopy`. After each: MAIN next day 07:00, PRE_ALARM 06:50, second call 07:01:30. Today nothing is set after the first day.
  - `aOneTimeAlarmSolvedWhileLockedIsOver`: after the end nothing is set. With the database back, `rescheduleAll`: the row is off, nothing is set.
  - `switchingOffCountsWhileLocked`: the early ring of T28 for "off", solved before the unlock: nothing is set.
  - `aSkippedDayWhileLocked`: skip 28 October: after the ring of 27 October the next is 29 October. Today: none.
  - `aNewTimeZoneWhileLocked`: set in Berlin, then New York and `rescheduleFromMirror("TIMEZONE_CHANGED", false)`: 07:00 in New York. Today it stays at the moment of Berlin.
  - `aSnoozeTheCopyDoesntKnow` (R-122): "Work", every day at 06:20. `rescheduleAll` at 06:30 writes the copies, then `armNext` with the row snoozed until 06:40, then "locked", and it is 06:32. Once `boot = 2`, `scheduler.clear()`, `rescheduleFromMirror("LOCKED_BOOT_COMPLETED", true)`, once
    `rescheduleFromMirror("given_up", false)`, and both again with a copy that has the snooze before it, until 06:30: each time SNOOZE 06:40 and its second call 06:41:30, and no MAIN. At 06:40 `armNextFromCopy(1)`: MAIN 28 October 06:20. Today it holds, because only the list counts: a guard.
    See it fail once without the second exception of point 2: MAIN is set for tomorrow, and nothing for today.
  - `solvedAfterTheSnooze`: the same with a pending dismissal from 06:31: MAIN 28 October, no SNOOZE. With one from the day before: SNOOZE 06:40 stays.
  - `aMissedRingAndTheNextOne`: 06:20, phone off from 06:00, new boot at 06:30: a RESCUE in 5 s, and MAIN 28 October 06:20. Today only the first. T03's `aRingMissedWhileThePhoneWasOffComesAtOnce` expects "only RESCUE" and gets MAIN 28 October 07:15 with its second call beside it.
  - `withoutCopiesNothingChanges`: only `events` in the mirror: the same armed events as before this task. A guard for the minutes after the update.
  - `aDatabaseThatStaysUnreadable`: a daily alarm 07:00, `runTest { SchedulingRig(backgroundScope) }`, `now` = 07:00, the ring has begun as in steps 4 and 5 of its start (`RingingSession.begin` and `mirror.ringing`, ended again after the test), `dao.fail = true`, `scheduler.clear()`, `rescheduleAll("fired")` throws. After 61 s: MAIN 28 October 07:00. Today nothing is set after `ARM_GIVEN_UP`.
  - `theDatabaseWins`: the copy says 07:00, the row 08:00: after `rescheduleAll` 08:00 is set, and the copy says 08:00. `aCopyThatCantBeWrittenStopsNothing`: `onCall` throws at "writeCopies": the alarm is set.
- `app/src/test/kotlin/com/ultimatealarm/app/ring/RingEndTest.kt`: `anEndBeforeTheUnlockSetsTheNextRing`: locked, solved: next MAIN is set, a pending dismissal is there, no look into the database. Today `consumeFired` is all.
  `aSnoozeFinishedAfterARestartStays` (R-122, R-151): locked, `ended` with the reason SNOOZE, SNOOZE 07:26 and its second call set and in the list, a copy that knows no snooze. `finishSaving()`: both are still there, and no MAIN for tomorrow. A guard; see it fail once with `armNextFromCopy` after every reason. The same with CHALLENGE and no
  SNOOZE: MAIN is 28 October. `unlockedJustBeforeTheEnd`: `locked` true,
  phone unlocked: `rescheduleAll`, the alarm is stored. A guard.
- `app/src/test/kotlin/com/ultimatealarm/app/ring/ChallengeRunTest.kt`: the tests that use `currentRun()` use the `ChallengeRun` they were given; `noRingNoRun` goes. New `theUnlockBringsTheAlarmInOneStep`: a MAIN ring with a copy, 3 snoozes: `unlockToSnooze` true, `label` "Work", `time` 07:00. After
  `unlocked(alarm)`: `alarm` there, `locked` false, `unlockToSnooze` false, and `RingingSession.state` showed no state in between (collect it). After `unlocked(null)`: false too. Nap and test: false, `label` "", `time` null.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/MirrorRearmTest.kt` stays as it is, a guard.
- `theFakeMirrorBehavesLikeTheRealOne` in `AlarmCoordinatorTest.kt` (T03) gets three more calls: write two copies, read them, set `alarmsRestored`. And `alarmsRestored` is false in an empty store and still true in a
  second `DirectBootStore(context)`.

Check by hand, with a PIN and a daily alarm with Color Hunt and 2 snoozes, 4 min ahead, `adb reboot`, don't unlock:

1. It rings with Math, without Snooze, and the notification has the name. `adb root; adb shell kill -9 $(adb shell pidof com.ultimatealarm.app.debug)`: it sounds again within 25 s, still with the name.
2. Unlock while it rings (wake the phone, swipe up, PIN). It doesn't stop for a moment, Snooze is there within 2 s, Math is still there. Snooze it: it rings again after the alarm's own length.
3. Again from the start, but solve Math without unlocking. `adb shell dumpsys alarm` shows the next ring tomorrow, with its second call. Unlock: still the same.
4. Again, and before it rings change the zone as root (`scripts/emulator-e2e.sh`, `set_tz`): the next ring is at the same time of day.
5. Give the alarm a sound from the phone's list. Before the unlock, the log has `PLAYER_START source=custom`, or `PLAYER_SOURCE_FAIL source=custom` and the phone's alarm sound goes on without a gap. Write down which, for each version you try.

Documents: this brief. For T58 in the pull request: "After a restart, alarms ring every day, even if the phone is never unlocked."

Done when:

- All tests are green, and `everyDayWhileLocked` was seen to fail with nothing set on the second day.
- `aSnoozeTheCopyDoesntKnow` and `aSnoozeFinishedAfterARestartStays` were each seen to fail without the line they guard.
- `scripts/e2e/locked.sh` is green on every version where it isn't skipped, and at least on Android 14 and the newest it isn't.
- `grep -rn "currentRun" app/src` finds nothing, and `grep -rn "alarm?.label" app/src/main/kotlin/com/ultimatealarm/app/ring` only `RingState.label`.
- No key of the mirror holds a challenge, a registered text or a code: read `adb shell su 0 cat /data/user_de/0/com.ultimatealarm.app.debug/shared_prefs/direct_boot_mirror.xml` once.

Found on the way:
