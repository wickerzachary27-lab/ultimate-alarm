# T13 Shared parts: buttons, switch, segments, days, field, rows, steps

Status: open · Wave: 2 · Depends on: T04, T07 · Size: large

Goal: nothing to see yet. Every button, switch and choice of the new look exists once, with its name for the screen reader, its outline for a
keyboard, and its size for a finger.

Answers:
- Partly: A-20 (parts exist once; T58 deletes the old ones), U-14 (a whole row is the switch; T34 and T54 use it), U-56 (− and + in place of sliders; T54), U-65 (segments are one
  group, days are ticked; T46, T54), V-17 (segments, circles and list; T46, T54).
- R-171 for switches, choices and opening rows (sheets and messages: T14).
- Parts P01 to P11, movements M16 to M19 and the row half of M20.

Design:
- `docs/design/spec.md`: "Shared parts", "Type", "Space and shape", "Motion" (the rows from "A switch is tapped" to "A row opens").
- `docs/design/assets/code/look.css`: `.btn`, `.tap`, `.switch`, `.seg`, `.week`, `.row`, `.field`, `.stick`, `.sample`, `.keys button`. 1 px there is 1 dp here.
- Pictures in `docs/design/screens/`: `editor-edit-light-2.png`, `editor-snooze-light.png`, `editor-sound-light.png`, `editor-cannot-save-light.png`, `editor-keyboard-light.png`, `editor-12-hour-light.png`,
  `large-text-small-phone-editor-dark-2.png`, `permissions-light.png`.
- `docs/DECISIONS.md`: ADR-037, ADR-050.

Decided here:
- **The look is ours, the behaviour is Android's.** The parts stand on `clickable`, `toggleable`, `selectable` and `BasicTextField`, so that Android says "on", "selected", "expanded" in the phone's own
  language. Material's `Button`, `Switch`, `OutlinedTextField` can't take these forms.
- **A part holds no state.** It shows what it is given and reports what was asked for. If a page refuses or asks first (T33 does, for a snoozed alarm), the switch stays where it was.
- **Each `name` is required, and icons beside a text are silent.** A control without a name can't be built.
- **No part knows where it stands.** Parts vibrate through `LocalHapticFeedback`, which T04's `LookTheme` keeps silent while an alarm rings (ADR-037). `KeyButton` doesn't vibrate at all: only the editor wants that, and it
  calls `Feedback.key()` (T14) itself.
- (seen) The outline for a keyboard is 3 dp in `ink`, 3 dp away from the part. It shows only while a keyboard or a switch moves the focus, never after a tap.
- (seen) A pressed row is filled with `soft` instead of shrinking, because 97 % of a full-width row looks like a jump. Buttons shrink. With "Remove animations" nothing shrinks; the
  fill stays, because it isn't movement.
- (seen) A main button that can't be used is an outline in `line` with its text in `quiet`, and its reason stands above it with the warning icon. It is never grey without a
  reason. A tap on it does nothing.
- (seen) From 130 % text, segments stand one below the other in the same outline, as in the picture at 200 %. Short numbers keep their row (`listWhenBig = false`).
- (seen) The seven days stay in one row on the narrowest phones too, as in the pictures; two rows would tear the week apart. Where the row has less than 328 dp a day is 46 dp wide instead of 48, and where it has less than 314 dp
  a seventh of the row (R-207 allows both for the days only); it is always 52 dp high. That happens on a phone 320 dp wide, in a divided screen, and on a small phone lying on its side, where the editor's right half has 320 dp, or about 296 with the bar
  of three buttons at the side. At 320 dp the row has no margin left, and its two ends reach 1 dp over the edge.
- (seen) The text in a day's circle grows to 22 sp at most, in number keys it stays 36 dp whatever the text size, because both have no room to grow. The design does the same.
- Holding − or + repeats: the first time after 0.5 s, then every 0.1 s, until the end of the range. Nobody taps 20 times from 60 to 80 steps. It doesn't vibrate, because the design gives steps no
  vibration. With a screen reader one double tap is one step.
- A switch can be tapped quickly twice: the second tap asks for the opposite of what `on` says at that moment, so nothing gets out of step.
- `ColorSample` is here because statistics (T35) and Color Hunt (T39) both show a colour with the same outline (V-29), and neither should have to wait for the other.

Change (all new; package `com.ultimatealarm.app.ui.look.parts`, folder `app/src/main/kotlin/com/ultimatealarm/app/ui/look/parts/`). Colours, corners and text styles come from `Look` (T04). Text in every
part may take several lines; nothing is cut off with "…".
- **`Buttons.kt`**
  - `lookTap`: `clickable` without a ripple (`indication = null`), `role`, at least 48 × 48 dp, scale 0.97 within 0.12 s while pressed (drawn with `graphicsLayer`, so that nothing is measured again), the `pressed` fill, and
    the keyboard outline, drawn outside the bounds with `drawWithContent`.
  - `MainButton`: filled `main`/`mainInk`, at least 68 dp high, corner `shapes.main`, `text24`, padding 8 and 20, gap to the icon 10, icon 28. With `Look.window.low`: 56 dp, `shapes.button`, `text20Heavy`. Without `big` it
    fills the width it is given. `why`: a column with `icon_warn` (24) and the reason in `text16Bold`, 8 dp above the button; one node for the screen reader: name, disabled, and the reason as `stateDescription`; the reason is a
    polite live region.
  - `SecondButton`: outline 2 dp `edge`, 56 dp, `shapes.button`, `text20Heavy`; `tall` like a main button. `SmallButton`: 48 dp, `shapes.field`, `text16Heavy`, padding 6 and 16; MAIN filled, OUTLINE in `edge`, DELETE text and
    outline in `error`. Not enabled: outline `line`, text `quiet`.
  - `IconButton48`: 48 × 48, corner 16, icon 24 in `ink`, pressed `soft`; `outlined` adds 2 dp `edge` and takes corner 18. Not enabled: icon in `quiet`, outline `line`.
  - `KeyButton`: 62 dp high (49 with `bigText`), text 36 dp heavy (given as dp turned into sp) or icon 32 dp, `padInk` on nothing. When pressed, and for at least 0.19 s: a `hot` plate 84 dp wide, 4 dp from the top and bottom, corner 26,
    content `hotInk`. The plate grows from half its size in 0.3 s; with motion off it appears at once.
- **`BarSwitch.kt`**
  - The bar: 18 × 40, corner 9. Standing in `on`; lying = turned by 90° and 11 dp lower, in `off`. 0.45 s, `CubicBezierEasing(0.3f, 1.7f, 0.5f, 1f)`, colour 0.2 s; only after the first composition, so a list that scrolls
    in doesn't wave. `toggleable` with `Role.Switch`. A tap vibrates `ToggleOn` or `ToggleOff`, by what was asked for.
  - `SwitchRow`: one `toggleable` row: icon, name, `detail`, bar. `AllowedBar`: 16 × 36, corner 8; lying = 10 dp lower in `error`; `clearAndSetSemantics {}`.
- **`Segments.kt`**: `selectableGroup`, each option `selectable` with `Role.RadioButton` and its `spoken` text. Outline 2 dp `edge`, corner `shapes.field`; options at least 48 dp high, padding 6 and 4, equal widths, `text16Bold`; picked: `chosen`,
  `chosenInk`, `text16Heavy`, corner 18. Up to four in one row, five or more three to a line with the last line stretched. The fill fades in within 0.3 s. A tap on a new option vibrates `SegmentTick`; a
  tap on the picked one does nothing. The group's `name` is its `contentDescription`.
- **`DayCircles.kt`**: seven `toggleable` with `Role.Checkbox`, Monday first, in one row, 52 dp high.
  - It gets the whole width and keeps its margin itself. A column is (width − 2 · (`Look.sizes.margin` − 4)) / 7 wide, but at least 48 dp; where the row has less than 328 dp, at least 46; where it has less than 314 dp (in a divided screen or on a small
    phone lying on its side), width / 7. The row stands in the middle and never reaches more than 4 dp over each edge. So: 390 dp gives columns of 50, 360 of 48, 320 of 46, 296 of 42.3. The width is the one the row gets, not the window's.
  - Circle: the smaller of 46 and its column less 4, in the middle of the part of the column that can be seen, so that the first and the last one are never cut off.
  - Letters are `DayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH)`, spoken `TextStyle.FULL` in `Locale.ENGLISH`, whatever the phone's language is (R-507).
  - Filled `chosen`, or outline `edge`. The circle swells in 0.3 s with `CubicBezierEasing(0.3f, 1.8f, 0.5f, 1f)`. Each tap vibrates `SegmentTick`. The result is always a new set.
- **`LookField.kt`**: `BasicTextField` with a decoration: outline 2 dp `edge`, 3 dp `accent` while typing, 3 dp `error` with an `error`; at least 60 dp, padding 9 and 16. `name` in `text16`, `quiet`, above the text; the text `text16Bold`;
  `hint` in `quiet` while it is empty; caret 2 dp `accent`. Because the name is inside the decoration, the screen reader reads it with the text. The error stands below with `icon_warn`, in `error`, as `semantics { error(…) }` and a
  polite live region. It never asks for the focus.
- **`OpeningRow.kt`**: rows are at least 64 dp, gap 14, padding 8 above and below; icon 28 `accent`, name `text16Heavy`, second line `text16` `quiet`.
  - `OpeningRow`: `icon_open` turns by 180° in 0.25 s. `semantics { expand { } }` or `collapse { }` makes Android say which. The content is composed only while it is open, appears within 0.2 s, and stands in a column with 12 dp
    between its parts, 2 dp above and 18 below.
  - `LinkRow`: `end`, then `icon_next` if `arrow`. `ChoiceRow`: `selectable`, `Role.RadioButton`, `icon_check` 28 in `ink` at the end when picked; vibrates `SegmentTick`. `RowLine`: 2 dp `line`.
- **`StepsRow.kt`**: `IconButton48(outlined)` with `icon_minus`, the value centred in `text16Heavy` (`detail` below it, `text16` `quiet`), and the same with `icon_plus`. Names: `parts_less`, `parts_more` with the row's `name`. The value is a polite live region.
  `onChange` gets value ± step, cut to `range`. A button at the end of its range isn't enabled, also in the middle of a hold.
- **`ColorSample.kt`**: 52 × 40, corner 12, outline 2 dp `edge`. Null: no fill and one line from corner to corner in `edge`. `name` is its description; null: silent.
- **`app/src/main/res/values/strings_parts.xml`**: `parts_less` "Less, %1$s" · `parts_more` "More, %1$s".
- The two test files, see below.

Provides (to T21, T23, T25, T31, T33, T34, T35, T37, T39, T41, T42, T46, T47, T48, T52, T53, T54, T55):

```kotlin
// Buttons.kt (P01, P02, P03, P09; M18, M19)
@Composable fun MainButton(text: String?, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null,
    spoken: String? = text, why: String? = null, big: Boolean = false)
@Composable fun SecondButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, spoken: String = text, tall: Boolean = false)
enum class SmallKind { MAIN, OUTLINE, DELETE }
@Composable fun SmallButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, kind: SmallKind = SmallKind.OUTLINE, @DrawableRes icon: Int? = null,
    spoken: String = text, enabled: Boolean = true)
@Composable fun IconButton48(@DrawableRes icon: Int, name: String, onClick: () -> Unit, modifier: Modifier = Modifier, outlined: Boolean = false, enabled: Boolean = true)
@Composable fun KeyButton(name: String, onClick: () -> Unit, modifier: Modifier = Modifier, text: String? = null, @DrawableRes icon: Int? = null, enabled: Boolean = true)
fun Modifier.lookTap(shape: Shape, onClick: () -> Unit, role: Role = Role.Button, enabled: Boolean = true, shrinks: Boolean = true, pressed: Color = Color.Unspecified): Modifier

// BarSwitch.kt (P04, P10; M16)
@Composable fun BarSwitch(name: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)     // 56 x 56 dp alone
@Composable fun SwitchRow(name: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null,
    detail: String? = null, enabled: Boolean = true)
@Composable fun AllowedBar(allowed: Boolean, modifier: Modifier = Modifier)           // 44 x 44 dp, only to look at; the word stands beside it

// Segments.kt (P05; M17)
data class Choice<T>(val value: T, val text: String, val spoken: String = text)
@Composable fun <T> Segments(name: String, options: List<Choice<T>>, picked: T?, onPick: (T) -> Unit, modifier: Modifier = Modifier,
    upright: Boolean = false, listWhenBig: Boolean = true)

// DayCircles.kt (P06; M17)
@Composable fun DayCircles(days: Set<DayOfWeek>, onChange: (Set<DayOfWeek>) -> Unit, modifier: Modifier = Modifier)

// LookField.kt (P07)
@Composable fun LookField(name: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, hint: String? = null, error: String? = null,
    singleLine: Boolean = true, keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default)

// OpeningRow.kt (P08; M20, the row half)
@Composable fun OpeningRow(@DrawableRes icon: Int, name: String, value: String, open: Boolean, onOpen: (Boolean) -> Unit, modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit)
@Composable fun LinkRow(name: String, onClick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, detail: String? = null,
    end: (@Composable () -> Unit)? = null, arrow: Boolean = true)
@Composable fun ChoiceRow(name: String, picked: Boolean, onPick: () -> Unit, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, detail: String? = null)
@Composable fun RowLine(modifier: Modifier = Modifier)           // 2 dp `line`; the rows draw none themselves

// StepsRow.kt (P11)
@Composable fun StepsRow(name: String, text: String, value: Int, range: IntRange, onChange: (Int) -> Unit, modifier: Modifier = Modifier, step: Int = 1, detail: String? = null)

// ColorSample.kt
@Composable fun ColorSample(color: Color?, modifier: Modifier = Modifier, name: String? = null)      // 52 x 40 dp; null: crossed out. Size by modifier
```

- `MainButton(big = true)` is "I'm up" (T37): 132 dp high, 84 in a low window, 72 with big text; 36 sp, corner 34. A plus alone (T33): `text = null, spoken = "New alarm"`.
- `KeyButton` is one key. The plate under the keys and their order are T21's `NumberKeys`.
- `lookTap` is for anything else that can be pressed. Use it in place of `clickable`, so that no ripple appears. For one of several choices: `lookTap(shape, onClick, role = Role.RadioButton)` and `semantics { selected = … }`. Don't add
  `selectable(…)`, or one card has two nodes to tap.
- `DayCircles` needs the full width of the page or column, without side margins; it keeps its own. Where the row has less than 328 dp its days are 46 dp wide, where it has less than 314 dp a seventh of the row (R-207), also in the right half of a small phone lying on its side. If `ScreenRig(checkAccessibility = true)` (T09) reports that, allow this one finding for the days and
  nothing else, with R-207 as the reason.
- `upright` puts options one above the other, for AM and PM (T41). `Segments` speaks `name` for the group; if it should be seen too, write it on the page.
- `StepsRow(name = "How many", text = "Steps: 60", …)`: only `text` is seen, `name` goes into the names of the buttons, "More, How many".
- Rows (`OpeningRow`, `LinkRow`, `ChoiceRow`, `SwitchRow`, `StepsRow`) are as wide as their parent and have no side margin. "One open at a time", and scrolling to it, are the page's job (T54).
- A switch must not stand on a plate in `soft`: a lying bar in `off` is hard to see there (2.6 to 1 in light mode).
- None of them opens a dialog, reads a setting or knows an alarm.

Leave alone:
- Page, sheet, problem card, short messages, `Feedback`: T14, built at the same time; don't use them here. The digits: T15.
- Number pad, holding buttons and everything else of the ringing screen: T21. Every existing screen and its parts: T23 and later, T58 deletes the old ones.
- Colours, sizes, icons: T04. If one is missing, say so in the pull request; don't write a colour here (`ColorLiteralTest` fails).

Tests first (give the parts empty bodies first). Both files in `app/src/test/kotlin/com/ultimatealarm/app/ui/look/parts/`, with `ScreenRig`, `Shape`, `Phone` and the class header of T07. A theme is
`{ LookTheme(LookSet.DAYBREAK, LookGround.DARK, content = it) }`.
- **`PartsBehaviourTest.kt`**. All fail now, because there is nothing to find or to tap.
  - `everyPartSaysWhatItIs` (R-207): for each part on one page: name, role, and state (`assertIsOn`, `assertIsSelected`, expanded, disabled). Icons beside text have no node of their own.
  - `everyPartIsBigEnough` (R-207): each node that can be tapped is at least 48 × 48 dp, in `Shape.PHONE` and `Shape.SMALL`. The only exception is the seven days in a narrow row, always 52 high: in `Shape.SMALL` (320 dp) at least 46 wide,
    with the first beginning and the last ending at most 4 dp outside the window; in a box 296 dp wide (the small phone on its side) each a seventh of it, within 0.5 dp, and none outside the box. In a box 328 dp wide they are 48 again. Measured by layout (`getUnclippedBoundsInRoot()`), not by the touch bounds, which Compose widens to 48 dp by itself. Each part must be found first.
  - `theDaysAreEnglish` (R-507): with `Phone(language = "de")` and `Locale.setDefault(Locale.GERMANY)` (put back afterwards) the first day is spoken "Monday", the second shows "T" and is spoken "Tuesday". In German it would be "D".
  - `aSwitchOnlyAsks`: a tap calls `onChange(true)` once; while `on` stays false the node stays off. A second tap asks for true again. The whole `SwitchRow` can be tapped, at its text too.
  - `aTapVibratesAndAChangeDoesNot` (V-19): a tap on a switch, an option and a day calls `LocalHapticFeedback` with `ToggleOn`, `SegmentTick`, `SegmentTick` (a recording one is put below the theme); setting `on` from outside calls
    nothing; `KeyButton`, `MainButton` and `StepsRow` call nothing.
  - `thePickedOneStaysPicked`: a tap on the picked option calls nothing. A day tapped twice comes and goes; the set that was passed in doesn't change.
  - `aButtonSaysWhyItCannot`: `MainButton("Save", why = "Pick a day")` shows the reason, is disabled, has it as its state, and a tap calls nothing. With `why = null` it calls once.
  - `holdingRepeatsAndStops`: with the clock held, 60 in 20..62: press +, 0.4 s: nothing yet; release: 61. Press for 2 s: 62 and no further, and releasing adds nothing. The + is then disabled.
  - `aRowOpensAndCloses`: closed, its content doesn't exist; `onOpen(true)` once; open, Android's expanded state is set. With `Phone(noAnimations = true)` the content has its full height in the next frame (R-171); without,
    at 0.1 s it hasn't.
  - `withoutAnimationsTheEndShowsAtOnce` (R-171; sheets and messages are T14's): with `noAnimations`, one frame after a change the pictures of switch, segments and days equal those after 1 s (`captureToImage`). With animations they
    differ.
  - `aFieldIsReadWithItsName`: the node with the text "Work" also has "Name"; the error is in its semantics; typing calls `onChange`; nothing has the focus at the start.
  - `theKeyboardShowsWhereItIs`: after Tab on a `SecondButton` the picture 4 dp outside its edge has the colour `ink`; after a tap it doesn't.
- **`PartsScreenshotTest.kt`**: new pictures in `app/src/test/screenshots/`.
  - `parts_buttons`, `parts_choices`, `parts_rows` in `Shape.PHONE` and `Shape.SMALL`, Daybreak DARK and LIGHT (`…_light`): every part in every state, one below the other, with the page's margin, the days without. `parts_choices_ringing`, `parts_choices_graphite`, `parts_choices_cobalt` once each.
  - `parts_pressed`: button, icon button, row, key and switch, held down for 0.2 s.

Check by hand (no screen uses the parts yet, so put them on a page for a moment and take it out again before committing: in a debug build, replace the content of `app/src/main/kotlin/com/ultimatealarm/app/MainActivity.kt` by the page of the pictures):
- Compare the new pictures with the ones named under "Design": heights, corners, outlines, and where the bar lies.
- On an emulator with API 35: tap the switch five times quickly; hold +; Tab and Enter with the computer's keyboard go through every part in order and show the outline; with "Remove animations" (`adb shell settings put global
  animator_duration_scale 0`) nothing moves.
- `adb shell uiautomator dump` shows a name for each part that can be tapped. TalkBack: swipe through once; a switch says its name and "on" or "off" once, not twice.
- An emulator doesn't vibrate. `adb shell dumpsys vibrator_manager` lists the last vibrations: one after a tap on a switch or a day, none after a button. How they feel needs a real phone. Nobody has to try that before 1.0: the patterns are Android's own.

Documents:
- This brief. For T58, in the pull request: nothing but the two strings for `docs/STRINGS.md`, if that file lists single strings then.

Done when:
- The full check from `CLAUDE.md`, `:app:detektDebug` and `:app:assembleRelease` are green.
- All tests above exist, pass and were seen failing first; `HardcodedTextTest` and `ColorLiteralTest` pass with their numbers and lists unchanged.
- `grep -rn "material3.Button\|material3.Switch\|OutlinedTextField\|ripple" app/src/main/kotlin/com/ultimatealarm/app/ui/look/parts` finds nothing.
- No picture of an existing screen has changed, and the page used for the check by hand isn't in the pull request.

Found on the way:
