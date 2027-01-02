# T49 Your alarms as a file

Status: open · Wave: 7 · Depends on: T03, T06, T14, T23, T28, T33, T34 · Size: medium

Goal: Loading a file says exactly what happened: how many alarms were added, were already here, couldn't be read, and whether they are
on. An alarm that is here with other settings is changed only after a yes.

Answers: E-35, U-127, U-131, U-132, Q-27. Partly: U-133.
Requirements: R-503. R-516: the usual bedtime in the file, and that loading says so. It must keep R-104 and R-124 and holds for the file what
ADR-071 says.

Design: `docs/design/spec.md`, "Settings", "File". In `docs/design/screens/`: `settings-saved-file-light.png`, `settings-loaded-partly-light.png`,
`settings-file-error-light.png`. The sheet has no picture; its title is fixed.

Decided here:

- **A loaded file never ends a snooze and never changes a ring that isn't over.** An alarm is replaced only through `AlarmCoordinator.save`. It
  refuses one that is snoozed, rings, waits behind another ring, or was cut off and is about to come back (T28); otherwise it could come back
  with an easier challenge. That alarm stays as it is, the page says so, and every other one is changed. New alarms are stored and armed
  all the same; that touches no ring.
- **A loaded alarm is never stored without being armed.** Storing and arming are one piece in the AppScope, arming comes in a `finally`, and it runs even
  if nothing was new. So loading the same file again also repairs what wasn't armed the first time.
- An open skip stays when an alarm is replaced. The file knows nothing of it, and the person chose it for tomorrow.
- Each alarm on the phone has one partner in the file at most, equal ones first. So two alarms that differ only in their code both come in, and
  the second one isn't offered as a new version of the first.
- Two alarms in the file that are equal in everything come in once, as today. The second counts as already here.
- (seen) One question for all alarms that differ, with a list. Under each name it says if the alarm would be switched off or on. Ten questions
  one after the other would be tapped away.
- (seen) "Keep mine" is the filled button. Back, a tap beside the sheet and leaving the page mean the same.
- (seen) If some of the added alarms are switched off, the sentence says how many. Nothing is said if all are on, as in the picture.
- (seen) After saving, the sentence about registered texts and codes always stands there, also if no alarm has any.
- (seen) After half a second of work "Saving…" or "Loading…" stands in the place of the answer. A file in the cloud can take long.
- (seen) A backup that was cut off while it was copied isn't called "not a backup": it says that the file is damaged.
- Android's file picker can show a file with a changed name; the name in the sentence is the one the picker gives afterwards. Without one the sentence has none.

Change:

**First commit: what decides about storing and arming**

1. `domain/src/main/kotlin/com/ultimatealarm/domain/backup/Backup.kt`. The form of the file doesn't change; `VERSION` stays 1.
   - `compare(incoming, here)` in place of `newOnly`. Two alarms are equal if nothing is left that differs after `id`, `snoozeCount`, `snoozedUntil` and `skipDate`
     are taken out. Three rounds, each in the order of the lists: (1) equal to one here → `same`; it may be the partner of several equal ones; (2) the
     rest: same time, days and label as one here that has no partner yet → `different`, and that one is taken; (3) the rest is `added`, each once; an equal
     second one counts as `same`.
   - `BackupException(reason, cause)` without a sentence, because `:domain` has no texts. `decode`: not JSON, and the text has `"ultimate-alarm-backup"` in it → `BROKEN`, otherwise
     `NOT_A_BACKUP`; no object or another `format` → `NOT_A_BACKUP`; a higher `version` → `NEWER_APP`; `alarms` isn't a list → `BROKEN`.
2. `app/src/main/kotlin/com/ultimatealarm/app/data/BackupFile.kt` (T23), as under "Provides", on `Dispatchers.IO`:
   - `write`: in the order of T23, the whole text first. The name comes from a query for `OpenableColumns.DISPLAY_NAME` afterwards, in `runCatching`; null if there is none.
   - `read`: text, `decode`, `compare` with `repository.all()`. Then `withContext(NonCancellable)`: `repository.save` for each added alarm; one that fails doesn't stop
     the others, the first error is kept; `settings.import`; in a `finally` `coordinator.rescheduleAll("import")`, always. Then the kept error goes out. More than
     2 MB is `NOT_A_BACKUP`. `bedtime`, `usualBedtime` and `colors` compare `settings.export()` before and after: `bedtime_enabled` or `sleep_minutes`, `usual_bedtime` (T33), and
     `look_set` (T18).
   - `replace`: for each pair, under `NonCancellable`: if `repository.get(here.id)` is null, it stays. Otherwise `coordinator.save(file.copy(id = here.id,
     …))` with the row's `skipDate` if `NextFireCalculator.openSkip(…)` (T20) isn't null, otherwise null. `SnoozedAlarmException` (T28), with or without a time in it: it stays. Nothing
     here asks by itself whether something rings. Any other error is kept, the next one goes on, and the first error goes out at the end. An alarm with a `NotArmedException` (T03) counts as changed; the coordinator tries again by itself.
3. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/FileViewModel.kt` (T23): `state`, `useFile`, `keepMine`, `done` in place of `message` and `messageShown`. In this commit its sentences are
   still today's, and `ask` is always empty. Everything that stores runs with `keepGoing` in the AppScope, with the events of T23; `replace` gets `BACKUP_REPLACE_FAIL`.

**Second commit: the page**

4. `FileViewModel.kt`: the sentences of the table below. A `save` or `load` while `busy` does nothing. `load` with a `different` that isn't empty: `said` is the sentence so far, `ask` is filled.
   `useFile` empties `ask` at once, so a second tap finds nothing, calls `replace` and builds the sentence anew with what came of it. `keepMine` empties `ask` and adds "… stayed as it
   is". The order in the sentence: added, already here, changed or kept, not read, bedtime reminder and colors, usual bedtime.
5. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/FileSection.kt` (T34):
   - Under the rows the answer: icon 28 dp, gap 12, `text16Bold`; `icon_check` in `ink`, or `icon_warn` and text in `error`. `LiveRegionMode.Polite`, 14 dp above, 16 below, as T34 has it.
   - `LookSheet` (T14) as long as `ask` isn't empty: title "Use the file’s version?", the sentence, then a list: "06:30 Work" in `text16Bold`, without a name the days; below it in `text16`
     "Would be switched off" with `icon_warn` in `error`, or "Would be switched on", or nothing. Times from `rememberTimes(clock)` (T07). Buttons "Keep mine" (`main`), "Use the file’s version".
     `onClose = vm::keepMine`. The state is in the view model, so turning the phone keeps the sheet.
   - `FileSection(vm)` keeps its one parameter. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/settings/SettingsPage.kt` isn't touched.
6. New: `app/src/main/res/values/strings_file.xml`, `_` is a no-break space. Numbers of alarms come from `Counts.of(res, Count.ALARMS, n)` (T07). Only
   `file_same_many`, `file_unreadable` and the second value of `file_added_off` take the bare number: "3 were already here. 1 couldn’t be read."

   | Name | Text |
   |---|---|
   | `file_saving`, `file_loading` | Saving… · Loading… |
   | `file_saved`, `file_saved_unnamed` | %1$s saved to “%2$s”. The file includes your registered texts and codes. · %1$s saved. The file includes your registered texts and codes. |
   | `file_added`, `file_none_added` | %1$s added. · No new alarms. |
   | `file_added_off`, `file_added_one_off` | %1$s added, %2$s of them switched off. · 1_alarm added. It is switched off. |
   | `file_same_one`, `file_same_many` | 1 was already here. · %1$s were already here. |
   | `file_changed` | %1$s changed to the file’s version. |
   | `file_kept_one`, `file_kept_many` | 1_alarm stayed as it is. · %1$s stayed as they are. |
   | `file_left_one`, `file_left_many` | 1_alarm is snoozed or ringing and stayed as it is. · %1$s are snoozed or ringing and stayed as they are. |
   | `file_unreadable` | %1$s couldn’t be read. |
   | `file_bedtime`, `file_colors`, `file_bedtime_colors` | Bedtime reminder updated. · Colors updated. · Bedtime reminder and colors updated. |
   | `file_usual_bedtime` | Usual bedtime updated. |
   | `file_not_ours` | This file isn’t an Ultimate Alarm backup. Choose the file you saved from this app. |
   | `file_broken` | This backup is damaged. Save it again on the other phone, then load the new file. |
   | `file_newer` | This file comes from a newer version of the app. Update the app, then load it again. |
   | `file_not_read` | The file couldn’t be opened. Copy it to this phone, then load it again. |
   | `file_not_saved` | The file couldn’t be saved. Choose another place and try again. |
   | `file_not_finished` | Loading didn’t finish. Load the file again. Alarms that are already here aren’t added twice. |
   | `file_ask` | Use the file’s version? |
   | `file_ask_one`, `file_ask_many` | 1_alarm has other settings in the file. · %1$s have other settings in the file. |
   | `file_ask_off`, `file_ask_on` | Would be switched off · Would be switched on |
   | `file_use`, `file_keep` | Use the file’s version · Keep mine |

7. `app/src/main/res/values/strings_saving.xml` (T03): `saving_file_written`, `saving_file_write_failed`, `saving_file_read_failed` and `saving_import_failed` go. `saving_failed` stays.

Which error gives which sentence: `BackupException` → the sentence of its reason; `FileNotReadException` (T23) → `file_not_read`; any other error while loading or replacing → `file_not_finished`;
any error while saving → `file_not_saved`. All of these have `isProblem`.

Provides:

- For nobody else so far. Package `com.ultimatealarm.domain.backup`:

  ```kotlin
  fun BackupCodec.compare(incoming: List<Alarm>, here: List<Alarm>): Compared
  data class Compared(val added: List<Alarm>, val same: Int, val different: List<DifferentAlarm>)
  data class DifferentAlarm(val file: Alarm, val here: Alarm)
  class BackupException(val reason: Reason, cause: Throwable? = null) : Exception(reason.name, cause) { enum class Reason { NOT_A_BACKUP, BROKEN, NEWER_APP } }
  ```
- Package `com.ultimatealarm.app.data`:

  ```kotlin
  data class SavedFile(val alarms: Int, val name: String?)
  data class ImportResult(val added: Int, val addedOff: Int, val same: Int, val different: List<DifferentAlarm>, val unreadable: Int, val bedtime: Boolean,
      val usualBedtime: Boolean, val colors: Boolean)
  class BackupFile { suspend fun write(target: Uri): SavedFile; suspend fun read(source: Uri): ImportResult; suspend fun replace(alarms: List<DifferentAlarm>): Int }
  ```
- Package `com.ultimatealarm.app.ui.main.settings`:

  ```kotlin
  data class FileState(val busy: Boolean = false, val said: String? = null, val isProblem: Boolean = false, val ask: List<DifferentAlarm> = emptyList())
  @HiltViewModel class FileViewModel { val suggestedName: String; val state: StateFlow<FileState>; fun save(target: Uri); fun load(source: Uri)
      fun useFile(); fun keepMine(); fun done() }                                  // done: takes the answer away, before the picker opens
  @Composable fun FileSection(state: FileState, onSave: () -> Unit, onLoad: () -> Unit, onUse: () -> Unit, onKeep: () -> Unit, clock: Clock)
  ```

Leave alone:

- What the file holds and how it is written down. Registered codes stay readable in it; a hash would be another form of the file.
- `AlarmCoordinator` and `SettingsStore`. The rows' names and the heading stay as they are, in `app/src/main/res/values/strings_settings.xml` (T34).
- `PRIVACY.md` and the text in the app already say what the file holds (T34).

Tests first:

`domain/src/test/kotlin/com/ultimatealarm/domain/backup/BackupCodecTest.kt`. "Names first": `compare` with today's `newOnly` in it, `different` empty.

- `onlyTheIdASnoozeAndASkipMayDiffer` (R-503): `full` of this file against `full.copy(id = 5)`, snoozed, and with a `skipDate`: `same` 1, nothing else. A guard.
- `anAlarmThatIsOffHereIsAskedAbout` (E-35): in the file on, with a wake-up check; here the same one off, without: one `different`, nothing added. Before: `same`.
- `twoAlarmsWithDifferentCodesBothComeIn` (E-35): two scan alarms at 07:00 that differ only in `registeredCode`; nothing here: two added. Here the first: `same` 1, added 1. Before: one added, then none.
- `eachAlarmHasOnePartner`: here "A" 07:00 easy; the file has it normal and hard: one `different` (normal), one `added` (hard). Before: none of it.
- `importSkipsDuplicates` stays with its values through `compare`: added `b`, `same` 2. `a` differs in nothing but the id. A guard.
- `eachErrorHasItsReason` (U-132): "not json", `{"format":"other"}`, `[]` and `{}` → `NOT_A_BACKUP`; `"version":99` → `NEWER_APP`; the first 200 characters of a real file, and `"alarms":{}` → `BROKEN`.
  Before: no reason. The two tests with `assertThrows` stay.
- `aFileOf100StillComesIn`: `/backup/backup-1.0.0.json` (T06): `rejected` 0, all `added` with nothing here, all `same` against themselves. A guard for the form of the file.

`app/src/test/kotlin/com/ultimatealarm/app/data/BackupFileTest.kt` (T23), on a `SchedulingRig` (T03) with a real `SettingsStore`. A 07:00 and B 08:00 on weekdays are on. "Armed" means: `rig.scheduler.armed` has MAIN for it.

- `everyLoadedAlarmIsArmedEvenIfThePageIsLeft` (R-503): the view model's store is cleared at the second "insert" of the DAO. Two rows, both armed. T23's case under its old name; it stays and guards this.
- `oneAlarmThatFailsDoesntStopTheOthers`: three alarms, the second "insert" fails: the first and the third are stored and armed, and the error goes out. Before: only the first.
- `loadingAgainArmsWhatWasLeft`: `rig.scheduler.failSchedule = true`: `read` throws, two rows, none armed. `failSchedule = false`, `read` again: `same` 2, both armed. Seen to fail with a
  reschedule that runs only if something was new.
- `aLoadedFileNeverEndsASnooze` (R-104): A is here, snoozed until 06:40, SNOOZE armed; the file has A off. `read`: one `different`, A as before. `replace`: 0; A is on, still snoozed, SNOOZE is
  armed. With B beside it, also different: 1, B has the file's version. Before: `replace` isn't there; seen to fail with `repository.save` in it.
- `aLoadedFileNeverTouchesARing` (R-104): `RingingSession.begin(RingState(alarmId = 1, …))`, `rig.mirror.ringing` is A and RESCUE is armed for it. `read` with A off, B with another challenge and a new C: C is armed, RESCUE
  stays, `RingingSession.state` is the same. `replace`: 1. A's row is as before, B has the file's version. `RingingSession.end()` in `@After`. Seen to fail with `repository.save` in it.
- `aLoadedFileNeverChangesACutOffRing` (R-104): nothing rings, but `rig.mirror.ringing` has A since 06:29, and RESCUE is set for it at 06:30:15, as after a crash. The file has A with an easier
  challenge. `read`: one `different`. `replace`: 0; A's row and `rig.mirror.ringing` are as before, and RESCUE is set for A at 06:30:15 or sooner (a reschedule may bring it nearer, T44). Seen to fail with `repository.save` in it.
- `theFilesVersionIsArmed`: A off here, on in the file: `replace` gives 1, same id, armed for 07:00 today. The other way round: off, nothing armed for it. A on here
  with `skipDate` today, another challenge in the file: it is armed for tomorrow.
- `settingsCountOnlyIfTheyChange` (U-131): the file says reminder on, here off: `bedtime` true, `colors` false. Loaded again: both false. With `look_set` "COBALT": `colors` true.
  With `usual_bedtime` "22:30" (R-516): only `usualBedtime` is true, and `settings.usualBedtime` is 22:30; a file without the key leaves it there, and all three are false. Before: no such values.
- `theNameComesFromThePicker`: a `ContentProvider` for `backup` that answers `DISPLAY_NAME` with "ultimate-alarm-backup.json": `write` gives 4 and that name; without a provider null. In both cases the file can be read by `decode`.

New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/FileViewModelTest.kt`, on the same rig. "Names first": today's sentences.

- `theAnswerSaysEverything` (R-503, U-127, U-131): the file has 2 new alarms, 3 that are here, one with 25:00, and the reminder on: "2 alarms added. 3 were already here. 1 couldn’t be read. Bedtime reminder updated." One
  new, off: "1 alarm added. It is switched off." Nothing new, one here: "No new alarms. 1 was already here." The same with another usual bedtime: "No new alarms. 1 was already here. Usual bedtime updated." (R-516) Before: "Imported 2 alarm(s), 3 already present, 1 invalid skipped".
- `nothingChangesWithoutAYes` (R-503): A differs. `ask` has one pair, the row is as before. The store is cleared, a new view model: `ask` is empty, the row is as before. The same after `keepMine()`, with "1 alarm stayed as it is."
  Before: A is "already present", nobody asks.
- `aYesChangesAndSaysSo`: `useFile()` twice in a row: `ask` is empty at once, one `save`, "1 alarm changed to the file’s version." Snoozed: "1 alarm is snoozed or ringing and stayed as it is."
- `eachErrorSaysWhatToDo` (U-132): "not json", a cut-off file, version 99, a supplier that throws while reading and while writing, a DAO that fails: the six sentences, each with `isProblem`. Before: "Not a valid backup file" and others.
- `aSecondTapWhileLoadingDoesNothing`: `load` twice while the first one waits: two rows, not four.
- `savingSaysWhatIsInTheFile` (Q-27, R-503): with four alarms and the provider from above: "4 alarms saved to “ultimate-alarm-backup.json”. The file includes your registered texts and codes." Before: "Backup saved".

New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/FileScreenshotTest.kt`, `ScreenRig(checkAccessibility = true)`, `FileSection` with plain values. First commit: `file_today_loaded` and `file_today_failed`, with today's sentences; they go in the second. Then:

- `file_saved_light`, `file_loaded_light` in PHONE and SMALL, `file_error_light`, `file_error_dark`, `file_loading_light`.
- `file_ask_light` in PHONE, TURNED and SMALL, `file_ask_dark`: "Work" would be switched off, "Class" on, "Long run" has other settings.
- `theSheetKeepsMineWhenItIsClosed`: Back and a tap beside the sheet call `onKeep` once and `onUse` never. A screen reader hears "06:30 Work, Would be switched off" as one.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/settings/SettingsScreenshotTest.kt`: `settings_trouble_light` calls the new `FileSection` and is recorded anew: the sentence has its icon now. T48 gives the
same picture a new row in this wave: whoever comes second records it again on top of the other.

Check by hand, with `PKG=com.ultimatealarm.app.debug`:

- Save to a file, then `adb shell pm clear $PKG`, go through the setup and load the file: the sentence names every alarm, and `adb shell dumpsys alarm | grep $PKG` has one for each that is on.
- Switch one alarm off and give another one a different challenge. Load the same file: the sheet names both. Turn the phone: it is still there. Back: nothing has changed. Load again, "Use the file’s version": both are as in the
  file, and the one that was off is in `dumpsys alarm`.
- Leave at once: choose the file and press Home in the same moment (`adb shell "input tap <x> <y>; input keyevent KEYCODE_HOME"` on the file in the picker). Every alarm is there and set.
- Snooze an alarm, load a file in which it is off, "Use the file’s version": it stays, the page says so, and it rings again on time.
- A picture with the name `x.json`, and a backup cut off with `head -c 300`, both pushed to `/sdcard/Download`: the two sentences.
- TalkBack: the answer is read once. 200 % text on a small phone: every row of the sheet and both buttons can be reached.

Documents: this brief. ADR-071 and R-503 are written. For T58 to collect, `CHANGELOG.md`: "Loading a file says what was added, what was already here and what couldn't be read, and asks before it changes an alarm."

Done when:

- All tests above are green, and each one that isn't called a guard was seen to fail first for the reason given.
- `grep -rn "newOnly\|messageShown\|saving_file\|saving_import" app/src domain/src` finds nothing.
- `BackupFile.kt` calls `repository.save` only for alarms that are new, and `coordinator.save` for every other.
- Every check by hand was done, and the pull request has the captures next to the three approved pictures.

Found on the way:
