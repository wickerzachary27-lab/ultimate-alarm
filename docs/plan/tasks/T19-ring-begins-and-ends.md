# T19 A ring begins and ends cleanly, whatever fails

Status: open · Wave: 3 · Depends on: T01, T03, T06, T08, T12, T16 · Size: large

Goal: After the last right answer it is quiet at once. If the alarms can't be read right then, tomorrow's ring is set
all the same.

Answers: E-11, E-23, E-37, E-72. Requirements: R-149, R-150, R-151, R-152; of R-142 that the wake lock goes when the ring
ends, unless a new one has just begun (`aNewStartKeepsTheService` and `aServiceThatIsGoneLetsTheWakeLockGo` hold it; T02
has the rest); of R-126 the sentence "A ring never overwrites the part that couldn't be read". It touches R-101, R-104,
R-144 and R-403.
Partly: E-16 (a late or second tap does nothing in the service; that the buttons go is T25's and T51's), E-28 (the alarm
is handed over at once and read again every 5 s; that the screen takes over the chosen challenge later is T43's).

Design: `docs/design/spec.md`, "Sound and volume": "Solved: silence at once; 'You're up' comes after it". The screen
itself is T52's. ADR-054 has the reasons.

This is the heart of the app. The pull request changes nothing else: no screen, no text, no look, no clean-up on the
side. An alarm must never be silent before it was solved, stopped or snoozed, and failing a challenge never ends it.

**The life of a ring.** One rule holds over everything: from the moment an alarm is due until it is over, a clock of
this app stands ahead in AlarmManager, and the old one goes only after the next one is set.

| State | In the mirror | Set in AlarmManager | What comes next |
|---|---|---|---|
| Planned | MAIN or SNOOZE, its second call (T08) | both | Ringing, or Waiting |
| Dropped: due, never began | the same | the second call: after 90 s, then every 20 s (T08) | Ringing. A reschedule later than 10 minutes drops it; T44 takes the ring up there |
| Ringing | `ringing`, RESCUE; the next ring with its second call | RESCUE at most 20 s ahead; the next ring | Ending, or Broken |
| Broken: process or service gone | the same | RESCUE: 5 s after a crash in our code or if Android stopped the service, else as it stood | Ringing again, same start and history |
| Waiting behind another ring | `queued_rings` | the clocks of the ring in front | Ringing, 2 s after that one, by a RESCUE of its own |
| Ending | `ended`, the pending dismissal; neither `ringing` nor the event that rang | the last RESCUE, the next waiting ring, the wake-up check | Over |
| Over | the next ring with its second call | the same | Planned |

Decided here:

- (heard) After the last right answer up to half a second may pass before it is quiet: that is how long one small write
  is waited for. Without it a process that is killed right then would ring again after the alarm was solved. It normally
  takes a few milliseconds.
- (heard) After "Snooze" the alarm sounds on until the snooze is really set, 5 s at most. If that failed, it goes on
  ringing. Until T51 nothing says why.
- (seen) The notification "Alarm" may stay for up to 5 s after the ring, while everything is being stored.
- The last RESCUE stays set until everything is stored, 5 s at most, and longer only as long as an alarm that waits has no
  clock of its own yet. If the app is killed in between, it fires within 20 s, finds nothing to ring, and finishes the
  storing in silence. Whether Android restarts the service by itself can't be relied on.
- While an end is under way, every further "solved", "stop" and "snooze" is ignored. Each carries the start of the ring
  it was meant for, so a late one never ends the next ring.
- Solved while a snooze is being set: ignored too. Within 5 s it is either snoozed or rings on, and then both ways out
  work.
- (heard) If the same alarm comes due once more in the half second in which it ends, the ring that is ending covers it. It
  doesn't ring again. Today too, an alarm that comes in during its own ring is part of it.
- (heard) If Android takes the service away while a snooze is being set, and the snooze then fails, the alarm sounds again
  5 s later. Until then it is silent, 10 s at most: nothing is left that could play.
- "An end is under way" is known to the whole process, not to one service. Android can take the service away in the middle
  of an end and start a new one, and that one must see it.
- The main thread never waits for the storage at an end. If the storage hangs, it is quiet after half a second, the ring
  is over half a second later at most, and the rest is done once the storage answers.
- After a snooze every way out keeps the snooze. What the ring falls back on is the row that was stored with the snooze,
  never the form of a dismissed alarm: that one would take the snooze away, and it would be silent until the next day.
- A snooze that was only slow is dropped when its 5 s are over, unless it is stored already. Then the alarm rings on, a
  reschedule may still set the snooze, its clock merges with the ring, and solving clears it. It has used up one snooze.
- No snoozes left isn't a failure. The ring goes on as today.
- An alarm that was deleted while it rang can't be snoozed: nothing would be there to set again. It rings on and can be
  solved.
- Of the rescues of *other* alarms, those go that are more than 20 s ahead, as today: an earlier ring left them. Nearer
  ones stay. They belong to an alarm whose start has just failed (R-152).
- A dismissal is carried out in one place, `AlarmCoordinator.applyPendingDismissals`, on the row as it is then. The ring
  never stores the copy it read at its start: that would undo an edit made while it rang.
- A command without a ring clears nothing. Today it throws the ringing record away.

Change:

1. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/ScheduleMirror.kt` and `DirectBootStore.kt`, and with them
   `app/src/test/kotlin/com/ultimatealarm/app/scheduling/FakeMirror.kt` (T03):
   - `ended` and `endRing`, as under "Provides". `endRing` is one `commit()` for everything, because two could be torn
     apart by a kill, and then it would ring after it was solved:
     - `ended` in, unless that of a later ring is there already; the pending dismissal in, replacing one of the same alarm;
     - `ringing` out if it still names this ring: a write that was slow must not erase the next one;
     - this alarm's RESCUE, its second call if that is due (T08), and its place in the queue out;
     - the event that rang out, by the rule of `consumeFired`. Before the first unlock it is still in the list, and a
       restart would count it as missed: the solved alarm would ring again.
   - `endRing` throws an `IOException` if `commit()` says false. The other writes let that pass; here step 5 of the end
     has to know it.
2. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingSession.kt`
   - `RingState` gets `snoozeFailed` and `sounding`, and `fun RingState.toRecord(): RingingRecord`, the only place that
     makes one from the other.
   - Beside `state`, so for the whole process: `internal var ending: Ending?`, the ring whose end is under way and whether
     it is a snooze that is still being tried, from step 1 to step 4 of the end; and `internal val storing`, the ends
     whose step 5 still runs, by the start of their ring. `RingingSession.end()` clears `ending`.
   - `internal suspend fun readUntilThere(read: suspend () -> Alarm?): Alarm`: each try may take 2 s, and the next one
     begins 5 s after the last began. An exception counts as not there.
3. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt`
   - **What a ring stores about its alarm goes through `repository.saveState(alarm)` (T06), never `save`:** only on or
     off, the skip, the end of the snooze and the number of snoozes. An alarm that can't be read in full rings with
     Math, and `save` would write that Math over the part that couldn't be read. It would also undo an edit made while
     the alarm rang. Places: `applyPendingDismissals` (it runs under the mutex already), and `storeSnooze`. `save` stays
     for the person who saves.
   - `storeSnooze`, as under "Provides": first carry out a pending dismissal of this alarm (`applyPendingDismissals` gets
     `only: Long? = null` for it), then read the row, `change`, `saveState`, all under the mutex, because between reading
     and storing somebody else could save. No row, or `change` says null: nothing is stored, and the answer is null. A
     pending dismissal is always that of an earlier ring. Carried out later, it would take the new snooze away
     (`onDismissed` clears `snoozedUntil`), and the alarm would be silent until its next day. If carrying it out fails,
     `storeSnooze` throws: an error, as in 7.4, and the alarm rings on.
   - `armNext`, as under "Provides". Under `mirror.locked`, never under the mutex: a reschedule that hangs on the
     database holds that one. It sets the next ring (`armRing`, T08) and the gentle wake, then takes away what else is
     set for this alarm as MAIN, SNOOZE or PRE_ALARM, and its second call unless that is open (T08), then writes the
     mirror, then `onChanged()`. If there is no next ring, it only takes away: a one-time alarm that was solved must not
     ring tomorrow. The answer is true only if `scheduler.isSet` says so afterwards. Without the permission for exact
     alarms it is false. It throws nothing.
   - `cancelAllRescues(keep)`: also leaves those that come within `RingWatchdog.RESCUE_DELAY`.
4. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/RestoreBackupAgent.kt`:
   `RestoreRearm.request(context: Context, after: Duration = Duration.ofSeconds(5))`.
5. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingEnd.kt`, new: the one place where a ring ends. It knows no
   `Service`, so it runs in a test:

   ```kotlin
   class RingEnd(coordinator: AlarmCoordinator, mirror: ScheduleMirror, calls: RingCalls, stats: StatsRecorder,
       host: Host, appScope: CoroutineScope, main: CoroutineDispatcher, now: () -> Instant = Instant::now) {
       interface Host {
           fun silence()                       // sound, vibration, volume loop, heartbeat, the display receiver (T12),
                                               // and Notifications.cancelFallback. Also on a service that is gone
           fun isUnlocked(): Boolean
           suspend fun eventId(): Long?        // the history row of this ring, once it has been written. Null if the
                                               // service was gone before that: then nothing waits for it
           fun ringClosed()                    // CrashGuard.ringClosed()
           fun rearmLater(after: Duration)     // RestoreRearm.request
           fun stopIfLatest(): Boolean         // stopSelfResult(the latest start that was handled)
           fun release()                       // out of the foreground, wake lock off. Once for each RingEnd
       }
   }
   ```

6. **The end, solved or stopped.** The numbers are used in the tables and by T28, T36 and T52. What touches the storage
   runs in `appScope`: off the main thread, and nothing that closes can stop it. What is heard and seen, so 2, 4 and the
   stop of the service in 6, runs on the main thread.
   1. Mark the ring as ending (`RingingSession.ending`), in the call itself. Then in `appScope`: `host.ringClosed()`,
      `mirror.endRing(ended, pending)`. Waited for at most 0.5 s. Log `RING_ENDED id=…` when it is written. `pending` is
      null for a test and a nap. `ringClosed` comes first: a crash between the two then only brings the ring back; the
      other way round a solved ring could come back as the plain screen.
   2. `host.silence()`. It also takes the audible notification (1004) away, as `stopEverything` does today. Nothing else
      does at the end of a ring, and one that is left sounds on, or opens a ring that is over. Here and not in `release`:
      one that another alarm posts after this moment must stay. T56 adds its own numbers in `release`.
   3. In `appScope`, waited for at most 0.5 s. If that isn't enough, it goes on there and 4 comes all the same: it needs
      the lock that a hanging write may hold. `cancelAllRescues()`. `ringNext()`. The wake-up check with
      `scheduleOneOff(id, WAKE_CHECK, at, label)`: from the alarm that was read, otherwise from `deferredWakeCheckAt`,
      with the label of the mirror. Not after a test, and not if its time is over (T29).
   4. `RingingSession.end()`, then `quiet(ended, next)`, empty here: T52 shows its screen from there. `next` is what
      `ringNext` gave back; null if nothing waits, and also if 3 isn't done yet.
   5. In `appScope`:
      - First what is missing: if `endRing` threw in step 1 or was late, `endRing(ended, pending)` once more, the whole
        note. `addPendingDismiss` alone would leave `ringing` on the disk, and the next alarm would take this one for a
        ring that was cut off. If it throws again: log `END_NOTE_FAIL`, and go on with the next point. Then `ringNext()`
        again, for an alarm that came in after 3.
      - Unlocked, asked now with `ringEndsLocked(ring.locked, host.isUnlocked())`: `rescheduleAll("dismissed")` carries
        out the dismissal and sets the next ring. Then the history (`ringEnded`), then `saved(ended)`, empty here.
      - Before the first unlock: `consumeFired`, as today. It finds something only if `endRing` failed both times. After a
        snooze nothing is set or taken away here: the phone restarted in between, and the snooze is set already.
      - **The way out:** `rescheduleAll` throws, or isn't done after 5 s. First `host.rearmLater(60 s)`, because nothing
        can hold it up. It goes through AlarmManager, because it has to outlive the process; T03's own tries don't. Then
        `armNext` with what this alarm is from now on. Log `END_RESCHEDULE_FAIL`, `ARMED_FROM_RING id=… next=true|false`.

        | The ring was | `armNext` gets |
        |---|---|
        | solved or stopped | `RingTransitions.onDismissed(alarm, at)`, from the alarm this ring has read |
        | snoozed | the row that 7.1 stored, with the snooze in it. So SNOOZE and its second call stay as 7.2 has set them |
        | either, and there is no such alarm or row here (not read yet, or `finishSaving`) | nothing: `armNext` isn't called, and what is set stays |
   6. After 5, or 5 s after its start:
      - On the main thread: unless anything rings by now, `if (gone || host.stopIfLatest()) host.release()`. Android says
        no if another start has come in; then the service, its foreground and the wake lock stay with that ring. It also
        says no if it has destroyed this service already. `gone` knows that (see `interrupted()`); without it the wake
        lock would stay for up to an hour (R-142).
      - In `appScope`, and nobody waits for it: unless this alarm rings again by now, `calls.ended(id)` cancels its
        RESCUE, but only once 3 is done too. Until then it is the only clock for an alarm that waits: it fires, finds
        `ended`, and 3 is done again.
      - Once 3 and 5 are really done and the service has been told to stop, `ended` goes, if it is still this one. Last
        `RING_STOP id=… reason=…`, as today. `ended` goes after the service has stopped: a service that Android restarts
        without an intent and that finds neither `ringing` nor `ended` has to ring.

   `private fun ringNext(): RingingRecord?`, under `mirror.locked`: the first in the queue that isn't the alarm that ends
   (`nextQueuedRing`) gets a RESCUE in 2 s, as today. Nothing if another ring has begun by now. Twice does no harm.
7. **The end, snoozed.** Nothing may be quiet before the snooze is set.
   1. Mark as ending, as a snooze, `snoozeFailed = false`. In `appScope`: `snoozedRow(ring, now)`, which is
      `coordinator.storeSnooze(id) { RingTransitions.onSnoozed(it, now) }`. If the block was never called, the row is
      gone: an error. If it said null, no snoozes are left: no error. The block also says null, and step 2 isn't done,
      once this try is over. Keep both checks: a slow database would otherwise store the snooze after the alarm was
      solved, and it would ring again.
   2. `coordinator.armNext(row)`: with a snooze in it, that is the SNOOZE and its second call. False: an error.
   3. Within 5 s of the tap: step 1 above with the reason SNOOZE and no pending dismissal, then 2, 3 without the wake-up
      check, 4, 5 with `rescheduleAll("snoozed")`, `stats.snoozed` in place of `ringEnded` **and the way out of a
      snooze**, and 6. Log `SNOOZED id=… until=…` when it is quiet.
   4. An error, or 5 s are over: log `SNOOZE_NOT_ARMED`, and no longer ending.
      - The service is still there: `snoozeFailed = true`, `RingingSession.restartChallenges()`. It has never stopped
        ringing. No snoozes left: the same without `snoozeFailed`.
      - Android has taken the service away meanwhile (`gone`): what `interrupted()` does for a ring, so
        `RingingSession.end()`, RESCUE in 5 s, no `ringClosed`. Nothing plays any more. If `RingingSession` went on saying
        that this alarm rings, its RESCUE and every later alarm would join a ring without a sound.

   Before the first unlock, and for a test or a nap: ignored, log `SNOOZE_IGNORED`, as today. T36 and T51 bring "Unlock
   to snooze"; until then the screen has no Snooze there.
8. The other ways:
   - `finishSaving()`: a start of the service found `ended`, or its ring in `storing`. Without a sound: 3 (the wake-up
     check if it is still ahead), 5 and 6. For SNOOZE the same as in 7.3, so an alarm that waits behind a snoozed one gets
     its clock too. If that end is still in `storing`, so this process is at it, it only waits for it, 5 s at most, and
     then does 6. Log `END_FINISHED id=…`.
   - `interrupted()`: every `onDestroy` of the service calls it. First it remembers `gone = true`, for this RingEnd. Then:

     | What is going on | It does |
     |---|---|
     | It rings | what `ringAgain` does today: `RingingSession.end()`, RESCUE in 5 s, and no `ringClosed` |
     | A snooze is being tried | nothing yet: its RESCUE still stands. If it works, its end goes on without the service; if it fails, 7.4 does the line above |
     | The ring was solved or stopped, and its end is under way | nothing: that end goes on without the service |
     | Nothing rings, and no end is under way | `host.release()`, unless this RingEnd has done it already: there is one wake lock for the process, and by now it may be a new alarm's (R-142) |
   - `waitBehind(alarmId: Long?, kind: AlarmEventKind, onlyIfSet: Boolean)`: a start comes in while an end is under way.
     - It is the alarm that ends, as whatever kind, or it is a start without an intent: nothing. The ring that ends covers
       it. Its clock stays until step 6. In the queue it would ring again after the next ring.
     - Another alarm: in `appScope`, because the lock may be held by a write that hangs, and on the main thread the
       silence would wait for it too. For a RESCUE and a SECOND_CALL first `calls.kindFor`; null: `calls.refused(id,
       kind)`, as in T02, because RescueReceiver has just set that clock again and it would come back every 20 s.
       Otherwise `mirror.enqueueRing` with the kind that `kindFor` gave, never SECOND_CALL, then `calls.waiting(id)`,
       then, if 4 is over by now and nothing rings, `ringNext()`. If queueing fails, `calls.waiting` isn't called: the alarm keeps its own clocks.
     - If this isn't the RingEnd that began the end, because Android has destroyed that service, it waits until `ending` is
       gone and then does what 6 does about the service. Nobody else would stop this one. The same for a "solved", "stop"
       or "snooze" that is ignored.
9. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt`. `finish`, `snooze`, `applyDismiss`,
   `armDeferredWakeCheck`, `reloadAlarm`, `stopAndRingNext`, `stopEverything` and `ringAgain` go; RingEnd has them.
   **The start, in this order:**
   1. Only a RESCUE, a SECOND_CALL and a start without an intent read the mirror first: `kindFor`, then the ring to
      carry on. Every other start reads nothing and asks nobody. Nothing set any more: T02's quiet way out; if
      `mirror.ended` is there, `finishSaving()` comes before `calls.refused` and the stop, because until everything is
      stored this clock is the only one. A ring in `RingingSession.storing` was solved, stopped or snoozed in this
      process: `finishSaving()`, and it is never carried on, whatever the mirror still says.
   2. `CrashGuard.ringOpened`, the foreground, the wake lock (T02).
   3. First volume, then the sound (T12).
   4. `RingingSession.begin`. The RESCUE is set, only then `calls.started(id)`.
   5. In this order: if `mirror.ringing` names another alarm, that ring was cut off. It goes into the queue
      (`RingStart.displaced`) before anything overwrites it, because it stands nowhere else. Not if it is in `storing`:
      then it is over, and only the note about it is late. Then this alarm out of the
      queue, and a test or a nap that has fired out of the list. Then `mirror.ringing` is this ring. Today all of it comes
      before the sound (E-72). A queued ring comes as a RESCUE and takes its kind from the queue, so
      `RingingSession.update` puts the kind right.
   6. Volume loop, `playing` into `RingState.sounding` (once true it stays so), the screen.
   7. The alarm, with `readUntilThere`; while the phone is locked each try only asks whether it still is. Once read:
      into `RingState.alarm` at once, then its own sound and the notification with its name, then, each in a coroutine
      of its own so that one that hangs doesn't hold up the other, the history and `rescheduleAll("fired")`. If that
      fails: log, `armNext(alarm)`.
   - Another alarm while one rings, or the same one again: as today (T02, T08).
   - Any start while an end is under way (`RingingSession.ending` is there), asked before step 1: the foreground again with
     the notification that is there, and `ringEnd.waitBehind`. Nothing else, and no look into the mirror on the main
     thread. The end stops the service for it too. Once step 4 of the end is done, every start is one of its own, also
     while 5 and 6 still run.
   - A start without an intent: `ringing` is carried on. Only `ended`: `finishSaving()`. Neither: it rings, as today.
   - A new ring that finds an old `ended`: first its steps 1 to 6, then `finishSaving()` for the old one.
   - `dismiss(context, reason)` and `snooze(context)` keep their parameters and put the start of the ring into the
     intent (`ring_started`, from `RingingSession`). Another start than the one that rings: ignored, log `END_IGNORED`.
     No ring at all: only `stopIfLatest` and `release`. CHALLENGE goes to `solved()`, everything else to
     `stopped(reason)`.
   - `RingFinishPlan` and `SnoozeOutcome` have no caller any more. They go from
     `app/src/main/kotlin/com/ultimatealarm/app/ring/RingPlans.kt`, with their tests in
     `app/src/test/kotlin/com/ultimatealarm/app/ring/RingPlansTest.kt`.
   - The service remembers the number of each start it has handled, for `stopIfLatest`. `stopSelf()` without a number
     stands nowhere any more.

**Killed at exactly this point.** In each line the process is gone right after the step. "Restart" is Android's, without
an intent, if it comes; "clock" is the RESCUE, at most 20 s later.

| After | On the disk | What follows | Silent or twice? |
|---|---|---|---|
| The last right answer, before the write | `ringing` | The ring comes back, same start | Rings again once more: the answer was never stored. Can't be avoided |
| `ringClosed`, before the write | `ringing`, no crash mark | The same, with the normal screen | The same |
| The write ran out of time or failed | `ringing` | Quiet now; step 5 writes the whole note again. Killed before that: rings again | Rings again; never silent |
| 1, before 2 | `ended`, the dismissal | Restart or clock: nothing set, `finishSaving` | No sound. Tomorrow's ring has been set since the start of this one |
| 2, before 3 | the same | The same; the waiting ring is set by `finishSaving` too | A waiting alarm comes up to 20 s later |
| 3 or 4 | the same, and the waiting RESCUE | The waiting alarm rings on time and finishes the old one afterwards | No |
| in 5, before the dismissal is carried out | the same | `finishSaving`, or any reschedule | A one-time alarm is set for tomorrow until then, at most 20 s |
| in 5, before the history | `ended` | `finishSaving` writes it | No |
| 6, service stopped, `ended` still there | `ended`, all else done | The next start of the service does it again; the same result | No: a check whose time is over isn't set. The history may count a snooze twice |
| Snooze: before it is stored | `ringing` | The ring comes back | Rings again |
| Snooze: stored, not set | `ringing` | The ring comes back; solving clears the snooze | Rings again |
| Snooze: set, before the write | `ringing`, SNOOZE | The ring comes back though it was snoozed | Rings again; the snooze merges or is cleared |
| Snooze: the write | `ended`, SNOOZE and its second call | `finishSaving`; it also sets an alarm that waits | Quiet until the snooze |
| `finishSaving` itself | as before it | The next start does it again | No |

Other things that can happen:

| What | What follows |
|---|---|
| Two taps on Snooze, or Snooze after the last right answer | The second one is ignored; one snooze is counted |
| The phone is turned, or another app is open | Nothing: none of this is in the screen |
| The phone restarts while it is ending | `ended` and the dismissal are on the disk, `ringing` and the event that rang are gone. So nothing counts as missed, before the first unlock neither, and the first reschedule after it carries the dismissal out |
| The alarms can't be read after a snooze | The snooze stays set. It is set once more from the row that was stored, and everything again after a minute |
| Android takes the service away during an end | Solved or stopped: the end goes on in the process, and the wake lock goes with its step 6. A snooze: the same if it works; if it fails, the ring comes back 5 s later, with its own start and history |
| Android starts a new service during an end | It sees the mark, makes no sound, and stops itself |
| The storage hangs | Quiet after half a second, and the ring is over half a second later. The service doesn't wait for it longer than 5 s. The last RESCUE stays until step 3 is done. Tomorrow's ring has been set since the start of this one |
| The same alarm comes due again in that half second | The ring that ends covers it |
| The permission for exact alarms is taken away | A snooze can't be set: it rings on. After solving the next ring can't be set either; the list says so (R-123) |
| Unlocked between start and end | The end asks anew, so the dismissal is carried out at once |
| The same alarm is edited while it rings | The edit stays. Only the state is stored |
| The storage is full | The write fails: quiet all the same; the reschedule may fail, then from memory and again after a minute |

Provides:

- For T28, T36, T43, T44, T51, T52 and T57:

  ```kotlin
  // com.ultimatealarm.app.ring, RingEnd.kt
  fun solved();  fun stopped(reason: DismissReason);  fun snoozed();  fun interrupted();  fun finishSaving()
  fun waitBehind(alarmId: Long?, kind: AlarmEventKind, onlyIfSet: Boolean)    // a start while an end is under way
  data class Ended(val ring: RingState, val at: Instant, val reason: DismissReason)
  private fun quiet(ended: Ended, next: RingingRecord?)                       // T52: after the silence. Must not wait
  private suspend fun saved(ended: Ended)                                     // T52: after the history
  private suspend fun snoozedRow(ring: RingState, now: Instant): Alarm?       // T28
  private fun pendingOf(ring: RingState, at: Instant): PendingDismiss?        // T28: the one place that makes it
  // RingingSession.kt
  RingState.snoozeFailed: Boolean = false       // the last snooze didn't work; false again at the next try
  RingState.sounding: Boolean = false           // this ring has been heard (AlarmPlayer.playing, T12)
  fun RingState.toRecord(): RingingRecord       // T28 adds its field here
  internal suspend fun readUntilThere(read: suspend () -> Alarm?): Alarm       // the tries every 5 s; T36 keeps them
  // com.ultimatealarm.app.scheduling
  suspend fun AlarmCoordinator.armNext(alarm: Alarm): Boolean                 // armNext(alarm.id, alarm.schedule, alarm.label)
  suspend fun AlarmCoordinator.armNext(alarmId: Long, schedule: AlarmSchedule, label: String): Boolean
  internal suspend fun AlarmCoordinator.storeSnooze(alarmId: Long, change: (Alarm) -> Alarm?): Alarm?   // throws if the storage fails
  @Serializable data class EndedRing(alarmId: Long, kind: AlarmEventKind, startedAtMillis: Long, eventId: Long? = null, endedAtMillis: Long, reason: DismissReason)
  ScheduleMirror.ended: EndedRing?;  ScheduleMirror.endRing(ended: EndedRing, pending: PendingDismiss?)   // throws if nothing was stored
  RestoreRearm.request(context: Context, after: Duration = 5 s)
  ```

- The steps of the start (1 to 7) and of the end (1 to 6) keep their numbers; T28 and T36 name them.
- Stored, key `ended`:
  `{"alarmId":3,"kind":"MAIN","startedAtMillis":…,"eventId":17,"endedAtMillis":…,"reason":"CHALLENGE"}`. Missing or
  unreadable: null, as before this task. An older version ignores it.
- For T44: a ring that has ended and isn't stored yet has `ended` and no `ringing`, so it isn't one that was stopped
  from outside.
- For T28: "off" goes into `applyPendingDismissals` through `saveState`; "delete" is a delete.
- For T36: before the first unlock, step 5 of the end and step 7 of the start get the copy. The tries every 5 s stay as
  the net under `ACTION_USER_UNLOCKED`.
- For T36, T44 and T52: in step 5 the alarm after a snooze is the row with the snooze in it, in every branch. Whoever adds
  a way to set it from somewhere else keeps to that.
- For T56: `silence()` takes 1004 away, `release()` is the place for the numbers a ring stands under.
- For tests: `RingEndTest.kt` has
  `class FakeHost : RingEnd.Host { var silent: Boolean; var unlocked: Boolean; var latest: Boolean; var released: Boolean; var rearmed: Duration? }`
  and `internal fun SchedulingRig.ringEnd(host: FakeHost = FakeHost(), appScope: CoroutineScope): RingEnd`, on the rig of
  T03. It is the only place in the tests that builds a RingEnd, those of T28, T36 and T44 included: T52 gives the
  constructor one more parameter, and then only this function changes.

Leave alone:

- `RingingActivity.kt`, `RingingScreen.kt`, everything under `ui/`: that the buttons go and the sentence "The snooze
  couldn’t be saved, so the alarm keeps ringing." are T25's and T51's.
- The rest of `RingPlans.kt`: `ringEndsLocked`, `MergedRingPlan` and `RingStart` are used as they are.
- `RingTransitions.kt`, `Alarm.kt`, `AlarmEntity.kt`: T20 changes the skip in this wave. Whoever is merged second
  follows the new name.
- `PlainRingingActivity` (T02) and the way a dismissal is checked: nobody but a solved challenge and the emergency stop
  may ask for one.
- The gap of 2 s between two alarms, and the order of the queue (ADR-023).
- `DirectBootStore.mutateList`: Android writes nothing to the disk when the text is the same, and the sound no longer
  waits for it (E-72).
- `WakeLocks.kt`: T02 has done what it needs. Its `release` is only called from `Host.release`.

Tests first: `RingEndTest` and the coordinator's with
`@RunWith(AndroidJUnit4::class) @Config(sdk = [35], application = Application::class)`, `runTest`, `SchedulingRig`: 27
October 2026, UTC. Alarm A, "Work", every day at 07:15, one that rings at 07:15 and ends at 07:16. The history is Room
in memory, or a `StatsDao` written in the test. `RingingSession.end()` in `@After`, and `storing` emptied. "The DAO never
answers" is `dao.hangs = true` (T03): every call waits, no thread does. A mirror that blocks needs `mirror.onCall` with a
latch and a real thread for `appScope`, otherwise the test blocks itself.

`app/src/test/kotlin/com/ultimatealarm/app/ring/RingEndTest.kt`, new. RingEnd doesn't exist today; build it first with
the order of today's `finish` and `snooze`, and see each fail that isn't a guard:

- `quietBeforeAnythingIsStored` (R-149): `dao.onCall` and `mirror.onCall` write down what happened: "endRing", then
  silence, then everything else. For solved, the emergency stop and a test. Today silence is last.
- `aDatabaseThatHangsDoesntKeepItSounding` (R-149): `dao.hangs = true`. Silent at once, and after 5 s `stopIfLatest`
  was asked.
- `aMirrorThatHangsDoesntEither` (R-149): every member of the mirror blocks, alarm 2 is in the queue. Silent after 0.5 s,
  `RingingSession.state` is null after another 0.5 s, a task posted to the main thread in between runs. The RESCUE of A
  stays set, also after 5 s. The latch opens: RESCUE of 2 is set, that of A is gone.
- `aMirrorThatThrows` (R-149): `mirror.failWrites = true` until `silence`, then false: silent at once, and after step 5
  `ringing` is null, `ended` was there, and the dismissal is carried out. Once more with `failWrites` true to the end:
  silent at once, nothing escapes, and `rearmLater` was asked for 60 s. `aLateWriteSparesTheNextRing`: `endRing` for
  alarm 1 while `ringing` names alarm 2: that stays.
- `aRestartBeforeTheUnlockDoesntRingItAgain` (R-149, R-150): locked, A is due in the list. `solved()`, stopped right
  after step 1: `missedRings(mirror.read(), mirror.ringing, …)` is null. Fails as long as `endRing` leaves the event that
  rang in the list.
- `killedRightAfterTheWrite` (R-149): `silence` throws a `Killed` and everything stops. A new coordinator and RingEnd on
  the same rig: `kindFor(1, RESCUE, true)` is null; `finishSaving()`: no sound, a one-time alarm is off and nothing is
  set for it; alarm A has MAIN on 28 October 07:15. The same after steps 3, 4 and in 5 (`dao.onCall`).
- `killedBeforeTheWrite`: `onCall("endRing")` throws it: `ringing` is there, `kindFor` says RESCUE. A guard.
- `theMarksGoFirst`: "ringClosed" comes before "endRing".
- `unreadableAtTheEnd` (E-11, R-150): A has been read, then `dao.fail = true`; solved: MAIN 28 October 07:15 and
  SECOND_CALL 07:16:30, `rearmed` is 60 s. Today nothing is set. `aOneTimeAlarmIsntSetAgain`: the same with a one-time
  alarm: nothing is set.
- `aSnoozeIsQuietOnlyOnceItIsSet` (R-151): snoozed: when `silence` is called, SNOOZE 07:26 and its second call are set.
- `aSnoozeOutlivesABrokenDatabase` (R-150, R-151): snoozed, and from `mirror.onCall("endRing")` on `dao.fail = true`. At
  the end SNOOZE 07:26 and SECOND_CALL 07:27:30 are still set and in the mirror, and `rearmed` is 60 s. The same with
  `dao.hangs = true`, after 5 s. Fails if the way out of step 5 takes `onDismissed` after a snooze: then only tomorrow's
  ring is set.
- `aKilledSnoozeSetsTheWaitingAlarm`: alarm 2 in the queue, snoozed, killed after step 1. `finishSaving()` on a new
  RingEnd: RESCUE of 2 is set, SNOOZE 07:26 stays. Once more with `dao.fail = true`: the same.
- `aSnoozeThatFailsAfterTheServiceIsGone` (R-151): `dao.hangs = true`, `snoozed()`, `interrupted()`. After 5 s
  `RingingSession.state` and `ending` are null, RESCUE is at most 5 s ahead, `ringing` is there, `ringClosed` wasn't
  called. Fails if `interrupted` only says "an end is under way": then the session goes on ringing without a sound. With a
  database that answers after 2 s: SNOOZE 07:26, no `ringing`, `released` is true.
- `aSnoozeThatCantBeSetRingsOn` (R-151), for `dao.fail`, `failSchedule`, `allowed = false`, no row, and `dao.hangs`
  (after 5 s): never silent, `snoozeFailed`, `RESCUE` stays. Then `solved()`, and in a second run
  `stopped(ESCAPE_LONG_PRESS)`: silent, and nothing but tomorrow's ring is set. Then the same with a second `snoozed()`
  that works: `snoozeFailed` is false.
- `aSlowSnoozeNeverComesAfterTheEnd` (R-151): `dao.hangs = true`, `snoozed()`. 5 s later the alarm rings on; `solved()`;
  then `dao.hangs = false`, which lets the waiting calls go on: no snooze in the row, no SNOOZE set, a one-time alarm is
  off.
- `noSnoozesLeft`: 3 of 3: rings on, `snoozeFailed` false.
- `theAlarmIsReadUntilItIsThere` (E-28): `readUntilThere` with a read that throws, one that never answers, one that says
  null, then the alarm: it comes back after 15 s, and the fifth read never happens. Today there is one try.
- `snoozeAfterSolvingDoesNothing` (E-16, R-151): `solved()`, `snoozed()` in the same moment: the alarm is off or set for
  tomorrow, no SNOOZE. `twoTapsAreOneSnooze`: `snoozeCount` is 1, the history has 1.
- `aNewStartKeepsTheService` (E-23, R-142, R-152): `latest = false`: `released` is false. `aRescueOfAnotherAlarmStays`:
  RESCUE of alarm 2 in 15 s: still set after the end of 1; one in an hour isn't.
- `aServiceThatIsGoneLetsTheWakeLockGo` (R-142): `solved()`, `interrupted()`, `latest = false`, because Android says no
  for a service it has destroyed: `released` is true. And `interrupted()` while nothing rings: `released` is true.
  `interrupted()` after an end that has released: not a second time.
- `aServiceStartedDuringAnEndStopsItself`: a second RingEnd with its own FakeHost on the same rig: `solved()` and
  `interrupted()` on the first, `waitBehind(null, MAIN, false)` on the second: at the end the second is `released`.
- `theWaitingAlarmComes` (R-152): alarm 2 in the queue, its second call set: RESCUE in 2 s, before `RingingSession.state` is null.
  `waitBehind(2, MAIN, false)` while step 1 waits, and once more right before step 4: RESCUE of 2 is set each time, and
  its SECOND_CALL went only after it was in the queue. And `waitBehind(2, SECOND_CALL, true)` with an open second call for
  a snooze: the queue has alarm 2 as SNOOZE.
- `aRefusedStartDuringAnEndLeavesNoClock` (R-144): `lastBoot` 1, nothing in the mirror for alarm 5, its RESCUE set 20 s
  ahead as RescueReceiver does. `solved()`, `waitBehind(5, RESCUE, true)`: no RESCUE for 5 is set at the end, and the
  queue is empty.
- `theSameAlarmDuringItsEndIsCovered`: `solved()`, `waitBehind(1, MAIN, false)`: the queue is empty, no RESCUE for 1 is
  left at the end.
- `theCheckIsSetWithItsName` (R-403): A with "Are you up?" after 5 minutes: WAKE_CHECK 07:21 with "Work". With the phone
  locked: from the mirror, with the name. After a test: none. `finishSaving` at 07:22: none.
- `beforeTheFirstUnlock`, a guard: locked: `consumeFired`, a pending dismissal, no look into the database.
  `unlockedMeanwhile`: `locked` true, `unlocked = true`: the dismissal is carried out.
- `interruptedIsNoEnd`, a guard: RESCUE in 5 s, `ringing` stays, `ringClosed` wasn't called.

`app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinatorTest.kt`:

- `aRingNeverOverwritesWhatCouldntBeRead` (R-126): a row with a `planJson` that can't be read, `{"type":"JUGGLING"}`.
  Once a pending dismissal and `rescheduleAll`, once `storeSnooze(1) { RingTransitions.onSnoozed(it, now) }`: `planJson`
  in the DAO is the same text, and the state has changed (off; snoozed, count 1). With `save` it would be Math: that is
  how it fails today.
- `anOldDismissalSparesTheSnooze` (R-104, R-149): a daily alarm at 07:00, a pending dismissal of its ring the day before.
  At 07:01 `storeSnooze(1) { RingTransitions.onSnoozed(it, now) }`, `armNext(row)`, `rescheduleAll("unlocked")`: SNOOZE is
  still set, and nothing is pending. It fails as long as the dismissal is carried out after the snooze. `dao.fail = true`:
  `storeSnooze` throws, and the dismissal is still pending.
- `anEditDuringTheRingStays`: the label is changed after the ring began; dismissed: the new label is there.
- `armNextNeedsNoDatabase`: `dao.fail = true`: MAIN, PRE_ALARM, SECOND_CALL for A, in the mirror too; a second alarm's
  entries are untouched. `armNextTakesAwayWhatIsOver`: a one-time alarm that is off: false, nothing set.
  `armNextSaysIfItFailed`: `allowed = false`: false. While a `rescheduleAll` hangs in the DAO (`dao.hangs = true`): it
  still works.
- `theFakeMirrorBehavesLikeTheRealOne` (T03): also `endRing`, `ended`, each thing that `endRing` takes out and what it
  leaves (a second call that isn't due, the event of another kind); and `ended` is null for `{`.

`app/src/test/kotlin/com/ultimatealarm/app/scheduling/RestoreRearmTest.kt`: `itCanComeLater`: `request(context, 60 s)`:
the clock in `ShadowAlarmManager` is 60 s ahead; without the parameter 5 s.

`app/src/androidTest/kotlin/com/ultimatealarm/app/AlarmFiresTest.kt`, on all four versions:

- `anAlarmDueWhileAnotherEndsStillRings` (R-152): a ring of −22; on the main thread in one go `dismiss` and
  `RingingService.ring(−23)`, ten times, each time a few milliseconds further apart (0 to 45). −23 rings within 20 s
  every time. Write down whether it fails today; the finding was only read in the code.
- `theSoundWaitsForNoStorage` (E-72): a thread holds `DirectBootStore.locked` for 4 s; `RingingService.ring(−24)`:
  `activePlaybackConfigurations` has a player with `USAGE_ALARM` within 3 s. Today the start waits for the lock before the sound.
- `aRingIsHeard` (T12) also asks for `RingingSession.state.value!!.sounding`.
- `aRestartAfterAnEndIsSilent` (R-149): `endRing(…)` in the mirror, then a start without extras: nothing rings for 10 s,
  and `ended` is gone. Today it rings as alarm −1.
- `dismissClearsRescuesArmedForAnyAlarm` and the other tests stay, as guards.

`app/src/androidTest/kotlin/com/ultimatealarm/app/RingFallbackTest.kt`, on all four versions:

- `theAudibleNotificationGoesWithTheRing`, a guard, because `stopEverything` does it today: −24 rings,
  `Notifications.postFallbackFullScreen(context, title, −25, TEST)`, then `dismiss`: within 5 s
  `Notifications.fallbackPosted(context)` is false.
- `anotherAlarmIsHeardAfterTheServiceWasStopped` waits up to 5 s for −28 in the queue, in place of looking once: the
  queue is written after the sound now. The other tests stay as they are, as guards.

Check by hand:

1. **Killed in that moment.** A daily alarm and a one-time one. Solve it by hand, or use `stop_ring`, and let a loop
   wait for `RING_ENDED` in the log, then `kill_app` (`scripts/e2e-lib.sh`). It ends the app's own process by its pid;
   without root that is a crash (T09), so use an image with root, or the plain screen may be part of what you see. 30 s of
   silence with `expect_silence 30`, one `RING_START` only, `adb shell dumpsys alarm` has tomorrow's ring of the daily one
   and none of the other. Five times each. `adb` needs a moment, so the kill often comes when everything is stored: the
   order is proven by `RingEndTest`, this shows the outcome. Write down how often `ended` was still there (`END_FINISHED`
   in the log). Whoever looks for the sound by hand, in `adb shell dumpsys audio`: `state:started` with `USAGE_ALARM`, on
   Android 8 with `usage=4`. The scripts use `ALARM_PLAYER` for both (T01).
2. Two alarms in the same minute, solved quickly: both ring, tomorrow's rings of both are set, nothing rings in the two
   minutes after.
3. Snooze for 1 minute: it gets quiet when `SNOOZED` is in the log, not before, and rings again. In between `kill_app`:
   it still rings.
4. Take away the permission for exact alarms during a ring (`adb shell appops set <app id> SCHEDULE_EXACT_ALARM deny`,
   only on API 31), tap Snooze: it rings on. Android may end the app and take its clocks away at this. Then the step
   shows nothing: say so, `aSnoozeThatCantBeSetRingsOn` covers it. Give the permission back afterwards.
5. With a PIN, after `adb reboot` and without unlocking: ring, solve, silence; unlock: the one-time alarm is off.
6. `crash.sh` and `second-call.sh` are green as before.

What an emulator can't show: how long the silence takes on a slow phone with a full storage. The two limits hold it at
half a second and 5 s; nobody can check more before 1.0.

Documents: only this brief. For T58 to collect, `CHANGELOG.md`: "After the last right answer it is quiet at once." and
"The next ring is set even if the alarms can't be read."

Done when:

- `RingEndTest` shows the order of an end for solved, stopped and snoozed, a kill after each step of it, and that a snooze
  is still set when the database fails after it (`aSnoozeOutlivesABrokenDatabase`).
- Each test above was seen to fail for the reason it gives, or is named here as a guard.
- Step 1 by hand was done ten times, and the pull request has the table: killed when, silent yes or no, what was set.
- `grep -rn "repository.save(" app/src/main/kotlin/com/ultimatealarm/app/ring app/src/main/kotlin/com/ultimatealarm/app/scheduling`
  finds only `AlarmCoordinator.save`.
- `grep -rn "stopSelf()" app/src/main/kotlin/com/ultimatealarm/app/ring` finds nothing.
- The pull request touches no file that isn't named here.

Found on the way:
