# T28 A snoozed alarm ends only with its challenge, and an alarm can ring now

Status: open · Wave: 4 (merged first in it) · Depends on: T03, T11, T16, T18, T19, T20 · Size: large

Goal: Tapping "Snooze" and then switching the alarm off, changing or deleting it no longer ends it. The app asks, lets the
alarm ring at once, and does what was asked only after the challenge is solved.

Answers: E-01, E-68. Requirements: R-104, R-110, R-156. Decision: ADR-059.
Partly: U-45 (the words are built here on today's list; the look is T33's). U-85 ("I'm up" on the sunrise is T55's; it calls
`ringNow`).

Design: `docs/design/screens/list-snoozed-switch-off-light.png` and `list-snoozed-light.png` for the words; `docs/design/spec.md`,
"Alarm list". Today's list keeps its look and gets an `AlertDialog` in place of the sheet: this hole shouldn't stay open until T33.

Decided here:

- (seen) The question comes for three things: switching off, "Delete", and a tap on the alarm, which opens the editor. Headings: "Switch
  off a snoozed alarm?", "Delete a snoozed alarm?", "Change a snoozed alarm?".
- (seen) While it is snoozed, an alarm stands as switched on, also a one-time alarm that is already off, because it will ring.
- (seen) Every change counts, the name too. Skipping, not skipping, and switching on are free: they take no ring away.
- (seen) If the early ring doesn't start, a short message says "The alarm couldn’t start. It rings again at 07:10.". Nothing was changed.
- (seen) When the snooze is over while the question is open, the question closes. The alarm is about to ring by itself.
- (heard) A ring that was started early begins at 30 % and goes up to full volume after 30 s without a touch, also if the alarm is set to
  get louder slowly. With a slow rise it would begin at 20 %.
- (seen) While an alarm rings, waits behind another one, was cut off and is about to come back, or its snooze is due and hasn't rung yet, it
  can't be switched off, changed or deleted either. There is no question then, because it can't be rung any earlier: the page says "Saving didn’t work. Try again.".
- Such a record may be out of date, for example after a force stop. It counts only if the alarm's RESCUE is really still to come. Nobody is
  locked out of their list by a note that nothing will ever act on.
- (seen) Between a ring that was cut off and its return there is a moment in which Android has just handed over the RESCUE and nothing rings
  yet. Then the app waits 3 s and asks again, so a change can take 3 s longer. Nothing else tells this moment from an old record.
- The wish (off, change, delete) is part of the ring: in `RingState`, in its record on disk, and at its end in the pending dismissal. It has no
  place of its own. So snoozing again, or any other ring, can't carry out an old wish, and nobody has to clear one.
- "Change" stores nothing; after the ring the editor opens. The emergency stop carries a wish out too, and counts as one, as always.
- (seen) A snooze is over once it has rung, or once its second call is gone. A snooze that didn't ring at its moment still has that call, which
  goes on trying for up to 6 h (T08). A reschedule more than 10 minutes after its moment takes it away, and each start of the app is one.
  Afterwards the alarm can be changed freely, so that nobody is locked out of their list.

Change:

1. New: `domain/src/main/kotlin/com/ultimatealarm/domain/model/SnoozedChange.kt`
   - `isSnoozed(now)`: `snoozedUntil` is after `now`.
   - `withSnoozeWithin(now)`: if `snoozedUntil` is further ahead than the alarm's longest snooze (the largest of `snooze.lengthsMinutes`, or
     `SnoozePolicy.MAX_LENGTH_MINUTES` if that is empty), it becomes `now` plus that length. Otherwise the alarm itself.
   - `SnoozedChange.needed(stored, wanted)`: null wanted → DELETE; stored on, wanted off → SWITCH_OFF; any other difference → EDIT. Before
     comparing, `skipDate`, `snoozedUntil`, `snoozeCount` and a change from off to on are taken out. No difference left → null.

2. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingSession.kt`
   - `EarlyRing` and `RingState.early` as under "Provides". `toRecord()` (T19) writes it into the record.
   - `fun ringVolume(rampSeconds: Int?, early: EarlyRing?): VolumePolicy`: with `early` `VolumePolicy(rampUp = Duration.ZERO)`, otherwise
     `VolumePolicy.of(rampSeconds, activityIdleWindow = false)` (T12).

3. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/DirectBootStore.kt`: `RingingRecord` gets `val early: EarlyRing? = null`. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/PendingDismiss.kt`:
   `PendingDismiss` gets `val then: SnoozedChange? = null`, and `pendingDismissUpdates` also sets `enabled = false` and `skipDate = null` for SWITCH_OFF.
   Both fields are optional: a missing one means "nothing", so what the last version left on the disk can be read, and the other way round.
   `ScheduleMirror.kt` needs no new member; its KDoc says what the two fields mean.

4. New: `app/src/main/kotlin/com/ultimatealarm/app/scheduling/RingStarter.kt`: the interface, and `class ServiceRingStarter(context: Context) : RingStarter`. It calls
   `RingingService.ring(context, alarmId, kind, early = early)`. If that says false or throws, the answer is false. Otherwise it waits up to 10 s for
   `RingingSession.state` to hold this alarm with `sounding` (T19), and says whether that came. 10 s, because the player may try three sounds
   of 2 s each before one plays (T12). `app/src/main/kotlin/com/ultimatealarm/app/di/AppModule.kt` gives it to the coordinator.

5. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt`. A last constructor parameter `private val starter: RingStarter = RingStarter { _, _, _ -> false }`.
   The default is there for `AlarmFiresTest`, which builds its own coordinators; it starts nothing, so the planned ring stays.
   - **The check**, first step of `save` and `delete`, under `mutex` and before anything is stored: read the stored alarm; if
     `SnoozedChange.needed(stored, wanted)` isn't null and its ring isn't over, throw `SnoozedAlarmException`. `private fun ringNotOver(stored, now): Boolean?` is true if
     - it is snoozed: `isSnoozed(now)`. Only then the exception has `until`;
     - its snooze is due and hasn't rung yet: a SECOND_CALL entry with `forKind == SNOOZE` whose `SecondCall(…).mayRing(now)` (T08). Not
       `isOpen`: after 10 minutes that says no, although the clock still tries. The start of its ring takes the entry away;
     - it rings now: `RingingSession.state` has its id;
     - it waits in `mirror.queuedRings()`, with any kind, and something rings now, or the phone's next clock (`scheduler.nextClock()`) is at
       most 25 s ahead. That is the RESCUE that brings the next one in the queue;
     - it was cut off and will come back: `mirror.ringing` has its id, `scheduler.isSet(id, RESCUE)`, and the next clock is at most 25 s ahead.
     25 s, because a RESCUE is never further ahead than 20 s (T02). `isSet` alone isn't enough: on older versions the PendingIntent may outlive
     a force stop that took the clock.
     If one of these can't be read, it counts as no. What a ring stores about its own alarm goes through `saveState` and never comes here.
     An alarm that may be deleted still loses its queue place and its ringing record in `delete` (T03).
   - **Null means "ask again"**: `mirror.ringing` or the queue names the alarm, `isSet` says true for its RESCUE or for that of another one in the queue, but no clock is within 25 s and nothing rings here. Either Android has
     just handed the RESCUE over and `:rescue` is starting, or the record is old. The check lets `mutex` go, waits 3 s, takes it again and asks everything once more, the row too. Null a second time counts as over. So an old
     record costs 3 s and holds nobody back.
   - **The second call stays while the ring isn't over.** A change that is allowed then (skip, don't skip, switch on) must not take the clock that will bring the ring. `save` and `changeState` (T08) call `endSecondCall` (T08) only if
     `ringNotOver` is false. Null counts as not over here, without waiting. T20's `aSkipEndsTheSecondCall` is about a MAIN and stays as it is.
   - `save` of an alarm that is stored, with a change that is allowed, always keeps the **stored** `snoozedUntil` and `snoozeCount`. A page holds a copy that may be minutes old. It could
     otherwise wipe out a snooze, or bring one back. An alarm with id 0, or one that isn't stored, is stored as it is given.
   - Store and check are one piece under the lock. `mutex` can't be taken twice, so it is let go before `rescheduleAll`. What `delete` takes away
     after the row (T03) becomes `private fun dropArmed(id: Long)`, called under the lock.
   - Everything a ring or a snooze changes about its alarm goes through `repository.saveState` (T06), never `save`: on or off, skip, snooze and
     count, nothing else. So an alarm with a part that can't be read keeps that part. T19 has it in `storeSnooze` and `applyPendingDismissals`;
     here `ringNow`, `arm` and "off" follow.
   - `applyPendingDismissals`: for each pending one: the dismissed row (off for SWITCH_OFF) goes through `saveState`, as since T19; for DELETE then `repository.delete(id)`, so that the
     alarm can be brought back (T20), and `dropArmed(id)`, which also takes its wake-up check; then `doneAfterRing` gets the wish, if
     there is one. The pending ones are removed last, as today. So a process that dies in between does it again, with the same result.
   - `arm` (T03): each alarm goes through `withSnoozeWithin(now)` first, and is saved if that changed it.
   - **`ringNow`**, all of it in `withContext(NonCancellable)`:
     1. Something rings already: true if it is this alarm, false if it is another.
     2. Read the row. Gone: false. Snoozed: the kind is SNOOZE. Not snoozed: false if `then` was given; otherwise the kind is MAIN and the day is
        `NextFireCalculator.nextDate`; false if there is no such day, or if `openSkip` isn't null (starting early would take away the day after it).
     3. `starter.start(id, kind, EarlyRing(then))`. False: nothing was changed, the planned ring stays. Answer false.
     4. Only now the planned ring goes, under the lock and on the row as it is then. MAIN: `skipDate` = that day. SNOOZE: only if `snoozedUntil` is still
        the one from step 2, `snoozedUntil = null` and `cancelOneOff(id, SNOOZE)`. If someone was quick enough to snooze again in between, the
        new snooze stays. Then `rescheduleAll("ring_now")`. An error here is logged as `RING_NOW_TAKE_BACK_FAIL`, and the answer is still true: the
        planned ring merges with this one or rings once more. Never the other way round: taken back first, it could be silent.

6. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt`
   - `ring(…, early: EarlyRing? = null)`, a last parameter, as the extra `early` with `then?.name ?: ""`. No extra: not early. A word it doesn't know:
     `EarlyRing(null)`, so nothing is carried out.
   - A new ring takes `early` from the intent; one that is carried on, or comes from the queue, takes it from its record. A new early ring begins with
     `lastInteraction = startedAt`. First volume and loop use `ringVolume(…)`, also after the alarm has been read. A ring that is carried on starts at full volume, as T12 has it.
   - Log: `RING_EARLY id=… then=…` after `RING_START`.
   - Where the alarm is read: `RingTransitions.onRingStarted(alarm, FireKind.MAIN)` (T20) if `RingState.kind` is MAIN. The stored row isn't touched.

7. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingEnd.kt` (T19): `pendingOf` adds `then = ring.early?.then`, for the challenge and for every stop. In `snoozedRow` only the block changes: for a
   MAIN ring first `onRingStarted`, then `RingTransitions.onSnoozed`. The two lines around it stay: the block says null once the try is over, and a block that was never called (no row) is a failed snooze,
   so the alarm rings on with `snoozeFailed`. A snooze that can't be stored must never end a ring.

8. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/SnoozedQuestion.kt` and `app/src/main/res/values/strings_snoozed.xml`. An `AlertDialog` with heading, text and two buttons below each other. Back and a tap beside it
   are `onLeave`. It looks every 0.5 s at `clock` and calls `onLeave` once the snooze is over. The time comes from `rememberTimes(clock).say(…)` (T07).

   | Name | Text |
   |---|---|
   | `snoozed_until` | Snoozed until %1$s |
   | `snoozed_off_title`, `snoozed_off_text` | Switch off a snoozed alarm? · Solve the challenge to switch it off. Otherwise it rings again at %1$s. |
   | `snoozed_change_title`, `snoozed_change_text` | Change a snoozed alarm? · Solve the challenge to change it. Otherwise it rings again at %1$s. |
   | `snoozed_delete_title`, `snoozed_delete_text` | Delete a snoozed alarm? · Solve the challenge to delete it. Otherwise it rings again at %1$s. |
   | `snoozed_solve`, `snoozed_leave` | Solve the challenge · Leave it on |
   | `snoozed_failed` | The alarm couldn’t start. It rings again at %1$s. |

9. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmListScreen.kt`: while `isSnoozed(now)` the switch is on, and "Snoozed until 07:10" stands where "in 7 h 12 min" stands.
   `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ListRoute.kt`: switching off, "Delete" and a tap on a snoozed alarm open the question in place of doing it. Which one is open is kept as id and change in
   `rememberSaveable`, so turning the phone keeps it; the alarm itself comes from the list. "Solve the challenge" closes the question and calls `vm.ringNow(ask)` in the tap.
   On false or an error: a Toast with `snoozed_failed`. Only while this page is in front (`RESUMED`) it collects `vm.doneAfterRing`: for EDIT `open.alarm(id)`, for the others nothing; then
   `vm.doneAfterRingRead()`.

10. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/MainViewModel.kt`: `ringNow(what)` in `appScope.keepGoing("RING_NOW_FAIL")`, `doneAfterRing` and `doneAfterRingRead()` passed on. `setEnabled` no longer touches
    `snoozeCount` and `snoozedUntil`; the coordinator would put them back anyway.

11. `app/src/debug/kotlin/com/ultimatealarm/app/debug/DebugControlReceiver.kt`: `clear` takes the snooze out of each row with `repository.saveState`, calls `mirror.claimQueuedRing(id)` and `coordinator.cancelOneOff(id, SNOOZE)`, and then
    `coordinator.delete`. The emulator scripts end with `clear`, and a snoozed alarm would refuse it. One that rings refuses it too: the scripts say `stop` first, as today.

12. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmScheduler.kt`: `fun nextClock(): Instant?`, from `AlarmManager.getNextAlarmClock()?.triggerTime`, null if there is none or it throws. It is the phone's next clock, also
    of another app. `FakeScheduler` (T03, in `app/src/test/kotlin/com/ultimatealarm/app/scheduling/SchedulingRig.kt`): the earliest of `armed` whose kind has `isAlarmClock`.
    New there for the tests: `fun handOver(alarmId: Long, kind: AlarmEventKind)`. The clock leaves `armed`, but `isSet` stays true until `cancel` or `clear()`. That is how Android leaves a clock that has just gone off.

Each way in which a change can come while the ring isn't over, and what follows. "Held by" names the test below.

| Way | What happens | Held by |
|---|---|---|
| Switch, "Delete", tap in the list | The question | `SnoozedQuestionTest` |
| Save in an editor that was open already | Refused; "Saving didn’t work. Try again." until T41 asks | `aSnoozedAlarmCantBeChanged` |
| Skip the next ring, or switch on, also with an old copy | Stored; the snooze stays | `anOldCopyKeepsTheSnooze` |
| Delete, then bring it back | Can't be deleted | `aSnoozedAlarmCantBeDeleted` |
| A loaded file | Adds new alarms only; T49 will replace through `save`, which refuses | `aSnoozedAlarmCantBeChanged` |
| Widget and tile | They only show and open the app | by hand, step 1 |
| The snooze is due but waits behind another alarm | Can't be changed or deleted until it has rung | `aSnoozeThatWaitsCantBeDeleted` |
| Go to the list while it rings, or while it waits for another alarm to end | The same | `aRingThatIsntOverCantBeChanged` |
| The ring was cut off and hasn't come back yet | The same | `aCutOffRingCantBeChanged`, `itAsksAgainWhileTheRescueGoesOff` |
| Skip, or switch on, while a due snooze hasn't rung | Stored; its second call stays | `anAllowedChangeKeepsTheSecondCall` |
| Its first clock never came (T08) | The same until the second has rung it, or is gone | `aSnoozeThatWaitsCantBeDeleted`, `aSnoozeThatIsOverIsFree` |
| Its row is gone while it rings (damage to the file), then snooze | It rings on | `anAlarmDeletedWhileItRingsRingsOn` |
| Ask for "off", then snooze the early ring | It stays on, with one snooze less | `snoozingDropsTheWish` |
| Kill the app, or restart the phone, in the early ring | It rings again and still knows the wish | `aCarriedOnRingKeepsItsWish` |
| Set the clock back during a snooze | It rings after at most one snooze length | `aClockSetBackDoesntMoveTheSnooze` |
| Set the clock forward, or change the time zone | Android rings it at once; a zone doesn't move it | `NextFireCalculatorTest`, by hand, step 6 |

Provides:

```kotlin
// com.ultimatealarm.domain.model, SnoozedChange.kt
fun Alarm.isSnoozed(now: Instant): Boolean
fun Alarm.withSnoozeWithin(now: Instant): Alarm
@Serializable enum class SnoozedChange { SWITCH_OFF, EDIT, DELETE
    companion object { fun needed(stored: Alarm, wanted: Alarm?): SnoozedChange? } }
// com.ultimatealarm.app.ring
@Serializable data class EarlyRing(val then: SnoozedChange? = null)      // null: started from the sunrise (T55)
RingState.early: EarlyRing?                                              // null: a ring at its own time
RingingService.ring(context, alarmId, kind, onlyIfSet: Boolean = false, early: EarlyRing? = null): Boolean
// com.ultimatealarm.app.scheduling
RingingRecord.early: EarlyRing?;  PendingDismiss.then: SnoozedChange?
fun interface RingStarter { suspend fun start(alarmId: Long, kind: AlarmEventKind, early: EarlyRing): Boolean }
class SnoozedAlarmException(val alarmId: Long, val until: Instant?) : Exception()     // null: it isn't snoozed but rings, waits or comes back
AlarmScheduler.nextClock(): Instant?                                                  // the phone's next alarm clock, of any app
data class AfterRing(val alarmId: Long, val change: SnoozedChange)
suspend fun AlarmCoordinator.ringNow(alarm: Alarm, then: SnoozedChange? = null): Boolean      // up to 10 s
val AlarmCoordinator.doneAfterRing: StateFlow<AfterRing?>;  fun AlarmCoordinator.doneAfterRingRead()
// com.ultimatealarm.app.ui.main
data class SnoozedAsk(val alarm: Alarm, val change: SnoozedChange)
@Composable fun SnoozedQuestion(what: SnoozedAsk, onSolve: () -> Unit, onLeave: () -> Unit, clock: Clock = Clock.systemDefaultZone())
fun MainViewModel.ringNow(what: SnoozedAsk): Deferred<Result<Boolean>>
// tests, SchedulingRig: var starts: Boolean = true;  var onStart: suspend () -> Unit = {}      (runs before the answer)
//                       val started: List<Triple<Long, AlarmEventKind, EarlyRing>>
//                       FakeScheduler.handOver(alarmId: Long, kind: AlarmEventKind)      (out of `armed`, `isSet` stays true)
```

- Stored in the mirror: `"early":{"then":"SWITCH_OFF"}` in the values `ringing` and `queued_rings`, `"then":"SWITCH_OFF"` in `pending_dismiss`.
- T33: `SnoozedQuestion` becomes a sheet with the same parameters. T41: the editor asks with it for Save and "Delete", leaves with `PageResult.Deleted` when `doneAfterRing` says DELETE, and stays for EDIT,
  where Save works now. With `until == null` there is no question, only that saving didn't work. T49: a file that replaces a snoozed alarm gets `SnoozedAlarmException`, leaves it and goes on. T53: DELETE in `doneAfterRing` shows "deleted" with "Undo". T55: `ringNow(alarm)` in
  `appScope.keepGoing`. T43 and T52 read `RingState.early`.
- Nobody outside `scheduling/` calls `AlarmRepository.save` or `delete` for an alarm that is stored.

Leave alone: the words on the ringing screen for an early ring ("Solve this to switch the alarm off") are T43's; the editor T24's and T41's; the list's look and "Work rings again in 4 min" T33's; "Snoozed" as a notification T52's.

Tests first. `SchedulingRig`: Tuesday, 27 October 2026, 06:30 UTC. "Work" has id 1, rings every day at 06:20, allows 3 snoozes of 10, 7 and 5 min, was snoozed once, until 06:40. Each test that uses `RingingSession` ends it afterwards.
Add the names with today's behaviour first (`needed` null, `ringNow` false).

- New: `domain/src/test/kotlin/com/ultimatealarm/domain/model/SnoozedChangeTest.kt`: `isSnoozed` at 06:39:59 and 06:40; `needed` for each field of `Alarm`, one at a time, and for the four that are free; `withSnoozeWithin`: a day back 06:35 → 06:45, 9 min ahead
  stays, no lengths → 60 min.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinatorTest.kt`
  - `aSnoozedAlarmCantBeSwitchedOff`, `aSnoozedAlarmCantBeDeleted`, `aSnoozedAlarmCantBeChanged` (time, name, challenge), each with a copy without the snooze, as the pages make it today: the exception with 06:40, row and
    SNOOZE 06:40 as before. Today all three go through, and nothing rings at 06:40 (E-01, R-104).
  - `anOldCopyKeepsTheSnooze`: `save` with a copy without the snooze whose only change is a skip for 28 October: the skip is stored, SNOOZE 06:40 is set, the count is 1. Today the snooze is gone. And the other way: an old copy with a snooze on a row without one brings none.
  - `aSnoozeThatIsOverIsFree`: SNOOZE 06:40. It has rung and nothing rings or waits any more, so its second call has ended (`calls().started(1)`): at 06:41 switching off works. It never rang: at 06:51 it is refused with `until == null`, because the second call
    still tries; after `rescheduleAll("app_start")` at 06:51, which takes that call away, it works. What works is a guard, so that nobody is locked out of the list; the refusal is new.
  - `aSnoozeThatWaitsCantBeDeleted`: at 06:41, once with a place in the queue while alarm 2 rings, once with an open second call. Today it is deleted.
  - `aRingThatIsntOverCantBeChanged` (R-104): "Work" with its own time 06:30 and no snooze, once with `RingingSession.begin(RingState(1, MAIN, …))`, once waiting in the queue as MAIN while alarm 2 rings. Delete,
    switch off, another time: each time the exception with `until == null`, and the row, the queue and `mirror.ringing` as before. Skip and switch on are stored. Today all go through, and a place in the queue is lost.
  - `aCutOffRingCantBeChanged` (R-104): `mirror.ringing` has id 1 since 06:29, nothing rings here, RESCUE is set for 06:30:15. The same three: the exception; RESCUE and `mirror.ringing` unchanged. Today
    the alarm is gone and with it its ring.
  - `anOldRecordLocksNobodyOut`: the same record, or a place in the queue while nothing rings, without a RESCUE; and with one in `isSet` while the next clock is MAIN tomorrow (`scheduler.handOver(1, RESCUE)`): switching off works, and delete
    takes the record away. With `isSet` true both take 3 s of the test's time, and the lock is free meanwhile: another alarm is saved at once. A guard.
  - `itAsksAgainWhileTheRescueGoesOff` (R-104): `mirror.ringing` has id 1, `scheduler.handOver(1, RESCUE)`. 1 s after `delete` was called it is set again, 20 s ahead: the exception, and the row is there. The same if after 1 s
    `RingingSession` begins the ring, and for alarm 2, which waits in the queue behind it. Today it is deleted.
  - `anAllowedChangeKeepsTheSecondCall` (R-104): 06:41, SNOOZE 06:40 never rang, its second call is open. `changeState` with a skip, and `save` with the alarm switched on: stored, and SECOND_CALL is set as before. Today it goes, and the snooze never rings.
  - `aClockSetBackDoesntMoveTheSnooze`: `now` a day earlier, 06:35: after `rescheduleAll` SNOOZE is 06:45 that day, and so is the row. Today it is 06:40 a day later.
  - `theWishIsCarriedOutWithTheDismissal`: a pending dismissal with each of the three. SWITCH_OFF: off, nothing set. DELETE: no row, nothing set, no wake-up check, `repository.lastDeleted` is the alarm. EDIT: on, MAIN 28 October 06:20.
    Each time `doneAfterRing` says it, until it is read. With a `planJson` that can't be read, SWITCH_OFF leaves that text as it was. With a DAO that fails at "delete", the next reschedule finishes it.
  - `aFinishedRingWithoutAWishChangesNothingElse`: a pending dismissal without `then`, as the last version stored it: on, MAIN tomorrow. A guard.
- New: `app/src/test/kotlin/com/ultimatealarm/app/scheduling/RingNowTest.kt` (R-156; everything fails today)
  - `aSnoozedAlarmRingsNow`: true; started once as (1, SNOOZE, SWITCH_OFF); while `start` runs, SNOOZE 06:40 is still set; afterwards it isn't, and MAIN is 28 October 06:20.
  - `ifItDoesntStartThePlannedRingStays`: `starts = false`, and a starter that throws: false, row and armed events as before.
  - `anAlarmRingsBeforeItsTime`: alarm at 07:00 with gentle wake, no snooze: (2, MAIN, null); `skipDate` is 27 October, nothing of it is set for today, MAIN is 28 October 07:00.
  - `askedTooLate`: at 06:40 with SWITCH_OFF: false, nothing started. `aSkippedDayDoesntRingEarly`: false.
  - `twoTapsStartOneRing`: the alarm rings already: true, nothing started. Another alarm rings: false.
  - `aNewSnoozeInTheSameMomentStays`: `start` stores a new snooze until 06:47 before it answers: SNOOZE 06:47 stays set.
  - `anEarlyRingStartsAtThirtyPercent`: `ringVolume(60, EarlyRing()).volume(start, start, start)` is 0.3, and 1.0 after 30 s and the 4 s of T12.
- `app/src/test/kotlin/com/ultimatealarm/app/ring/RingEndTest.kt` (from T19)
  - `theWishEndsWithTheRing`: early ring with SWITCH_OFF, once solved, once by the emergency stop: the alarm is off, and the statistics have "challenge" or the emergency stop.
  - `snoozingDropsTheWish`: the same ring snoozed: the alarm is on, SNOOZE is set 7 min ahead (its second snooze), no pending dismissal.
  - `aRingAtItsOwnTimeHasAllSnoozes` (E-68, R-110): `snoozeCount` is 3 from a morning when the phone was off. A MAIN ring can be snoozed, for 10 min, and the count is 1. Today it refuses. A SNOOZE ring with 3 still refuses.
  - `anAlarmDeletedWhileItRingsRingsOn`, a guard for T19: no row, `snoozed()`: it still rings, `snoozeFailed` is true, no snooze is set.
  - `aCarriedOnRingKeepsItsWish`: `early` goes through `RingingRecord` as JSON, and through the one of a restarted process. JSON without it is read as null.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/PendingDismissTest.kt`: SWITCH_OFF turns a repeating alarm off. `app/src/test/kotlin/com/ultimatealarm/app/ui/main/MainViewModelTest.kt`:
  `leavingDoesntStopTheEarlyRing`: the store is cleared in `onStart`; the planned ring is taken back all the same.
- New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/SnoozedQuestionTest.kt`, with `ScreenRig` and the real `ListRoute`: switch, "Delete" and tap each ask with their own words; "Leave it on", Back and a tap beside it change nothing; "Solve the challenge" closes the question and starts
  once; turned, it is still there; at the end of the snooze it is gone; a one-time alarm that is off and snoozed stands as on; false shows `snoozed_failed`. After `doneAfterRing` = EDIT `open.alarm(1)` is called once.
- `app/src/test/kotlin/com/ultimatealarm/app/ui/main/ListScreenshotTest.kt`: first commit `list_today_snoozed`, today's list with "Work". Second commit: the same with "Snoozed until 06:40", and new `list_today_snoozed_question`, also `_small`.

Check by hand, with `c() { adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p com.ultimatealarm.app.debug --es cmd "$@"; }` (a function, because zsh doesn't split a variable into words).
`c alarm --ei minutes 2 --ez repeat true` saves an alarm.

1. Let it ring, tap "Snooze", open the app through the widget and through the tile. The list says "Snoozed until …". Switch it off, "Solve the challenge": it sounds within 3 s, the log has `RING_EARLY … then=SWITCH_OFF`, and `adb shell dumpsys alarm` still has the snooze until
   then and not any more afterwards. Solve it: off, and nothing of it in `dumpsys alarm`.
2. The same with "Delete": the alarm is gone. The same with a tap: after the ring the editor is open.
3. In an early ring for "off": snooze. The list says "Snoozed until …" with the next length, and it rings again.
4. In an early ring for "off": `adb root; adb shell kill -9 $(adb shell pidof com.ultimatealarm.app.debug)`. Open the app at once and delete the alarm: "Saving didn’t work. Try again." It sounds again within 25 s; solve it: off.
5. With a PIN set, `adb reboot` in an early ring. Don't unlock. It rings; solve the sums; unlock: the alarm is off.
6. Snooze, then `adb shell settings put global auto_time 0; adb shell date` one hour back: "Next alarm clock" in `dumpsys alarm` is at most 10 min ahead. Snooze again, one hour forward: it rings at once. Set `auto_time` back to 1.
7. The emergency stop in an early ring for "off": the alarm is off, and the statistics count one emergency stop.

Documents: this brief. For T58, in the pull request: `docs/DEMO.md`, the snooze step, gets "switching it off asks for the challenge"; ADR-029 and ADR-018 say that switching off clears a snooze.

Done when:

- Every test above is green, and those that say "today" were seen to fail for that reason.
- Each row of the table of ways a change can come has its test or was done by hand.
- `grep -rn "repository\.\(save\|delete\)" app/src/main` finds calls only in `AlarmCoordinator.kt`, and the import of new alarms.
- The emulator checks end with an empty list, also after a snooze.

Found on the way:
