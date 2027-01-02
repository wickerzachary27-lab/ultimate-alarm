# T41 Editor: time, days, name and save in the new look

Status: open · Wave: 6 · Depends on: T03, T06, T07, T09, T13, T14, T15, T18, T20, T21, T23, T24, T28 · Size: large

Goal: Setting an alarm starts with the time. One sentence says when it will ring, Save is always in reach, a wrong time can't be
typed, and nothing entered is lost without a question.

Answers: U-18, U-41, U-42, U-43, U-44. Requirements: R-101, R-180, R-181, R-182, R-211; it touches R-103 and R-104.
Partly:

- U-19: the sentence is in the editor; the message after saving comes with T53.
- U-21: the editor follows the phone's 12 or 24 hours; list, nap, ringing and statistics do it in T33, T23, T25 and T35.
- U-114: the sentence "Rings …" says that the alarm will ring; "Saved and switched on" comes with T53.
- U-115: the last challenge can't be removed since T24; T46 draws it.
- U-64: the page has its name for a screen reader; the headings come with T46 and T54.
- U-136: the words of this part; those of challenge and snooze come with T46 and T54.

Design:

- `docs/design/spec.md`, section "Editor", and in "Motion" the rows "The editor opens" and "A number key is pressed".
- `docs/design/assets/code/screens-first.js`, `UA.screens.editor`: sizes and places. 1 px there is 1 dp here.
- `docs/design/screens/`: `editor-new-light.png`, `editor-time-dark.png`, `editor-time-light.png`, `editor-12-hour-light.png`,
  `editor-keyboard-dark.png`, `editor-keyboard-light.png`, `editor-cannot-save-light.png`, `editor-save-changes-dark.png`,
  `editor-save-changes-light.png`, `editor-skipped-light.png`, `turned-editor-time-light.png`, `still-editor-light.png`,
  `large-text-small-phone-editor-cannot-save-light.png`, `large-text-small-phone-editor-save-changes-light.png`, and the top part of
  `editor-edit-light.png` and its variants (`-dark`, `-2`, `-end`, `-cobalt`, `-graphite`). In all of them everything from "Challenge"
  down is T46's and T54's. The digits are drawn flat; 3D comes with T57.

Decided here:

- Each digit counts at once. "Set time" only closes the keys, so there is no second, unconfirmed time beside the one shown.
- (seen) A second digit that can't be right starts the number again with itself, as the design says: 2, then 7 gives 07. With 12 hours 1, then
  3 gives 3 o’clock. The digits and the sentence show it at once.
- (seen) Delete goes back to the hour and changes nothing yet; the next digit starts the hour anew. The page's code does the same.
- (seen) "Skip next" stands under the sentence of a stored alarm with days, at the place where "Don’t skip" appears. The pictures show only
  "Don’t skip". The list offers "Skip next" only for the next alarm (T33), so any other alarm needs it here.
- (seen) "The skip for tomorrow was removed" stands as a line of its own above "Rings …", until time and days are as before or the
  alarm is saved. Changing them back brings the skip back, without a word.
- (seen) On a low window (`Look.window.low`) the button "Skip next" or "Don’t skip" stands above the days on the right, because the left
  column has no room for it.
- (seen) If a label or code is missing, "Save changes?" has no "Save": the reason stands in its text, and "Keep editing" is the
  main button. A "Save" that does nothing would be a trap.
- (seen) The back arrow and the phone's Back do the same: first they close the keys, then they ask or leave.
- (seen) AM and PM are 48 dp high each, together 96, not 88 as in the page's code: 44 is too small for a finger.
- (seen) The digits are at most 480 dp wide, so they stay in proportion on an unfolded phone.
- The digits and everything below them stand where the pictures have them. `Digits` (T15) is 208 units high, the picture 178: the rest is empty room
  above the digits for a hop or a tumble, and in the editor they do neither. So `EditTime` cuts that room off at its upper edge, right under the bar.
  There it is 160 units above the floor. By T05 a standing digit reaches 133 units, and 155 while it turns round, so nothing visible is cut.
- (seen) If an alarm was stored but couldn't be set, Back leaves without a question. Everything entered is in the list by then, and the app goes on
  trying to set it (T03). "You changed this alarm and haven’t saved it" would be wrong.
- (seen) A long label stands on several lines, as in the pictures with large text, and the keyboard has "Done" in place of a new line.
- The sentence is spoken after each change, but not when only the minute goes on. Otherwise a screen reader would speak every minute.

Change:

Three commits: the missing label, the rules for typing, then the page.

**First commit: nothing registered gives the replacement** (R-211). Today an alarm with "My own label" and no label runs a word hunt instead,
which is another task than the one chosen.

1. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/ChallengeTypes.kt`: `OCR` also requires `Requirement.REGISTERED_TEXT`. The comment
   at `REGISTERED_TEXT` becomes "No label is missing: one is registered, or the alarm looks for a word."
2. `app/src/main/kotlin/com/ultimatealarm/app/core/Capabilities.kt`, `available`: `REGISTERED_TEXT` if `alarm == null`, or `alarm.ocrMode ==
   OcrMode.WORD_HUNT`, or the label isn't blank. Without an alarm (nap, test) a word hunt has to go on working.
   `ChallengeResolver` needs no change: it already replaces whatever lacks a requirement.

**Second commit: typing a time**

3. `domain/src/main/kotlin/com/ultimatealarm/domain/model/AlarmDraft.kt`: what stands under "Provides", and `AlarmDraft.new()` gets `days = emptySet()`.
   - `type(digit, keys, hours24)`, for the hour: with `typed == null`, or if `typed * 10 + digit` isn't an hour (24 hours: 0 to 23, 12 hours: 1 to 12),
     the number starts with `digit`. Otherwise the two digits are the hour.
   - A first digit counts as the hour at once. With 12 hours a first 0 changes nothing yet, because there is no hour 0.
   - The part is done after two digits, or after a first digit above 2 (24 hours) or above 1 (12 hours); then `TimeKeys(MINUTE)`. Otherwise
     `typed = digit`.
   - The minute goes the same way with 0 to 59 and a first digit above 5. When it is done: `TimeKeys(MINUTE)` again, so the next digit starts
     the minute anew.
   - With 12 hours morning or afternoon stays as it was: 12 in the morning is 0, 12 in the afternoon is 12.
   - `removedSkip`: null unless `skipRemoved`; otherwise `NextFireCalculator.openSkip` (T20) for the time and days the skip was made for.

**Third commit: the page**

4. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditViewModel.kt`, as under "Provides".
   - `keys` is stored in `SavedStateHandle` as `edit_keys`, like the other values there. `asking` and `failed` are not.
   - `change(draft)` also clears `failed`. `keys(…)` only changes `keys`.
   - `back()`: while `saving`: false. Keys open: closes them, false. `changed`: `asking = Unsaved`, false. Otherwise true.
   - `save()`: with `draft.problems()` not empty it stores nothing and returns a failure. Otherwise as in T24; `asking`, `failed` and `keys` are
     cleared first.
   - After a `NotArmedException` (T03) the draft takes over the stored id, as in T24, and `start` becomes that draft, in `SavedStateHandle` too. So
     `changed` is false and Back asks nothing, while `failed = Saving` stands above Save.
   - If `save()` or `delete()` fails with `SnoozedAlarmException` (T28): read the stored alarm. Is it snoozed
     (`isSnoozed(clock.instant())`)? Then `asking = Snoozed(SnoozedAsk(stored, EDIT or DELETE))`. The question comes only if the alarm was
     snoozed while the editor was open, because the list asks before it opens one.
   - Every other failure: `failed = Saving`. Only `AlarmGoneException` (T24) leaves the page with `Gone`, as there.
   - `solve()`: `saving = true`, `asking = null`, then `appScope.keepGoing("RING_NOW_FAIL") { coordinator.ringNow(ask.alarm, ask.change) }`. It can take 10 s.
     `true`: `saving = false`, and the ringing screen stands in front by then. `false` or a failure: also `failed = Ringing(snoozedUntil)`.
   - `open` never replaces a `done` that is there, and doesn't ask for the row while `coordinator.doneAfterRing` names this alarm. A phone turned during
     the early ring builds the page anew, and its `open` must not say "This alarm no longer exists" where the list should say "Deleted" with "Undo".
   - `ringDone(after)`: nothing for another alarm. Otherwise `coordinator.doneAfterRingRead()`; DELETE: `done = Deleted(id)`; EDIT: nothing, the page
     stands there as it was, and Save works now.
5. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/EditRoute.kt`, same signature:
   - The page stands in `ChosenLookTheme` (T18). `Box(Modifier.imePadding())` and both Toasts go: `LookPage` keeps clear of the keyboard, and the
     message stands on the page.
   - `BackHandler(enabled = state.scan == null && (state.keys != null || state.changed || state.saving)) { vm.back() }`. It is off when nothing is to
     be asked, so Android's own animation for Back stays. The arrow: `if (vm.back()) leave()`. Discard: `leave()`.
   - `vm.afterRing` is read only while the page is in front (`repeatOnLifecycle(RESUMED)`); the list does the same, and only one of them is in front.
6. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditScreen.kt`. `LookPage` (T14) with title, `onBack`, the bin for a stored alarm, `stage`,
   `WideShape.WITH_BARS`, `bottom`, and `scroll = null`, because the digits scroll away with the page on a tall window.
   - **Tall:** one column with `verticalScroll(scroll)`: `EditTime`, 14 dp, the sentence, 10 dp, the skip button, 16 dp, `DayCircles`, 14 dp, the label,
     30 dp, `challenge`, 30 dp, `more`, 20 dp. Side margin `Look.sizes.margin`, but none for `EditTime` and `DayCircles`.
   - **Wide:** `stage` holds `EditTime`, 14 dp and the sentence, from the top, and free room stands below them, as in the picture. `EditTime` takes the
     height it needs, at most what the sentence leaves (`weight(1f, fill = false)`), at least 66 dp. Everything else is on the right, in one
     column with `verticalScroll(scroll)`, with the same distances and margins. Without it label, challenge and rows are cut off.
   - **The days:** `DayCircles` (T13) gets the full width of its column and keeps its own margin. Its columns are at least 48 dp wide, 46 where the
     row has less than 328 dp, and a seventh of the row where it has less than 314 dp (R-207). Its ends may reach 4 dp over the edge, so don't
     clip it. If `ScreenRig(checkAccessibility = true)` (T09) reports these widths in `Shape.SMALL`, allow this one finding for the days and
     nothing else, with R-207 as the reason.
   - **Keys open:** `bottom` holds `NumberKeys(submit = null)` (T21), 10 dp, `MainButton("Set time")`. On a wide window both stand on the right in place of
     everything else, and there is no Save. Each tap on a key also calls `rememberFeedback().key()` (T14). Delete is `TimeKeys()`. Opening
     them takes the focus off the label, which closes the keyboard, and scrolls to the top. Touching the label closes the keys.
   - **Keyboard open** (`keyboardOpen` and the label has the focus): `EditTime` isn't drawn, and the order is label, days, sentence. Do this in one
     `Layout` that places its four children in another order. Don't move them in the composition: a field that leaves the tree loses
     the focus, and the keyboard would close again at once. Without `EditTime` the wide window fits above the keyboard too.
   - **The sentence:** `text20`, from 130 % text `text16Bold`, `accent`, centred. `rememberTimes(clock)` (T07) and `rememberNow(clock)` (T23) feed it:

     | When | Text |
     |---|---|
     | no days | `edit_rings_once` with `dayAt(next)` and `Durations.of` |
     | days | `edit_rings` with `every(days)`, `dayAt(next)`, `Durations.of` |
     | `NextFireCalculator.openSkip` gives a day | `icon_arrow` and `edit_skips` with `day(skipped)`, `dayAt(next)` |
     | `removedSkip` gives a day | `edit_skip_removed` with `day(…)` above the line for its days |

     `next` is `draft.nextRing(now, zone)` (T24). `liveRegion = Polite` stands on it only while `now` is still the moment of the last change of
     time, days or skip (`remember(draft.time, draft.days, draft.skip) { now }`), for the reason given above.
   - **The label:** `LookField` (T13) with `edit_label_hint`, `singleLine = false`, `KeyboardOptions(imeAction = ImeAction.Done)` and
     `KeyboardActions(onDone = …)`, which takes the focus away. That closes the keyboard. A line break that is typed or pasted becomes a space.
     It holds its text in a `rememberSaveable` of its own and passes each change on, at most `Alarm.MAX_LABEL` characters. A field fed by a
     `StateFlow` loses letters when someone types fast.
   - **Save:** `MainButton` with `why` from `draft.problems()`: NO_LABEL first, then NO_CODE. `state.failed` stands above it with `icon_warn` in
     `error`, `text16Bold`, as a polite live region, and `rememberFeedback().reject()` runs once; the button stays usable.
   - **Questions:** `LookSheet` (T14) for `Unsaved`, `onClose = stay`; `SnoozedQuestion` (T28) for `Snoozed`.
   - Nothing takes the focus when the page opens.
7. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditTime.kt`.
   - One call of `Digits` (T15): `rememberDigits(times.at(draft.time).digits, CrowdPose.STANDING)`, `colors = Look.colors.awake`, `least` = 500 units, 540 from
     130 % text. T57 switches 3D on in this one call, so don't make two for two shapes.
   - One unit is `s` dp: the smaller of width / `least` and, where the height is limited (a wide window), (height − 12 dp) / 178. `EditTime` is
     178 · `s` high and 12 dp more, for the lines below; that is the height the page sees.
   - `Digits` gets the width and 208 · `s` as its height, and stands 26 · `s` above the upper edge of `EditTime`. So its floor is 160 units below that
     edge, as in the page's code, and its lower edge 4 units below the 178. It stands in a box of its own, as large as `EditTime`, with
     `clipToBounds()`: the empty room neither lies over the bar nor takes a touch there. The buttons, AM and PM aren't in that box.
   - Two buttons lie over the digits. The middle between them is `state.colon(width, height, least)`, and one unit is `digitsScale(width, height,
     least)` dp (both T15, with the width and the 208 · `s` that `Digits` has): the hour from −173 to −26 units (−95 to −26 with three digits), the
     minute from +26 to +173, from the upper edge of `EditTime` to 8 dp below the 178 · `s`. Give both functions exactly the size that `Digits` has,
     not the part that is seen, or the buttons lie beside the digits.
     At the bottom of each a line: 4 dp `edge`, or 8 dp `accent` for the part being set, corner 4. Made with `Modifier.lookTap` (T13),
     `selected` while it is being set. A tap gives `TimeKeys(part)`, a tap on the part being set closes the keys.
   - With 12 hours everything moves 30 dp to the left, and at the right edge, 12 dp from it (8 from 130 % text), stands `Segments(upright = true,
     listWhenBig = false)`, 58 dp wide, in the middle of the 178 · `s`. Whether it is 12 hours: `times.at(draft.time).half != null`; the same answer goes to `type`.
8. New: `app/src/main/res/values/strings_edit.xml`:

   | Name | Text |
   |---|---|
   | `edit_title_new`, `edit_title` | "New alarm", "Edit alarm" |
   | `edit_delete` | "Delete alarm at %1$s" (spoken; the stored time, not the one being typed) |
   | `edit_hour`, `edit_minute` | "Hour, %1$d", "Minute, %1$d" (spoken, as shown: 6, not 18, with 12 hours) |
   | `edit_half` | "Morning or afternoon" (spoken; AM and PM come from `ClockText.half`) |
   | `edit_set_time`, `edit_save` | "Set time", "Save" |
   | `edit_rings_once` | "Rings once, %1$s, in %2$s" |
   | `edit_rings` | "Rings %1$s, next %2$s, in %3$s" |
   | `edit_skips` | "Skips %1$s, next %2$s" |
   | `edit_skip_removed` | "The skip for %1$s was removed" |
   | `edit_skip`, `edit_dont_skip` | "Skip next", "Don’t skip" |
   | `edit_label`, `edit_label_hint` | "Label", "Add a name, for example Work" |
   | `edit_why_label` | "Scan a label first, or choose another challenge." |
   | `edit_why_code` | "Scan a code first, or choose another challenge." |
   | `edit_leave_title` | "Save changes?" |
   | `edit_leave_text` | "You changed this alarm and haven’t saved it." |
   | `edit_discard`, `edit_stay` | "Discard", "Keep editing" |

   Existing: `saving_failed` (T03) for `Saving`, `snoozed_failed` (T28) with the time for `Ringing`.
9. Delete `app/src/main/kotlin/com/ultimatealarm/app/ui/main/AlarmEditScreen.kt` and `app/src/main/res/values/strings_edit_today.xml`.

Provides:

- For T54 and T57. Package `com.ultimatealarm.app.ui.main.edit`:

  ```kotlin
  class EditActions(val change: (AlarmDraft) -> Unit, val keys: (TimeKeys?) -> Unit, val save: () -> Unit, val back: () -> Unit,
      val discard: () -> Unit, val stay: () -> Unit, val delete: () -> Unit, val solve: () -> Unit)
  @Composable fun EditScreen(state: EditState, actions: EditActions, clock: Clock, challenge: @Composable () -> Unit, more: @Composable () -> Unit,
      scroll: ScrollState = rememberScrollState(), keyboardOpen: Boolean = WindowInsets.isImeVisible)
  @Composable fun EditTime(draft: AlarmDraft, keys: TimeKeys?, onKeys: (TimeKeys?) -> Unit, onChange: (AlarmDraft) -> Unit, modifier: Modifier = Modifier)
  // EditState (T24) also has:
  //   val keys: TimeKeys? = null, val asking: EditQuestion? = null, val failed: EditFailure? = null
  sealed interface EditQuestion { data object Unsaved : EditQuestion; data class Snoozed(val ask: SnoozedAsk) : EditQuestion }
  sealed interface EditFailure { data object Saving : EditFailure; data class Ringing(val again: Instant) : EditFailure }
  // EditViewModel (T24) also has:
  //   fun keys(keys: TimeKeys?); fun back(): Boolean; fun stay(); fun solve()
  //   val afterRing: StateFlow<AfterRing?>; fun ringDone(after: AfterRing)
  ```
  `EditScreen` only draws. The two slots stand in the scrolling column with the page's side margin, so `bringIntoView` works inside them.
  `EditTime` has the one call of `Digits`; T57 adds `lively = true` there.
- For T46: Save already says what is missing. `ChallengeSection` needs no reason of its own beside it.
- Package `com.ultimatealarm.domain.model`:

  ```kotlin
  enum class TimePart { HOUR, MINUTE }
  @Serializable data class TimeKeys(val part: TimePart = TimePart.HOUR, val typed: Int? = null)   // typed: a first digit that waits for a second
  data class Typed(val draft: AlarmDraft, val keys: TimeKeys)
  fun AlarmDraft.type(digit: Int, keys: TimeKeys, hours24: Boolean): Typed
  fun AlarmDraft.withAfternoon(on: Boolean): AlarmDraft
  fun AlarmDraft.removedSkip(now: Instant, zone: ZoneId): LocalDate?
  ```
- For T51, which changes `Capabilities.kt` next: `REGISTERED_TEXT` means that no label is missing. Keep that line. T43 reads `ResolvedChallenge.missing`.
- `EditSamples.work` in `EditScreenshotTest.kt`: 06:30, Monday to Friday, "Work", Math then Color Hunt, Normal, wake-up check after 5
  minutes, as in the pictures.

Leave alone:

- `ChallengeSection.kt` (T46) and `MoreSections.kt` (T54). They stand in the new page in their old look until then. That is expected.
- Storing and arming: T03's `save` and `delete` stay as they are. "Undo" after deleting: T53.
- `Digits`, `NumberKeys`, `LookPage`: if one of them doesn't fit, say so in the pull request instead of copying it.

Tests first:

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/ChallengeResolverTest.kt`:

- `ownLabelWithoutALabelGivesTheReplacement` (R-211): `resolve(Single(OCR), all - REGISTERED_TEXT, MEMORY)` is MEMORY for OCR, missing exactly
  `REGISTERED_TEXT`. Today OCR runs.

New: `app/src/test/kotlin/com/ultimatealarm/app/core/CapabilitiesTest.kt`, with Robolectric. `REGISTERED_TEXT` in `Capabilities.available(context, …)`:

- `theLabelIsMissing`: own label with null and with " ": not there. Today " " counts as a label.
- `noLabelNeeded`: a word hunt without a label, and no alarm at all: there. Today both are missing it.

`domain/src/test/kotlin/com/ultimatealarm/domain/model/AlarmDraftTest.kt`. None of these functions exists today.

- `noOrderOfDigitsGivesAWrongTime` (R-181): all 10,000 orders of four digits, from 06:30 and from 18:30, with 24 and with 12 hours. After each digit the
  hour is 0 to 23 and the minute 0 to 59; with 12 hours morning stays morning.
- `everyTimeCanBeTyped`: each of the 1,440 times as four digits with 24 hours; each hour from 1 to 12 with each minute, both halves of the day, with 12. The
  result is that time and `TimeKeys(MINUTE)`.
- Examples from 06:30: 7, 4, 5 → 07:45. 2, 7 → 07:30, minute next. 2, 5, 9 → 05:09, minute next. With 12 hours: 1, 3 → 3:30; 0 → still 6:30 with
  `typed = 0`; 0, 0 → the same; 1, 2 → 0:30 in the morning, 12:30 from 18:30.
- `aNewAlarmRingsOnce` (R-101): `new()` is 07:00 without days. T06's version has Monday to Friday; change that test.
- `removedSkip`: weekdays at 07:15, Tuesday 27 October skipped, at 06:30 UTC. Another name: null. 07:20: 27 October. Without Tuesday: 27 October. At 07:16 and
  another time: null, because the day is over. `dontSkip()` and then 07:20: null.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/EditViewModelTest.kt`. T24's cases stay, but two of them touch what has changed: in `turningKeepsWhatWasEntered` tap "Saturday", enter the label, and give the
challenge through `vm.change`, because T46 rebuilds that part next; in `turningWhileScanningKeepsTheWindow` check that `state.scan` is still CODE and no "Save" is there, because T47 rebuilds that window. "Delete" is the bin now, "Delete
alarm at …".

- `backAsksOnlyWithChanges` (U-43, R-182): unchanged: `back()` is true. Another name: false, `asking = Unsaved`. Name as before: true again.
- `backClosesTheKeysFirst`: keys open and a change: `back()` closes the keys and asks nothing; the second one asks.
- `halfANumberIsStillThere` (R-181): type 1, then a second view model on a `SavedStateHandle` with the same values, type 9: 19:30.
- `withoutALabelNothingIsStored` (R-211): own label, none scanned, `save()`: a failure, no row, `done` is null. The same for a code. Without the check both
  are stored.
- `aSnoozedAlarmAsks` (R-104): open the editor, then store a snooze until 06:40 for the alarm, change the name, `save()`: `asking = Snoozed(…, EDIT)`, `failed` null, the
  draft as entered. `delete()`: `DELETE`. `solve()` with `rig.starts = true` (T28): `rig.started` has the alarm with `EarlyRing(EDIT)`. With `false`: `failed =
  Ringing(06:40)`.
- `afterTheRing`: `ringDone(AfterRing(1, DELETE))`: `done = Deleted(1)`. The same with the row gone and a second `open(1)` before `ringDone`, and after it. EDIT: `done` null, same draft. `AfterRing(2, DELETE)`: nothing.
- `storedButNotSetAsksNothing` (T03): `rig.scheduler.failSchedule = true`, a new alarm with the name "Gym", `save()`: `failed = Saving`, the draft has
  the id 1, `changed` is false, `back()` is true. Another name after that: `back()` is false and asks. Without the new start the first `back()` asks.
- `aGoneAlarmLeaves` (T24): open alarm 1, take its row away, another name, `save()`: `done = Gone`, `failed` is null.

New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/EditBehaviourTest.kt`, with `ScreenRig(checkAccessibility = true)` (T09), `ScreenRig.clockAt("23:18")` and
`EditSamples.work` unless another is named:

- `whatIsShownIsSaved` (U-42). Write it against today's page first: type 25 into the hour field, tap "Save". It shows 25 and stores 2. After: "Hour, 6", 2, 5,
  "Set time", "Save": "Hour, 5" was shown, and 05:30 is stored.
- `setsTheTime`: tap "Hour, 6", then 0, 7, 4, 5, "Set time". "Hour, 7", "Minute, 45" and "Rings every weekday, next tomorrow at 07:45, in 8 h 27 min", and "Save" is back.
- `saysWhenItRings` (U-18, U-19, R-180): a new alarm says "Rings once, tomorrow at 07:00, in 7 h 42 min". After a tap on "Saturday" it begins with "Rings every Sat, next
  Saturday at 07:00".
- `skips` (U-44, R-180): "Skip next": "Skips tomorrow, next Thursday at 06:30" and "Don’t skip". Then 06:45: "The skip for tomorrow was removed" and "Rings every weekday, next
  tomorrow at 06:45, in 7 h 27 min". Back to 06:30: "Skips tomorrow…" again. A new alarm has no "Skip next", one without days neither.
- `spokenOnlyAfterAChange`, with `rig.clock`, which moves, and 07:30: "… next today at 07:30, in 1 h" has a live region. `compose.mainClock` one minute on: "in
  59 min", and it has none. A tap on "Saturday": it has one again.
- `twelveHours` (U-21): `Phone(hours24 = false)`: "Hour, 6", AM chosen, "… tomorrow at 6:30 AM …". A tap on PM: "… tomorrow at 6:30 PM …".
- `leaving` (U-43, R-182): another name, the arrow: "Save changes?" and "You changed this alarm and haven’t saved it.". "Keep editing": the name is still
  there. "Discard": the page is left, nothing is stored. "Save": stored, left with `Saved`. Without a change the arrow leaves at once. The phone's Back does the same.
- `whatIsMissing` (R-211): QR / barcode without a code: "Scan a code first, or choose another challenge.", a tap on "Save" stores nothing, and "Save changes?" has no "Save".
  With a code it works. Own label without a label: the other text.
- `savingFailed`: `dao.fail = true`, "Save": "Saving didn’t work. Try again." stands there, everything is as entered. Changing the name removes it.
- `nothingHasTheFocus` (U-41): on opening, the label doesn't have the focus and "Save" is displayed. Today the hour field has it.
- `typingTheName`: `keyboardOpen = true`, tap the label: no "Hour, 6", the label stands above the days and still has the focus. Type "Gym" letter by letter: the draft
  says "Gym". `keyboardOpen = false`: "Hour, 6" is back. Put in "Gym\nbag": the draft says "Gym bag". "Done" (`performImeAction()`): the label has
  no focus any more.
- `aLongNameIsShownWhole`: `Shape.SMALL`, the label "Early shift at the hospital, take the blue folder and a key": the field's text has more than
  one line and none is cut off (`SemanticsActions.GetTextLayoutResult`). With `singleLine = true` there is one line.
- `turned`: `Shape.TURNED`, `performScrollTo()` on "Difficulty" in the challenge section: it is displayed. Without the scrolling column this fails. Then
  tap "Minute, 30": "Set time" and the keys, no "Save", no label. `recreate()`: the keys are still open.
- `theButtonsLieOverTheDigits`, each within 1 dp: in `PHONE` "Hour, 6" is 115 dp wide, and the middle between it and "Minute, 30" is 195 dp from the left.
  `EditTime` alone in `TURNED` with `Modifier.size(400.dp, 132.dp)`: 99 dp wide, the middle at 200 dp. Counted with the 120 dp that are seen, and not with
  the 140 dp that `Digits` has, it would be 85 dp.
- `theDigitsStandWhereThePictureHasThem`, each within 1 dp. `EditTime` gives `Digits` the `testTag` "digits"; its box comes from
  `getUnclippedBoundsInRoot()`, because its upper part is cut off. t is the top of "Hour, 6".

  | Shape | t | box of the digits | top of "Rings …" |
  |---|---|---|---|
  | `PHONE` | 56, right under the bar | from t − 20.3, 162.2 high | t + 164.8 |
  | `SMALL` | the lower edge of the bar | from t − 15.4, 123.3 high | t + 131.5 |
  | `TURNED` | 48, right under the bar | from t − 20.8, 166.4 high | t + 168.4 |

  With `Digits` in its own height the sentence in `PHONE` is at t + 188.2, and this fails.
- `aTurningDigitIsNotCut`, a guard for T05's numbers: a `DigitCrowd` with "0630" in STANDING gets "1749", so all four turn. Every 1/60 s for 1 s
  `y` + 52 + 16.8 of each digit is at most 160.

Pictures: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/EditScreenshotTest.kt`, on `LookSet.DAYBREAK`. T24's pictures of the old page go. Before each test `shadowOf(application).grantPermissions(Manifest.permission.CAMERA)`:
without the camera T46 draws a card into every picture with Color Hunt.

- `edit_work` in `Shape.ALL`, light and dark; in `PHONE` also Cobalt and Graphite. `edit_new`, `edit_twelve_hours`, `edit_skipped`, `edit_skip_removed` in `PHONE`.
- `edit_time` in `PHONE` light and dark, `TURNED`, `SMALL`; `edit_keyboard` light and dark; `edit_cannot_save` and `edit_save_changes` in `PHONE` and `SMALL`;
  `edit_saving_failed` in `PHONE`; `edit_long_label` in `SMALL`, with the label of `aLongNameIsShownWhole`.
- Put the ones with a picture in `docs/design/screens/` beside it in the pull request. They may differ in the digits (flat) and in everything
  from "Challenge" down.

Check by hand:

- On the emulator, a new alarm: nothing is focused and no keyboard opens. Tap the hour, type 0 7 4 5, turn the phone in the middle of it
  (`adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1`, and 0 again): the number goes on where it was.
- `adb shell settings put system time_12_24 12`, back to the app: AM and PM are there, the sentence says "AM". Then `24` again.
- Tap the label and type a name: the field stays visible above the keyboard, upright and turned. Close the keyboard with Back: the digits are there again. Press
  Back again: "Save changes?".
- Save an alarm for two minutes ahead: it is in the list, in `adb shell dumpsys alarm`, and rings.
- Set an alarm two minutes ahead with snooze, open its editor and leave it open. When it rings, snooze, and go back to the editor with the recent apps. Change the name, Save:
  "Change a snoozed alarm?". "Solve the challenge": it rings. Solve it: the editor is there with the new name, and Save works.
- `adb shell settings put system font_scale 2.0`: every text can be read, Save is in reach. Then `1.0`.
- `adb shell uiautomator dump` with the keys open: "Hour, 6" and "Minute, 30" are there, and the digits themselves have no text. If the image has TalkBack: it speaks the
  sentence after a change of a day, and not when a minute goes by.
- How the tap on a key feels can't be checked on an emulator, and nobody does before the demo on the borrowed phone after T58. It is Android's own keyboard tap.

Documents: this brief only. R-101, R-180, R-181, R-182 and R-211 are in `docs/SPEC.md`; ADR-043 covers the draft. For T58 to
collect, `CHANGELOG.md`: "The editor says when the alarm will ring, and asks before it throws changes away.", "A mistyped time can't be saved any more.",
"A new alarm rings once unless you choose days."

Done when:

- All tests above pass. `ownLabelWithoutALabelGivesTheReplacement`, `theLabelIsMissing` and `whatIsShownIsSaved` were seen failing first.
- `grep -rn "AlarmEditScreen\|edit_today\|TimeInput" app/src/main` finds nothing.
- `grep -c "Digits(" app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditTime.kt` counts one call beside `rememberDigits(`.
- The pictures match those of the design as far as said above. The checks by hand went as described. The full check is green.

Found on the way:
