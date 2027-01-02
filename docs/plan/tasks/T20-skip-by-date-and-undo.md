# T20 A skipped day stays skipped, and a deleted alarm can come back

Status: open · Wave: 3 · Depends on: T03, T06, T08, T09, T11 · Size: medium

Goal: Someone who skips tomorrow's alarm and flies west isn't woken by it after all. And the app can bring back an alarm that
was deleted, complete and armed. The button for that comes in T53.

Answers: E-57. Requirements: R-100, R-103, and of R-126 the part about "Skip next" and Undo.
Partly: U-04 (bringing back is built here; the message with "Undo" is T53's, and "Delete" leaves its place beside "Skip next" in
T24 and T33). E-68 (the rule is built here; T28 calls it).

Design: none. Nothing on a screen changes. `docs/design/spec.md`, "Alarm list", says what T33 shows of a skip.

Decided here:

- A skip is a date: the day the alarm is set for, in the zone the phone is in. ADR-055 has the reasons.
- A day is skipped only if it **is** that date. "Every ring up to that day" would also lose rings when the clock is set back.
- A skip that is over stays stored and does nothing. Nobody clears it. Clearing it at the end of a ring would be wrong from T28 on:
  an alarm that is solved before its time gets today's date as its skip, and must not ring again at its time.
- An alarm that is brought back is the whole row with its old id: every setting, its skip, on or off. So the history still belongs to
  it. A wake-up check that was still to come doesn't come back; the person is awake and holds the phone.
- If the alarm's time has passed in between, it rings the next time it is set for, as if it had been saved now.
- Only the alarm deleted last can come back, and only until the app's process ends. It isn't stored: a deleted alarm should be gone.
- The deleted alarm is forgotten only once it is armed again. If arming fails, the same button can try again.
- Skipping, not skipping and bringing back change only the state of an alarm. If part of it couldn't be read (T06), that part stays as it
  is on the disk, and the alarm stays in `damaged`. `save` would write Math over it. Switching on or off still goes through `save`: R-126
  says that the person has looked at it then.
- `AlarmRepository.save` stays as it is: an id that isn't stored is never inserted. A ring saves its alarm when it ends. If that could
  insert, an alarm deleted during its own ring would be there again the next morning.

Change:

1. `domain/src/main/kotlin/com/ultimatealarm/domain/schedule/AlarmSchedule.kt`
   - `val skipDate: LocalDate? = null` takes the place of `skipUntil`. In the KDoc: `@property skipDate the alarm doesn't ring on this
     local date (skip-next, R-103); a date that is over does nothing.`

2. `domain/src/main/kotlin/com/ultimatealarm/domain/schedule/NextFireCalculator.kt`
   - New `fun nextDate(schedule, now, zone): LocalDate?`: today's loop of `nextOccurrence`, but it returns the date, and the skip test
     becomes `if (date == schedule.skipDate) continue`.
   - `nextOccurrence` is `nextDate(…)?.let { resolve(it, schedule, zone) }`. `nextFire`, `nextPreAlarm` and `resolve` stay.
   - New `fun openSkip(schedule, now, zone): LocalDate?`: `skipDate`, if the alarm is on, has that weekday among its days (or has no
     days), and `resolve(skipDate)` is still after `now`. Otherwise null.

3. `domain/src/main/kotlin/com/ultimatealarm/domain/model/RingTransitions.kt`
   - `skipNext(alarm: Alarm, date: LocalDate)` stores the date.
   - `onDismissed` no longer touches the skip.
   - New `fun onRingStarted(alarm: Alarm, kind: FireKind): Alarm`: for `FireKind.MAIN` the alarm with `snoozeCount = 0`, for any other
     kind unchanged. Nothing calls it yet. T28 does.

4. `domain/src/main/kotlin/com/ultimatealarm/domain/model/AlarmDraft.kt` (from T06; nothing but its test calls it before T24)
   - `DraftSkip(val epochDay: Long, val hour: Int, val minute: Int, val days: Set<DayOfWeek>)` in place of `untilMillis`.
   - `fun withSkip(date: LocalDate?): AlarmDraft`, in place of the `Instant`. `of` and `toAlarm` follow. `keepsSkip` and `skipRemoved`
     keep their names and their meaning.

5. New: `app/src/main/kotlin/com/ultimatealarm/app/data/Migrations.kt`, `val MIGRATION_2_3: Migration`, an
   `object : Migration(2, 3)` with `migrate(db: SupportSQLiteDatabase)`:
   - `ALTER TABLE alarms ADD COLUMN skip_date TEXT`, without a default.
   - Read `id, skipUntilMillis` of every row where `skipUntilMillis IS NOT NULL` into a list first, then write for each
     `Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()` with bound values.
   - `UPDATE alarms SET skipUntilMillis = NULL`.
   - The zone is the phone's at the moment of the update, because the old value doesn't say where it was set. Android runs the
     whole step in one transaction, so it happens completely or not at all.

6. `app/src/main/kotlin/com/ultimatealarm/app/data/AlarmEntity.kt`
   - `@ColumnInfo(name = "skip_date") val skipDate: String? = null`, for example `2026-10-29`.
   - `skipUntilMillis` stays, with the comment `Always null since version 3, where skip_date took its place. Room refuses a table with a
     column the entity doesn't name, and dropping it would mean copying the table that holds every alarm.`

7. `app/src/main/kotlin/com/ultimatealarm/app/data/AppDatabase.kt`: `version = 3`. The automatic step from 1 to 2 stays. The build writes
   `app/schemas/com.ultimatealarm.app.data.AppDatabase/3.json`; commit it. `1.json` and `2.json` don't change.

8. `app/src/main/kotlin/com/ultimatealarm/app/di/AppModule.kt`: `.addMigrations(MIGRATION_2_3)` on the builder of the database. Never add
   `fallbackToDestructiveMigration`: it would delete every alarm in place of failing.

9. `app/src/main/kotlin/com/ultimatealarm/app/data/AlarmMapper.kt`: `skipDate` both ways. A text that isn't a date is read as no skip, so the
   alarm rings, and `onLoss("skip_date")` (T06) is called, so the alarm counts as damaged like with any other part. `toEntity` leaves
   `skipUntilMillis` out.

10. `app/src/main/kotlin/com/ultimatealarm/app/data/AlarmRepository.kt`
    - `delete(id)` reads the row first, deletes it, and then keeps it for `restore`. It keeps the row itself, not only the alarm made from
      it, because of an alarm that couldn't be read in full only the row has everything. `lastDeleted` is the alarm of that row. A second
      call for a row that is gone keeps what is there.
    - New `suspend fun restore(): Alarm?`, under a `Mutex` of its own, so that two taps at once can't insert twice: null if `lastDeleted` is
      null; otherwise it inserts the row with its old id, if none with that id is there, and returns the alarm.
    - New `fun forgetDeleted(id: Long)`: empties `lastDeleted` if it has this id.
    - `saveState(alarm)` (T06) stores the skip as `skipDate`, and the alarm that `all()`, `observe()` and `get(id)` make from a row they can't
      read in full takes its skip from there, read as in step 9. Without this a ring of such an alarm would lose its skip.
    - `replaceAll` goes, and `AlarmDao.deleteAll` stays unused where it is. Nobody calls `replaceAll`, and it would take every alarm away
      without cancelling what is armed.

11. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/MainViewModel.kt`, in the form T03 gave it (`appScope.keepGoing`)
    - Skipping goes through T08's `suspend fun AlarmCoordinator.changeState(alarmId: Long, change: (Alarm) -> Alarm?)` in place of `save`. `change`
      gets the row as it is now, not the copy the list may have held for minutes, so a skip never brings an old snooze back. Null means "store
      nothing", but the alarm is armed again all the same: a second tap sets what the first one stored and couldn't set.
    - `skipNext(alarm)`: `change` gives null if the row has an open skip, so that a second tap never skips two days, or has no next ring;
      otherwise `RingTransitions.skipNext(row, nextDate)`. It succeeds with the alarm's id each time.
    - `clearSkip(alarm)`: `change` sets `skipDate = null`. `setEnabled` stays with `save` and sets `skipDate = null` where it sets
      `skipUntil = null` today.
    - New, both below. `restore()` puts the row back, calls `AlarmCoordinator.rescheduleAll("restore")`, and only then `forgetDeleted`, all in one
      `keepGoing("RESTORE_FAIL")`. So the alarm is armed even if the app is left in that second. No `save`: the row is complete already.

12. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmListScreen.kt`: "Undo skip" shows if
    `NextFireCalculator.openSkip(alarm.schedule, now, zone) != null`, otherwise "Skip next".
    `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmEditScreen.kt`: `skipDate = null` in place of `skipUntil = null`. So saving in the editor still
    takes a skip away, as today. T24 keeps it.

13. `docs/review/tools/seed.py`, which fills the emulator with sample alarms: in `BASE` `skip_date=None` in place of `skipUntilMillis=None`, and
    "Medicine" gets `skip_date` with tomorrow's date as text. An old sample database is not affected: it is migrated.

Any other code or test that still says `skipUntil` follows the new name. The compiler finds them all. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/` has none.

Provides:

```kotlin
// com.ultimatealarm.domain.schedule
AlarmSchedule.skipDate: LocalDate?
NextFireCalculator.nextDate(schedule: AlarmSchedule, now: Instant, zone: ZoneId): LocalDate?   // the day nextOccurrence rings on; ignores a snooze
NextFireCalculator.openSkip(schedule: AlarmSchedule, now: Instant, zone: ZoneId): LocalDate?   // the skipped day while its ring is still ahead
// com.ultimatealarm.domain.model
RingTransitions.skipNext(alarm: Alarm, date: LocalDate): Alarm
RingTransitions.onRingStarted(alarm: Alarm, kind: FireKind): Alarm
AlarmDraft.withSkip(date: LocalDate?): AlarmDraft
// com.ultimatealarm.app.data
val MIGRATION_2_3: Migration
AlarmRepository.lastDeleted: Alarm?;  suspend fun AlarmRepository.restore(): Alarm?;  fun AlarmRepository.forgetDeleted(id: Long)
// com.ultimatealarm.app.ui.main
MainViewModel.restore(): Deferred<Result<Long?>>     // the id; null: nothing to bring back
MainViewModel.lastDeleted: Alarm?                    // for "Alarm 07:15 deleted"
```

- "Is it skipped?" is always `openSkip(…) != null`, never `skipDate != null` (T24, T29, T33, T36). The editor of T24 opens its draft with
  `withSkip(null)` if `openSkip` is null, because a skip that is long over stays stored.
- `onRingStarted` and the skip that outlives a dismissal are for T28, T36 and T55. `restore` and `lastDeleted` are for T53.
- The backup file holds no skip and doesn't change.

Leave alone:

- `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt` and its `AlarmCoordinatorTest.kt`: T19 changes them at the same time. `changeState` and its
  own tests are there since T08.
- The button "Undo", its message and its 10 s: T53. "Skips tomorrow", "Don’t skip": T33 and T24.
- `snoozeCount` and `snoozedUntil` in `MainViewModel.setEnabled` and in the editor: T28.

Tests first. In the samples the alarm rings every day at 07:00 unless it says otherwise.

- `domain/src/test/kotlin/com/ultimatealarm/domain/schedule/NextFireCalculatorTest.kt`
  - `skippedDayStaysSkippedAfterAFlightWest` (R-103, second sentence). Skip 3 March 2026, now 2 March 12:00 in New York. In Los Angeles the
    next ring is 4 March 07:00. To see it fail, write it first with today's `skipUntil` = 3 March 07:00 New York: then it is 3 March 07:00
    Los Angeles. In the same test New York and Tokyo give 4 March; they do today, too, and are guards.
  - `skippedDayIsOnlyThatDay`. Skip 3 March, and the clock has been set back to 1 March 08:00 (UTC): the next ring is 2 March 07:00, and
    from 2 March 08:00 it is 4 March 07:00. Today the first is 4 March, because everything up to the skipped moment is skipped.
  - `skipNextSkipsExactlyOne` (R-103, first sentence) gets `skipDate = 2026-03-02`; the result stays. A guard.
  - `openSkipEndsWithItsRing`: skip 3 March; open at 06:59 that day, null at 07:00; null if the alarm is off; null if it repeats only on
    Mondays (3 March is a Tuesday). New.
- `domain/src/test/kotlin/com/ultimatealarm/domain/schedule/NextFirePropertyTest.kt`: `skipNextAdvancesPastSkippedOccurrence` takes the date from `nextDate`. A guard over
  many zones, clock changes included.
- `domain/src/test/kotlin/com/ultimatealarm/domain/model/RingTransitionsTest.kt`
  - `dismissClearsSnoozeAndConsumedSkip` becomes `dismissClearsSnoozeAndLeavesTheSkip`: a skip of today and one of tomorrow are both still
    there. Today the first is cleared.
  - `aRingAtItsOwnTimeHasAllSnoozesAgain`: three snoozes allowed, `snoozeCount = 3`: after `onRingStarted(…, MAIN)` the count is 0 and
    `snooze.canSnooze(0)` is true; with `SNOOZE` the alarm is unchanged. New; the caller is T28's.
- `domain/src/test/kotlin/com/ultimatealarm/domain/model/AlarmDraftTest.kt`: T06's tests of `keepsSkip` and `skipRemoved` with a date (R-103, third sentence): same time and
  days keep it, another minute or another day removes it, and changing back brings it back. Guards of the rule; the editor uses it from
  T24 on.
- `app/src/test/kotlin/com/ultimatealarm/app/data/AlarmMapperTest.kt`: the round trip has `skipDate = LocalDate.of(2026, 10, 29)` (R-100). New:
  `anUnreadableSkipIsNoSkip`, with the text `29.10.2026` in the row: no skip, and `onLoss` heard `skip_date` once (R-126).
- `app/src/test/kotlin/com/ultimatealarm/app/data/AlarmRepositoryTest.kt`
  - `savingAnIdThatIsNotStoredInsertsNothing`, a guard: it passes today and has to go on.
  - `saveStateStoresTheSkippedDate`, with T06's repository whose `map` throws for id 1: `saveState` with the skip 29 October 2026 puts
    `2026-10-29` into `skip_date` and leaves `planJson` and `skipUntilMillis` as they were; `get(1)` then has that skip. Leave `saveState` as it
    was first and see it fail: `skip_date` stays NULL.
- New: `app/src/test/kotlin/com/ultimatealarm/app/data/UndoTest.kt`, with `SchedulingRig` from T03 (it starts on Tuesday, 27 October 2026, 06:30 UTC) and a `MainViewModel` built as
  in `MainViewModelTest`. The alarm: 06:45 on Tuesday and Thursday, skip 29 October, gentle wake 10 min, and no setting at its default. To prove
  that, compare its entity with that of `Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0)))`: every column but `id`, `enabled`, `snoozedUntilMillis` and
  `skipUntilMillis` differs. Everything in this file fails today, because there is no `restore`.
  - `bringsBackTheWholeAlarmArmed`: note the row and everything in `rig.scheduler.armed`; delete: nothing of this alarm is armed; restore: the
    same row with the same id, and the same armed events, the second call of T08 included.
  - `leavingInBetweenStillArmsIt`: restore, and clear the view model's store as soon as `rig.mirror.onCall` reports "pendingDismissals", which
    is between storing and arming. It is armed. See it fail once with `viewModelScope` in place of `appScope`.
  - `aDamagedAlarmComesBackAsItWas` (R-126): `planJson` is `{"kind":"x"}`. Delete and restore: the same text, and the id is in `repository.damaged`.
    See it fail once with `save` in place of `rescheduleAll`: then the text is Math's, and `damaged` is empty.
  - `aSecondTapDoesNothing`: two calls at once, then a third: one alarm, and the third succeeds with null.
  - `aFailureCanBeTriedAgain`: `rig.scheduler.failSchedule = true`: the result is a failure; set it back, call again: armed, and there once.
  - `onlyTheLastOne`: delete two: the second comes back, then null.
  - `anAlarmThatWasOffComesBackOff`: in the list, and nothing armed.
- `app/src/test/kotlin/com/ultimatealarm/app/ui/main/MainViewModelTest.kt`: `skippingTwiceSkipsOneDay`: `skipNext` with the alarm, then with the alarm as it is stored now: one
  `skipDate`, the same as before. Today the second tap skips one more day. In the same file:
  - `skippingKeepsWhatCouldntBeRead` (R-126): the alarm with that `planJson`: `skipNext`, then `clearSkip`. After each the text is unchanged and
    the id still in `damaged`; the skip is there, then gone. Today the first tap writes Math. `setEnabled` afterwards writes Math and empties
    `damaged`, a guard.
  - `skippingChangesNothingElse`: the list's copy has no snooze, the row has one until 06:40: after `skipNext` the row still has it, and
    SNOOZE 06:40 is set. Today it is gone.
  - `aSkipThatCouldntBeSetCanBeTriedAgain`: `rig.scheduler.failSchedule = true`: a failure, the skip is stored. Set it back, the same tap: the
    next ring is set, for the day after the skipped one.
  - `aSkipEndsTheSecondCall`, a guard for T08: at 20 s after its time, with an open second call, `skipNext`: no SECOND_CALL for that ring.
- `app/src/androidTest/kotlin/com/ultimatealarm/app/MigrationTest.kt`. Both set the zone with `TimeZone.setDefault` to New York and put it back in a `finally`.
  - `v2ToV3TurnsTheSkippedMomentIntoItsDay`: three rows in version 2: id 7 with a skip of 29 October 2026 22:30 New York, which is 30 October
    in UTC; id 8 without a skip; id 9 with a skip, a snooze, a label and a registered code. Afterwards `2026-10-29`, NULL and the right date,
    `skipUntilMillis` is NULL in all three, and every other column is what it was. Then open the file with
    `Room.databaseBuilder(…).addMigrations(MIGRATION_2_3)` and read all three through `AlarmRepository.all()`.
  - `v1ToV3KeepsEveryAlarm`: the row of the existing test from version 1 to 3, in one go.
  - The existing test of 1 to 2 stays.
- `app/src/androidTest/kotlin/com/ultimatealarm/app/DatabaseTest.kt`: `aDeletedAlarmComesBackWithItsId`: save two, delete the first, `restore`: same id, equal alarm, and the
  next new alarm gets a higher id. The fake can't prove that Room takes an id that was used.

Check by hand:

- **An update with a skip.** Build `main` without this task and install it. Save an alarm for every day, tap "Skip next". Note the next alarm in
  `adb shell dumpsys alarm` ("Next alarm clock information"). Install this build over it with `adb install -r`. The list still says "Undo skip",
  and the next alarm is the same. Then look at the log for a database error: `adb logcat -d | grep -i "migration\|sqlite"` shows none.
- **A flight.** In the phone's settings choose the zone New York, skip the next ring, then choose Los Angeles. The next alarm in
  `dumpsys alarm` is the day after the skipped one, in both.
- `python3 docs/review/tools/seed.py list`, open the app: "Medicine" has "Undo skip".

Documents: this brief. `docs/SPEC.md` and the decision are written already. For T58 to collect, in the pull request: "A skipped alarm stays
skipped when you travel to another time zone."

Done when:

- All tests above are green, and the flight and the clock set back were each seen to fail first.
- `git diff --stat app/schemas` shows one new file, `3.json`, and no other change.
- The update by hand kept the skip and the next alarm, and the pull request shows both lines of `dumpsys alarm`.
- `grep -rn "skipUntil" app/src/main domain/src/main` finds only `skipUntilMillis` in `AlarmEntity.kt` and `Migrations.kt`.

Found on the way:
