# T03 Saving finishes even if you leave, and says so if it fails

Status: open · Wave: 1 · Depends on: none · Size: medium

Goal: An alarm you saved is set, even if you leave the app in that second. If storing or setting it fails, the editor
stays open and says "Saving didn’t work. Try again." instead of crashing, and the app keeps trying by itself until
every alarm in the list is set.

Answers: E-04, E-41, Q-20. Requirements: R-124, R-125; it touches R-120, R-144 and R-503.

Design: none. The message is today's kind of short message (a Toast). Its place above Save comes with T41.

Decided here:

- **`AlarmCoordinator` closes the gap, not its callers.** From storing to setting is one piece that can't be cancelled.
  A rule for callers alone would be forgotten by the next one.
- **The coordinator itself tries again when setting fails:** at once, 10 s and 60 s after the failure, for every caller,
  also when the person has left. An alarm in the list has to be set, and a message alone doesn't set it.
- (seen) If an alarm was stored but not set, the editor says "Saving didn’t work. Try again.", although the app may set it
  a moment later. Trying again uses the same stored alarm, so it isn't there twice.
- (seen) The same message comes when a switch, "Skip next", "Don’t skip" or deleting in the list fails. The list shows
  what is stored, so the switch stands as before.
- (seen) "Importing didn’t work. Try again." if an import stops halfway. What it had stored by then stays, and is set.
  Running the same import again adds only what is missing (`BackupCodec.newOnly`). The same message comes if everything was
  stored and only setting fails; the app then keeps trying by itself, as after Save.
- A missing permission for exact alarms is no failure. The alarm is stored, `AndroidAlarmScheduler` logs it, and the list
  has its warning (R-123). Blocking Save would only lose what was entered.
- Deleting removes the row first and then what is set for it. Today it is the other way round, and a row that can't be
  deleted stays in the list without being set. Stopped in between, a deleted alarm rings once more, which is the safe side.
- If the app is ended by Android or "Force stop" between storing and setting, the next start sets it, as today
  (`UltimateAlarmApp.rearmOnStart`). Nothing here can do more.

Change:

Two commits. The first adds the interface, the test helpers and the guards, and changes no behaviour. The second does
the rest.

**First commit**

1. New: `app/src/main/kotlin/com/ultimatealarm/app/scheduling/ScheduleMirror.kt`, the interface in front of
   `DirectBootStore`, with exactly the members under "Provides". No member has a default body: whoever adds one later must
   add it to the test double too, or nothing compiles.
2. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/DirectBootStore.kt`: `class DirectBootStore(context: Context) :
   ScheduleMirror`, with `override` at each member. `write`, `mutate` and the two list functions return Unit now (a
   failed `commit()` was never looked at). File name, keys and stored form stay. `MirroredEvent`, `RingingRecord`,
   `enqueueRing(queue, record)` and `nextQueuedRing` stay in this file. Receivers, services and notifiers that build a
   `DirectBootStore(context)` themselves go on doing so.
3. New: `app/src/main/kotlin/com/ultimatealarm/app/di/MirrorModule.kt`:

   ```kotlin
   @Module
   @InstallIn(SingletonComponent::class)
   interface MirrorModule {
       @Binds fun mirror(store: DirectBootStore): ScheduleMirror
   }
   ```

   `AppModule.mirror` keeps giving the one `DirectBootStore`, so both types are the same object.
4. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt` and `AppModule.coordinator`: the parameter
   `mirror` has the type `ScheduleMirror`. `ExtrasViewModel` too.
5. New test helpers, all in `app/src/test/kotlin/com/ultimatealarm/app/`: `scheduling/FakeMirror.kt`,
   `scheduling/SchedulingRig.kt` (with `FakeScheduler`) and `data/FakeAlarmDao.kt`, as under "Provides".

**Second commit**

6. New: `app/src/main/kotlin/com/ultimatealarm/app/core/AppScope.kt`: the qualifier and `keepGoing`. It is a plain
   `async` in the scope it is called on, and the tap calls it directly. No `CoroutineStart.UNDISPATCHED`: the work would then
   begin on the main thread, and `read()` of an import would read a file there. It catches every error, logs it under `event`
   and hands it back in the `Result`.
7. `app/src/main/kotlin/com/ultimatealarm/app/di/AppModule.kt`: `@Provides @Singleton @AppScope fun appScope():
   CoroutineScope` = `SupervisorJob() + Dispatchers.IO` and a `CoroutineExceptionHandler` that logs `APP_SCOPE_FAIL`.
   Nobody ever cancels it. `coordinator` takes it as a parameter and passes it on as `retryScope`.
8. `AlarmCoordinator`:
   - A last constructor parameter `private val retryScope: CoroutineScope = CoroutineScope(SupervisorJob() +
     Dispatchers.IO)`. The default is there because `AlarmFiresTest` builds coordinators of its own, and T01 has that file
     in this wave. It tries again as well, so leaving it out is harmless.
   - Today's body of `rescheduleAll` moves into `private suspend fun arm(reason: String)`, unchanged but for its last step:
     `onChanged()` (widget and tile) is called inside `runCatching` and logged as `SURFACES_FAIL`, in all its places.
     Otherwise a widget that can't be drawn would make a save look failed.
   - `rescheduleAll(reason)` runs `arm` in `withContext(NonCancellable)`. If it works, a series of tries that is still
     waiting is ended, because everything is set now. If it throws, a new series is started and the error goes on to the
     caller, as today: `RescheduleReceiver` needs it for its way out through the mirror.
   - The series, at most one at a time (a `Job?` behind a lock):

     ```kotlin
     retryScope.launch {
         for ((n, pause) in listOf(0L, 10_000L, 50_000L).withIndex()) {   // 0, 10 and 60 s after the failure
             delay(pause)
             LocalLog.w("ARM_AGAIN", "n=${n + 1}")
             if (withContext(NonCancellable) { runCatching { arm("again") } }.isSuccess) return@launch
         }
         LocalLog.e("ARM_GIVEN_UP")
     }
     ```

     It calls `arm`, never `rescheduleAll`, or it would start itself again. A new failure in between cancels the waiting
     series and starts one from the beginning. After `ARM_GIVEN_UP` the next change, ring or start of the app sets the
     alarms.
   - `save(alarm)`, all of it in `withContext(NonCancellable)`: store (if that throws, the error goes out as it is, and
     nothing was changed), drop the dismissals this save supersedes, `rescheduleAll("save")`. If that throws:
     `NotArmedException(id, cause)`.
   - `delete(id)`, all of it in `withContext(NonCancellable)`: `repository.delete(id)` first. Then, inside
     `mutex.withLock`, what is set for it: `cancelAll(id)`, its place in the queue and its ringing record, each in
     `runCatching` with the log names of today. The mutex matters: a reschedule that read the row before it was deleted
     would otherwise set it again afterwards. Then `rescheduleAll("delete")`; if that fails it is logged as
     `DELETE_RESCHEDULE_FAIL` and the series takes over, because the alarm itself is gone. So `delete` throws only if the
     row is still there.
9. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/MainViewModel.kt`: the constructor gets `@param:AppScope private val
   appScope: CoroutineScope`. `save`, `delete`, `setEnabled`, `skipNext` and `clearSkip` become
   `appScope.keepGoing("SAVE_FAIL") { … }` with today's work inside and return the `Deferred`. `skipNext` without a next
   ring returns the alarm's id and stores nothing. The private `io` goes. `load` and `testAlarm` stay.
10. `app/src/main/kotlin/com/ultimatealarm/app/MainActivity.kt`:
    - `EditRoute(id: Long, onSaved: () -> Unit, onBack: () -> Unit)`. For Save it remembers `stored` (starts as `id`) and
      `saving` (starts false):
      1. A tap while `saving` is true does nothing.
      2. `saving = true`; `val work = vm.save(edited.copy(id = stored))` in the tap itself, not inside a coroutine, so that
         nothing can come between the tap and the work.
      3. `scope.launch { work.await() … }` with `rememberCoroutineScope()`. Success: `onSaved()`, and `saving` stays true,
         so a tap while the page fades out does nothing. Failure: if it is a `NotArmedException`, `stored = it.alarmId`;
         then `saving = false` and the message. The entries are still there, because the page was never left.
    - Where it is called: `onSaved = { if (nav.currentBackStackEntry == entry) nav.popBackStack() }`. If someone went back
      while the alarm was being stored, a second `popBackStack` would close the list. `onBack` stays as it is.
    - The list: `onToggle`, `onSkip`, `onUnskip` and `onDelete` start the work in the tap and then wait for it in
      `lifecycleScope`. On failure: the message.
    - The message: `Toast.makeText(this, getString(R.string.saving_failed), Toast.LENGTH_LONG)`.
11. `app/src/main/kotlin/com/ultimatealarm/app/ui/extras/ExtrasViewModel.kt`: the constructor gets
    `@param:ApplicationContext private val context: Context` (only for the texts) and the `appScope`. The private `io` goes.
    - `fun export(write: (String) -> Unit)` takes the place of `exportJson` and `reportExport`: in `keepGoing
      ("BACKUP_EXPORT_FAIL")` first the whole text, then `write(text)`, then the message. `write` opens, writes and closes the
      file. It is called only once the text exists, so a failed read never empties an old backup.
    - `fun import(read: () -> String)` takes the place of `importJson` and `reportReadFailure`: in
      `keepGoing("BACKUP_IMPORT_FAIL")`. `read` throws: `saving_file_read_failed`. A `BackupException`: its own message, as
      today. Any other error while storing or setting: `saving_import_failed`. `rescheduleAll("import")` always runs after
      success, also if the file has no new alarm, because its settings can move the bedtime reminder. After an error it runs
      too, in a `finally`, once one alarm is stored. On success today's sentence ("Imported 2 alarm(s), …").
    - `setBedtime` stores as today and reschedules in `keepGoing("RESCHEDULE_FAIL")`.
    - `startNap` and `cancelNap` stay direct calls without a coroutine, so leaving can't interrupt them.
12. `app/src/main/kotlin/com/ultimatealarm/app/ui/extras/SettingsScreen.kt`: the two results of the file picker call
    `vm.export { … }` and `vm.import { … }` at once. The lambdas hold `context.applicationContext.contentResolver`, never
    the page. `readNBytesCompat` and the limit of 2 MB stay. The `scope` goes.
13. New: `app/src/main/res/values/strings_saving.xml`:

    | Name | Text |
    |---|---|
    | `saving_failed` | Saving didn’t work. Try again. |
    | `saving_file_written` | Backup saved |
    | `saving_file_write_failed` | Could not write the backup |
    | `saving_file_read_failed` | Could not read that file |
    | `saving_import_failed` | Importing didn’t work. Try again. |

Provides:

- For T11, T18, T19, T20, T23, T24, T28, T34, T41 and T49. Package `com.ultimatealarm.app.core`:

  ```kotlin
  @Qualifier @Retention(AnnotationRetention.BINARY) annotation class AppScope
  fun <T> CoroutineScope.keepGoing(event: String, block: suspend () -> T): Deferred<Result<T>>
  ```

  Inject it as `@param:AppScope private val appScope: CoroutineScope`; a test passes a scope of its own. Use it for
  everything that stores or sets an alarm or writes a file, not for reading. Who waits with `await()` and is cancelled
  loses only the answer, never the work.
- For T08, T18, T19, T20, T23, T24, T28, T36, T44, T48 and T49. Package `com.ultimatealarm.app.scheduling`:

  ```kotlin
  class AlarmCoordinator(repository: AlarmRepository, scheduler: AlarmScheduler, mirror: ScheduleMirror,
      clockProvider: () -> Clock, bedtimeSleepMinutes: () -> Int? = { null }, onChanged: () -> Unit = {},
      bootId: () -> Long? = { null }, retryScope: CoroutineScope = …)
  suspend fun save(alarm: Alarm): Long      // its id. Throws if it wasn't stored; NotArmedException if stored but not set
  suspend fun delete(id: Long)              // throws only if it is still stored
  suspend fun rescheduleAll(reason: String) // throws if it failed, and then the coordinator tries again by itself
  class NotArmedException(val alarmId: Long, cause: Throwable) : Exception(cause)
  ```

  A step that belongs to saving or deleting goes inside the block that can't be cancelled. A step that belongs to every
  reschedule goes into `arm`, so that it is tried again too. After a `NotArmedException` the caller saves again with
  `alarm.copy(id = e.alarmId)`.
- For T18, T20, T24, T28, T33 and T53. `MainViewModel(repository, coordinator, appScope)`:

  ```kotlin
  fun save(alarm: Alarm): Deferred<Result<Long>>
  fun delete(id: Long): Deferred<Result<Unit>>
  fun setEnabled(alarm: Alarm, enabled: Boolean): Deferred<Result<Long>>
  fun skipNext(alarm: Alarm): Deferred<Result<Long>>
  fun clearSkip(alarm: Alarm): Deferred<Result<Long>>
  ```

  Every later change of an alarm has this form. A page calls it in the tap, waits in its own scope, and leaves only after
  success. `R.string.saving_failed` is the message everywhere.
- For T23: `ExtrasViewModel.export(write: (String) -> Unit)`, `import(read: () -> String)`, and
  `app/src/test/kotlin/com/ultimatealarm/app/ui/extras/ExtrasViewModelTest.kt`, which goes with it.
- For T08, T19, T28 and T36. `ScheduleMirror`:

  ```kotlin
  interface ScheduleMirror {
      fun read(): List<MirroredEvent>
      fun write(events: List<MirroredEvent>)
      fun mutate(transform: (List<MirroredEvent>) -> List<MirroredEvent>)
      fun upsert(event: MirroredEvent)                          // replaces the same alarm and kind
      fun remove(alarmId: Long, kind: AlarmEventKind)
      var ringing: RingingRecord?
      var lastBoot: Long?
      var wakeCheckMinutes: Map<Long, Int>
      fun pendingDismissals(): List<PendingDismiss>
      fun addPendingDismiss(dismiss: PendingDismiss)            // replaces the one of the same alarm
      fun removePendingDismissals(applied: List<PendingDismiss>)
      fun queuedRings(): List<RingingRecord>
      fun enqueueRing(record: RingingRecord)                    // an alarm that waits already isn't added again
      fun claimQueuedRing(alarmId: Long): RingingRecord?
      fun <T> locked(block: () -> T): T                         // one lock for the whole process, reentrant
  }
  ```

  Reading never throws: missing or unreadable means empty. New code asks for `ScheduleMirror`.
- The test helpers, for every task that changes `AlarmCoordinator`, `ScheduleMirror`, `AlarmScheduler` or `AlarmDao`. Who adds a
  member or a constructor parameter there adds it here:

  ```kotlin
  class FakeMirror : ScheduleMirror { var failWrites: Boolean; var onCall: (String) -> Unit }
  class FakeScheduler : AlarmScheduler { val armed: Map<Pair<Long, AlarmEventKind>, Instant>
      var failSchedule: Boolean; var allowed: Boolean; fun clear() }
  class SchedulingRig(retryScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)) {
      val dao: FakeAlarmDao; val repository: AlarmRepository; val scheduler: FakeScheduler; val mirror: FakeMirror
      var now: Instant; var zone: ZoneId; var boot: Long?; val changes: Int; fun coordinator(): AlarmCoordinator }
  class FakeAlarmDao : AlarmDao { var fail: Boolean; var hangs: Boolean; var onCall: (String) -> Unit }      // package …app.data
  ```

  - `FakeMirror` keeps everything in memory, by the rules above. `failWrites`: every writing member throws `IOException`
    and changes nothing. `onCall` runs at the start of every member with its name; that is where a test steps in between.
  - `FakeScheduler.schedule` throws `IllegalStateException` with `failSchedule`. With `allowed = false` it does nothing, like
    the real one without the permission. `clear()` is what a restart of the phone does to AlarmManager.
  - `SchedulingRig` starts on 27 October 2026 at 06:30 UTC, a Tuesday, boot 1. Each `coordinator()` is a new one on the
    same data, so a second call is a restarted app. A restarted phone: `boot = 2`, `scheduler.clear()`, `coordinator()`.
    `changes` counts `onChanged`.
  - `FakeAlarmDao`: every suspending call runs `onCall` with its name, then waits as long as `hangs` is true, then stops if the
    caller is cancelled, as Room does, then throws `SQLException` if `fail`, then works. `observeAll` is a flow of the same rows.
  - `hangs` is for T19, which needs a database that doesn't answer. It suspends and never blocks the thread (a
    `MutableStateFlow` behind it, and `first { !it }`), so the test's clock goes on and a waiting call can be cancelled. Set to
    false again, it lets the waiting calls go on.

Leave alone:

- `AlarmReceiver`, `RescheduleReceiver`, `RingingService`, `UltimateAlarmApp`, `AlarmFiresTest` and `scripts/`: T01 and T02
  have them in this wave. `RingingService` already handles a failed reschedule itself.
- The editor's page (`AlarmEditScreen.kt`): what it enters is lost when the phone is turned, also in the moment of saving.
  T24 ends that.
- Unreadable rows in the database: T06. The second clock behind each ring: T08.
- The two-taps-back problem of the navigation: T18.
- The words of the import message and the rest of the backup: T49.

Tests first:

All three classes: `@RunWith(AndroidJUnit4::class)`, `@Config(sdk = [35], application = Application::class)`. `LocalLog` needs
Android's log, and an `Application` that isn't ours keeps Hilt and the real start out. ADR-044 allows it. Times
below are on 27 October 2026, UTC. "Alarm A" is every day at 07:15, "alarm B" every day at 08:00.

`app/src/test/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinatorTest.kt`, first commit, guards that pass today and hold
R-120, R-122 and R-101:

- `savingSetsTheRingAndTheGentleWake`: A with `preAlarmMinutes = 10`. Set: MAIN 07:15, PRE_ALARM 07:05. The mirror has the same
  two.
- `switchingOffTakesItAway`: save A again with `enabled = false`. Nothing is set, the row is there.
- `deletingTakesEverythingAway`: A, a RESCUE at 07:30, a place in the queue and a ringing record of it. After `delete`: no row,
  nothing set, mirror, queue and `ringing` empty.
- `aRestartedAppSetsTheSame`: `scheduler.clear()`, a new coordinator, `rescheduleAll("app_start")`: MAIN 07:15 again.
- `aRestartedPhoneThatIsLockedSetsTheNextRing`: `boot = 2`, `clear()`, `dao.fail = true`,
  `rescheduleFromMirror("LOCKED_BOOT_COMPLETED", true)`: MAIN 07:15.
- `aRingMissedWhileThePhoneWasOffComesAtOnce`: the same at `now` = 08:10 with A alone: only RESCUE at 08:10:05.
- `aDismissalFromTheLockedPhoneIsCarriedOut`: a one-time alarm at 07:15, `addPendingDismiss(PendingDismiss(1, 07:15:30))`, `now` =
  07:16, `rescheduleAll`: the row is off, nothing is set, no dismissal is left.
- `theFakeMirrorBehavesLikeTheRealOne`: the same list of calls on `FakeMirror` and on a `DirectBootStore(context)`: upsert twice
  for the same alarm and kind, remove, enqueue twice for the same alarm, claim, two dismissals of one alarm, `ringing` set and
  cleared. After each call every reading member answers the same. A double that is more lenient than the real one would
  prove nothing.

Second commit, each fails before the change:

- `aCancelledSaveStillSetsTheAlarm` (E-04, R-124): `val caller = launch {
  coordinator.save(A) }`; `mirror.onCall` cancels `caller` at "pendingDismissals", which comes right after storing. Afterwards: one
  row, MAIN 07:15. Today: one row, nothing set, because `repository.all()` stops in a cancelled caller.
- `aCancelledDeleteStillFinishes`: A is stored, the caller is cancelled at "claimQueuedRing". Afterwards no row and nothing set.
  Today: the row is there, switched on, and nothing is set.
- `anAlarmThatCantBeDeletedStaysSet`: A is stored, then `dao.fail = true`. `delete` throws, and MAIN 07:15 is still set. Today it
  is taken away first.
- `storedButNotSetSaysWhich` (R-125): `failSchedule = true`. `save(A)` throws
  `NotArmedException` with `alarmId` 1, and the row is there. Today `IllegalStateException` comes out.
- `aWidgetThatFailsIsNoFailedSave`: a coordinator with `onChanged = { error("widget") }`. `save` returns 1. Today it throws,
  although the alarm is set.
- The tries again, with `runTest { val rig = SchedulingRig(backgroundScope) … }`. None of them exists today, so nothing is set
  in any of them:
  - `itTriesAgainAtOnce`: `save(A)` fails, `failSchedule = false`, `runCurrent()`: MAIN 07:15.
  - `itTriesAgainAfterTenSeconds`: fails; `runCurrent()`; `failSchedule = false`; `advanceTimeBy(9_999); runCurrent()`: nothing set;
    1 ms more and `runCurrent()`: set.
  - `itTriesAgainAfterAMinute`: fails; `advanceTimeBy(59_999); runCurrent()`; `failSchedule = false`: nothing set; 1 ms more: set.
  - `thereIsOneSeriesAtATime`: count "wakeCheckMinutes" in `mirror.onCall`, which comes once in each reschedule. A and B are
    saved and both fail: 2. After `runCurrent()` 3, at 10 s 4, at 60 s 5, after an hour still 5.
  - `aSaveThatWorksInBetweenEndsTheSeries`: A fails, `failSchedule = false`, `save(B)` works: A and B are set. Then
    `scheduler.clear()` and `advanceTimeBy(3_600_000); runCurrent()`: still nothing, so no try was left over.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/MainViewModelTest.kt`. The view model comes from a `ViewModelStore` through
`ViewModelProvider` with a `viewModelFactory`, so `store.clear()` is what leaving does. `appScope` is `backgroundScope`. For the
step "names first" give the five functions their new return type over `viewModelScope.async`; then all but the two guards
fail:

- `leavingBetweenStoringAndSettingLosesNothing`: `mirror.onCall` clears the store at "pendingDismissals". After `vm.save(A)` and
  `runCurrent()`: the row, and MAIN 07:15.
- `leavingRightAfterTheTapLosesNothing`, a guard: `vm.save(A)`, then `store.clear()`, then `runCurrent()`: the same. It passes
  before the change too, because `viewModelScope` starts at once on the main thread and the fakes don't wait. Afterwards the
  work is only queued when the page goes, and the test guards that it still runs.
- `leavingInterruptsNoChange`: for each of the other four, with the store cleared at the first call of the mirror. Switch on
  an alarm that is off: MAIN is set. Delete: no row, nothing set. Skip: the ring after the next one is set. Don't skip: the
  next one. `skipNext` reads the phone's own clock, so for these two `rig.now = Instant.now()`, `rig.zone =
  ZoneId.systemDefault()` and an alarm twelve hours from now.
- `anAlarmThatCantBeStoredIsAFailure`: `dao.fail = true`: the `Result` is a failure, nothing is set. Today the error ends the app.
- `tryingAgainStoresItOnce`: `failSchedule = true`: failure with `NotArmedException`. `failSchedule = false`, `vm.save(A.copy(id =
  e.alarmId))`: success, one row. Without the id there are two.
- `theAppSetsItAfterThePersonHasLeft`: `failSchedule = true`, `vm.save(A)`, `store.clear()`, `runCurrent()`, `failSchedule = false`,
  `advanceTimeBy(10_000); runCurrent()`: MAIN 07:15.
- `skippingAnAlarmThatIsOffChangesNothing`, a guard, because today's `skipNext` stores nothing there either: success with its
  id, the row is as before.

`app/src/test/kotlin/com/ultimatealarm/app/ui/extras/ExtrasViewModelTest.kt`, the same way, with a real `SettingsStore(context)` and
a small `StatsDao` of empty flows inside the test. The file holds A and B (`BackupCodec.encode`):

- `leavingDuringAnImportSetsWhatWasLoaded`: the store is cleared at the second "insert" of the DAO. Afterwards two rows, both
  set. Today one row, and it isn't set.
- `anImportThatStopsHalfwaySetsWhatItStored`: `dao.onCall = { name -> dao.fail = name == "insert" && ++inserts == 2 }`. One row, set;
  the message is "Importing didn’t work. Try again.". Today the app ends.
- `anImportThatIsStoredButNotSetSaysSo`: `scheduler.failSchedule = true`: two rows, nothing set, the same message. Today the app
  ends.
- `aFileWithNothingNewStillSets`, a guard for the reschedule after every success: A and B are stored already, then
  `scheduler.clear()`: after the import both are set.
- `leavingDuringAnExportStillWritesTheWholeFile`: the store is cleared at "all". What `write` was given can be read by
  `BackupCodec.decode` and has two alarms. Today nothing is written.
- `aFailedReadNeverOpensTheFile`, a guard for the order: `dao.fail = true`; `write` is never called; "Could not write the backup".
- `aFileThatCantBeReadIsSaid`: `read` throws; "Could not read that file", nothing stored.

Check by hand:

- **Leaving in the same moment.** Find Save with `uiautomator dump`, then in one shell: `adb shell "input tap <x> <y>; input
  keyevent KEYCODE_HOME"`. The log (`adb shell run-as com.ultimatealarm.app cat
  /data/user_de/0/com.ultimatealarm.app/files/logs/ultimate-alarm.log | tail`) has `SCHEDULE id=… kind=MAIN` and `RESCHEDULE
  reason=save`, and `adb shell dumpsys alarm` lists it. This is the alarm that rings in step 6 of `docs/prompts/4-build.md`.
- **Storing that fails.** With the app open on the list:

  ```bash
  adb root
  DB=/data/data/com.ultimatealarm.app/databases/ultimate-alarm.db
  adb shell "sqlite3 $DB \"CREATE TRIGGER no_insert BEFORE INSERT ON alarms BEGIN SELECT RAISE(ABORT,'test'); END\""
  ```

  A new alarm with another time and a name: Save shows "Saving didn’t work. Try again.", the editor stays, time and name
  are still there. Tap Save twice more, then `DROP TRIGGER no_insert` the same way and tap Save: the editor closes, and the
  alarm is in the list once. If the image has no `sqlite3`, close the app, copy the database and its `-wal` and `-shm` files
  to this Mac, change it there, copy it back, and start again.
- The same with `BEFORE UPDATE`: the switch in the list stays where it was, and the message comes. With `BEFORE DELETE`: the
  alarm stays, and `dumpsys alarm` still has it. Drop each trigger afterwards.
- **Export, then Back at once:** the file in Downloads ends with `}` (`adb shell tail -c 2 …`). Import it on an app without
  alarms and leave the settings at once: every alarm is in the list and in `dumpsys alarm`.
- That only setting fails can't be shown on an emulator: AlarmManager doesn't refuse on request. The tests above hold it.

Documents: only this brief. ADR-039 and the rows in `docs/SPEC.md` are written. For T58 to
collect, `CHANGELOG.md`: "An alarm you save is set even if you leave the app in that second." and "If saving fails, the app
says so, keeps what you entered and goes on trying."

Done when:

- All tests above pass, the guards of the first commit before and after the second.
- `grep -rn "viewModelScope.launch" app/src/main/kotlin/com/ultimatealarm/app/ui` finds nothing that stores or sets an alarm.
- Every check by hand went as described, and the pull request has the log lines of the first one.
- The alarm saved while leaving rang on a phone with a PIN, as step 6 of `docs/prompts/4-build.md` asks.
- The full check is green, with the emulator tests on all four Android versions.

Found on the way:
