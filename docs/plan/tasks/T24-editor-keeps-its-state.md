# T24 The editor keeps what you entered when the phone is turned

Status: open · Wave: 4 · Depends on: T03, T06, T07, T11, T18, T20 · Size: medium

Goal: Turning the phone, a changed text size or a phone call in between no longer throws away what was entered for an
alarm. Changing only the name of a skipped alarm no longer brings the skipped day back. "Skip next" and "Delete" can also
be found at the end of the editor.

Answers: A-03, A-08, U-09. Requirements: R-175 (for a draft that was kept; T18 has the rest), R-177, R-178; it touches
R-103. Partly: U-44 (the skip stays; T41 says what is skipped), U-03 and U-147 (Delete is in the editor now; T33 takes it off
the card), A-18 (the leftover comment in the editor; the others belong to the tasks of their files), Q-01 (the editor is
opened by tests now; the other screens have their own tasks).

Design: none. The editor looks as before. The new look comes with T41, T46 and T54.

Decided here:

- One `AlarmDraft` (T06) in `EditViewModel` is the only place where something entered is kept. No section keeps a copy of
  its own.
- It is kept as text in `SavedStateHandle`, so it also survives Android closing the app. Storing half an alarm in the
  database was turned down: it could ring.
- A kept draft can outlive its alarm. So the editor asks whether the alarm is still stored, when it opens and when it saves. Otherwise
  it would say "saved" about an alarm that doesn't exist, and nothing would ring.
- (seen) "Backup if a challenge can't run" moves from the challenges to the end of the page, where the new design has it. So
  T46 and T54 can each replace one file. The text stays until T54.
- (seen) "Skip next" in the editor changes the draft and counts with Save, like everything else on the page. In the list
  it still counts at once.
- (seen) "Delete" deletes at once and goes back to the list, like the one on the card today. Undo comes with T53.
- The open scan window is part of the state: turning the phone while scanning leaves it open.
- If a snoozed alarm is refused (T28, in this wave), the editor says the same as after any failure. T41 asks the question.

Change:

Three commits: pictures of today's editor, the state, then the split.

**First commit: pictures**

1. New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/EditScreenshotTest.kt`, in the form of the example in T07, theme
   `UltimateAlarmTheme`. It has
   `internal object EditSamples { val fresh: AlarmDraft; val full: AlarmDraft }`. `full` has no setting at its default: 06:45 on
   Monday and Wednesday, "Gym", a chain of Scan text, QR / barcode and Activity, Hard, and so on, with an invented label
   ("Fresh milk") and an invented code ("4006381333931", EAN-13).
   Pictures of today's page: `edit_new` and `edit_full` in `PHONE`, `TURNED` and `SMALL`, and `edit_full_end`, scrolled to the end.

**Second commit: the state**

2. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditViewModel.kt` with `EditState`, as under "Provides".
   - `open(id)` without a draft: id 0 gives `AlarmDraft.new()`, any other the stored alarm as `AlarmDraft.of(alarm)`, read in
     `viewModelScope`. If it isn't stored: `done = PageResult.Gone`. If `NextFireCalculator.openSkip(alarm.schedule, now, zone)` (T20) is null, the
     draft opens with `withSkip(null)`, because a skip that is over stays stored.
   - `open(id)` with a draft, in memory or in `SavedStateHandle`: the draft is never replaced. If the draft's own id isn't 0, `open` asks the
     repository whether that row is still there; if not, `done = Gone`. Not while `saving`, or the page's own "Delete" would end as `Gone`
     when the phone is turned in that moment.
   - Keys in `SavedStateHandle`: `edit_draft`, `edit_start` and `edit_scan` (the name of the `ScanKind`), written with each
     change. A text that can't be read counts as missing, for all of them, and the alarm is read again.
   - `save()`: `saving = true`, then `appScope.keepGoing("SAVE_FAIL") { coordinator.save(draft.toAlarm()) }` in the tap itself.
     Success: `done = Saved(id)`, and `saving` stays true. Failure: `saving = false`; if it is a `NotArmedException`, the draft takes
     over its `alarmId`, so the next try changes that alarm and adds none. `delete()` in the same way with `Deleted(id)`.
   - `save()` of a draft whose id isn't 0 first reads the row, inside the same `keepGoing`. If it is gone, nothing is stored or set, the
     `Result` is a failure with `AlarmGoneException`, and `done = Gone`, never `Saved`. `AlarmRepository.save` can't tell: updating a row that
     isn't there does nothing and throws nothing, and T20 keeps it that way.
   - A second call while one is running returns the running one. Both are called on the main thread only.
   - `clock` asks the provider each time. A clock that is kept would keep the time zone of the moment the page was opened.
3. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/EditRoute.kt`: `vm` is an `EditViewModel` now.
   - `LaunchedEffect(id) { vm.open(id) }`. Until the draft is there: the page with its top bar only.
   - `LaunchedEffect(state.done) { state.done?.let { leave(it) } }`. So the page is also left if the phone was turned while
     the alarm was being stored. This takes the place of the guards that T03 and T18 put here.
   - While `state.saving`, taps on Save, Delete and Back do nothing. Saving takes a few milliseconds.
   - On failure the Toast `R.string.saving_failed` (T03), for Delete too. Not for `AlarmGoneException`: the page is left, and the list
     says "This alarm no longer exists" (T18).
   - The `ScrollState` is made here, above the choice between editor and scan window, so the editor is at the same place when
     the window closes.
   - Back with changes still leaves without a question. T41 asks.
4. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmEditScreen.kt`:
   `AlarmEditScreen(draft, clock, scroll, onChange, onSave, onBack, onDelete, challenge, more)`. `build()`, all `remember`ed values, the private
   `PlanMode` and the comment "Registration actions provided by the host" go.
   - The time: `rememberTimePickerState` starts with the draft, and every complete time goes to `onChange` through a `snapshotFlow`. Use the
     current draft there (`rememberUpdatedState`), or an old one would undo what was changed since.
   - The label: `rememberTextFieldState(draft.label)`, passed on through a `snapshotFlow` in the same way, with
     `InputTransformation.maxLength(Alarm.MAX_LABEL)`. A field that shows the value of a `StateFlow` loses letters when someone types fast.
   - Above Save, only for a stored alarm (`!draft.isNew`): "Skip next" or "Don’t skip" if it has days, and "Delete". Skipping is
     `onChange(draft.skipNext(clock.instant(), clock.zone))`, and "Don’t skip" stands there while `NextFireCalculator.openSkip(draft.toAlarm().schedule,
     …) != null` (T20). "Delete" stands 24 dp below it, never beside it: in the list the two were mixed up.
5. `domain/src/main/kotlin/com/ultimatealarm/domain/model/AlarmDraft.kt`: the three functions under "Provides".

**Third commit: the split**

6. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/ChallengeSection.kt` (from "Challenge" to the codes) and
   `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/MoreSections.kt` (from "Snooze" to "Wake-up check", then the backup). Both draw full
   width, without a margin at the side and without scrolling. Each wraps itself in `UltimateAlarmTheme` with a `Surface` in its background
   colour, because T41 puts a page in the new look around them, where the old text could otherwise stand black on dark. The small helpers
   `Section`, `Toggle` and `Choice` go along, each private to its file.
   - Mode, challenges and skips change only through `withMode`, `withChallenge` and `withoutChallenge`, so the last challenge can no longer be
     switched off: a tap on it does nothing.
   - The slider for snoozes goes to 5, but a stored alarm may have up to 10. Show 5 and keep the number until someone moves it.
7. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/RegisterRoute.kt`: opens today's `ScanRegistrationDialog(kind, …)`. That window
   reports the result and then closes itself, so the route passes on only the first of the two.
8. New: `app/src/main/res/values/strings_edit_today.xml`: `edit_today_skip` "Skip next", `edit_today_dont_skip` "Don’t skip", `edit_today_delete`
   "Delete". T41 deletes this file. The other texts of today's editor stay where they are.

Provides:

- For T41. Package `com.ultimatealarm.app.ui.main.edit`:

  ```kotlin
  data class EditState(val draft: AlarmDraft? = null, val start: AlarmDraft? = null, val scan: ScanKind? = null,
      val saving: Boolean = false, val done: PageResult? = null) { val changed: Boolean }     // draft != start
  @HiltViewModel class EditViewModel(saved: SavedStateHandle, repository: AlarmRepository, coordinator: AlarmCoordinator,
      @AppScope appScope: CoroutineScope, clocks: Provider<Clock>) {
      val state: StateFlow<EditState>
      val clock: Clock
      fun open(id: Long)
      fun change(draft: AlarmDraft)
      fun scan(kind: ScanKind?)
      fun registered(result: Registered?)      // takes it into the draft and closes the window; null only closes it
      fun save(): Deferred<Result<Long>>
      fun delete(): Deferred<Result<Unit>>
  }
  class AlarmGoneException : Exception()       // save() of an alarm that is no longer stored; `done` is Gone then, and no message is shown
  ```
- For T53: `EditRoute(id: Long, leave: Leave, vm: EditViewModel = hiltViewModel())`. `PageResult.Saved(id)` and `Deleted(id)` come only after success,
  and `Saved` only for an alarm that is stored.
- For T46: `ChallengeSection(draft: AlarmDraft, onChange: (AlarmDraft) -> Unit, onScan: (ScanKind) -> Unit)`. For T54:
  `MoreSections(draft: AlarmDraft, onChange: (AlarmDraft) -> Unit)`. These signatures stay until the end.
- For T47. Package `com.ultimatealarm.app.ui.main`, `onDone` is called once, null means closed without a result:

  ```kotlin
  sealed interface Registered {
      data class Text(val text: String) : Registered
      data class Code(val code: RegisteredCode) : Registered
  }
  @Composable fun RegisterRoute(kind: ScanKind, onDone: (Registered?) -> Unit)
  ```

  `ScanKind` stays in `ScanRegistrationDialog.kt` until T47 moves it.
- For T41. Package `com.ultimatealarm.domain.model`:

  ```kotlin
  fun AlarmDraft.nextRing(now: Instant, zone: ZoneId): Instant?     // when it rings if it is saved now
  fun AlarmDraft.skipNext(now: Instant, zone: ZoneId): AlarmDraft   // unchanged without days or while a skip is open
  fun AlarmDraft.dontSkip(): AlarmDraft
  ```
- For T33: "Skip next" and "Delete" are in the editor, so the card can lose them.
- `EditSamples` and the class `EditScreenshotTest` for T41 and T54.

Leave alone:

- The list and its buttons: T33. `MainViewModel`, `AlarmCoordinator`: T28 has them in this wave.
- `ScanRegistrationDialog.kt`: T47 rebuilds it. Only call it.
- The text "No text registered" and saving without a label or code: T41.
- The names "OCR", "Backup", "Pre-alarm": T46 and T54 replace them with the page.

Tests first:

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/EditViewModelTest.kt`: `@RunWith(AndroidJUnit4::class)`, `@Config(sdk = [35],
application = Application::class)`, with `SchedulingRig` (T03) and `ScreenRig` (T07). The rig's moment is Tuesday, 27 October 2026, 06:30 UTC.

- `turningKeepsWhatWasEntered` (U-09, R-177). Write it against today's page first: `rig.show`
  with `AlarmEditScreen(initial = null, …)`, tap "Sat", enter the label "Gym", choose "Shake", `rig.recreate()`. Today the label is empty, "Sat" is off
  and "Math" is chosen. Then move it to `EditRoute` with a view model of its own: all three are still there.
- `androidClosedTheApp`: change the draft, open the scan window for a code, build a second view model on a `SavedStateHandle` with the
  same values and call `open` again: the same draft, the same `start`, `scan = CODE`, `changed` is true. For a new alarm and for a stored one: the
  draft isn't read again, although the row is there.
- `aKeptDraftWithoutItsAlarm` (R-175): alarm 1 is open with another name, then its row goes (`dao.delete(1)`). A second view model on a
  `SavedStateHandle` with the same values, `open(1)`: `done = Gone`. In the first one `save()`: a failure, `done = Gone`, no row, nothing set. An
  `open` that trusts the draft and a `save()` that trusts the id give `Saved(1)` here, and nothing would ring.
- `aScannedCodeIsKeptToo`: `registered(Code(…))`: it is in the draft, the window is closed, and a second view model has it.
- `turningWhileScanningKeepsTheWindow`: `scan(CODE)`, `recreate()`: "Scan a QR code or barcode" is shown.
- `textThatCantBeReadIsMissing`: `edit_draft` = "{bad": the stored alarm is read.
- `savingUnchangedChangesNothing` (Q-05, R-178): store `EditSamples.full` with a skip for
  tomorrow and a wake-up check of 90 seconds, open, `save()`: the stored alarm is equal. Today's page puts the 90 back to 60 and
  removes the skip.
- `savingSwitchesOn`: an alarm that is off is on afterwards, and set.
- `onlyTheNameChangedKeepsTheSkip` (U-44): daily at 07:15, tomorrow skipped. A new name: `skipDate` is still there. 07:20: it is gone.
  With 26 October skipped, which is over: the draft opens without a skip, and `changed` is false.
- `aSecondTapSavesOnce`: `save()` twice before anything ran: the same `Deferred`, one new row.
- `savedWhileThePhoneIsTurned`: `save()`, `recreate()`, then let it run: `leave` gets `Saved(1)` once.
- `aFailedSaveKeepsThePage`: `dao.fail = true`: `done` is null, `saving` false, the draft unchanged. With `scheduler.failSchedule = true` the draft
  has id 1 afterwards, and after `failSchedule = false` a second `save()` leaves one row.
- `deletingLeavesWithTheId`: tap "Delete": no row, nothing set, `leave` got `Deleted(1)`, also with `recreate()` right after
  the tap. A new alarm has no "Delete".
- `anAlarmThatIsGone`: `open(99)`: `leave` got `Gone`. A guard, T18 has this already.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/EditRouteTest.kt` (T18), changed because `vm` is an `EditViewModel` now: its three tests of the real
`EditRoute` build one on the same `SchedulingRig`. What they check stays, so they are guards here: `backAfterSaveLeavesOnePage`,
`saveTappedTwiceStoresOneAlarm`, `aMissingAlarmClosesTheEditor`. `AppNavTest.kt` beside it belongs to T23 in this wave.

`domain/src/test/kotlin/com/ultimatealarm/domain/model/AlarmDraftTest.kt`, at Tuesday, 27 October, 06:30 UTC:

- `nextRing`: 07:15 on weekdays is today; with today skipped it is Wednesday; without days and 06:00 it is tomorrow; an alarm that was off counts
  as on.
- `skipNext`: weekdays at 07:15 skips 27 October. A second call changes nothing. Without days nothing changes. `dontSkip` takes it back, and the
  draft equals `start` again.

Pictures: after the third commit only the moved backup and the new buttons may differ from those of the first. Put both into the pull request.

Check by hand:

- On the emulator, in the editor of a new alarm: change time, days, label and challenge, then one after the other:
  `adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1` (and 0 again),
  `adb shell cmd uimode night yes` (and `no`), `adb shell settings put system font_scale 1.5` (and `1.0`). Everything is still there each time.
- Android closes the app: press Home, `adb shell am kill com.ultimatealarm.app.debug`, open it from the recent apps. The editor is there
  with everything. Save: the alarm is in the list and in `adb shell dumpsys alarm`.
- The same with the scan window open.
- An alarm that is gone: open the editor of a stored alarm, press Home, send the debug command `clear`, then `am kill` as above, and open the
  app from the recent apps. The list comes, with "This alarm no longer exists".
- Delete an alarm in the editor: it is gone from the list and from `dumpsys alarm`.
- TalkBack (or the tree of `adb shell uiautomator dump`): the three new buttons have their texts as names and are at least 48 dp high.

Documents: only this brief. The rows in `docs/SPEC.md` and ADR-043 are written. For T58 to collect,
`CHANGELOG.md`: "Turning the phone no longer throws away what you entered for an alarm." and "A skipped day stays skipped when you change only the name or the sound."

Done when:

- All tests above pass, and `turningKeepsWhatWasEntered` was seen failing on today's page.
- `grep -n "mutableStateOf" app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmEditScreen.kt
  app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/*Section*.kt` finds nothing.
- The checks by hand went as described. The full check is green.

Found on the way:
