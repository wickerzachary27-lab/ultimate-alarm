# T44 Rings that never happened are made up for, or reported

Status: open · Wave: 6 (merged first in it) · Depends on: T01, T08, T19, T28, T29, T32, T35, T36 · Size: medium

Goal: An alarm that Android dropped during an update of the app rings a few seconds later. One that was missed for good says so: "Missed alarm
07:15 · Class. The phone was switched off." And stopping the app from outside no longer leaves a clean record.

Answers: E-18, E-26, E-27, E-70. Requirements: R-128, R-129, R-514. Decision: ADR-067.
Partly: E-27, the time that a late ring was set for stands in the ring's notification (T56). E-70, the bedtime slider that sets the alarms on every step, is T34's.

Design: `docs/design/spec.md`, "Outside the app", row "Missed". No picture. The card in the list is T53's.

Decided here:

- **Every reschedule looks for missed rings, not only the first one after a restart.** A restart is needed for none of the cases below.
  Without a restart of the phone are rung: every ring that is at most 6 h late, a ring that was left open, a queue that nobody rings. Without one
  are reported: every ring missed by more than 6 h, and a ring that the phone or an update cut off. Only the reason "The phone was switched
  off" needs a restart. If the number of the last restart isn't known, it counts as none.
- "Begun" is asked for each event (step 1). That the end of a ring takes its event out of the list (T19) isn't enough: while it rings, or waits behind
  another alarm, the event is still there.
- A ring that is at most 90 s late gets its own clock again, in 5 s, and keeps its place. So the worst case of a wrong guess is that one ring
  merges with itself: in the second in which an alarm wakes the app, the app's own start reschedules before the ring has begun. 90 s, because that is when its second call comes (T08).
- (heard) A ring that nobody has solved for more than 6 h goes on. The 6 h count only for a ring that nothing brings back any more. If just the app's
  process was killed, its RESCUE is on the way, and opening the app must not make the alarm silent.
- (heard) Between Android handing over a RESCUE and the start of its ring there is a moment in which no clock is near and nothing rings. A reschedule in that
  moment decides nothing about the ring. It looks again after 3 s, once. So the alarm isn't taken for over, and nothing counts as an emergency stop that wasn't one.
  If the record turns out to be left over, a ring that was cut off comes back 3 s later than otherwise.
- (heard) A phone whose clock is set forward past an alarm counts like a phone that was off: up to 6 h it rings at once, later it is reported.
- (seen) Each missed alarm has its own notification. The list has one card, for the latest (T53).
- (seen) A ring that the phone cut off has only the card, also if it came back. A ring that the person stopped from outside is told nowhere: they
  know. It counts as an emergency stop.
- (seen) A restart of the phone during a ring isn't an emergency stop. The alarm comes back after it, so nothing was gained.
- (seen) The notification has a fifth sentence, which the design doesn't have: "The phone had stopped the app. Tap for details."
- An alarm missed for good counts as dismissed, so a one-time alarm is switched off, and a snooze that is long over goes.
- "Are you up?" itself has its own rule (T29, up to 30 minutes). Bedtime and gentle wake are never made up for.
- A test that was missed is dropped without a word.

Change:

1. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmEventKind.kt`
   - New `fun hasBegun(event, ringing, ended, queued, pending): Boolean`: true if one of these has the event's alarm:
     `ringing` with `startedAtMillis` at or after the event; `ended` (T19) likewise; an entry of `queued`; an entry of `pending` with
     `dismissedAtMillis` at or after the event. A RESCUE has always begun if its alarm is `ringing` or `ended`, whatever the time: its entry is written once, 20 s after the start of the ring, and isn't moved while the ring goes on (T02).
   - `missedRings(mirror, ringing, nowMillis, maxAgeMillis, newBoot: Boolean = true, begun: (MirroredEvent) -> Boolean = { false }): MissedRings`. It never
     gives null any more. Past ringing events, and second calls whose ring is due, as T08 counts them, go into one of these, one for each alarm:

     | The event | After a restart of the phone | Without one |
     |---|---|---|
     | has begun | out | out |
     | at most 90 s late (`SecondCall.DELAY`) | `queued` | `again` |
     | later, and its second call is open (`SecondCall.isOpen`, less than 10 min late, T08) | `queued`, the second call goes | the second call stays and rings it; the event itself goes |
     | up to `maxAgeMillis` late | `queued`, the second call goes | `queued`, the second call goes |
     | later still | `tooOld`, the second call goes | `tooOld`, the second call goes |

     The fourth row is the other half of T08's rule. A second call goes on trying for up to 6 h, but a reschedule that comes after those 10 min drops it. From here on the same reschedule puts its ring into the queue, with a RESCUE in 5 s, before the second call is cancelled. So no reschedule
     leaves the ring without a clock. `isOpen` is the right question here, not `mayRing`: that one is for the clock itself and for whoever wants to change the alarm (T28).

     `queued` is sorted by time and has the real kind, as today. `rescueFor` is the ring that was cut off, otherwise the first in `queued`, otherwise
     null. `mirror` is what stays in the list; `again` stays in it with its own time, or the next look would take it for a new one.
   - `ringingAfterBoot` and `ringingAfterDelete` stay. The KDoc of both and of `missedRings` no longer say "a new boot".

2. New: `app/src/main/kotlin/com/ultimatealarm/app/scheduling/MissedAlarms.kt`
   - `PastRing` and `MissedAlarms`, as under "Provides". The file is `missed` in device-protected storage (`createDeviceProtectedStorageContext`). Android's backup takes only
     the files named in `backup_rules.xml` and `data_extraction_rules.xml`, so nothing has to be added there.
   - Keys: `last` (JSON), `looked` (milliseconds of the newest record of Android's that has been dealt with), `to_count` (JSON list of `{"eventId":17,"at":…}`).
   - `interface PhoneRecord { fun startedAt(now: Instant): Instant; fun updatedAt(): Instant?; fun wasPaused(at: Instant): Boolean; fun endsSince(since: Instant): List<ProcessEnd> }` and
     `class AndroidRecord(context) : PhoneRecord`. `startedAt` is `now` minus `SystemClock.elapsedRealtime()`; `updatedAt` is `PackageInfo.lastUpdateTime`; `wasPaused` is `PauseNotes.wasPaused` (T11).
   - `endsSince`: from Android 11 on `ActivityManager.getHistoricalProcessExitReasons(packageName, 0, 20)`, only entries whose process is the app's main one (the `:rescue` process of T02 comes and goes),
     newest first. Older versions: empty. `data class ProcessEnd(val at: Instant, val by: By) { enum class By { PERSON, PHONE, UPDATE, APP } }`:

     | Android's reason | `by` |
     |---|---|
     | `USER_REQUESTED` ("Force stop", "Stop" in the list of active apps) | PERSON; UPDATE if the app was updated within 60 s of it |
     | `PACKAGE_UPDATED` (16, Android 14) | UPDATE |
     | `CRASH`, `CRASH_NATIVE`, `ANR`, `EXIT_SELF`, `INITIALIZATION_FAILURE` | APP |
     | every other one, such as `LOW_MEMORY`, `SIGNALED`, `OTHER` | PHONE |

   - `fun why(at, newBoot, now): PastRing.Why`, the first that is true: PHONE_OFF: a restart since the last look, and the phone was started after `at`. UPDATED: the update was between 1 min before `at`
     and 10 min after. PAUSED. STOPPED_BY_PHONE: the latest end up to `at` is PHONE. UNKNOWN. Without "since the last look", a clock that was set forward would look like a phone that was off.
   - `fun missed(event: MirroredEvent, why)`: `last`, then the notification. `fun cutOff(ring, at, label, why)`: `last` only. A later ring takes the place of an earlier one, never the other way round.
   - Everything catches its own errors (`MISSED_NOTE_FAIL`). Nothing in this file may keep an alarm from being set.
   - The notification: type `missed`, `IMPORTANCE_DEFAULT`, made before the first use. Tag `missed`, id `alarmId.toInt()`. `setWhen(at)`, `setAutoCancel(true)`, `CATEGORY_REMINDER`. A tap opens MainActivity, with an intent like the one in
     `Notifications.bedtime`. Texts through `context.inEnglish()` (T09), the time with `Times.say` (T07), the name from `MirroredEvent.label`. Without the permission Android drops it; the card stays.

3. New: `app/src/main/res/values/strings_missed.xml`

   | Name | Text |
   |---|---|
   | `missed_type`, `missed_type_why` | Missed alarms · Tells you if an alarm didn’t ring, and why. |
   | `missed_title`, `missed_title_no_name` | Missed alarm %1$s · %2$s · Missed alarm %1$s (the first has the middle dot in it: "Missed alarm 07:15 · Class") |
   | `missed_phone_off` | The phone was switched off. Tap for details. |
   | `missed_updated` | The app was being updated. Tap for details. |
   | `missed_paused` | The app was paused. Tap for details. |
   | `missed_stopped` | The phone had stopped the app. Tap for details. |
   | `missed_unknown` | The phone didn’t let it ring. Tap for details. |

4. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt`. Two last constructor parameters: `missed: MissedAlarms? = null, stats: StatsRecorder? = null`; `app/src/main/kotlin/com/ultimatealarm/app/di/AppModule.kt` gives both, and
   `MissedAlarms` as `@Provides @Singleton`, because T53 needs the same one. Null: rings are still made up for, only nothing is told.
   - `recoverMissedRings(): Set<Long>`, first step of `arm` and of `rescheduleFromMirror`, each time, in `mirror.locked`, each part in its own `runCatching`. It gives back the alarms of `again`. In this order:
     1. **What is known, asked before anything is set.** `newBoot`: `bootId()` and `lastBoot` are both known and differ. `next`: `scheduler.nextClock()` (T28). And whether the answer is **open**: `ringing` is there, nothing rings in this process (`RingingSession.isRinging`), `isSet(id, RESCUE)` is true, but `next` is null or more than 25 s ahead.
        Either Android has handed this RESCUE over just now and `:rescue` is about to start the ring, or the record is left over. Open: 2, 3, 4 and 6 do nothing this time, 5 leaves the events of this alarm in the list, and its RESCUE, if it sets one, is for the first in `queued`. The second look decides (below).
        2 waits too: a record that it had dealt with would be missing in the second look, and 3 would then count a ring that the phone had cut off.
     2. **How did the last ring end?** `ring` is `mirror.ringing`, otherwise `mirror.ended`. Look at the ends since its start, newer than `looked`, for `ended` up to its end. PERSON: into `to_count` with the ring's `eventId`. PHONE or UPDATE:
        `cutOff` with the time of the record. APP: nothing. If `ring.eventId` is still null (stopped in its first seconds), leave it and `looked` as they are: the reschedule of the ring that comes back finds the record again.
     3. No such record, `ringing` is there, and nothing rings in this process: `newBoot`: `cutOff` with PHONE_OFF and the ring's start. The app was updated since its start: `cutOff` with UPDATED. Otherwise,
        if `next` is null or more than 25 s ahead: into `to_count`. While an alarm rings, a RESCUE is at most 20 s ahead (T02), and only stopping the app from outside takes it.
     4. **A ring left open**, so `ringing` is there and nothing rings here. "Its RESCUE is coming" means: `isSet(id, RESCUE)`, and `next` is at most 25 s ahead.
        - At most 6 h old: RESCUE in 5 s, unless one is set and `next` is at most 5 s ahead.
        - Older, and its RESCUE is coming: nothing. `ringing` stays, and this clock brings the ring back.
        - Older, and it isn't coming: `mirror.ringing = null`, its RESCUE goes, clock and entry, and for MAIN and SNOOZE `addPendingDismiss(PendingDismiss(id, startedAtMillis))`. It did ring, so nothing is reported as missed.
     5. **Rings that never began**: `missedRings`. `tooOld`: first `missed(event, why)`, not for TEST; then, for MAIN and SNOOZE, `addPendingDismiss(PendingDismiss(id, event.atMillis))`. `again`: `scheduler.schedule` with the event's kind, 5 s from now.
        `queued`: `enqueueRing`, and if nothing rings here, RESCUE in 5 s for `rescueFor`, with its entry, as today. If something rings, they come after it.
     6. **A queue nobody rings:** nothing rings here, 4 brings no ring back, 5 set no RESCUE, `queuedRings()` isn't empty, and `next` is null or more than 25 s ahead: RESCUE in 5 s for the first in it.
     7. The clock of a NAP, TEST or WAKE_CHECK_DEADLINE that is `ringing` is cancelled, unless the list has one of that kind ahead: step 5 may have set it again in the second in which it began.
     8. The list is written, then `lastBoot`. In this order, because whatever is killed in between is done again, with the same result. When `arm` writes the list at its own end, it takes what is kept from the list as it is *then*, as T08 does for the second calls: `endRing` (T19) may have
        taken an event out meanwhile, and it must not come back.
     Log `MISSED_RINGS again=… rescue=… queued=… late=…`, ids only, and only if there is something.
   - **The second look.** `private var openRing: OpenRing?`, with `private class OpenRing(val alarmId: Long, val startedAtMillis: Long) { var over = false }`. If the answer is open and `openRing` isn't this ring yet: remember it, log `RING_OPEN id=…`, and in `retryScope` (T03) after 3 s set `over = true` (in `mirror.locked`, where it is read) and reschedule once more with the reason "ring_open":
     `rescheduleAll`, or `rescheduleFromMirror("ring_open", ringMissed = false)` if that one had asked, because the database may still be closed. In `runCatching`: a failed `rescheduleAll` is tried again by T03's series.
     - Until `over`, every other reschedule finds the ring open too, decides nothing about it and starts no second wait.
     - From `over` on the answer is never open for this ring any more: the same state counts as a record that is left over, and 2, 3, 4 and 6 do as written. So there is one second look for each ring and process, and it can't go round and round.
     - If RESCUE has started the ring by then, `RingingSession` says so, and nothing is done. If its clock is set again, it is coming (4). In both cases `openRing = null`: the ring is alive, and if the phone later takes only the service away, its next RESCUE gets a wait of its own.
       Otherwise `over` would still be true then, and a ring older than 6 h would be dropped unsolved. It still can't go round: each new wait needs another RESCUE that was really set.
     If 5 has set a RESCUE for another alarm in the first look, a clock is near too: `ringing` stays, and the start of that alarm puts this ring into the queue (T19).
     - If the process dies in those 3 s, the next start asks anew. No lock is held while it waits, and all other alarms are set by the first look.
   - `arm`: the pending dismissals of step 5 are carried out right after it, by the function that is there. An alarm in `again` is left out of the loop: its next ring and its gentle wake come with the reschedule of its own start, and its entry and its second call stay in the list.
   - The loop no longer cancels first. `setAlarmClock` replaces a clock of the same kind, so it cancels only MAIN, SNOOZE, PRE_ALARM and SECOND_CALL that it hasn't set, afterwards (E-70). `setNext` (T36) does it in this order already.
   - After the alarms are set: for each entry of `to_count` `stats.stoppedOutside(eventId, at)`, then the entry goes. Not in `rescheduleFromMirror`: the history can't be opened before the first unlock.
   - `save`, `changeState` (T08) and `delete`, right after storing: the ringing events of this alarm that are past leave the list (`private fun forgetPast(id)`, beside `endSecondCall`, and like that only if the alarm's ring is over, `ringNotOver` of T28: a skip must not take a snooze that is due and hasn't rung). Otherwise an alarm that was due a minute ago could ring, or be switched off as missed, just after someone has set it.
   - `rescheduleFromMirror` keeps its parameters. In its step 2 the alarms of `again` are left out as well (T36 leaves them out if `mirrorRearm` rings them).

5. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/EscapePolicy.kt`: `STOPPED_OUTSIDE` at the end of `DismissReason`. `domain/src/main/kotlin/com/ultimatealarm/domain/stats/WakeStats.kt`: `isEscape` is true for it, and it joins the branch of the
   emergency stop in `day`. It is stored in `wake_events.dismissReason` as text. An older version that reads it takes it for no reason, as its code already does.

6. `app/src/main/kotlin/com/ultimatealarm/app/data/StatsRecorder.kt`: `suspend fun stoppedOutside(eventId: Long, at: Instant)`: no such row: nothing. Otherwise the reason, unless it is an emergency stop already, and `dismissedAtMillis` if that is null. `challengeMillis`
   stays null. `ringEnded` needs no change: it never writes a solved challenge over an emergency stop.

Provides:

```kotlin
// com.ultimatealarm.app.scheduling
data class PastRing(val alarmId: Long, val at: Instant, val label: String, val cutOff: Boolean, val why: Why) {
    enum class Why { PHONE_OFF, UPDATED, PAUSED, STOPPED_BY_PHONE, UNKNOWN } }
class MissedAlarms(context: Context, record: PhoneRecord = AndroidRecord(context)) {
    val past: StateFlow<PastRing?>      // the latest one that nobody has closed yet; null: nothing to say
    fun last(): PastRing?               // the same, now
    fun markSeen()                      // the card was closed: it and its notification go
    companion object { const val CHANNEL = "missed" } }
// com.ultimatealarm.domain.challenge
enum class DismissReason { CHALLENGE, ESCAPE_TIMEOUT, ESCAPE_LONG_PRESS, SNOOZE, TEST, STOPPED_OUTSIDE }
suspend fun StatsRecorder.stoppedOutside(eventId: Long, at: Instant)
// tests, SchedulingRig: val missed: MissedAlarms;  val record: FakeRecord;  var stats: StatsRecorder? = null
//                       class FakeRecord : PhoneRecord { var startedAt: Instant?; var updatedAt: Instant?; var paused: Boolean; var ends: List<ProcessEnd> }
//                       FakeScheduler.cancelled: List<Pair<Long, AlarmEventKind>>
```

- For T53. `cutOff = false`: it never rang, `at` is the time it was set for. `cutOff = true`: it rang and was cut off at `at`. `label` is "" without a name. Any reschedule can report a ring; a new start of the phone isn't needed. `past` changes while the list is open.
- Stored, key `last`: `{"alarmId":3,"atMillis":…,"label":"Class","cutOff":false,"why":"PHONE_OFF"}`. Missing or unreadable: null.
- For T56: the type is made here. For T48 and T50: `nextRinging` and `scheduleBedtime` are as before.

Leave alone: `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt` (T45 has it in this wave), `app/src/main/kotlin/com/ultimatealarm/app/ring/RescueReceiver.kt`, `RingEnd.kt`; `mirrorRearm`; WAKE_CHECK (T29); the title of the ring's notification (T56);
the card, its sentences and its buttons (T53).

Tests first. `SchedulingRig`: Tuesday, 27 October 2026, 06:30 UTC. `SchedulingRig.kt` gets what stands under "Provides". Each test that begins a ring in `RingingSession` ends it afterwards.

- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinatorTest.kt`. "Update" means: `scheduler.clear()`, a new `coordinator()`, `rescheduleAll("MY_PACKAGE_REPLACED")`, the same `boot`.
  - `aRingDroppedByAnUpdateComesBack` (R-128, E-18), the first one to write: a one-time alarm and one for Tuesday and Friday, both 07:00; update at 07:00:20: both MAIN at 07:00:25. Today they are set for Wednesday and Friday. At 07:45: a RESCUE at 07:45:05, both in the
    queue as MAIN. At 13:00:00 the same, at 13:00:01 not.
  - `rangSolvedUpdated`, `rangSnoozedUpdated` (R-128): each through RingEnd, built with `SchedulingRig.ringEnd` from `RingEndTest.kt` (T19), once whole, once stopped between its steps 1 and 5; update at 07:20 and 07:02. Nothing is made up for; SNOOZE stays at its time. Guards: `endRing` takes the event out.
  - `theStartThatTheAlarmItselfCauses`: `rescheduleAll("app_start")` at 07:00:00.300: MAIN at 07:00:05.300. Then the ring begins as in T19's start, steps 4 and 5, and `rescheduleAll("fired")`: MAIN is the next one, nothing else of it is set. The same with a nap: NAP isn't set any more.
    It has to fail once `hasBegun` is always false: then MAIN is set again in 5 s.
  - `aSecondCallThatIsDroppedIsTakenUp` (R-127, R-128): MAIN 07:00 never rang, its second call is still trying. `rescheduleAll("app_start")` at 07:09:59: the second call is set again, in 5 s, and no RESCUE. At 07:10 instead: RESCUE at 07:10:05, in the queue as MAIN, and no second call of 07:00 in the list or set. The same with SNOOZE. Today the ring
    is dropped.
  - `aRescheduleInTheSecondItIsDue` (E-70): `now` = 07:00:00.020, MAIN not delivered: 07:00:05.020. Today tomorrow. `nothingIsCancelledThatStays`: after a reschedule without a change `cancelled` has neither MAIN nor PRE_ALARM of an alarm that has one.
  - `aRingLeftOpenComesBack` (E-26): `ringing` from 07:00, update at 07:05, RESCUE gone, its entry from 07:00:20 still in the list: one RESCUE at 07:05:05, the queue is empty. Today nothing. `aRescueThatIsNearerStays`: one at 07:05:03 isn't moved.
  - `aRingOlderThanSixHoursGoesOn` (R-101, R-149): "Class", every day at 07:00, `ringing` since then, the entry of its RESCUE from 07:00:20, now 14:00. Its RESCUE is set for 14:00:10; `rescheduleAll("app_start")`: `ringing` is there, no pending dismissal, RESCUE still 14:00:10, `calls().kindFor(1, RESCUE, true)` is RESCUE, no notification.
    A guard; see it fail once without the second line of part 4. Without a clock, and `isSet` false: `ringing` is gone at once, the dismissal is carried out, no RESCUE is set or listed, MAIN is 28 October, no notification. Today `ringing` stays for ever.
  - `theSecondInWhichTheRescueGoesOff` (R-128, R-514), in `runTest` with `SchedulingRig(backgroundScope)` and the history in memory; `rig.now` moves along with the test's time. The same alarm at 14:00, `ringing` with `eventId`, RESCUE set and then `scheduler.handOver(1, RESCUE)` (T28): no longer in `armed`, `isSet` still true. After `rescheduleAll("app_start")`, and after a `save` of another
    alarm 0.5 s later: `ringing` is there, no pending dismissal, nothing in `to_count`, no reason in the row, `last()` null, the RESCUE entry still in the list, and no RESCUE in `armed`. Then:
    - After 1 s the ring starts (`RingingSession.begin`, RESCUE 20 s ahead): at 3 s one more reschedule. Everything is still so, and RESCUE stays where the ring has set it. A guard; see it fail once without "open": `ringing` is gone and the row says STOPPED_OUTSIDE.
      Then `RingingSession.end()`, RESCUE in 5 s, `handOver(1, RESCUE)` and `rescheduleAll("app_start")`: `ringing` is still there, no pending dismissal. It fails as long as `openRing` stays.
    - It doesn't start: nothing until 2.999 s; at 3 s as without a clock: `ringing` is gone, the dismissal is carried out, the row says STOPPED_OUTSIDE, `isSet` is false. An hour later there was no further reschedule (count "wakeCheckMinutes" in `mirror.onCall`, as T03 does).
    - The same with a ring that is 5 min old: at 3 s RESCUE is set 5 s ahead, and the row says STOPPED_OUTSIDE. With `record.ends` PHONE: no reason in the row, and `last()` says STOPPED_BY_PHONE only from 3 s on.
    - With `dao.fail = true` and `rescheduleFromMirror("LOCKED_BOOT_COMPLETED", true)`, `boot` unchanged: the second look comes from the mirror too, and doesn't ask the database.
  - `missedByMoreThanSixHours` (R-129, E-27): a one-time alarm "Class" at 07:00, then 14:00 with `boot = 2` and `record.startedAt` = 13:55: nothing rings, the row is off, one notification "Missed alarm 07:00 · Class" and "The phone was switched off. Tap for details.",
    `missed.last()` says the same. Today it is on and set for Wednesday. The same without a new boot: "The phone didn’t let it ring. …". A daily alarm stays on, MAIN Wednesday 07:00.
  - `twoMissedAlarms`: two notifications; `last()` is the later one. A missed nap: "Missed alarm 07:10". A missed test: nothing.
  - `aQueueNobodyRings`: alarm 2 in the queue, nothing rings, no clock: RESCUE for 2 in 5 s. With a RESCUE 2 s ahead: untouched.
  - `savingAMissedAlarmIsTheLastWord`: 07:00 passed unnoticed at 14:00, `save` with 15:00: on, MAIN 15:00, no notification. And at 07:00:30: nothing of 07:00 is set.
  - `aSkipKeepsADueSnooze`: SNOOZE 06:40 never rang; at 06:41 `changeState` with a skip: its entry and its SECOND_CALL stay. A guard for what T28 does.
  - `stoppedFromOutsideCounts` (R-514), with an in-memory database for the history: `ringing` with `eventId`; (a) `record.ends` PERSON at 07:03; (b) no record, no clock, `isSet` false. Each: the row says STOPPED_OUTSIDE, `last()` is null, RESCUE in 5 s. Solved afterwards: it still says so.
    A second reschedule changes nothing. `beforeTheUnlock`: `rescheduleFromMirror`, then `rescheduleAll`: counted once.
  - `stoppedByThePhoneDoesntCount` (R-514): PHONE, UPDATE, APP, a new boot: no reason in the row. `last()`: cut off with STOPPED_BY_PHONE, UPDATED, nothing, PHONE_OFF.
  - `aBrokenNoteStopsNothing`: a `PhoneRecord` that throws everywhere, and `mirror.failWrites`: the alarms are set.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmEventKindTest.kt`: `hasBegun`, one line for each sign, one millisecond before and at the event, and with another alarm's id; a RESCUE 20 s and 7 h after the start of its ring: begun both times, with another alarm `ringing`: not.
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/MissedRingsTest.kt`: the tests that expect null expect an empty plan; those of a restart stay as they are and are guards. New: `eachRowOfTheTable`, both columns, at 90 s, 91 s, 1 ms before 10 min, 10 min, 6 h and 6 h and 1 ms.
- New: `app/src/test/kotlin/com/ultimatealarm/app/scheduling/MissedAlarmsTest.kt`: `androidsReasons`, with `ShadowActivityManager.ApplicationExitInfoBuilder` and `addApplicationExitInfo`, for each row of that table, another process name, and API 29; `whyInOrder`; `theNotification`: texts for all
  five, without a name, with 12 hours, a tap opens MainActivity; `markSeen` takes both away; `last` survives a new object; a broken text is null.
- `app/src/test/kotlin/com/ultimatealarm/app/data/StatsRecorderTest.kt`: `stoppedOutsideStays` after `ringEnded(CHALLENGE)`; never over ESCAPE_LONG_PRESS. `domain/src/test/kotlin/com/ultimatealarm/domain/stats/WakeStatsTest.kt`: such a day is `EMERGENCY_STOP` and breaks the streak.
- `app/src/androidTest/kotlin/com/ultimatealarm/app/AlarmFiresTest.kt`: `aClockChangeWhileLockedDoesNotReRingAPastEvent` and the second half of `anAlarmMissedWhileOffRingsAfterAnUnlockedBoot` rely on "without a restart nothing is made up for". Both get what a ring that took place leaves behind:
  `addPendingDismiss` for that alarm at the time of the event. New: `aDroppedRingIsMadeUpFor`: an event 30 s past without it: its clock is set.

**Tests that are there and change,** because without a restart a ring is made up for now. Each line is one change, and nothing else in these tests may change. All but the last are in `AlarmCoordinatorTest.kt`. "Begins the ring" is steps 4 and 5 of its start (T19): `RingingSession.begin`, then `mirror.ringing`.

| Test | What becomes of it |
|---|---|
| T08 `aLostAlarmRingsAfterNinetySeconds` | MAIN is 07:15:45, in place of tomorrow; SECOND_CALL is still 07:16:30. With the snooze: SNOOZE 07:15:45. The `kindFor` lines stay |
| T08 `aCallNobodyCouldStartGoesOn`, second run | SECOND_CALL is tomorrow as before; new: RESCUE at 07:26:05, and the alarm in the queue as MAIN |
| T08 `afterTheRingStartedNothingComes` | begins the ring before `calls().started(1)`, as the real start does |
| T08 `waitingBehindAnotherRingEndsIt` | alarm 2 rings, and alarm 1 is put into the queue before `waiting(1)` |
| T08 `theEndOfTheRingEndsItAgain` | `mirror.endRing(…)` (T19) before `ended(1)` |
| T28 `aSnoozeThatIsOverIsFree` | after the reschedule at 06:51 it is refused, because RESCUE brings the ring in 5 s. It is free once that ring is over |
| T28 `anAllowedChangeKeepsTheSecondCall` | SECOND_CALL as before; new: SNOOZE in 5 s |
| T28 `anOldRecordLocksNobodyOut` | switching off and deleting work as before, with the same 3 s where `isSet` is true. After switching off, the ring that was cut off comes back once: RESCUE in 5 s; where `isSet` is true only after the second look, 3 s later. After deleting nothing comes: the record is gone. Give the rig `backgroundScope`, so that both waits run in the test's time |
| T19 `aRestartBeforeTheUnlockDoesntRingItAgain`, in `RingEndTest.kt` | `missedRings` gives an empty plan, in place of null |

T36's `aDatabaseThatStaysUnreadable` begins its ring and stays as it is. So do T08's `bothClocksLost`, `aChangedAlarmDoesntRing`, `aDismissalCarriedOutLaterEndsIt` and `aChangeOfStateEndsTheSecondCall`: if one of them fails, the code is wrong, not the test.

Check by hand, with `PKG=com.ultimatealarm.app.debug` and `c() { adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p $PKG --es cmd "$@"; }` (a function, because zsh doesn't split a variable into words). The clock needs an image with `adb root`; afterwards `adb shell settings put global auto_time 1`.

1. `c alarm --ei minutes 2`. `adb shell am force-stop $PKG`, wait until the minute has passed, open the app: it rings within 10 s (R-128).
2. The same, but `adb shell settings put global auto_time 0; adb root; adb shell 'date @$(($(date +%s) + 25200))'` before opening it: no ring, the notification with name and time, the alarm is off (R-129).
3. `c alarm --ei minutes 1`, let it ring, `am force-stop`, wait 60 s, open the app: it rings again. Solve it: the statistics show an emergency stop for today (R-514). The same with "Stop" in the list of active apps (Android 13 and newer).
4. Let it ring, `adb root; adb shell kill -9 $(adb shell pidof $PKG)`: back within 25 s. Solve it: "Got up".
5. `adb install -r` of the same build right across the minute, five times, and once during a ring: it rings each time.
6. On each version you have, after 3, 4 and 5: `adb shell dumpsys activity exit-info $PKG`. Write into the pull request which reason Android gives, and whether `adb shell dumpsys alarm` still has a clock and `isSet` still says true after a force stop. ADR-067 waits for that.

An emulator can't show a phone that was off for more than 6 h (`missedByMoreThanSixHours` holds it), a phone maker's own battery manager, or a store update at night. Nobody can before 1.0.

Documents: this brief. For T58, in the pull request: the measurements of step 6 for ADR-067, and for `CHANGELOG.md` "An alarm that was dropped rings a few seconds later, or a notification says that it was missed."

Done when:

- All tests are green, and `aRingDroppedByAnUpdateComesBack`, `aRingLeftOpenComesBack` and `missedByMoreThanSixHours` were seen to fail first.
- `theStartThatTheAlarmItselfCauses` was seen to fail with `hasBegun` always false, `aRingOlderThanSixHoursGoesOn` without the second line of part 4, and `theSecondInWhichTheRescueGoesOff` without "open".
- No test of another task changed but those in the table.
- `grep -n "bootId" app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt` finds only the constructor and one place in `recoverMissedRings`, and that place doesn't leave the function.
- The pull request has the table of step 6.

Found on the way:
