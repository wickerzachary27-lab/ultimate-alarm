# T15 The digits, drawn flat

Status: open · Wave: 2 · Depends on: T04, T05, T07 · Size: medium

Goal: nothing to see yet. The digits that sleep, tumble, get up, stand and wave can be placed on any screen with one call, in every size, and they
use no battery while they rest.

Answers:
- R-148.
- Partly: Q-19 (an untouched minute draws nothing; T25 uses it in the ring, T57 keeps it for 3D), V-21 (one call for the open space and the strip; T25 places them).
- D03, D04, D05.

Design:
- `docs/design/spec.md`: "The idea", "Motion" (the rows with digits, and "The digits rest"), and the section on 3D for where they are drawn flat.
- `docs/design/assets/code/scene.js`: `flat`, near the end. `docs/design/assets/code/ui.js`: `P.stage` and `P.scene`.
- Pictures in `docs/design/screens/`: `without-3d-list-light.png`, `without-3d-ringing-activity.png`, `without-3d-ringing-color-hunt.png`, `without-3d-up-solved.png`, `without-3d-up-snoozed.png`, `without-3d-sunrise.png`,
  `without-3d-wake-check.png`, `without-3d-editor-dark.png`.
- `docs/DECISIONS.md`: ADR-035, ADR-037, ADR-041.

Decided here:
- **The place decides the size, not a parameter.** The caller gives width and height, and the digits are as large as fits. Stage and strip (T25) are then the same call, and turning or unfolding needs no case of its own.
- **`Digits` writes no time.** A heap of digits can't be read, so each screen shows the time as text of its own beside it. For a screen reader the digits are one picture with the words the screen passes in, or nothing.
- **Nothing is drawn at rest.** The loop that asks for pictures ends when `DigitCrowd.resting` is true and starts again with the next event. Poses are read while drawing and never while composing, so a picture costs no recomposition.
- (seen) **In battery saver the digits don't move** and show each new state at once, as R-148 says for "Remove animations" and beside a camera picture.
- (seen) After the phone was turned in the middle of a ring, the digits lie still in their place and don't tumble again. They tumble because an alarm starts, and none has started.
- (seen) While a digit turns round for a new minute, its width follows the turn the whole way. In `scene.js` it jumps to half its width at 57°, which shows at this size.
- The flat digits have an outline in the colour of the ground, 4 units wide. Without it a heap of one colour is one blot.
- The digits may reach less than 3 to 1 on their ground (T04). That is allowed, because they only decorate: time and progress are always there as text or bars too.

Change (all new; package `com.ultimatealarm.app.ui.look.digits`, folder `app/src/main/kotlin/com/ultimatealarm/app/ui/look/digits/`):
- **`DigitsState.kt`**
  - `DigitsState` holds the one `DigitCrowd` (T05) and the poses of the moment in a `mutableStateOf`. Every event goes to the crowd and wakes the loop. Only the main thread touches the crowd.
  - `rememberDigits` passes `digits`, `pose`, `done`, `between` on as a new `CrowdState`, in a `SideEffect`, and only if it differs. The loop is one `LaunchedEffect`: wait until something is to be done; then `withFrameNanos` and
    `crowd.at(seconds since the first picture)` until it rests; wait again. Compose stops its clock while the app isn't in front, so nothing runs there.
  - `still` = not `LocalMotion.current` (T04), or `moves` false, or `batterySaverOn()`.
  - `batterySaverOn()`: `PowerManager.isPowerSaveMode`, followed with `ACTION_POWER_SAVE_MODE_CHANGED` as long as it is composed (`ContextCompat.registerReceiver`, `RECEIVER_NOT_EXPORTED`). If reading it or registering fails, it counts as off.
  - `rememberSaveable` keeps whether RINGING has begun here. If so, the crowd starts with `still = true`, gets one `at(0.0)`, and only then the real value of `still`. That is its resting pose, without a tumble.
- **`Digits.kt`**
  - `digitsScale` = width / `DigitField.of(width, height, least).units` (T05), so the smaller of width / `least` and height / 208. `Digits` draws with it and `colon` counts with it; the number 208 stands in T05 only.
  - `Digits`: one `Spacer` with `modifier`, `clipToBounds()`, the description or `clearAndSetSemantics { }`, and `drawBehind`, which calls `drawFlat`.
  - `internal fun DrawScope.drawFlat(poses: List<DigitPose>, field: DigitField, colors: DigitColors, ground: Color)`, a function of its own, because T17 leaves it out while its scene shows. In units of the field, x = 195 in the middle, y from the floor upwards:
    1. For each body a shadow: an ellipse in `shade` at (x, 3 under the floor), half as wide as (30·|sin rz| + 36, dots 13)·(1 − min(0.5, air/120)), 7 high to each side, alpha 1 − min(0.75, air/70). air = how far the body is
       above its lowest possible place: y − (29·|cos rz| + 37), dots y − 13, at least 0.
    2. Then the bodies in the order of the list: moved to (x, floor − y), turned by −rz, width × max(0.12, |cos ry|), height × `stretch`; the lines of `DigitShapes.lines` first 41 wide in `ground`, then 33 wide in `flat`, round ends and joins. Dots are
       points, 34 and 26 wide.
  - The ten `Path`s are built once and kept; nothing is allocated for a picture apart from what Compose needs.
- **`app/src/test/kotlin/com/ultimatealarm/app/ui/look/digits/DigitsRestTest.kt`**, **`DigitsScreenshotTest.kt`**: see below.

Provides (to T17, T23, T25, T33, T34, T35, T37, T41, T42, T50, T52, T55, T57):

```kotlin
// DigitsState.kt
@Composable fun rememberDigits(digits: String, pose: CrowdPose, done: Float = 0f, between: Boolean = false, moves: Boolean = true): DigitsState
@Stable class DigitsState {
    fun rep()                      // all hop once (a counted movement); nothing in ASLEEP
    fun mistake()                  // all shiver once; nothing in ASLEEP
    fun wave()                     // wave for 2 s, then stand
    fun breathe()                  // the heap breathes once, 6 s, then rests; the list calls it when it opens
    val resting: Boolean           // nothing moves, nothing is drawn
    internal val poses: List<DigitPose>        // this moment's picture, for ui/look/scene (T17); its field is DigitField.of(width, height, least.toFloat()) (T05), as here
}
@Composable internal fun batterySaverOn(): Boolean       // follows the phone while it is composed (T57)

// Digits.kt
@Composable fun Digits(state: DigitsState, modifier: Modifier = Modifier, least: Int = DIGITS_PAGE, colors: DigitColors = Look.colors.digits, spoken: String? = null)
const val DIGITS_PAGE = 390
const val DIGITS_RING = 372
fun digitsScale(width: Dp, height: Dp, least: Int = DIGITS_PAGE): Float          // dp for one unit, as `Digits` draws in a place of this size (T41)
fun DigitsState.colon(width: Dp, height: Dp, least: Int = DIGITS_PAGE): Dp       // from the left edge to the middle of the colon: hours left of it, minutes right (T41)
```

- `CrowdPose` is T05's, package `com.ultimatealarm.domain.digits`:
  - ASLEEP: the heap. List, snoozed, nap, colours, empty statistics.
  - RINGING: the first `done` of all digits stand, the others lie. In a chain `done` is (finished challenges + share of this one) / challenges. It tumbles when it first appears and rests after 2 s.
  - STANDING: editor, "You're up".
  - RISING: all get up together while `done` goes from 0 to 1 (sunrise; first launch 0.56), or lie down when it falls ("Are you up?": seconds left / all seconds). Small steps each second are one picture each.
- `digits` is `ClockText.digits` of `Times.at(…)` (T07): "0630", or "630" in 12-hour form. A new minute turns the digit that changed by itself.
- `between`: in RINGING the next digit gets up bit by bit. For counts above 8 (Shake, Steps, squats), not for sums.
- `moves = false`: changes are replaced, nothing moves; for the strip beside a camera picture. With "Remove animations" and in battery saver that happens by itself, and the four events do nothing.
- A new ring is a new crowd: call `rememberDigits` inside `key(…)` with the ring's id, or the second alarm of the morning doesn't tumble.
- `modifier` must give width and height. The digits stand 22 units above its lower edge, in the middle. Any place from 128 × 62 dp on works; under 62 dp height leave them out. Nothing is drawn outside, and no background.
- `least`: how many units the width shows at least; smaller means larger digits. DIGITS_RING for the stage while ringing; 480 to 620 for a heap in a wide, low place (`P.scene(…)` in `docs/design/assets/code/screens-*.js` has each number).
- Whatever lies over the digits takes its place and size from `colon` and `digitsScale`, with the same width, height and `least` as `Digits`. `internal fun drawFlat` (above) draws resting digits without a composition, for the widget (T50).
- `colors`: leave it out, except in the editor and on first launch: `Look.colors.awake`. They follow the `LookTheme` around them, also while the set changes.
- `spoken` is the picture's one description ("Next alarm 06:30, asleep"). Null: a screen reader skips the digits.
- T17 adds `lively: Boolean = false` as the last parameter and changes nothing else here. T57 keeps it.
- In pictures the Compose clock stands. The first frame is the start of a tumble; `compose.mainClock.advanceTimeBy(2500)` gives the resting picture, and so does `Phone(noAnimations = true)` (T07) in the first frame.

Leave alone:
- Shapes, poses, springs: T05. If a number is wrong, correct it there, with its test, and say so in the pull request.
- 3D and everything in `ui/look/scene/`: T17, T57. Where the digits stand on a screen, and who calls `rep()` and `mistake()`: T25, T33, T37, T41, T42, T52, T55.
- The launcher icon (T14), and the parts of T13 and T14, built at the same time: don't use them.

Tests first (give `Digits` an empty body first). Both with `ScreenRig`, `Shape`, `Phone` and the class header of T07, in `LookTheme(LookSet.DAYBREAK, LookGround.RINGING, content = it)`.
- **`DigitsRestTest.kt`**. A picture is a new list in `state.poses`, because `drawBehind` reads nothing else that changes. The test counts them with `snapshotFlow { state.poses }` in its own composable, so it doesn't matter
  whether Robolectric draws every frame; `gfxinfo` below counts the drawn ones. The clock is held and moved in steps of 16 ms.
  - `anUntouchedMinuteDrawsNothing` (R-148, Q-19): RINGING: more than 60 pictures in the first 2 s, and none in the 60 s after that. Then with the clock free
    (`mainClock.autoAdvance = true`) `waitForIdle()` comes back, which it can't while a loop still asks for frames. Fails now: no pictures at the start.
  - `everyEventRests` (R-148): step, `rep()`, `mistake()`, a new minute, each at rest: more than 10 pictures, the last one within 1 s, then none for 10 s, `resting` true. `wave()` within 3 s, `breathe()` within 7 s. Fails now.
  - `itDoesNotMove` (R-148): with `Phone(noAnimations = true)`, with `moves = false`, and with battery saver (`shadowOf(powerManager).setIsPowerSaveMode(true)`): the first picture is the resting one; a step and a new minute draw one picture each, the new state; the four
    events draw none. Battery saver switched on in the middle of a tumble (with the broadcast) ends it with the next picture. Fails now.
  - `turningThePhoneDoesNotTumbleAgain`: at rest, then `recreate(Shape.TURNED)`: every picture is the resting one. With another `key` it tumbles. Fails now.
  - `aPictureCostsNoComposition`: a counter beside `Digits` in the same composable stays at 1 during a tumble. Guards against reading `poses` while composing.
  - `aScreenReaderHearsWhatItIsTold`: with `spoken` one node with these words and no other; without it none. Fails now.
  - `theColonIsWhereItIsDrawn`: `colon(390.dp, 262.dp)` is 195 dp; with "630" 143 dp; in 172 × 84 with `least` 390 and "0630" 86 dp. `digitsScale` is 1 for 390 × 262, 0.78 for 390 × 262 with `least` 500, and 0.404 for 172 × 84 (within 0.001). Fails now.
- **`DigitsScreenshotTest.kt`**: new pictures in `app/src/test/screenshots/`.
  - `digits_poses`: a page with ASLEEP, RINGING with 0, 0.5 and 1, `between` with 0.15, STANDING, RISING with 0.56, each with "0630" and "630", at rest. In RINGING Daybreak; `digits_poses_graphite`, `digits_poses_cobalt`, and DARK as `digits_poses_dark`.
  - `digits_places`: RINGING with 0.5 in 390 × 262, 372 × 300, 390 × 130 with `least` 620, 172 × 84, 150 × 72, 128 × 62, each on a frame, so that it shows if anything is cut off.
  - `digits_moving`: eight moments side by side: a tumble at 0.3 and 0.6 s, a rep at 0.1 s, a mistake at 0.1 s, a new minute at 0.2, 0.3 and 0.4 s, a wave at 0.7 s. CI sees movement only here.
  - `digits_all_ten`: "0123", "4567", "0089", standing.

Check by hand (no screen uses the digits yet, so show a page with them for a moment in place of the content of `app/src/main/kotlin/com/ultimatealarm/app/MainActivity.kt`, and take it out again before committing):
- Compare `digits_poses.png` with the eight pictures under "Design": the same poses and the same size of outline and shadow. The ringing ones in the design still tumble, so there only the size counts.
- Record a tumble, a step, a rep, a mistake, a new minute and a wave (`adb shell screenrecord`) and look at single frames: nothing jumps, nothing is cut off, and it ends softly.
- Rest: `adb shell dumpsys gfxinfo com.ultimatealarm.app.debug reset`, wait a minute, `adb shell dumpsys gfxinfo com.ultimatealarm.app.debug`: "Total frames rendered" is at most 2.
- "Remove animations" (`adb shell settings put global animator_duration_scale 0`) and battery saver (`adb shell dumpsys battery unplug`, `adb shell settings put global low_power 1`), each switched on while the page is open; afterwards
  `low_power 0` and `adb shell dumpsys battery reset`. Turn the phone in the middle of a tumble. Leave the app during a tumble and come back.
- How warm a real phone gets is measured in the trial of T17, not here.

Documents:
- This brief. Nothing for T58.

Done when:
- The full check from `CLAUDE.md`, `:app:detektDebug` and `:app:assembleRelease` are green.
- All tests above exist and pass; each one that isn't called a guard was seen failing first.
- `gfxinfo` showed at most 2 frames in an untouched minute, and the number stands in the pull request.
- No picture of an existing screen has changed, and the page used for the check by hand isn't in the pull request.

Found on the way:
