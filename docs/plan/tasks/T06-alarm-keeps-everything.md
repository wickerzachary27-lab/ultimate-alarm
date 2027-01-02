# T06 An alarm keeps everything: stored, updated or edited

Status: open · Wave: 1 · Depends on: none · Size: medium

Goal: One unreadable alarm no longer stops the others, and it still rings itself: at its time and on its days, with Math. An
update can't turn a stored challenge into Math without a word. The rules for saving an edited alarm stand in one tested
place, ready for the new editor.

Answers: Q-05, E-33, E-69. Requirements: R-126, as far as reading and storing go; it touches R-144, R-201 and R-503.
Partly: R-126 (a ring uses `saveState` from T19 on, skipping and Undo from T20 on, and the list says what happened from T53 on), A-03 (the rules are here; T24 makes the editor use them), U-44 (the draft keeps the skip; T24 connects it, T41 says
it), U-115 (the draft refuses to lose the last challenge; T24 and T46 show it), U-02 (the draft knows that a label or code
is missing; T41 blocks Save and ends the word hunt at ring time).

Design: none. Nothing on a screen changes. The texts for what is missing come with T41.

Decided here:

- The stored names stay exactly as 1.0.0 writes them, with the whole class name in them. They look odd, but shorter ones
  would need a migration of the database and of every backup file, and nobody would see a difference.
- Numbers out of range are brought back into it instead of dropping the alarm. An alarm that rings at 23:59 instead of an
  impossible time is noticed; one that is missing isn't.
- Of a chain or random set the challenges that are known stay. Only if none is left, it is one Math.
- A row that still can't be read is not left out. What every row has makes an alarm: time, days, on or off, name, skip, snooze and
  sound, and Math as its challenge. Leaving it out would be simpler, but someone would go to bed believing in an alarm that is
  gone.
- The repository says which alarms weren't read in full (`damaged`). Nothing shows it yet: the line in the list comes with T53. Every part
  that can't be read counts: challenge, snooze, wake-up check, difficulty, replacement, vibration, what Scan text looks for, the kind
  of movement, and an hour or minute out of range. The alarm then does something else than was set. Any other number that was
  limited doesn't count.
- A part that can't be read takes the value of a new alarm, and the rest stays as it was set. The challenge stays too, as long as it can
  be read itself. Only Scan text without a readable `ocrMode` and Activity without a readable `activityMode` go the way of an unknown
  challenge: a word hunt in place of your own label would be another task than the one chosen.
- What changes only the state of an alarm stores only that (`saveState`): a ring, "Skip next", "Don’t skip" and Undo (T19, T20). So what
  couldn't be read stays in the database for a later version. `save` writes everything: that is the person, in the editor or with the
  switch, and the alarm counts as read again.
- A backup made meanwhile holds such an alarm as it was read, with Math.
- `AlarmDraft` has no caller when this is merged. T24 is its first. It is here because its rules have to be right before a
  new editor is built on them.
- The draft returns what is missing as names, never as texts: `:domain` knows no language.

Change:

Two commits: the stored data, then the draft.

**First commit: stored data**

1. Before anything else, write down what today's code stores. The three texts of step 6 and the file of step 7 are
   produced by today's `AlarmMapper.toEntity` and `BackupCodec.encode`, never typed by hand or taken from the changed code.
   They are what people have on their phones.
2. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/ChallengeTypes.kt`
   - `@SerialName` at the three classes of `ChallengePlan`:
     `"com.ultimatealarm.domain.challenge.ChallengePlan.Single"`, `"….ChallengePlan.Chain"`, `"….ChallengePlan.RandomOf"`, and at
     each entry of `ChallengeType` with its present name (`"MATH"`, `"PHRASE"`, `"MEMORY"`, `"SHAKE"`, `"QR_BARCODE"`,
     `"COLOR_HUNT"`, `"OCR"`, `"ACTIVITY"`).
   - A comment above `ChallengePlan`: these names are in every database and backup file. The classes may be renamed or moved;
     the names never change.
   - New, in the same file:

     ```kotlin
     /** A stored plan without the challenges this version doesn't know. Null: none is left. Anything that isn't a plan comes back unchanged. */
     fun knownPart(plan: JsonObject): JsonObject?
     ```

     With a `types` list: the entries that `ChallengeType.serializer().descriptor` has, in their order; null if none. With a single
     `type` it doesn't know: null. Everything else is returned as it came, so that decoding it fails as before.
3. `app/src/main/kotlin/com/ultimatealarm/app/data/AlarmMapper.kt`
   - `toDomain(e: AlarmEntity, onLoss: (part: String) -> Unit = {})`. Hour into 0..23, minute into 0..59, `preAlarmMinutes` into
     0..`AlarmSchedule.MAX_PRE_ALARM_MINUTES` with `coerceIn`, the label with `take(Alarm.MAX_LABEL)`. `rampSeconds` and `activitySteps` are
     already limited.
   - `onLoss` is called with the name of the column, once for each part that can't be read: `snoozeJson`, `wakeUpCheckJson`, `difficulty`,
     `backupChallenge`, `vibration`, `ocrMode`, `activityMode`. Today these fall back to their default without a word; the default stays.
   - The plan: parse the text, `knownPart`, decode. `onLoss("planJson")` if a challenge was dropped or nothing could be read.
   - Then, if `ocrMode` couldn't be read, OCR is taken out of the plan, and if `activityMode` couldn't, ACTIVITY. As with an unknown one, the
     others of a chain or random set stay, and if none is left it is `Single(MATH)`. A plan without these two stays as it is.
   - New: `basics(e: AlarmEntity): Alarm`, which can't throw: id, time and days limited as above, on or off, label, skip, snooze end and
     snooze count, sound; everything else as in a new alarm, with `Single(MATH)`. `toDomain` and `basics` share the code for the limited time.
   - The mapper doesn't log itself: its tests run without Android.
4. `app/src/main/kotlin/com/ultimatealarm/app/data/AlarmRepository.kt`
   - `class AlarmRepository(private val dao: AlarmDao, private val map: (AlarmEntity, (String) -> Unit) -> Alarm = AlarmMapper::toDomain)`.
     The second parameter is for the test: after step 3 no row is known that makes the mapper throw.
   - `observe()`, `all()` and `get(id)` read each row by itself and never leave one out. If `map` throws: `LocalLog.e("ALARM_ROW_BAD", "id=…", t)`, and
     the alarm is `AlarmMapper.basics(e)`. `onLoss`: `LocalLog.w("ALARM_PART_BAD", "id=… part=…")`.
   - `damaged` is set anew by each `all()` and each list from `observe()`: the ids for which `map` threw, `onLoss` was called, or the stored hour or
     minute was out of range. `get` doesn't touch it, because it has seen only one row. `save(alarm)` and `delete(id)` take the id out as
     soon as they are through.
   - `saveState(alarm)`: `dao.byId(alarm.id)`, nothing if there is none, then `dao.update` with that row and only `enabled`, `skipUntilMillis`,
     `snoozedUntilMillis` and `snoozeCount` from the alarm. Don't build it from `toEntity`: that would write Math over the plan. Between reading and
     storing another save could come; whoever calls it holds the lock of `AlarmCoordinator` (T19).
   - `ALARM_ROW_BAD` comes once for each alarm while the app runs, `ALARM_PART_BAD` once for each alarm and part (a set in the
     repository). The list is read after every change, and the log has room for 256 KB only. Never log the label, the code or the
     text that couldn't be read.
   - Nothing is written while reading.
5. `domain/src/main/kotlin/com/ultimatealarm/domain/backup/Backup.kt`: in `BackupCodec.decode`, before an alarm is decoded, its `plan` is
   replaced by `knownPart(plan)`. If that is null, the alarm counts as `rejected`, as today. An alarm without a `plan`
   is read as before. An unknown value anywhere else still rejects the alarm.
6. `app/src/test/kotlin/com/ultimatealarm/app/data/AlarmMapperTest.kt`: the stored text of each kind of plan as a constant. They have to
   be these; if step 1 gives something else, believe step 1 and write it under "Found on the way":

   ```
   {"kind":"com.ultimatealarm.domain.challenge.ChallengePlan.Single","type":"COLOR_HUNT"}
   {"kind":"com.ultimatealarm.domain.challenge.ChallengePlan.Chain","types":["OCR","MATH"]}
   {"kind":"com.ultimatealarm.domain.challenge.ChallengePlan.RandomOf","types":["SHAKE","MEMORY"]}
   ```
7. New: `domain/src/test/resources/backup/backup-1.0.0.json`, a whole file from `BackupCodec.encode` with the settings `bedtime_enabled` = `true`
   and `sleep_minutes` = `480` and four alarms: Single Color Hunt at 06:30 on weekdays; Chain of Scan text and Math at 07:15, one time;
   RandomOf Shake and Memory at 08:00, switched off; and one in which no setting has its default. Invented words and codes
   only. It is never edited again. A later form of the file gets a sample of its own beside it.

**Second commit: the draft**

8. New: `domain/src/main/kotlin/com/ultimatealarm/domain/model/AlarmDraft.kt`, as under "Provides". How it behaves:
   - `of(alarm)` copies every field. `NO_SNOOZE` has no lengths, so the draft then holds 10, 7 and 5 for switching snoozing on
     again. A skip is kept together with the time and the days it was made for.
   - `toAlarm()` gives an alarm that is switched on, without a running snooze and with `snoozeCount` 0. Saving has always meant "on",
     and the snooze of an older version of the alarm has no meaning for the new one.
   - The skip stays exactly while `keepsSkip` is true. So changing the name keeps it, another day removes it, and taking the
     change back brings it back.
   - `snoozes == 0` gives `SnoozePolicy.NO_SNOOZE`. `sunrise` counts only with a gentle wake (`preAlarmMinutes > 0`), but the draft
     remembers it. Both as in today's editor.
   - `wakeCheckSeconds` is kept although no screen shows it. Today's editor puts it back to 60 on every save.
   - `new()` is today's new alarm: 07:00, Monday to Friday, Math. T41 takes the days away.

Provides:

- For T20, T24, T41, T46 and T54, package `com.ultimatealarm.domain.model`:

  ```kotlin
  enum class PlanMode { SINGLE, CHAIN, RANDOM }
  enum class DraftProblem { NO_LABEL, NO_CODE }
  @Serializable data class DraftSkip(val untilMillis: Long, val hour: Int, val minute: Int, val days: Set<DayOfWeek>)
  @Serializable data class AlarmDraft(
      val id: Long = 0, val hour: Int = 7, val minute: Int = 0, val days: Set<DayOfWeek> = emptySet(), val label: String = "",
      val mode: PlanMode = PlanMode.SINGLE, val challenges: List<ChallengeType> = listOf(ChallengeType.MATH),
      val difficulty: Difficulty = Difficulty.NORMAL, val replacement: ChallengeType = ChallengeType.MATH,
      val ocrMode: OcrMode = OcrMode.WORD_HUNT, val registeredText: String? = null, val registeredCode: RegisteredCode? = null,
      val activityMode: ActivityMode = ActivityMode.STEPS, val activitySteps: Int? = null,
      val snoozes: Int = 3, val snoozeLengths: List<Int> = listOf(10, 7, 5), val challengeToSnooze: Boolean = false,
      val rampSeconds: Int = 30, val vibration: VibrationPattern = VibrationPattern.STANDARD, val soundUri: String? = null,
      val preAlarmMinutes: Int = 0, val sunrise: Boolean = false,
      val wakeCheck: Boolean = false, val wakeCheckMinutes: Int = 5, val wakeCheckSeconds: Int = 60,
      val skip: DraftSkip? = null,
  ) {
      val time: LocalTime
      val isNew: Boolean                                   // id == 0
      val keepsSkip: Boolean                               // there is a skip, and time and days are still those it was made for
      val skipRemoved: Boolean                             // there was a skip, and time or days have changed
      fun problems(): Set<DraftProblem>                    // empty: can be saved
      fun withMode(mode: PlanMode): AlarmDraft             // to SINGLE: the first challenge stays
      fun withChallenge(type: ChallengeType): AlarmDraft   // SINGLE: takes its place; otherwise added at the end, never twice
      fun withoutChallenge(type: ChallengeType): AlarmDraft   // unchanged if it is the last one
      fun withSkip(until: Instant?): AlarmDraft            // null: don't skip
      fun toAlarm(): Alarm
      companion object { fun of(alarm: Alarm): AlarmDraft; fun new(): AlarmDraft }
  }
  ```

  - `NO_LABEL`: Scan text is among the challenges with `REGISTERED_TEXT`, and the label is missing or blank. `NO_CODE`: QR / barcode is
    among them, and there is no code. What is set but not chosen is no problem.
  - "Changed" is `draft != start`, where `start` is the draft the editor opened with. Change the time with `copy(hour = …, minute = …)`.
  - It knows no clock and no Android, and it never decides whether a snoozed alarm may be changed (T28 does).
  - A new setting of an alarm gets a field with a default here, a line in `of` and `toAlarm`, and another value than the default in
    `AlarmDraftTest.everySettingChanged`. T20 turns `untilMillis` into a date.
- For T19, T20, T36 and T53. `AlarmRepository`, package `com.ultimatealarm.app.data`; `all()`, `observe()` and `get(id)` never leave a row out and never throw
  because of what stands in one:

  ```kotlin
  val damaged: StateFlow<Set<Long>>          // alarms not read in full at the last all() or observe(); they ring, with what could be read
  suspend fun saveState(alarm: Alarm)        // only on/off, skip, snooze end and snooze count; every other column stays as it is; no such row: nothing
  suspend fun save(alarm: Alarm): Long       // writes everything, as today; the alarm is no longer damaged
  ```

  **A change of state only never touches what couldn't be read.** It goes through `saveState`, never through `save`, and the alarm stays in
  `damaged`: everything a ring stores (T19), "Skip next", "Don’t skip" and Undo (T20). Only the editor and the switch call `save`.
  T20: `saveState` and `AlarmMapper.basics` also follow the new form of the skip. T53: the line below the alarm in the list. Who adds a part
  that can be unreadable calls `onLoss` for it.
- For T49: `/backup/backup-1.0.0.json` in the test resources of `:domain`
  (`javaClass.getResource("/backup/backup-1.0.0.json")!!.readText()`), and `knownPart`.
- For everyone who adds a challenge: it gets its own `@SerialName`. An older version leaves it out of a chain.

Leave alone:

- `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmEditScreen.kt`: T24 connects the draft.
- `ChallengeResolver` and what happens at ring time without a label: T41.
- The names of the other stored choices (`Difficulty`, `VibrationPattern`, `OcrMode`, `ActivityMode`). They are stored with `name`; the
  guard below holds them, and an unknown one becomes the default, as today. Only that it is said is new.
- The table `alarms` and its version. T20 changes the form of a skip.
- `AlarmCoordinator`, `ExtrasViewModel`: T03 has them in this wave.

Tests first:

`app/src/test/kotlin/com/ultimatealarm/app/data/AlarmMapperTest.kt`

- `plansStoredBy100AreRead`: each of the three texts gives its plan, and writing that plan gives the same text. A guard: it passes
  today. It fails as soon as a class is renamed or moved without its name; try that once with `Chain` and take it back.
- `theNamesOfStoredChoicesStay`, a guard: a row with every other choice away from its default (`HARD`, `HEARTBEAT`, `REGISTERED_TEXT`,
  `JUMPING_JACKS`, replacement `MEMORY`), written as text, is read as these values.
- `aChainKeepsTheChallengesItKnows` (E-33): `"types":["MATH","JUGGLING","SHAKE"]` gives `Chain(MATH, SHAKE)` and
  `onLoss("planJson")`. Today `Single(MATH)`. `["JUGGLING"]` gives `Single(MATH)` and the same call. The same for `RandomOf`.
- `numbersOutOfRangeAreLimited` (E-69): hour 25, minute 75, `preAlarmMinutes` 500 and a label of 80 characters give 23:59, 120 and 60
  characters. Hour -1 gives 0. Today each of them throws.

`app/src/test/kotlin/com/ultimatealarm/app/data/AlarmRepositoryTest.kt`, new: `@RunWith(AndroidJUnit4::class)`, `@Config(sdk = [35],
application = Application::class)`, with `Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)`. ADR-044 allows it.

- `oneBadNumberDoesNotHideTheOthers` (R-126, E-69): two rows put in with the DAO, 07:00 with
  `preAlarmMinutes` 500, and 08:00. `all()` and the first value of `observe()` have both. Today both throw
  `IllegalArgumentException`, and with them every reschedule and the list.
- `aRowThatCantBeReadStillRings` (R-126): a repository whose `map` throws for a row with `COLOR_HUNT` in its `planJson`. Row 1: 07:00, Monday, on, "Early", Color Hunt;
  row 2: 08:00. `all()`, `observe()` and `get(1)` have row 1 with that time, day, name, on, and `Single(MATH)`; both lists have row 2. `damaged` is {1}. After
  these three reads `ShadowLog` has one line with `ALARM_ROW_BAD id=1`, and the DAO still has both rows as they were.
- `whatCountsAsDamaged` (R-126), with the real mapper and one row for each case, Color Hunt, Hard, `HEARTBEAT`, unless it says something else:

  | In the row | `damaged` | The challenge | The part |
  |---|---|---|---|
  | `hour` 25; `minute` 75 | yes | Color Hunt | 23; 59 |
  | a chain with `JUGGLING` and `MATH` | yes | `Chain(MATH)` | |
  | `snoozeJson` = `{` | yes | Color Hunt | `SnoozePolicy()` |
  | `wakeUpCheckJson` = `{` | yes | Color Hunt | `WakeUpCheckPolicy()` |
  | `difficulty` = `BRUTAL` | yes | Color Hunt | `NORMAL` |
  | `backupChallenge` = `JUGGLING` | yes | Color Hunt | `MATH` |
  | `vibration` = `SAMBA` | yes | Color Hunt | `STANDARD` |
  | `ocrMode` = `POEM` | yes | Color Hunt; `Single(OCR)` becomes `Single(MATH)`; `Chain(OCR, SHAKE)` becomes `Chain(SHAKE)` | `WORD_HUNT` |
  | `activityMode` = `JUGGLE` | yes | Color Hunt; `Single(ACTIVITY)` becomes `Single(MATH)`; `Chain(ACTIVITY, SHAKE)` becomes `Chain(SHAKE)` | `STEPS` |
  | `preAlarmMinutes` 500; a label of 80 characters; `activitySteps` 9999 | no | Color Hunt | 120; 60 characters; null, as today |

  For each text that can't be read `ShadowLog` has one line `ALARM_PART_BAD id=… part=<column>`, also after a second `all()`, and none has the
  text itself. Today no case says anything, and an own label becomes a word hunt.
- `aRingDoesntOverwriteWhatCouldntBeRead` (R-126), same `map`: `saveState` of the alarm read from row 1, with a snooze until 07:10 and count 1: the row has both, its
  `planJson` is unchanged, and after `all()` `damaged` is still {1}. `saveState` with id 99: no row, no error. `save` of the same alarm: `planJson` is Math now,
  `damaged` is empty, also after `all()`. With `save` in place of `saveState` the first part fails.
- `aSkipDoesntOverwriteItEither` (R-126), with the real mapper and a row whose `snoozeJson` is `{`: `saveState` with a skip, then without it: each time the
  skip is stored as given, `snoozeJson` is still `{`, and after `all()` the alarm is still in `damaged`.

`domain/src/test/kotlin/com/ultimatealarm/domain/backup/BackupCodecTest.kt`

- `aFileFrom100IsReadWhole`, a guard: four alarms, `rejected` 0, both settings, and each alarm equals the one it was made from.
- `anUnknownChallengeCostsOnlyItself`: a chain with `MATH` and `JUGGLING` gives an alarm with `Chain(MATH)`, `rejected` 0. Today
  1 is rejected. A `Single` with `JUGGLING` is rejected, before and after.
- `aStructurallyInvalidAlarmIsSkippedNotFatal` stays as it is and has to pass: `{"kind":"teleport"}` is still rejected.

`domain/src/test/kotlin/com/ultimatealarm/domain/model/AlarmDraftTest.kt`, new. The class doesn't exist today; what today's editor does
is said where it differs.

- `anUnchangedAlarmComesBackUnchanged` (Q-05): `everySettingChanged` is an alarm in which nothing has its default: id 7, 06:45 on
  Monday and Sunday, a skip, 10 minutes of gentle wake with sunrise, "Gym", `HARD`, `Chain(OCR, QR_BARCODE)`, replacement
  `MEMORY`, `SnoozePolicy(2, listOf(9, 4), true)`, wake-up check after 3 minutes with 90 seconds, 60 s, `HEARTBEAT`, a sound, a
  label, a code, `REGISTERED_TEXT`, `SQUATS`, 120 steps. `of(it).toAlarm()` equals it. Today's editor loses the skip and the
  90 seconds.
- `noSettingIsForgotten`: with Java reflection over the fields of `Alarm`, `AlarmSchedule`, `SnoozePolicy` and `WakeUpCheckPolicy`, each
  value in `everySettingChanged` differs from that of `Alarm(schedule = AlarmSchedule(LocalTime.of(7, 0)))`. Left out by name: `enabled`,
  `snoozedUntil`, `snoozeCount`. So a new setting that nobody put into the test fails here.
- `savingSwitchesOnAndEndsTheSnooze`: `enabled = false`, `snoozedUntil` and `snoozeCount = 2` give on, null and 0.
- `theSkipStaysWhileTimeAndDaysStay` (U-44): another name: `keepsSkip`, and the alarm has the skip. Minute 46: `skipRemoved`, no
  skip. Back to 45: the skip is there again. Another day: removed. Without a skip both are false.
- `theLastChallengeStays` (U-115): `withoutChallenge(MATH)` on a chain with only Math changes nothing. From `[MATH, SHAKE]` one can go.
- `modesKeepWhatWasChosen`: `[SHAKE, MATH]` to `SINGLE` is `[SHAKE]`; `withChallenge(OCR)` there is `[OCR]`; in `CHAIN` it is added at the end, and
  a second time changes nothing.
- `whatIsMissingHasAName` (U-02): the four combinations for a label, a blank label, and a code, each also with the challenge not chosen.
- `snoozingCanBeSwitchedOnAgain`: lengths `[9, 4]`, `snoozes = 0`: `NO_SNOOZE`. `snoozes = 2` again: `[9, 4]`.
- `aDraftSurvivesBeingStored`: `Json.decodeFromString(Json.encodeToString(draft))` equals it, for `everySettingChanged` and for `new()`.

Check by hand:

- **An update.** Install the build of `main`, create an alarm with "Chain" and two challenges and one with
  "Random", then install this build over it (`adb install -r`). Both still have their challenges, and `adb shell dumpsys alarm` has both.
- **A damaged row.** With the app closed:

  ```bash
  adb root
  DB=/data/data/com.ultimatealarm.app/databases/ultimate-alarm.db
  adb shell "sqlite3 $DB \"UPDATE alarms SET preAlarmMinutes = 500 WHERE id = 1\""
  ```

  Open the app. With the build of `main` it closes at once. With this one both alarms are in the list and in `dumpsys alarm`.
  Then `UPDATE alarms SET planJson = replace(planJson, 'MATH', 'JUGGLING') WHERE id = 1` with a chain that has Math: the other challenge
  stays, and the log has one `ALARM_PART_BAD id=1 part=planJson`. Last, `UPDATE alarms SET planJson = '{' WHERE id = 1`, and its time two minutes ahead
  (`hour`, `minute`): open the app once, and the alarm rings at that time, with Math. The list doesn't say anything about it before T53. If the image has no `sqlite3`, copy the database with its `-wal` and
  `-shm` files to this computer, change it there and copy it back.
- Export a backup with this build and import it on an app without alarms: nothing is skipped.

Documents: only this brief. ADR-042, ADR-043 and the row in
`docs/SPEC.md` are written. For T58 to collect, `CHANGELOG.md`: "One damaged alarm no longer stops all the others, and it still rings itself, with Math."

Done when:

- All tests above pass, and the two samples were written by the code before the change. The pull request says how.
- `./gradlew :domain:koverVerify` passes with the draft.
- Both checks with a changed database went as described.

Found on the way:
