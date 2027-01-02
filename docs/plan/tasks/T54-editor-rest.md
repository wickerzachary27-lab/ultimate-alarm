# T54 Editor: snooze, sound, gentle wake, check and replacement in the new look

Status: open · Wave: 8 · Depends on: T06, T07, T09, T13, T14, T24, T41, T46, T47 · Size: large

Goal: Five rows say what is set, and open to change it. With this nothing of the old editor is left.

Answers: U-14, U-56, U-64, U-65, U-136, V-16, V-17. Requirements: none of its own; it touches R-205, R-207, R-400, R-401, R-402, R-403 and R-404.
Partly:

- U-133: the word "Backup" goes from the editor. T49 and T56 do the other places.
- U-137: one name for each feature in the editor. T07 brought the names, T58 checks the whole app.

Design:

- `docs/design/spec.md`, section "Editor"; `docs/design/assets/code/screens-first.js`, the five calls of `opens` in `UA.screens.editor`. 1 px there is 1 dp here.
- `docs/design/screens/`, the opened rows: `editor-snooze-dark.png`, `editor-snooze-light.png`, `editor-sound-light.png`, `editor-gentle-wake-light.png`, `editor-wake-up-check-light.png`,
  `editor-replacement-light.png`.
- The whole page: `editor-edit-dark.png`, `editor-edit-dark-2.png`, `editor-edit-dark-end.png`, `editor-edit-dark-cobalt.png`, `editor-edit-dark-graphite.png`, the same five with `light`,
  `large-text-small-phone-editor-dark.png`, `large-text-small-phone-editor-dark-2.png`, `large-text-small-phone-editor-dark-end.png`, `turned-editor-dark.png`, `without-3d-editor-dark.png`.

Decided here:

- One row is open at a time. A second tap closes it. All are closed when the page opens, because each already says what is set.
- Which row is open isn't part of the draft: it survives turning the phone, and never leads to "Save changes?".
- (seen) The row "Snooze" lists only the lengths that can be reached: "Up to 2 times, 10 → 7 min", "Up to 1 time, 10 min". The third length is never used then.
- (seen) "Full volume at once" for 0 seconds and "no vibration" for None. The design's page would say "after 0 s" and "none vibration".
- A value no button offers stays until someone changes it, and the row says it. It can come from a backup or from the old slider: 7 snoozes, 37 seconds, 20 minutes of gentle wake. Then
  no option is picked. Today's editor shows 5 for 7 snoozes.
- (seen) − and + for the volume land on full tens: 37 goes to 30 or 40.
- Things that have no meaning at the moment are hidden, not greyed out: length and switch without snoozes, the sunrise without gentle wake, the minutes without the check. Their values stay
  in the draft.
- Each row is a heading for the screen reader, so it can jump from "Challenge" to "Snooze" (U-64).

Change:

Two commits: pictures of today's sections, then the rows.

**First commit**

1. New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/MoreSectionsScreenshotTest.kt` with two pictures of today's `MoreSections`: `edit_rows_closed` with `EditSamples.work` (T41) and `edit_rows_full` with
   `EditSamples.full` (T24).

**Second commit**

2. `app/src/main/kotlin/com/ultimatealarm/app/ui/look/parts/OpeningRow.kt` (T13): `OpeningRow` gets `spoken: String = value` after `value`. If it differs, the second line has `clearAndSetSemantics { text =
   AnnotatedString(spoken) }`. Not `contentDescription`: merged into the row it would replace the name too. The part that can be tapped gets `heading()`. No other page uses `OpeningRow`.
3. `app/src/main/kotlin/com/ultimatealarm/app/ui/look/parts/Segments.kt` (T13): `perLine: Int = if (options.size > 4) 3 else options.size` at the end of the parameters, in place of the fixed rule. The five short options
   of "Gentle wake" stand in one line in the design, the five long ones of "Vibration" in two. From 130 % text they are a list as before.
4. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditRows.kt`: the texts, as under "Provides". Functions without Compose, so that they can be tested in a table.
5. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/MoreSections.kt`, rewritten, same signature. `UltimateAlarmTheme`, the `Surface`, `Format`, the sliders and the private `Section`, `Toggle` and `Choice` go. Five `OpeningRow`s, full width,
   with `RowLine` between them and none after the last:

   | Row, icon | Inside, from top to bottom |
   |---|---|
   | "Snooze", `icon_snooze` | `StepsRow("Snooze", "Up to 3 times" or "Off", draft.snoozes, 0..max(5, draft.snoozes))`. With snoozes: `Segments("Snooze length")` with 10→7→5, 5, 10, 15, and `SwitchRow("Solve a challenge before snoozing")`. |
   | "Sound and vibration", `icon_sound` | `StepsRow("Reach full volume", "Full volume after 30 s", draft.rampSeconds, 0..Alarm.MAX_RAMP_SECONDS, step = 10)`, `Segments("Vibration")` with the five of `VibrationPattern`. |
   | "Gentle wake", `icon_sun` | `Segments("Gentle wake", perLine = 5)` with Off, 5, 10, 15, 30. Not Off: `SwitchRow("Sunrise screen before the alarm")`. |
   | "Wake-up check", `icon_ask` | `SwitchRow("Ask “Are you up?” afterwards")`. On: `Segments("Minutes later")` with 3, 5, 10, 15. |
   | "Replacement challenge", `icon_swap` | `Segments("Replacement challenge")` with Math, Memory, Type; 10 dp below it `edit_rows_when` in `text16`, `quiet`. |

   - The range for snoozes grows with a larger stored number. With 0..5 the part would count 7 as past its end, and − would jump to 5.
   - Volume: the part gives value ± 10. Going up, set `(rampSeconds / 10 + 1) * 10`, going down `(rampSeconds - 1) / 10 * 10`, kept within 0..120.
   - Which row is open: `rememberSaveable` with a private enum, null for none.
   - After a tap that opens a row, wait until both rows have finished moving (0.2 s; at once without animations), then bring the opened row with its content into view with a `BringIntoViewRequester`. If it is
     taller than the window, its top has to be visible. A row above that closes at the same moment would otherwise pull the tapped one out of sight. Nothing scrolls when the page opens or is turned.
   - Each change is `onChange(draft.copy(…))` with one field. `soundUri` and `wakeCheckSeconds` have no control and are never touched.
6. New: `app/src/main/res/values/strings_edit_rows.xml`. The names of the rows are `words_snooze`, `words_gentle_wake`, `words_wake_check` and `words_replacement` (T07). Minutes and seconds are written with `words_minutes` and `words_seconds`, "3 times"
   comes from `Counts.of(res, Count.TIMES, 3)`, "Math" and "Memory" from `Names.challenge`. Not `Durations`: it would turn 90 s into "2 min".

   | Name | Text |
   |---|---|
   | `edit_rows_off` | "Off" |
   | `edit_rows_up_to` | "Up to %1$s" |
   | `edit_rows_list` | "%1$s, %2$s" ("Up to 3 times, 10 → 7 → 5 min") |
   | `edit_rows_arrow`, `edit_rows_then` | "%1$s → %2$s", "%1$s, then %2$s" (spoken) |
   | `edit_rows_minute`, `edit_rows_minutes` | "%1$s minute", "%1$s minutes" (spoken; the first if the last number is 1) |
   | `edit_rows_lengths` | "10→7→5" (the option) |
   | `edit_rows_length` | "Snooze length" (spoken) |
   | `edit_rows_solve` | "Solve a challenge before snoozing" |
   | `edit_rows_sound` | "Sound and vibration" |
   | `edit_rows_reach` | "Reach full volume" (spoken) |
   | `edit_rows_full_after`, `edit_rows_full_now` | "Full volume after %1$s", "Full volume at once" |
   | `edit_rows_vibration` | "Vibration" (spoken) |
   | `edit_rows_none`, `edit_rows_gentle`, `edit_rows_standard`, `edit_rows_heartbeat`, `edit_rows_intense` | "None", "Gentle", "Standard", "Heartbeat", "Intense" |
   | `edit_rows_with_none`, `edit_rows_with_gentle`, `edit_rows_with_standard` | "no vibration", "gentle vibration", "standard vibration" |
   | `edit_rows_with_heartbeat`, `edit_rows_with_intense` | "heartbeat vibration", "intense vibration" |
   | `edit_rows_before`, `edit_rows_before_sunrise` | "%1$s before", "%1$s before, with sunrise" |
   | `edit_rows_sunrise` | "Sunrise screen before the alarm" |
   | `edit_rows_asks` | "Asks “Are you up?” %1$s later" |
   | `edit_rows_ask` | "Ask “Are you up?” afterwards" |
   | `edit_rows_later` | "Minutes later" (spoken) |
   | `edit_rows_instead` | "%1$s, if one can’t run" |
   | `edit_rows_type` | "Type" (the option; spoken "Type a phrase") |
   | `edit_rows_when` | "Used when the camera doesn’t work, it’s too dark or you can’t move." |

   - Options that are only a number are spoken with their unit: "5 minutes" for a snooze, "5 min before" for gentle wake, "10 min" for the check. "3 min" and "5 min" are also written so there, as in the design.
7. `app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/EditScreenshotTest.kt`: the pictures under "Pictures". The `edit_…` pictures of T41 and T46 are recorded again; only the part below the difficulty may differ.
   `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditScreen.kt` already has the distances of 30 and 20 dp around `more` and doesn't change.

Provides:

- For T58: nothing in `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/` uses `UltimateAlarmTheme`, `app/src/main/kotlin/com/ultimatealarm/app/ui/main/Format.kt` or a slider any more.
- For T57: the editor is complete. `EditTime.kt` is as T41 left it, and the pictures `edit_…` are final: tests draw the digits flat.
- Package `com.ultimatealarm.app.ui.main.edit`:

  ```kotlin
  @Composable fun MoreSections(draft: AlarmDraft, onChange: (AlarmDraft) -> Unit)        // as in T24
  internal object EditRows {
      fun snooze(res: Resources, draft: AlarmDraft, spoken: Boolean = false): String    // "Up to 3 times, 10 → 7 → 5 min"; "Up to 3 times, 10, then 7, then 5 minutes"
      fun sound(res: Resources, draft: AlarmDraft): String                              // "Full volume after 30 s, standard vibration"
      fun gentleWake(res: Resources, draft: AlarmDraft): String                         // "10 min before, with sunrise"
      fun wakeCheck(res: Resources, draft: AlarmDraft): String                          // "Asks “Are you up?” 5 min later"
      fun replacement(res: Resources, draft: AlarmDraft): String                        // "Math, if one can’t run"
  }
  ```
- Package `com.ultimatealarm.app.ui.look.parts`, both with a default, so nobody has to change a call:

  ```kotlin
  @Composable fun OpeningRow(@DrawableRes icon: Int, name: String, value: String, spoken: String = value, open: Boolean, onOpen: (Boolean) -> Unit,
      modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
  @Composable fun <T> Segments(name: String, options: List<Choice<T>>, picked: T?, onPick: (T) -> Unit, modifier: Modifier = Modifier,
      upright: Boolean = false, listWhenBig: Boolean = true, perLine: Int = if (options.size > 4) 3 else options.size)
  ```

Leave alone:

- What the settings do: snoozing is T51's, the sound T12's, gentle wake T45's, the sunrise T55's, the check T29's and T37's.
- The challenges and the difficulty (T46), the time and Save (T41), the window for scanning (T47).
- A choice of sounds. `soundUri` is stored and played, but no page has ever set it, and 1.0 has none.
- `Format.kt` itself and the old theme: T58 deletes them.

Tests first:

`MoreSectionsScreenshotTest.kt`, with Robolectric and `ScreenRig(checkAccessibility = true)` (T09), `LookSet.DAYBREAK`. Each test holds the draft in a `mutableStateOf` and puts `MoreSections` into a column that scrolls. Start with `EditSamples.fresh`
unless another is named: 3 snoozes, 10, 7, 5, 30 s, Standard, no gentle wake, no check, Math.

- `theRowsSayWhatIsSet`, a table against `EditRows`. None of these texts exists today:

  | Draft | Text, with a no-break space between a number and its unit |
  |---|---|
  | as it is | "Up to 3 times, 10 → 7 → 5 min", "Full volume after 30 s, standard vibration", "Off", "Off", "Math, if one can’t run" |
  | 2 snoozes; 1 snooze; 0 | "Up to 2 times, 10 → 7 min"; "Up to 1 time, 10 min"; "Off" |
  | 3 snoozes of 5 | "Up to 3 times, 5 min", spoken "Up to 3 times, 5 minutes" |
  | 0 s, None | "Full volume at once, no vibration" |
  | 90 s | "Full volume after 90 s, standard vibration" |
  | gentle wake 10; with sunrise | "10 min before"; "10 min before, with sunrise" |
  | sunrise without gentle wake | "Off" |
  | check after 15 | "Asks “Are you up?” 15 min later" |
  | replacement Type a phrase | "Type a phrase, if one can’t run" |

- `everySettingCanBeSet`: the danger of this task is a setting that is lost and shows only in the morning. Open each row in turn: "More, Snooze", "5 minutes", "Solve a challenge before snoozing"; "More, Reach full volume", "Heartbeat"; "10 min before",
  "Sunrise screen before the alarm"; "Ask “Are you up?” afterwards", "15 min"; "Memory". Then the draft is exactly `fresh.copy(snoozes = 4, snoozeLengths = listOf(5), challengeToSnooze = true, rampSeconds = 40, vibration = HEARTBEAT,
  preAlarmMinutes = 10, sunrise = true, wakeCheck = true, wakeCheckMinutes = 15, replacement = MEMORY)`, and `AlarmDraft.of(draft.toAlarm())` equals it.
- `lookingChangesNothing`: `EditSamples.full`, and a draft with 7 snoozes of 9 and 4 minutes, 37 s, 20 minutes of gentle wake, a check after 7 minutes, replacement Shake: open and close each row; `onChange` was never
  called. The rows of the second say "Up to 7 times, 9 → 4 min", "Full volume after 37 s, …", "20 min before", "Asks “Are you up?” 7 min later", "Shake, if one can’t run", and no option is picked. Today the slider says "Max snoozes: 5".
- `fromThereItGoesOn`: with that draft "Less, Snooze" gives 6, and "More, Snooze" is disabled before and after. "More, Reach full volume" gives 40; from 37 "Less" gives 30; from 0 "Less" is disabled; from 120 "More" is.
- `oneRowAtATime`: tap "Snooze", then "Gentle wake": "Snooze length" is gone, "Gentle wake" is open. Once more: nothing is open. `recreate()` with "Gentle wake" open: still open.
- `itComesIntoView`: a window of 390 × 400 dp, open "Sound and vibration", then "Replacement challenge": the sentence "Used when …" is displayed, and so is the row's name. With `Phone(noAnimations = true)` too.
- `hiddenWithoutMeaning`: 1 snooze, "Less, Snooze": "Off", no "Snooze length", no switch; "More, Snooze": they are back, with the values from before. The same for "Off" in gentle wake and the switch of the check.
- `theWholeRowIsTheSwitch` (U-14, R-207): a tap on the words "Solve a challenge before snoozing" switches it. The node has that name and `Role.Switch`. Today a tap on the words does nothing and the switch has no name.
- `numbersHaveNames` (U-56, R-207): there are "Less, Snooze" and "More, Snooze", and no node has `ProgressBarRangeInfo`. Today there are two sliders without a name.
- `oneOfMany` (U-65, V-17): below "Vibration" stand five nodes with `Role.RadioButton`, one is selected. "5 minutes" and "5 min before" are different nodes. Today all are checkboxes, and "5 min" is there twice.
- `rowsAreHeadings` (U-64, V-16): exactly five nodes have `heading()`, named as the rows; "Snooze" is spoken with "10, then 7, then 5 minutes". Today there is none.

`app/src/test/kotlin/com/ultimatealarm/app/ui/look/parts/PartsBehaviourTest.kt` and the pictures `parts_…` (T13) stay as they are and pass: a guard for the two new parameters.

Pictures:

- `MoreSectionsScreenshotTest.kt`, on light: `edit_rows_closed`, `edit_rows_snooze`, `edit_rows_sound`, `edit_rows_gentle`, `edit_rows_check`, `edit_rows_replacement`, in `PHONE` and `SMALL`; `edit_rows_snooze` also dark. Each with the draft of
  its picture in the design. `edit_rows_full` has every row with another value than usual.
- `EditScreenshotTest.kt`: beside T41's `edit_work` new `edit_work_middle` and `edit_work_end`, scrolled by one window and to the end, in `PHONE` and `SMALL`, light and dark.
- Put those with a picture in `docs/design/screens/` beside it in the pull request. They may differ in the digits (flat; T57) and where "Decided here" says (seen).

Check by hand:

- On the emulator, edit an alarm: open all five rows one after the other, from top to bottom and back. The row you tapped is always in sight with what belongs to it. Then the same turned
  (`adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1`, and 0 again), and turn it once with a row open.
- Change something in every row, Save, open the alarm again: everything is as you left it. Open a row, change nothing, Back: no question.
- An alarm two minutes ahead with "Up to 1 time", 5 minutes, "Full volume at once" and no vibration: it rings at once at full volume, and the snooze button says 5 minutes. Snooze, let it ring again: no snooze is left.
- `adb shell settings put system font_scale 2.0`: every word can be read, options stand below each other, Save stays in reach. Then `1.0`.
- `adb shell uiautomator dump` with "Snooze" open: every node that can be tapped has a name. If the image has TalkBack, jump by headings: "Challenge", "Difficulty", "Snooze" and so on, and each row says whether it is open.
- `adb shell settings put global animator_duration_scale 0`: rows open at once and still come into view. Then `1`.

Documents: this brief only. For T58 to collect, `docs/STRINGS.md`: "Replacement challenge" in place of "Backup", "Gentle wake" in place of "Pre-alarm", "Up to 3 times" in place of "Max snoozes". `CHANGELOG.md`: "Snooze, sound, gentle wake,
wake-up check and replacement each have one line in the editor that says what is set."

Done when:

- All tests above pass. `theWholeRowIsTheSwitch`, `numbersHaveNames`, `oneOfMany` and `rowsAreHeadings` were seen failing on today's section.
- `grep -rn "UltimateAlarmTheme\|Format\.\|Slider\|FilterChip\|Backup\|Pre-alarm" app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit` finds nothing.
- No picture `parts_…` has changed, and of the `edit_…` pictures only the part below the difficulty.
- The checks by hand went as described. The full check is green.

Found on the way:
