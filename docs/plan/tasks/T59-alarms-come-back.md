# T59 The alarms come back if their file was damaged

Status: open · Wave: 7 · Depends on: T03, T06, T20, T36 · Size: medium

Goal: If Android deletes the damaged alarm file, every alarm is back at once, set, and rings with Math.

Answers: E-15. Requirements: R-136. Decision: ADR-079. Partly: R-136 "The list says so until someone has answered the card": T53, built in the same wave. Neither waits for the other: this task sets the flag, T53 shows the card and takes the flag back.

Design: nothing here. The card "Your alarms were restored" is T53's.

Decided here:

- (seen) A restored alarm has no sunrise and no "Are you up?". The copy doesn't know them (T36), and R-136 promises neither. Gentle wake keeps its minutes and its soft sound.
- (seen) Snooze lengths are those of a new alarm (10, 7 and 5 minutes). How many snoozes are allowed and used is kept.
- **Only `onCreate` restores, never an empty table.** Empty is also what someone leaves who deleted the last alarm. On a first start, after "Clear storage" and after a new installation there are no copies. On a new phone Android's
  backup brings the file itself, and the copies are in no backup (`app/src/main/res/xml/data_extraction_rules.xml`).
- **All three tables are read once at each opening.** SQLite notices a damaged page only when it reads it, and Android then deletes the whole file, whichever table the page belongs to. If that happens in the middle of a running
  app, Room keeps the closed connection, and nothing can be read or stored until the process starts anew. At the opening it costs nothing: the library closes, waits 0.5 s, opens a second time and finds no file, so `onCreate` runs.
  Nobody outside sees an exception. That holds for damage in the statistics too: the alarms would be gone with them a moment later.
- Damage that only appears while the app runs isn't repaired in that process. The rings stay set, and if nothing can be read, they are set from the copies (T36, `given_up`) and ring with Math (T19). The next start brings the alarms back.
  Turned down: ending the process, because it could be ringing, and rebuilding the database object, because every DAO in the app holds the old one.
- Pending dismissals, a ring in progress and what is set at Android need nothing: the ids are the old ones. `rescheduleAll` works dismissals into the restored rows as always.
- Ids of alarms that were deleted long ago may be given out again, because the table counts on from the highest id that came back. Nothing in the app keeps the id of a deleted alarm but the history, and that is gone.

How the library behaves, read in Room 2.8.5 and androidx.sqlite 2.6.2, not measured on a phone:

- `RoomDatabase.Callback.onCreate(db)` runs after the tables are created, inside the transaction of `SQLiteOpenHelper`. If it throws, everything is rolled back and the opening fails.
- No DAO works in there, because the database is just being opened. The row goes in with `db.insert`.
- What `onCreate` or `onOpen` throws makes the library try the opening once more after 0.5 s (`FrameworkSQLiteOpenHelper`). The second error goes to the caller.
- `onCreate` also runs for a file of 0 bytes.

If a test shows something else, stop and write it under "Found on the way" before you build around it.

Change:

1. New: `app/src/main/kotlin/com/ultimatealarm/app/data/RestoreFromCopies.kt`

   ```kotlin
   class RestoreFromCopies(private val mirror: ScheduleMirror) : RoomDatabase.Callback() {
       override fun onCreate(db: SupportSQLiteDatabase)
       override fun onOpen(db: SupportSQLiteDatabase)
   }
   internal fun ScheduleCopy.toAlarm(): Alarm
   internal fun AlarmEntity.toRow(): ContentValues
   ```

   - `onCreate`: `mirror.copies()`; nothing there: back, without a log line. Otherwise for each copy, in a `runCatching` of its own, `db.insert("alarms", SQLiteDatabase.CONFLICT_ABORT, AlarmMapper.toEntity(copy.toAlarm()).toRow())`. A failure is
     `LocalLog.e("RESTORE_FAIL", "id=…", t)` and costs only this alarm: an insert that fails takes back itself, not the transaction.
   - If at least one went in: `mirror.alarmsRestored = true`, in a `runCatching` of its own. Here and not after the opening, because a process that is killed in between would never say it. If the transaction fails after that, the
     copies are still there and the next opening does it all again.
   - Then `LocalLog.i("ALARMS_RESTORED", "count=… of=…")`. No names in the log.
   - **Nothing may be thrown out of `onCreate`.** All of it stands in one more `runCatching`. An error that came back at each start would mean that the app never has a database again.
   - Use the copies as they are, not `schedulesNow`: pending dismissals are carried out by the `rescheduleAll` that follows, in the one place that also takes them off the list.
   - `onOpen`: for `alarms`, `wake_events` and `color_history` `db.query("SELECT * FROM …").use { while (it.moveToNext()) Unit }`. `SQLiteDatabaseCorruptException`: `LocalLog.e("DB_DAMAGED", "table=…", t)` and **throw it on**; this is the one exception that has to leave, or the
     second opening never comes. Any other exception is logged and swallowed. Don't use `PRAGMA quick_check` instead: it reports damage as text, and Android then deletes nothing.
   - `toAlarm()`: `Alarm(id = alarmId, schedule = toSchedule(), label = label.take(Alarm.MAX_LABEL), snooze = SnoozePolicy(maxSnoozes = snoozes.coerceIn(0, SnoozePolicy.MAX_SNOOZES)), snoozeCount = snoozesUsed.coerceAtLeast(0), soundUri = soundUri)`. The rest are the defaults of
     `Alarm`, with `Single(MATH)`.
   - `toRow()` names every column of `AlarmEntity` by hand, `skip_date` (T20) under its column name, true and false as 1 and 0, null with `putNull`. Most columns are NOT NULL without a default in SQL, so a forgotten one would make each insert
     fail. The test below compares the names with the table, so that a later column can't be forgotten.

2. `app/src/main/kotlin/com/ultimatealarm/app/di/AppModule.kt`: `fun database(@ApplicationContext context: Context, mirror: ScheduleMirror): AppDatabase`, with `.addCallback(RestoreFromCopies(mirror))` next to T20's `.addMigrations(…)`. The mirror needs only the
   context, so there is no circle. Still no `fallbackToDestructiveMigration`.

3. `app/src/main/kotlin/com/ultimatealarm/app/data/AlarmRepository.kt`: `observe()` ends with `retryWhen`. Every `Exception` is waited out for 1 s, and the flow starts again. `LocalLog.e("ALARMS_READ_FAIL", t = e)` only for the first failure in a row, or the log would be full within the
   hour. An `Error` goes on. Nothing is emitted in place of a list, so the screen keeps what it showed: an empty list would say that there are no alarms. Today an error here closes the app, because nobody above catches it. `all()` and `get(id)` go on
   throwing; their callers know what to do (T03, T19).

Provides: nothing that other code calls. `ScheduleMirror.alarmsRestored` (T36) is true from the moment alarms came back until T53 sets it to false.

Leave alone:

- `app/src/main/kotlin/com/ultimatealarm/app/ui/main/` and its strings: T53. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmCoordinator.kt`: T48 has it in this wave, and nothing is needed there.
- `app/src/main/kotlin/com/ultimatealarm/app/scheduling/ScheduleMirror.kt` and `app/src/main/kotlin/com/ultimatealarm/app/scheduling/DirectBootStore.kt`: the flag and the copies are there since T36.
- A row that can't be read in full while the file is fine: T06 does that, and such an alarm keeps what can be read.
- What the copies hold. Challenges, texts and codes don't belong there (ADR-079).

Tests first:

New: `app/src/test/kotlin/com/ultimatealarm/app/data/DamagedDatabaseTest.kt`, `@RunWith(AndroidJUnit4::class) @Config(sdk = [35], application = Application::class)`, `runBlocking`. A real file, opened with `AppModule.database(context, mirror)`, so that a callback that was forgotten in the
builder fails here; `mirror = DirectBootStore(context)`, `FakeScheduler`, and an `AlarmCoordinator` with the same arguments as `SchedulingRig.coordinator()`. Now: Tuesday, 27 October 2026, 06:30 UTC.

Three alarms, saved through the coordinator: 1, 07:00 on weekdays, "Work", sound `content://media/external/audio/media/42`, gentle wake 10 min, Color Hunt; 2, 09:30, one-time; 3, 06:00 every day, off. One row in `wake_events`. Then `close()`, damage the file with `RandomAccessFile`, delete
`-wal` and `-shm`, `scheduler.clear()`, open again with new objects, `rescheduleAll("app_start")`. Pages have 4,096 bytes, and the first is number 1. The page of a table is `rootpage` in `sqlite_master`, read before the damage.

- One test for each damage: `noFile`, `anEmptyFile` (0 bytes), `theHeader` (page 1 zero), `allInnerPages` (2 to the last zero), `theWholeContent` (bytes from `Random(59)`), `onlyTheAlarms` and `onlyTheStatistics` (the page of `alarms` or `wake_events` zero). Required each time, after a single `rescheduleAll` that doesn't
  throw: the three alarms with ids 1, 2 and 3; 1 with its name, sound, days and gentle wake, and Math; MAIN set for 1 and 2, PRE_ALARM for 1, nothing for 3; `copies()` the same as before the damage; `alarmsRestored` true; a new row in `wake_events` can be stored.
  Before this task: no alarms and empty copies in the first five; `onlyTheAlarms` throws at `rescheduleAll`; `onlyTheStatistics` throws when the row is stored.
- `whatTheCopyKeeps` (R-136): alarm 1 with skip 28 October, snoozed until 06:40, 2 of 4 snoozes used. After `theHeader` all of it is there, and SNOOZE is set for 06:40. Before: gone.
- `aRestoredRowIsLikeAStoredOne`: an alarm that has only what a copy keeps, stored by the DAO; its row with `SELECT *`. After `noFile` the row is the same in every column. And the keys of `toRow()` are exactly the names in `PRAGMA table_info(alarms)`.
- `solvedJustBefore`: alarm 2 has a pending dismissal. After `theHeader` and `rescheduleAll`: it is there, off, and nothing is set for it.
- `aBadCopyCostsOnlyItself`: three copies, two of them with id 1. Two alarms come back, the flag is true.
- `anOpeningThatStopsHalfwayStartsOver`: the same builder with one more callback after `RestoreFromCopies`, which throws the first time in `onCreate`. Three alarms, not six and not none.
- `aMirrorThatThrows`: `FakeMirror` with `onCall` throwing at "copies": the database opens, is empty and takes a new alarm. The flag is false.
- `theListWaits`: `AlarmRepository(object : AlarmDao by FakeAlarmDao() { … })` whose `observeAll()` throws twice and then has one row, in `runTest`: `observe()` gives the alarm after 2 s and ends with no error. Before: it throws.
- Guards: `aDeletedAlarmStaysDeleted`: the only alarm deleted through the coordinator, database opened again: none, flag false. `aFirstStart`: no file and no copies: none, flag false. `aHealthyFileKeepsItsChallenges`: closed and opened without damage: Color Hunt is there, flag false. Today these hold; they stand
  against a restore that looks at the empty table, or that runs at each start.

Check by hand, on an emulator with root (`adb root`). `run-as` is refused since T09.

1. Two alarms, one daily with Color Hunt and a name, one for tomorrow only. Then, with `P=com.ultimatealarm.app.debug` and `D=/data/data/$P/databases/ultimate-alarm.db`:
   `adb shell am force-stop $P`, `adb shell dd if=/dev/zero of=$D bs=4096 count=1 conv=notrunc`, `adb shell rm -f $D-wal $D-shm`.
2. Start the app. Both alarms are in the list at once, and `adb shell dumpsys alarm` has both. The log has `ALARMS_RESTORED count=2 of=2`. If T53 is in `main` already, its card is there too, and after "OK" and a new start it is gone.
3. Open the daily alarm: it has Math. Choose Color Hunt again, save, start the app anew: it is still Color Hunt.
4. The same with the inner pages: `seek=1` and `count` one less than the size of the file divided by 4,096. The app doesn't close at the start.
5. Set an alarm 2 minutes ahead, damage the header in the same way but with `adb shell am kill $P` in place of `force-stop` (app in the background), and wait. It rings on time and can be ended with Math. Write down how long the sound took to come.

Damage by a real power loss can't be made on purpose. The steps above make what it leaves.

Documents: this brief. For T58 in the pull request: "If the phone damages the file with your alarms, they come back and ring with Math. The list tells you."

Done when:

- All tests above are green, and the seven kinds of damage were seen failing first, each in the way that is written there.
- Step 5 by hand rang, and the time is under "Found on the way".
- `grep -rn "fallbackToDestructiveMigration" app/src/main` finds nothing but comments.
- The log of step 2 has no name of an alarm.

Found on the way:
