# T46 Editor: choosing challenges in the new look

Status: open · Wave: 7 · Depends on: T04, T07, T09, T11, T13, T14, T24, T27, T31, T41 · Size: large

Goal: Each challenge is explained where you choose it: what you will have to do, whether it gets you up, what the difficulty means for it, and
what is still missing before the alarm can use it.

Answers: U-02, U-28, U-29, U-46, U-51, U-69, U-115, U-116, U-117. Requirements: R-131 (when a challenge is chosen), R-201, R-212, R-340; it touches R-202,
R-205 and R-211.
Partly:

- U-02: Save and the ring are T41's; here stands what is missing, with the way to scan it.
- U-28: the editor says it here; the list says it with T53.
- U-51: the names in the editor; the others come with the pages they stand on.
- U-79: the sentence in the editor; T47 says it while scanning.
- V-16, V-17 and U-65: for the challenges. T54 does the rest of the page.

Design:

- `docs/design/spec.md`, section "Editor"; `docs/design/assets/code/screens-first.js`, `UA.TYPES`, `explain`, `extra` and `challenge` in `UA.screens.editor`;
  `docs/design/assets/code/screens-home.js`, `UA.pickList`. 1 px there is 1 dp here.
- `docs/design/screens/`: `editor-choose-challenge-dark.png`, `editor-choose-challenge-light.png`, `editor-random-light.png`, `editor-activity-light.png`,
  `editor-scan-text-light.png`, `editor-qr-barcode-light.png`, `editor-qr-barcode-scanned-light.png`, `editor-camera-missing-dark.png`, `editor-camera-missing-light.png`,
  `large-text-small-phone-editor-activity-light.png`, `large-text-small-phone-editor-choose-challenge-light.png`; and the middle of `editor-edit-light-2.png`.

Decided here:

- The line about the difficulty is made from `DifficultyPresets`, so it can't go out of date. `:domain` gives the numbers, the app the words.
- (seen) "a sentence of up to 10 words", not "of 10 words": the sentences of one difficulty aren't equally long.
- (seen) Random says "One of these, picked at random each morning.", not "a different one each morning": each morning picks anew, so the same challenge
  can come twice in a row.
- (seen) With "My own label" the line says "your own label". The picture shows "a longer word" there, which would be wrong.
- (seen) Squats and jumping jacks show their number without − and +. Only steps can have a number of your own (R-340); an alarm has no place for another one.
- (seen) If everything chosen can be done in bed, the sheet says so at its top and not the page: the picture with three bed challenges has no such line.
- (seen) In "Single" the whole row opens the sheet, not only the small arrow.
- (seen) In "Chain" or "Random" with one challenge left, the row has the arrow in place of the X: it can be exchanged, not removed.
- (seen) One card for the camera, naming the first chosen challenge that needs it. After a final no its button says "Open settings".
- Steps without the permission "Physical activity" are no warning: the movement sensor counts them then. T53 asks for it after saving.
- A code is shown by its last four characters, never with its content; one of four characters or fewer only as "Barcode" or "QR code". A QR code can be the password of a Wi-Fi.
- The name of the group of Single, Chain and Random is "Challenge", as in the design's text for screen readers. Its page code says "How many", but that is the name of
  the steps.

Change:

Two commits: pictures of today's section, then the new one.

**First commit**

1. New: `app/src/test/kotlin/com/ultimatealarm/app/ui/main/edit/ChallengeSectionScreenshotTest.kt` with a picture of today's section for each of: Math alone, a chain, Scan text with
   its own label, QR / barcode without a code, Activity. Names as under "Pictures", so that the second commit shows before and after.

**Second commit**

2. New: `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/DifficultyText.kt`, as under "Provides". Each number comes from `DifficultyPresets`; `rare` is
   `paletteDifficulty == HARD`. `OCR` gives `OwnLabel` with `REGISTERED_TEXT`, otherwise `Word(difficulty)`. `Moves`: steps are `activitySteps` or the
   difficulty's, squats and jumping jacks always the difficulty's `reps`. A `when` without `else`, so that a new challenge doesn't compile without an answer.
3. `domain/src/main/kotlin/com/ultimatealarm/domain/model/AlarmDraft.kt`: `withSteps`.
4. New: `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/ChallengeSheet.kt`: `LookSheet("Choose a challenge", onClose, high = true)` (T14).
   - At the top, if nothing in `picked` gets you up: `challenges_only_bed` in `text16`, `quiet`.
   - `GroupHeading` "Gets you up" with QR / barcode, Color Hunt, Scan text, Activity; 20 dp; "Can be done in bed" with Math, Type a phrase, Memory, Shake. That is the
     order of `ChallengeType`. `RowLine` between the rows of a group.
   - With `single`: `ChoiceRow` (T13). Otherwise `LinkRow(arrow = false)`, and the chosen ones have `icon_check`, 28 dp, `ink`, at the end with the
     description "Chosen". A radio button that is one of several chosen would be wrong for a screen reader.
   - A tap calls `onPick` and the sheet closes. A tap on one that is already chosen only closes it.
5. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/ChallengeSection.kt`, rewritten, same signature. `UltimateAlarmTheme`, the `Surface`, `Format` and the slider go. From top to
   bottom, without a margin at the side:
   - `SectionHeading` "Challenge". 12 dp. `Segments("Challenge", Single, Chain, Random)`, which calls `withMode`. 10 dp. A line in `quiet` that says how it works. 4 dp.
   - The rows of the chosen challenges with `RowLine` between them: icon 28 dp in `accent`, name (`Names.challenge`; in a chain "1. Math"), below it "Gets you up" or "Can be done in bed".
     Single, or only one chosen: `LinkRow`, which opens the sheet to exchange it. Otherwise a row that can't be tapped, in the measures of `LinkRow`, with `IconButton48(icon_close,
     "Remove Math")` at its end, which calls `withoutChallenge`.
   - What belongs to a challenge stands right below its row, 12 dp apart, 16 dp below the last:
     - *Activity:* `Segments("Kind", …)`. Steps: `StepsRow("How many", "Steps: 60", value, 30..500, step = 10)`, `detail` "set by difficulty" or "your own number"; with an own number
       `SmallButton("Use 60")` centred below it, which calls `withSteps(null)`. Squats and jumping jacks: the same two lines without the buttons.
     - *Scan text:* `Segments("What to scan", …)`. With "My own label" the row about what is registered. Below it always "Reads Latin letters and numbers only.".
     - *QR / barcode:* the row about what is registered.
     - That row: nothing yet: `icon_warn` in `error`, "No label scanned yet" or "No code scanned yet", `SmallButton(MAIN)` "Scan a label" or "Scan a code". Something there: `icon_check` in
       `accent`, the label with `oneLine` in quotation marks, at most three lines, or `codeName(res, code)` (both T27), and `SmallButton` "Scan another". The buttons call `onScan`. From 130 %
       text the button stands below the text.
   - Chain and Random: `LinkRow("Add a challenge", icon_plus, arrow = false)`, which opens the sheet to add one, with `withChallenge`.
   - The camera card, if `AppPermission.CAMERA` is in `PermissionNeeds.missingFor(context, draft.toAlarm())` (T11): outline 2 dp `error`, corner 18, padding 12 and 16, `icon_warn` 28 dp in `error`, the
     sentence, `SmallButton` below it. Asked anew when the page comes to the front (`LifecycleResumeEffect`), when the challenges change and after an answer: "Only this time" ends after about a
     minute. Not `ProblemCard`: that one is for pages, and its whole surface is a button.
     - The button follows `PermissionFlow.buttonAction(context, CAMERA)`, as `PermissionsScreen` and `ScanRegistrationDialog` did: REQUEST asks with `rememberLauncherForActivityResult(RequestPermission())`, keeps
       `showRationale` from before in `rememberSaveable`, and gives the answer to `PermissionFlow.onResult`. OPEN_SETTINGS: `SettingsPages.open(context, SystemPage.APP_DETAILS)` (T11).
     - Android's question never comes by itself. First the card says what the camera is for (R-131).
   - 16 dp, "Difficulty" in `text16Bold`, `ink`, `semantics { heading() }`, 10 dp, `Segments("Difficulty", Names.difficulty)`, 10 dp, then one line for each chosen challenge in `quiet`:
     "Math: 3 sums like 24 + 15".
   - Which sheet is open (none, exchange, add) is `rememberSaveable` here and not part of the draft. To exchange in a chain with one challenge: `withMode(SINGLE).withChallenge(type).withMode(mode)`.
   - After a choice in the sheet the row of that challenge, with what belongs to it, is brought into view (`BringIntoViewRequester`). Not when the page opens, or it would jump.
6. New: `app/src/main/res/values/strings_challenges.xml`. Names of challenges, difficulties, kinds and "Find a word"/"My own label" come from `Names`, "60 steps" from `Counts`, "85 %" from
   `Counts.percent` (T07).

   | Name | Text |
   |---|---|
   | `challenges_title` | "Challenge" (heading and group) |
   | `challenges_single`, `challenges_chain`, `challenges_random` | "Single", "Chain", "Random" |
   | `challenges_single_how` | "Pick one challenge." |
   | `challenges_chain_how` | "All of these, in this order." |
   | `challenges_random_how` | "One of these, picked at random each morning." |
   | `challenges_numbered` | "%1$d. %2$s" |
   | `challenges_up`, `challenges_bed` | "Gets you up", "Can be done in bed" |
   | `challenges_add`, `challenges_remove` | "Add a challenge", "Remove %1$s" (spoken) |
   | `challenges_choose`, `challenges_chosen` | "Choose a challenge", "Chosen" (spoken) |
   | `challenges_only_bed` | "Everything chosen so far can be done in bed. One that gets you up works better." |
   | `challenges_code_what` | "Scan a code you put somewhere else" |
   | `challenges_hunt_what` | "Find a color somewhere in your home" |
   | `challenges_text_what` | "Find a word on something in the house" |
   | `challenges_activity_what` | "Walk, squat or do jumping jacks" |
   | `challenges_math_what` | "Solve sums" |
   | `challenges_phrase_what` | "Type a sentence without a mistake" |
   | `challenges_memory_what` | "Repeat which tiles light up" |
   | `challenges_shake_what` | "Shake the phone hard" |
   | `challenges_kind`, `challenges_count` | "Kind", "How many" (spoken) |
   | `challenges_moves` | "%1$s: %2$d" ("Steps: 60") |
   | `challenges_by_difficulty`, `challenges_own_number` | "set by difficulty", "your own number" |
   | `challenges_use` | "Use %1$d" |
   | `challenges_source` | "What to scan" (spoken) |
   | `challenges_no_label`, `challenges_scan_label` | "No label scanned yet", "Scan a label" |
   | `challenges_no_code`, `challenges_scan_code` | "No code scanned yet", "Scan a code" |
   | `challenges_label`, `challenges_another` | "“%1$s”", "Scan another" |
   | `challenges_latin` | "Reads Latin letters and numbers only." |
   | `challenges_camera` | "%1$s needs the camera." |
   | `challenges_camera_allow`, `challenges_camera_settings` | "Allow camera", "Open settings" |
   | `challenges_difficulty`, `challenges_line` | "Difficulty", "%1$s: %2$s" |
   | `challenges_sums_easy` | "%1$d sums like 7 + 5" |
   | `challenges_sums_normal` | "%1$d sums like 24 + 15" |
   | `challenges_sums_hard` | "%1$d sums like 19 × 9 + 19 × 9" |
   | `challenges_sentence` | "a sentence of up to %1$d words" |
   | `challenges_tiles`, `challenges_shakes` | "%1$d tiles", "%1$d shakes" |
   | `challenges_color`, `challenges_color_rare` | "match %1$s", "match %1$s, rarer colors" |
   | `challenges_word_easy`, `challenges_word_normal`, `challenges_word_hard` | "an easy word", "a longer word", "a rare word" |
   | `challenges_own_label`, `challenges_own_code` | "your own label", "your own code" |

7. The pictures `edit_…` of T41 under `app/src/test/screenshots/` show this section too. Record them again; only the part from "Challenge" to the difficulty may differ.
   `EditScreenshotTest.kt` itself doesn't change: it gives the app the camera, so no card appears there.

Provides:

- For T54: the section is in the new look, full width, without a side margin; 30 dp below it `more` begins. Nothing in `ChallengeSection.kt` or `ChallengeSheet.kt` uses `Format.kt` any more (T58 deletes it).
- Package `com.ultimatealarm.domain.challenge`:

  ```kotlin
  sealed interface Effort {
      data class Sums(val count: Int, val level: MathLevel) : Effort
      data class Sentence(val words: Int) : Effort
      data class Tiles(val count: Int) : Effort
      data class Shakes(val count: Int) : Effort
      data class Color(val percent: Int, val rare: Boolean) : Effort
      data class Word(val level: Difficulty) : Effort
      data object OwnLabel : Effort
      data object OwnCode : Effort
      data class Moves(val mode: ActivityMode, val count: Int, val own: Boolean) : Effort
  }
  object DifficultyText { fun of(type: ChallengeType, draft: AlarmDraft): Effort }
  ```
- Package `com.ultimatealarm.domain.model`: `fun AlarmDraft.withSteps(steps: Int?): AlarmDraft`: null is the difficulty's number, anything else is limited to `Alarm.MIN_STEPS..Alarm.MAX_STEPS`.
- Package `com.ultimatealarm.app.ui.main.edit`:

  ```kotlin
  @Composable fun ChallengeSection(draft: AlarmDraft, onChange: (AlarmDraft) -> Unit, onScan: (ScanKind) -> Unit)        // as in T24
  internal val ChallengeType.getsYouUp: Boolean                                     // QR_BARCODE, COLOR_HUNT, OCR, ACTIVITY
  internal fun effortText(res: Resources, effort: Effort): String                   // "3 sums like 24 + 15"
  @Composable internal fun ChallengeSheet(picked: List<ChallengeType>, single: Boolean, onPick: (ChallengeType) -> Unit, onClose: () -> Unit)
  ```

Leave alone:

- `RegisterRoute` and everything behind `onScan`: T47 rebuilds it in this same wave. Its signature stays.
- The reasons at Save and `ChallengeResolver`: T41. "No camera allowed: rings with Math" in the list: T53.
- The order of a chain is the order in which the challenges were added. Moving them isn't part of 1.0.
- The replacement challenge: it stands at the end of the page (T54).

Tests first:

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/DifficultyTextTest.kt`, new; the class doesn't exist today:

- `theNumbersComeFromThePresets` (R-212): for all eight types and three difficulties the result has the number of `DifficultyPresets`. Written out once: Math 3, 3, 4 with their levels; 20, 40, 70 shakes;
  4, 6, 8 tiles; 70, 85 and 93 %, `rare` only on Hard; 30, 60, 120 steps; 10, 15, 25 squats and jumping jacks. If T31 changed a number on purpose, take its number.
- `whatYouChoseYourself`: own label: `OwnLabel` on every difficulty. 200 steps: `Moves(STEPS, 200, own = true)` on every difficulty. Squats with 200 stored steps: `Moves(SQUATS, 15, own = false)`.

`domain/src/test/kotlin/com/ultimatealarm/domain/model/AlarmDraftTest.kt`:

- `yourOwnSteps` (R-340): `withSteps(200)` stays 200 when the difficulty changes; 10 gives 30, 900 gives 500; null gives null.
- `eachOneEquallyOften` (R-201), a guard, because nothing checks the word "uniformly" today: RANDOM with Math, Memory, Shake and Color Hunt, `toAlarm().plan` resolved with everything available and `Random(seed)` for the seeds
  0 to 3999: each of the four comes 850 to 1150 times.
- The rest of R-201 is held by `chainKeepsOrder`, `randomIsDeterministicWithSeed`, `emptyChainRejected` and `emptyRandomRejected` in
  `domain/src/test/kotlin/com/ultimatealarm/domain/challenge/ChallengeResolverTest.kt`. They stay as they are.

`ChallengeSectionScreenshotTest.kt`, with Robolectric and `ScreenRig(checkAccessibility = true)`, `LookSet.DAYBREAK`. Each test holds the draft in a `mutableStateOf`. Before each:
`shadowOf(application).grantPermissions(Manifest.permission.CAMERA)`.

- `eachChallengeIsExplained` (U-29, U-69, R-212). Write it against today's section first, where "Scan text" doesn't exist and nothing is explained. Math alone, tap "Math": the sheet has eight rows, each with its
  sentence from the table; the first four stand below "Gets you up". Then each of the eight, chosen in turn: the row says "Gets you up" or "Can be done in bed" as in the sheet.
- `whatTheDifficultyMeans` (U-46, R-212): Math and Color Hunt: "Math: 3 sums like 24 + 15" and "Color Hunt: match 85 %". A tap on "Hard": "Math: 4 sums like 19 × 9 + 19 × 9" and "Color Hunt: match 93 %, rarer colors".
  In a loop over all types and difficulties no line is empty. Today there is no such line.
- `onlyBedChallenges`: the sheet with Math and Shake has the sentence of `challenges_only_bed`; with Color Hunt added it hasn't.
- `theLastOneStays` (U-115, R-201): Chain of Math and Shake, tap "Remove Math": "1. Shake" alone, and no node "Remove Shake". Tap the row, choose "Memory": only Memory, still a chain. A guard for the rule
  itself, which T24 brought; the X is new.
- `addingToAChain`: Chain of Math, "Add a challenge", "Color Hunt": "1. Math", "2. Color Hunt". Choosing Math again changes nothing. "Single" then keeps Math.
- `stepsFollowTheDifficulty` (U-116, R-340): Activity on Normal: "Steps: 60", "set by difficulty". Hard: "Steps: 120". A tap on "More, How many": "Steps: 130", "your own number", "Use 120". Easy: still 130, and "Use 30". A tap
  on that: "Steps: 30", "set by difficulty". Today the number stays once the slider was moved, and there is no way back.
- `squatsHaveNoNumberOfTheirOwn`: "Squats: 15", no node "More, How many".
- `itsSettingsStandBelowIt` (U-117): Chain of QR / barcode and Math: "No code scanned yet" lies between the two rows. Today it stands below the backup. In a window of 390 × 400 the sheet's "QR / barcode" brings "Scan
  a code" into view.
- `whatIsMissing` (U-02): "Scan a code" calls `onScan(CODE)`. With the code "4006381333931" (EAN-13): "Barcode ending in 3931", nowhere "4006381", and "Scan another". Own label: "No label scanned yet", "Scan a
  label" calls `onScan(TEXT)`; with the label "Milk\nwhole" the text is "“Milk whole”". "Find a word": none of them.
- `theCameraIsMissing` (U-28, R-131): `denyPermissions(CAMERA)`. Choose Color Hunt: "Color Hunt needs the camera.", and nothing was asked yet (`shadowOf(activity).lastRequestedPermission` is null). "Allow camera": the camera is
  asked for. `grantPermissions`, `rig.away()`: the card is gone. Activity with steps: no card.
- `afterAFinalNo` (R-131): `PermissionFlow.onResult(context, CAMERA, granted = false, rationaleBefore = true)`, then the card has "Open settings", and a tap starts `ACTION_APPLICATION_DETAILS_SETTINGS`.
- `turned`: open the sheet, `recreate()`: it is still open.

Pictures in the same class. `edit_challenges_<what>`, `PHONE`, light: `single`, `chain`, `random`, `activity`, `activity_own` (70 steps), `text_word`, `text_label` ("Milk whole 1 litre"), `text_missing`, `code_missing`,
`code`, `camera` (also dark), `sheet` (also dark, `SMALL`, `TURNED`), `sheet_bed`, `activity_jacks` in `SMALL`; `chain` also in Cobalt and Graphite. Put the ones with a picture in `docs/design/screens/` beside it in the pull request.
They differ where "Decided here" says (seen).

Check by hand:

- On the emulator, a new alarm: choose each of the eight once in the sheet. What belongs to it comes into view below it.
- `adb shell pm revoke com.ultimatealarm.app.debug android.permission.CAMERA` (Android closes the app), open it, choose Color Hunt. The card is there; "Allow camera", then "Don't allow", twice. The button
  says "Open settings" now and opens the page of the app. Allow the camera there and come back: the card is gone.
- Once more with "Only this time": press Home, wait two minutes, come back: the card is there again.
- QR / barcode, no code, Save: it says why not. Scan one of the emulator's virtual scene or come back without one: everything else is as before.
- `adb shell settings put system font_scale 2.0`: the sheet can be scrolled to "Shake", and Save stays in reach. Then `1.0`.
- `adb shell uiautomator dump` with a chain: "Remove Math" is there. If the image has TalkBack: "Challenge, Chain, 2 of 3" or the same in Android's own order.
- A real code and a real label need a real camera: that is checked with T47 on the borrowed phone.

Documents: this brief only; the rows are in `docs/SPEC.md`. For T58 to collect, `docs/STRINGS.md`: "Scan text", "Find a word", "My own label" in place of "OCR", "Word hunt", "Registered text". `CHANGELOG.md`: "The editor explains each
challenge, says whether it gets you up, and what Easy, Normal and Hard mean." and "The number of steps follows the difficulty again when you want it to."

Done when:

- All tests above pass. `eachChallengeIsExplained`, `stepsFollowTheDifficulty` and `itsSettingsStandBelowIt` were seen failing on today's section.
- `grep -n "UltimateAlarmTheme\|Format\.\|Slider\|FilterChip" app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/Challenge*.kt` finds nothing.
- `./gradlew :domain:koverVerify` passes, and the full check is green. The checks by hand went as described.

Found on the way:
