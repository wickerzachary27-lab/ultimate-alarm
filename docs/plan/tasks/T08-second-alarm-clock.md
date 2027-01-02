# T08 A second alarm clock stands behind every ring

Status: open · Wave: 2 · Depends on: T01, T02, T03, T06 · Size: medium

Goal: An alarm that Android drops, for example during its nightly backup, rings 90 seconds later instead of never.

Answers: E-03. Requirements: R-120, R-127; it touches R-101, R-121 and R-126 (`changeState`, which T20 uses).
Partly: E-06 (a start that Android answers with nothing is now tried again; what the app says about a phone that forbids
it is T11's).

Design: none. Nothing of this is ever shown.

**Before you start.** This task stands on T02's process `:rescue`. Look at two things on main:

1. `docs/plan/tasks/T02-crash-rescue.md` has the status done, and its table under "Found on the way" says "held" for
   Android 8, 12, 14 and the newest. The same table is in T02's pull request.
2. `.ring.RescueReceiver` in `app/src/main/AndroidManifest.xml` has `android:process=":rescue"`.

If either is missing, or the table says "failed" for a version, and no decision of the owner stands below it: don't
start. Tell the owner that T08 waits for that decision. T09, T10, T11, T12 and T16 don't wait.

Why it has to be `:rescue`: what keeps the first clock from arriving is usually the app's own process. During a full
backup Android starts it in a restricted form and doesn't hand it broadcasts. A second clock for the same receiver would
be lost the same way.

Decided here:

- (heard) Every MAIN and every SNOOZE has one second call, 90 s after it. Long enough that a slow start of the first
  isn't overtaken, short enough to still get up on time. A nap, a test ring, a missed "Are you up?" and a rescue have
  none: a nap isn't R-127's, the others have their own.
- (heard) If the list of planned events can't be read, the second call rings all the same, as MAIN. Ringing once too
  often is the safe side.
- (seen) If a ring was dropped, the phone's "next alarm" shows a time 90 s later for that minute and a half.
- There is one place for each alarm: one request code, one second call. While a ring is overdue it belongs to that ring;
  the one of the next ring comes with the first reschedule after it.
- A reschedule leaves a second call alone for the first 10 minutes after its ring was due. Starting the app is itself a
  reason to reschedule, and it must not take away the only clock that is left.
- (heard) An alarm that never rang doesn't get silent by itself. As long as no reschedule comes, its second call goes on
  trying every 20 s, for up to 6 h, the limit for missed rings. What ends it is its ring, or a change by the person.
- A reschedule later than those 10 minutes drops it. From T44 on that same reschedule takes the ring up as a missed one,
  so nothing is lost. Between T08 and T44 it is dropped, as every ring that is past is today.
- (heard) A tap on the audible notification of a second call always rings, as what the alarm was, or as an ordinary
  alarm if that isn't known any more. Somebody has asked for it, and a screen that sounds without a challenge would be
  the worst answer.
- Saving an alarm ends the second call of a ring that was due, whatever was changed: somebody is awake and looks at it.
  Changing only its state (a skip) does the same.
- The second call goes only when the ring has started, its rescue is set, or it has a place in the queue. In between
  both exist, and two clocks for one ring merge.

Change:

1. `domain/src/main/kotlin/com/ultimatealarm/domain/model/SecondCall.kt`, new, as under "Provides". Three questions, and
   each has its own place. `eventAt` is when the ring itself was due:

   | | True | Asked by |
   |---|---|---|
   | `isDue(now)` | `now` isn't before `eventAt` | whatever ends a second call, because the ring began or the alarm was changed |
   | `isOpen(now)` | due, and less than `KEEP` (10 min) ago | whatever sets alarms anew: an open one is left alone |
   | `mayRing(now)` | due, and at most `MAX_AGE` (6 h) ago | the second call itself, when it goes off |

   One that isn't due belongs to a ring still to come. `MAX_AGE` is the number that `MISSED_MAX_AGE_MS` in
   AlarmCoordinator has today; that one is made from it now.
2. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmEventKind.kt`
   - `SECOND_CALL` at the end of the enum, never in between: the place in it is part of the request codes. `rings`
     false, `isOneOff` false, `isAlarmClock` true. `rings` is false so that `nextRinging`, and with it widget and tile,
     never finds it.
   - New: `secondCallOf` and `hasOpenSecondCall`.
   - `missedRings`: a second call whose ring is due (`forAtMillis` at or before now) counts as that ring: `forKind` at
     `forAtMillis`. With the ring itself still in the list it is the same alarm and becomes one ring, as today. All such
     second calls leave the list. So after a restart the ring comes back once, and not again 90 s later.
   - `mirrorRearm`: leaves out a second call that isn't open. An open one comes at its own time, or `graceMillis` from
     now if that is past. Its signature and that of `retainedOneOffs` stay: T29 builds on both.
   - `consumeFired`: also drops the second call that is due and stands for the kind that rang.
3. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/ScheduleMirror.kt` and `DirectBootStore.kt`
   - `MirroredEvent` gets `forKind: AlarmEventKind? = null` and `forAtMillis: Long? = null`.
   - `readOrNull()`, and `read()` is `readOrNull() ?: emptyList()`. Null: nothing was ever written, or the text is no
     list.
   - Entries are decoded one by one. One that can't be read is left out and logged as `MIRROR_ENTRY_BAD`. Today one bad
     entry makes the whole list empty, and then no second call would find its ring.
   - `fun ScheduleMirror.endSecondCall(scheduler: AlarmScheduler, alarmId: Long, nowMillis: Long)`: under `locked`, if
     it is due, `scheduler.cancel(alarmId, SECOND_CALL)` and the entry out of the list. Due, not open: a ring that began
     after 11 minutes would otherwise come again after it was solved. If it isn't due, nothing: that one belongs to a
     ring still to come.
4. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmScheduler.kt`
   - `operationIntent` for SECOND_CALL: RescueReceiver, action `com.ultimatealarm.app.action.SECOND_CALL`.
   - `fun isSet(alarmId: Long, kind: AlarmEventKind): Boolean`: `operationIntent` with `FLAG_NO_CREATE` isn't null.
5. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt`
   - `armRing`, as under "Provides": sets the ring, and its second call unless the alarm has an open one. It returns the
     entries of what it set and writes nothing itself, because a reschedule writes its whole list at once.
   - In `arm`: for each alarm SECOND_CALL is cancelled with the other three, unless it is open. The next ring is set
     with `armRing`.
   - The last block of `arm`, under `mirror.locked`, keeps the open second calls of the list as it is *then*, beside the
     one-offs, and sets each again: at its own time, or 5 s from now if that is past. The new time goes into the entry,
     or every reschedule would push it on. Under the lock, because the ring may be starting in this moment and take it
     away.
   - `rescheduleFromMirror`: MAIN and SNOOZE go through `armRing`, and what comes back replaces their entries. So a
     mirror of the last version, which has no second calls, gets them before the first unlock too.
   - `scheduleOneOff(id, SNOOZE, …)`: `armRing`, both entries into the mirror. `cancelOneOff(id, MAIN or SNOOZE)`: also
     the second call whose `forKind` is that kind.
   - `fun endSecondCall(alarmId: Long)` calls the one of step 3. `save` calls it right after storing, and
     `applyPendingDismissals` for each alarm whose dismissal it carries out. `delete` has it already, because it cancels
     every kind.
   - New, right below `save`: `suspend fun changeState(alarmId: Long, change: (Alarm) -> Alarm?)`, for a change that
     concerns only the state of an alarm. All of it in `withContext(NonCancellable)`:
     1. Under `mutex`: `repository.get`, `change`, and if that gives an alarm, `repository.saveState` (T06) and
        `endSecondCall`, as `save` does. `change` gets the row as it is now, not a copy that a list may have held for
        minutes. No such row: nothing at all, no reschedule either.
     2. After `mutex` is free again, because it takes it itself: `rescheduleAll("state")`, also if `change` said null. So
        a second tap sets what the first one stored and couldn't set. If that throws: `NotArmedException` (T03), as in
        `save`.

     Nobody in the app calls it until T20. It is built here because T19 and T20 would otherwise both change this file in
     the same wave.
   - `cancelAllRescues` stays as it is and never touches a second call.
   - Nobody calls `scheduler.schedule` with MAIN or SNOOZE any more but `armRing`. Say so in the comment of the class.
6. `app/src/main/kotlin/com/ultimatealarm/app/ring/RescueReceiver.kt`
   - RescueReceiver takes both actions. The order stays as T02 has it: first its own clock again 20 s ahead, then the
     start with "only if still set". Its entry in the manifest needs no filter, because the clocks name the class.
   - `RingCalls(mirror: ScheduleMirror, scheduler: AlarmScheduler)`. RingingService calls it in the right places since
     T02 and isn't changed here (T12 has it in this wave).
     - `kindFor(id, SECOND_CALL, onlyIfSet = true)`, asked by the clock: `readOrNull()` null or an exception: MAIN. An
       entry of this alarm that `mayRing`: its `forKind`, log `SECOND_CALL_RING id=… for=…`. Otherwise null. `isOpen` is
       the wrong question here: an alarm that never rang would get silent after 10 minutes.
     - `kindFor(id, SECOND_CALL, onlyIfSet = false)`, asked by a tap on the audible notification: the entry's `forKind`,
       otherwise MAIN, never null. This is the one kind that T02's "gives the kind back unasked" doesn't hold for.
     - So from here on nobody sees SECOND_CALL: `RingState.kind`, the queue and the history have MAIN or SNOOZE.
     - `started`, `waiting` and `ended`: also `endSecondCall`.
     - `refused(id, SECOND_CALL)`: cancel, then, if the list has one for this alarm that is still ahead, set that again
       at its time. The receiver has just moved the one clock they share. Log `SECOND_CALL_NOTHING id=…`.
7. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmReceiver.kt`, `ring`: if `RingingService.ring` returns
   false, the same as for an exception: `RING_SERVICE_START_FAIL`, `onServiceStartFailed`, no `cancelFallback`. The
   second call stays set. Today `null` from Android goes by unseen, and the alarm stays silent.
8. `scripts/e2e/second-call.sh`, new, on `scripts/e2e-lib.sh` (T02; T09 has that file in this wave, so nothing changes
   there), `# API: all`, under 10 minutes. "Sound" is `wait_for_sound`, "no sound" is `expect_silence`; both look with
   `ALARM_PLAYER` (T01), because Android 8 names a sounding alarm otherwise than the later ones:
   1. `ctl alarm --ei minutes 1 --ez repeat true`. `alarm_set SECOND_CALL`. It rings, `stop_ring` after 10 s.
      `expect_silence 120`. `RING_START` was written once. `adb shell dumpsys alarm` has one SECOND_CALL, for tomorrow.
   2. A new one in 1 minute. `adb shell su 0 pm disable $PKG/$CODE.scheduling.AlarmReceiver`, enabled again in the
      script's trap. That also ends the app, which is what is wanted. No sound when the minute is over; sound between 90
      and 130 s after it, `SECOND_CALL_RING … for=MAIN` in the log.
   3. `stop_ring`, enable AlarmReceiver, `expect_silence 30`. Enabling it while the alarm rings would end the app again.
   4. Without root (no `su`) part 2 prints SKIP and the script passes. Android 8 and the images of CI have it.

Who can take a second call away, and who can't:

| What happens | The second call |
|---|---|
| The ring starts, merges, or waits behind another | ends, once the rescue is set or the place in the queue is stored |
| The start fails (an exception, or "false") | stays, beside the rescue 15 s later |
| The second call itself can't start the ring | tries again every 20 s, with the audible notification from the second time on, for up to 6 h |
| The process dies before `started` | stays; the ring comes back through the rescue, and then it ends |
| The ring ends | ends again, in case the first time failed |
| Saved, moved, skipped, switched off, deleted | ends |
| Reschedule, app start, app update, permission given back | stays if its ring was due less than 10 minutes ago, otherwise set anew with the next ring |
| The same more than 10 minutes after the ring, or the clock or zone changed by that much | goes; the ring counts as past, as today. From T44 on the same reschedule rings it as a missed one |
| The phone restarts within the 90 s | goes; the ring itself comes 5 s after the start |
| "Force stop" | Android takes it with everything else (R-514) |

Provides:

- For T19, T20, T28, T29, T36 and T44:

  ```kotlin
  // com.ultimatealarm.domain.model
  data class SecondCall(val eventAt: Instant) {
      val at: Instant                       // eventAt + DELAY
      fun isDue(now: Instant): Boolean      // its ring was due. This is what ends with the ring or a change
      fun isOpen(now: Instant): Boolean     // due, by less than KEEP. This is what a reschedule leaves alone
      fun mayRing(now: Instant): Boolean    // due, by at most MAX_AGE. This is what its own clock asks
      companion object { val DELAY: Duration /* 90 s */; val KEEP: Duration /* 10 min */; val MAX_AGE: Duration /* 6 h */
          fun forEvent(eventAt: Instant): SecondCall }
  }
  // com.ultimatealarm.app.scheduling
  enum class AlarmEventKind { …, RESCUE, SECOND_CALL }
  data class MirroredEvent(alarmId, atMillis, kind, label = "", val forKind: AlarmEventKind? = null, val forAtMillis: Long? = null)
  fun secondCallOf(event: MirroredEvent): MirroredEvent?                     // null unless it is a MAIN or a SNOOZE
  fun hasOpenSecondCall(mirror: List<MirroredEvent>, alarmId: Long, nowMillis: Long): Boolean
  fun ScheduleMirror.endSecondCall(scheduler: AlarmScheduler, alarmId: Long, nowMillis: Long)
  ScheduleMirror.readOrNull(): List<MirroredEvent>?
  AlarmScheduler.isSet(alarmId: Long, kind: AlarmEventKind): Boolean         // Android still holds it
  AlarmCoordinator.armRing(alarmId: Long, kind: AlarmEventKind, at: Instant, label: String = ""): List<MirroredEvent>
  AlarmCoordinator.endSecondCall(alarmId: Long)                              // if it is due, however long ago
  suspend fun AlarmCoordinator.changeState(alarmId: Long, change: (Alarm) -> Alarm?)   // stores only the state; null: stores nothing, sets all the same
  ```

- `changeState` is for T20, T28 and T44. It throws if the row couldn't be stored, and `NotArmedException` if it is stored
  but nothing could be set.
- `armRing` is the one way to set a MAIN or a SNOOZE. Who calls it puts what it returns into the mirror, under
  `mirror.locked`, in the same write as the rest. To take back a planned ring, `cancelOneOff(id, kind)` is enough.
- Stored, key `events` as before:
  `{"alarmId":3,"atMillis":…,"kind":"SECOND_CALL","label":"Work","forKind":"MAIN","forAtMillis":…}`.
  `SecondCall(Instant.ofEpochMilli(forAtMillis))` answers the three questions for it.
- Tests: `FakeMirror.unreadable: Boolean` (`readOrNull()` is null, `read()` empty), `SchedulingRig.calls(): RingCalls`,
  `FakeScheduler.isSet`.
- For scripts: `alarm_set SECOND_CALL`, and the way to lose the first clock in part 2 of `second-call.sh` (T36 uses it
  again).

Leave alone:

- `RingingService.kt`, `AlarmPlayer.kt` (T12), `RingingSession.kt`, `RingingActivity.kt` (T16), `AppModule.kt`.
- `MainViewModel.kt`: "Skip next" and "Don’t skip" go on using `save` until T20 gives them `changeState`.
- The order at the end of a ring and `armNext`: T19. What a reschedule does about rings missed by more than 10 minutes:
  T44. Before the first unlock the phone knows one ring ahead, as today: T36.
- Backup itself. The app's backup stays as it is.

Tests first: all with the config of `AlarmCoordinatorTest` where they touch Android; times on 27 October 2026, UTC,
alarm A every day at 07:15, as there.

- `domain/src/test/kotlin/com/ultimatealarm/domain/model/SecondCallTest.kt`, new. `itComesNinetySecondsLater`: 07:15
  gives 07:16:30. `itIsOpenFromItsRingForTenMinutes`: 07:14:59 no, 07:15 yes, 07:24:59 yes, 07:25 no.
  `itMayRingForSixHours`: `mayRing` at 07:14:59 no, 07:15 yes, 13:15 yes, 13:15:01 no; `isDue` at 07:14:59 no, from
  07:15 on yes, a day later too.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmEventKindTest.kt`. `theSecondCallIsTheLastKind`: ordinal 9,
  and the request codes of the other nine for alarm 7 are 112 to 120. `onlyRingsHaveOne`: `secondCallOf` for MAIN and
  SNOOZE, null for the other eight. `widgetAndTileNeverShowIt`: a list with a second call in 5 minutes and MAIN in an
  hour: `nextRinging` is the MAIN; with the second call alone it is null.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/MissedRingsTest.kt`. `aRestartBringsTheRingBackOnce`: MAIN 30 s
  ago, its second call in 60 s: queued is alarm 7 as MAIN, and the list is empty. `aSecondCallAloneIsItsRing`: only the
  second call of a SNOOZE that was due 60 s ago, and MAIN tomorrow: queued as SNOOZE, and MAIN stays.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/MirrorRearmTest.kt`. `anOverdueSecondCallComesAtItsTime`,
  `onePastItsTimeComesNow` (ring 3 minutes ago: in 5 s), `oneOlderThanTenMinutesIsDropped`, each with `ringMissed`
  false.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinatorTest.kt`. None of it exists today, so each fails
  for want of a SECOND_CALL, unless noted:
  - `savingSetsTheRingAndTheGentleWake` (T03's) now also has SECOND_CALL 07:16:30, in the mirror with MAIN and 07:15.
    (R-120)
  - `aSnoozeHasOneToo`: `scheduleOneOff(1, SNOOZE, 07:24)`: SECOND_CALL 07:25:30 for SNOOZE. `cancelOneOff(1, SNOOZE)`:
    both gone.
  - `aLostAlarmRingsAfterNinetySeconds`: A is set, `now` = 07:15:40, `rescheduleAll("app_start")`: SECOND_CALL is still
    07:16:30, MAIN is tomorrow. `calls().kindFor(1, SECOND_CALL, true)` is MAIN. The same with a snooze: SNOOZE. Both
    once more with `onlyIfSet` false: the same answers; and without any entry of the alarm, `onlyIfSet` false: MAIN.
    (R-127)
  - `aCallNobodyCouldStartGoesOn`: A is set and never rang, `now` = 07:26, no reschedule: `kindFor(1, SECOND_CALL, true)`
    is MAIN; at 13:15:01 null. At 07:26 `calls().started(1)`: no SECOND_CALL for 07:15 is set or listed, and `kindFor` is
    null, so nothing rings again after it was solved. In a second run `rescheduleAll("app_start")` at 07:26 instead:
    SECOND_CALL is tomorrow 07:16:30. (R-127)
  - `bothClocksLost`: `now` = 07:18: a reschedule sets it for 07:18:05; a second one at 07:18:02 leaves it there.
  - `afterTheRingStartedNothingComes`: `calls().started(1)` at 07:15:02, then `rescheduleAll("fired")`: SECOND_CALL is
    tomorrow 07:16:30. `kindFor` at 07:16:30 is null. (R-127)
  - `waitingBehindAnotherRingEndsIt`, `theEndOfTheRingEndsItAgain`: the same with `waiting` and `ended`; the one for
    tomorrow stays.
  - `aChangedAlarmDoesntRing`: at 07:15:40 A is saved with 08:00; switched off; deleted. Each time nothing is open, and
    `kindFor` is null. The same at 07:26. (R-127)
  - `aDismissalCarriedOutLaterEndsIt`: `addPendingDismiss(1, 07:15:30)`, `now` = 07:16, `rescheduleAll`.
  - `aRefusedCallPutsTomorrowsBack`: SECOND_CALL tomorrow, the one clock set to 07:30:20; `refused(1, SECOND_CALL)`:
    tomorrow 07:16:30. The same while A rings in `RingingSession`: both clocks came in at once, and the ring was first.
  - `aChangeOfStateStoresOnlyTheState` (R-126): `changeState(1) { it.copy(label = "Other", snoozeCount = 2) }`: the row has
    the count 2 and still says "Work".
  - `nothingToChangeIsStillSet`: `scheduler.clear()`, then `changeState(1) { null }`: the row is as before, MAIN and
    SECOND_CALL are set again. With id 99: nothing happens, no error.
  - `aStateThatCouldntBeSetIsStored`: `failSchedule = true`: `NotArmedException`, and the row has the new state.
  - `aChangeOfStateEndsTheSecondCall`: `now` = 07:15:20, MAIN never rang. `changeState(1) { it }`: `kindFor` is null, and
    SECOND_CALL is tomorrow 07:16:30. The same by a skip is T20's test, because the skip gets another form there. (R-127)
  - `aMirrorThatCantBeReadRings`: `unreadable = true`: `kindFor(1, SECOND_CALL, true)` is MAIN.
  - `aLockedPhoneGetsThemToo`: a mirror with MAIN alone, `dao.fail`,
    `rescheduleFromMirror("LOCKED_BOOT_COMPLETED", true)`: MAIN and SECOND_CALL are set and mirrored.
  - `aRingMissedWhileThePhoneWasOffComesAtOnce` (T03's) stays as it is, a guard: only RESCUE, no second call beside it.
  - `oneBadEntryDoesntEmptyTheList`: three entries in the real `DirectBootStore`, the middle one with `"kind":"NEW"`:
    two come back. Today none.
  - `aStartThatAndroidIgnoresIsTriedAgain`: `AlarmReceiver().onReceive` with a context whose `startForegroundService`
    returns null: notification 1004, a RESCUE 15 s ahead, alarm in the queue. Today: nothing of it.
  - `theRealClocks`: the real `AndroidAlarmScheduler` with `armRing(3, MAIN, 07:15)`: two alarm clocks in
    `ShadowAlarmManager`, and the show-intent of both opens `MainActivity`. (R-120)
- Guards: `AlarmFiresTest` and `RingFallbackTest` on all four versions, `CrashGuardTest`.

Check by hand:

1. `second-call.sh` in the pull request's jobs, on all versions; read that part 2 wasn't skipped. Whoever looks for the
   sound by hand, in `adb shell dumpsys audio`: `state:started` with `USAGE_ALARM`, on Android 8 with `usage=4`.
2. What started it all: an alarm in 2 minutes, then from 10 s before until 60 s after it
   `adb shell bmgr backupnow <app id>` again and again (`adb shell bmgr enable true` first; the answer must be "Success"
   and not "no transport"). Whether the first clock is lost differs from run to run. The alarm rings, at the latest 90 s
   late. Write into the pull request which of the two it was.
3. Two alarms in the same minute: both ring, one after the other, each once. Wait two minutes after the second.
4. Snooze for a minute with the receiver disabled as in the script: it rings 90 s late, and "snoozes left" on the screen
   is one less, not two.
5. With a PIN set, `adb reboot` 20 s after the minute of a lost alarm (receiver disabled): it rings once, a few seconds
   after the start.

What an emulator can't show: a phone maker's own night mode that drops both clocks. Nobody can before 1.0; T44 reports
such a ring.

Documents: only this brief. For T58 to collect, `CHANGELOG.md`: "If Android doesn't deliver an alarm, a second alarm
clock rings it 90 seconds later." The reasons are in ADR-045.

Done when:

- `second-call.sh` is green on API 26, 31, 34 and 37, with part 2 run on each.
- Each test above was seen to fail for the reason it gives, or is named here as a guard.
- `grep -rn "schedule(.*AlarmEventKind.\(MAIN\|SNOOZE\)" app/src/main` finds only `armRing` and calls of
  `scheduleOneOff`.
- The pull request changes nothing else about how alarms are stored or set.

Found on the way:
