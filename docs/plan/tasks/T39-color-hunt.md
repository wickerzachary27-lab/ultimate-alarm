# T39 Color Hunt in the new look

Status: open · Wave: 6 · Depends on: T25, T26 · Size: large

Goal: The colour to find and the colour the camera sees stand side by side, large and without a gap, with one scale, one message and the picture below. In the dark the way out appears by itself and is spoken.

Answers: U-06, U-33, U-52, U-55, U-59, U-75, U-96, U-128, U-139, U-149, V-15. M12.
Requirements: R-300, R-301, R-302, R-306, R-308 (the sentence in place of the match, the 20 s and the 3 s), R-311, R-005.
Partly:
- V-07, V-10: the square, the ring and the messages here; the frames around words and the messages of scanning are T40.
- U-52, U-55, U-75, U-96, U-149 name scanning too: that half is T40. U-128: percentages here; times and the other pages are T07, T34 and T35.

Design:
- `docs/design/screens/`: `ringing-color-hunt-start.png`, `-wrong`, `-hold`, `-done`, `-too-dark`, `-too-dark-offer`, `-flashlight`, `-wrong-cobalt`, `-wrong-graphite`, `-done-cobalt`, `-done-graphite`, `turned-ringing-color-hunt.png`, `still-ringing-color-hunt.png`, `without-3d-ringing-color-hunt.png`, `large-text-small-phone-ringing-color-hunt.png`, `large-text-small-phone-ringing-color-hunt-end.png`.
- In them the strip, the digits and the two ways out are T25's; "2 left" is T51's, "or just tap, in 15 min" T32's. The digits are flat until T57.
- `docs/design/spec.md`, "Color Hunt", and the row "Color Hunt holds still" under "Motion". Page code: `UA.screens.hunt` in `docs/design/assets/code/screens-first.js`.
- ADR-064 (the square follows the picture's scale).

Decided here:
- (seen) A bright moment of less than 3 s doesn't start the 20 s of darkness again, and once the replacement was offered it stays, also when it gets light. It can't vanish under a finger.
- (seen) Without a flash on the phone: "Too dark to grade. Turn on a light."
- (seen) On a tablet and an unfolded phone the picture is at most 400 dp high; on a tablet lying on its side it stands in the middle of its column.
- (seen) Before the first picture the right half is grey, and there is no square. Nothing is graded yet.
- (seen) "Hold still" stays while the colour fits, also when the hand shakes and the ring starts again. Otherwise the line would change several times a second.
- (heard) With a screen reader the match is spoken with the colour's name: "Match 62 %, wood brown". In the dark: "Too dark", and when the replacement is offered: "Too dark. You can do Math instead."
- (heard) The hex code isn't read out. It tells a listener nothing that the name doesn't.
- The name of the colour in view stands in the message after each try, as in the design, and a screen reader gets it at any time. In between, the pair shows the colour itself (R-302).
- The dark sentence stands on the dark plate with ✕, as in the pictures, although it isn't a mistake. The digits don't react to it.
- The colours in the pair change without a fade, and the bar without sliding. Ten small steps a second look smooth, and nothing has to be drawn in between.
- The two colours are one box with two halves and not two `ColorSample`s (T13), because a gap or a line between them makes comparing harder.

Change:

First commit: `ColorHuntScreenshotTest.kt` shows T26's `HuntView` inside `RingingFrame` (helper below), and its pictures are recorded, so that old and new stand in the same surroundings.

`app/src/main/kotlin/com/ultimatealarm/app/camera/ColorCamera.kt`
- New `data class PictureSize(val width: Int, val height: Int)`, and in `CameraSource` `val pictureSize: PictureSize?`: the analysis picture as it stands upright on the screen, null before the first. `ColorCamera` takes it from each picture: width and height, swapped if `imageInfo.rotationDegrees` is 90 or 270. The size comes from the picture and not from `ANALYSIS_SIZE`, because a phone may not have that size.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/HuntState.kt`
- `internal class DarkTimer`: `picture(tooDark, at)`, `isDue(now)`, `cameraBack(at)`. It knows no clock.
  - A dark picture starts the time if it isn't running. A bright one notes when it got light; if it has been light for 3,000 ms, the time is taken back. A dark one before that only forgets the note.
  - `isDue` is true once 20,000 ms have passed while the latest picture was dark, and then for ever.
  - `cameraBack` (each `run` begins with it) takes the time back if the last picture is more than 3,000 ms old. So turning the phone in the dark loses nothing, and a minute with the display off doesn't count as darkness. If `at` lies before the last picture, because the phone's clock was changed, the time starts afresh.
- The watch in `run` asks `isDue(clock.millis())` each time it looks for a stalled camera, once a second. So the offer comes although equal black pictures change nothing else. `darkSince` goes; nobody else reads it.
- `HuntReading` gets, each with a default: `offer: Boolean = false`, `holdStill: Boolean = false`, `tries: Int = 0`, `picture: PictureSize? = null`, `spoken: MatchSpeech.Said? = null`.
  - `holdStill` turns true when `hold` is above 0 and the match is at least `passPercent`. It turns false when the match is below that, when it is dark and after a try.
  - `tries` counts every result of `lockIn`, refused ones too, so that the same sentence is spoken again.
  - A change of `offer` gives a new value at once, like a try.

`domain/src/main/kotlin/com/ultimatealarm/domain/color/ColorHuntText.kt`: `result` and `deltaE` go; no sentence is left in `:domain`.

    enum class HuntWord { LOOK, HOLD, TOO_DARK, MISSED, SCREEN, SAME_PLACE, FOUND }
    object ColorHuntText { fun of(tooDark: Boolean, holdStill: Boolean, result: LockResult?): HuntWord }
    class MatchSpeech(passPercent: Int) {
        data class Said(val tooDark: Boolean, val match: Int, val color: String?, val offer: Boolean)
        fun update(now: Said, at: Long): Said        // what a screen reader should have heard last
    }

- `of`, the first that fits: passed → FOUND; dark → TOO_DARK; `holdStill` → HOLD; not passed → MISSED; refused with `SAME_SCENE` → SAME_PLACE; refused otherwise → SCREEN; else LOOK. So a wrong try stays until the colour fits, it gets dark, or the next try.
- `update` gives `now` at once the first time, when `tooDark` or `offer` changed, or when the match reaches `passPercent` and the last one said was below it. Otherwise it gives `now` only when 2,000 ms have passed since the last change, else the old one. In the dark `match` and `color` don't matter.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntTask.kt`
- `HuntTask` keeps its parameters and its work (T26), loses `RingingTheme` and its own clock for the darkness, and calls the new `HuntView` (see "Provides"). `onReplace` is `args.onUseReplacement(ReplacementReason.TOO_DARK)`, `onTouch` is `args.onInteract()`. "Lock in" and the flashlight call `onTouch` first. The spinner while the history is read stands in the same frame: `FrameSlots(CAMERA, ground = NEUTRAL) { CircularProgressIndicator() }` in `ink`, so nothing jumps to another arrangement.
- `HuntView` is one call of `FrameSlots(FrameLayout.CAMERA, message, FrameGround.NEUTRAL, title, side) { task }` (T25), and, while `reading.offer`, `FrameOffer(replacement) { if (!reading.done) onReplace() }`. It stays after the find, so that nothing moves, but can no longer swap a solved challenge. The old drawing goes: result card, swatches, old ring, progress bar.

| Slot | What stands there |
|---|---|
| title | "Find: Tomato red" in `text24`, a heading; the hex code in `text16` and `quiet` at the right edge, on a line of its own if there is no room, and not there from a font scale of 1.3. It is hidden from screen readers. |
| task | the pair, and below it, in TALL and WIDE, the match |
| side | the picture with its buttons, and below it, in LOW, the match |

- **The pair:** one box over the full width, corner `Look.shapes.message`, outline 2 dp in `ink`, 62 dp high (WIDE 46, LOW 44). Left half `target.rgb`, right half `reading.seen`, or `Look.colors.soft` before the first picture. One description for both.
- **The match:** "Match 62 %" in `text24` at the left, "need 85 %, best 71 %" in `text16` at the right, on a second line if there is no room; ", best …" only after a graded try. In the dark "Too dark" in place of "Match …". 9 dp below it `MatchScale(now, passPercent, best = reading.best)` (T26); `now` is the match, and 0 in the dark. "Match …" is a polite live region whose description is `reading.spoken`.
- **The picture:** `CameraBox` (T26) with `reportsTouch(stringResource(R.string.camera_start), onTouch)`; the other slots get `reportsTouch(onTouch)` (T10). In TALL and WIDE it fills the slot, from 600 dp of window width on at most 400 dp high; in LOW it is 220 dp high.
- **The square** lies over the picture's middle: `internal fun aimSide(width: Float, height: Float, picture: PictureSize): Float = 24 * max(width / picture.width, height / picture.height)`. Outside the graded area a line of 2 dp in `OnPicture.light`, around that 2 dp in `OnPicture.dark`.
- **The ring** while `hold > 0`: a circle with the radius 0.48 × (side + 32 dp), clockwise from the top as far as `hold` says, 9 dp `dark` and on it 5 dp `light`. It follows `hold` and not an animation, so it is the same with "Remove animations".
- **The buttons** are siblings of the `CameraBox` and not inside it, or a screen reader would take them for a part of the picture. 12 dp from the left, right and lower edge, 10 dp apart: "Lock in", 56 dp high, the rest of the width, corner `Look.shapes.button`, `dark` with a 2 dp line in `light`, text in `text16Heavy` and `light`, with `lookTap` (T13). In the dark and before the first picture it is disabled and the whole button at 55 %. When found it says "Found", full and without reaction. Beside it `FlashlightButton(on = torch)` (T26), only if `reading.torch` isn't null.
- **The message:** the table below. `Wrong(…, times = reading.tries)`. Percentages through `Counts.percent` (T07), whole and rounded down; the colour's name in small letters with `Locale.ENGLISH`.

`app/src/main/res/values/strings_hunt.xml`, new:

| `HuntWord` | Look (T21) | Text | Name |
|---|---|---|---|
| LOOK | Hint | "Point the square at something in this color" | `hunt_hint` |
| HOLD | Hint | "Hold still" | `hunt_hold` |
| TOO_DARK | Wrong | "Too dark to grade. Turn on a light or the flashlight." | `hunt_too_dark` |
| TOO_DARK, no flash | Wrong | "Too dark to grade. Turn on a light." | `hunt_too_dark_no_flash` |
| MISSED | Wrong | "62 %, looks like wood brown. Try something closer." | `hunt_wrong` "%1$s, looks like %2$s. Try something closer." |
| SCREEN | Wrong | "That looks like a screen. Find a real object, or go closer." | `hunt_screen` |
| SAME_PLACE | Wrong | "Get up first, then look for the color." | `hunt_same_place` |
| FOUND | Right | "Found it: 96 %" | `hunt_found` "Found it: %1$s" |

Also: `hunt_title` "Find: %1$s" · `hunt_match` "Match %1$s" · `hunt_dark` "Too dark" · `hunt_need` "need %1$s" · `hunt_need_best` "need %1$s, best %2$s" · `hunt_lock_in` "Lock in" · `hunt_locked_in` "Found" · `hunt_match_spoken` "Match %1$s, %2$s" · `hunt_dark_offer_spoken` "Too dark. You can do %1$s instead." · `hunt_pair_spoken` "Left the color to find, %1$s. Right what the camera sees, %2$s." · `hunt_pair_dark` "too dark" · `hunt_pair_nothing` "nothing yet". The name in "You can do …" is `Names.challenge` (T07).

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/CameraParts.kt`: `OldHoldRing` goes, nothing else changes.

What comes in between: a second tap on "Lock in" is a second try; once the colour is found it does nothing. Turning, unfolding, dark mode and the display going off and on keep target, best try and message (T26). The question of the emergency stop (T32) takes the challenge off the screen; afterwards it goes on. A tap on "Do Math instead" opens the replacement and ends the camera; a second tap finds no button. Another alarm, a killed process, no permission and the time before the first unlock: as in T26.

Provides:

Package `com.ultimatealarm.app.ui.challenge`. No other task calls these; T51 and T57 only have to leave them alone.

    @Composable fun ColorHuntTask(args: TaskArgs)                                                   // as before
    @Composable internal fun HuntView(target: NamedColor, passPercent: Int, reading: HuntReading, replacement: ChallengeType,
        onLockIn: () -> Unit, onTorch: (Boolean) -> Unit, onReplace: () -> Unit, onTouch: () -> Unit, picture: @Composable (Modifier) -> Unit)
    @Composable internal fun HuntPicture(reading: HuntReading, onLockIn: () -> Unit, onTorch: (Boolean) -> Unit, onTouch: () -> Unit,
        modifier: Modifier = Modifier, picture: @Composable (Modifier) -> Unit)                     // picture, square, ring and the two buttons; the size comes from `modifier`
    internal object HuntTags { const val PAIR = "hunt_pair"; const val MATCH = "hunt_match"; const val PICTURE = "hunt_picture" }

- T51's two minutes run on `state.progress`, the best try ÷ needed percent. Darkness alone is no progress. T51 changes nothing in these files; both offers together are one button (T25).
- It never ends the alarm: it reports done once through `args.onDone()`. It never vibrates.
- In `app/src/androidTest/kotlin/com/ultimatealarm/app/HuntPreviewBoundsTest.kt` `PictureInItsBox.addPicture` becomes `addPicture(turned: Boolean = false, middle: Int? = null, create: (PreviewView) -> View)`. Calls with one lambda go on working (T40, in the same wave, and T47).

Leave alone:
- When the light is measured and locked, what counts as a try, and the storing: T26 and T10. The numbers in `MotionTuning`, `AntiCheat` and `LightLevel`.
- `CameraBox`, `FlashlightButton`, `MatchScale`, `OnPicture`: T40 uses them in this wave. Everything with "Scan" in its name: T40.
- The frame, the digits and the ways out (T25, T32, T51), `RingingTheme.kt` (T58), `docs/DEMO.md` (T58).

Tests first. Each one fails after the first commit unless it is called a guard. Those that need a new name fail to compile; give the name first a body that does what the old code did, and see the test fail for its own reason.

`domain/src/test/kotlin/com/ultimatealarm/domain/color/ColorHuntTextTest.kt`; the three old cases go with the sentences they check:
- `everyResultHasOneWord` (R-306): the seven cases of `of` (the sentence without a flashlight is checked in `inTheDarkNothingCanBeTried`), and the order: dark with an old `Graded(passed = false)` → TOO_DARK; `holdStill` with the same → HOLD; passed in the dark → FOUND; `NoFrame`, `TooDark`, `Finished` and null → LOOK.
- `theMatchIsSpokenEveryTwoSeconds` (R-311): 85 % needed; 10, 11, 12 … % every 100 ms from 0 to 2,000: heard are 10 at 0 and 30 at 2,000, nothing between. Today each new value is a new text.
- `reachingTheNeededMatchIsSpokenAtOnce` (R-311): 84 at 0, 85 at 100: heard at 100. 84 again at 200: not heard before 2,100. 86 at 300: not heard, because the last one said had already reached it.
- `darknessIsSpokenInPlaceOfTheMatch` (R-311, U-55): dark at 300 after a match at 0: at once. Equal dark pictures: nothing more. The offer at 20,000: at once. Light: at once.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/HuntStateTest.kt`, with T26's colours and helpers; the fake camera gets `override val pictureSize = PictureSize(240, 320)`:
- `equalBlackPicturesOfferTheReplacement` (U-06, R-308): dark from 0 on: `offer` is false at 19,900 and true at 21,100.
- `aBrightMomentDoesNotStartTheDarknessAgain` (U-06, R-308): dark, wall from 10,000 to 12,900, dark again: offered by 21,100. With wall until 13,100: not at 21,100, but by 34,300. Before: not before 33,000 in the first case.
- `theOfferStays` (R-308): offered, then a minute of wall: still there.
- `turningInTheDarkLosesNothing`: `run` cancelled at 12,000, a new one with dark pictures from 12,500: offered by 21,100. With 60 s between the two: not before 20 s in the new one.
- `holdStillStaysWhileItFits`: exact from 0, one picture (200, 46, 40) = 93 % at 700, exact again: `holdStill` is true from 100 on without a break, although `hold` went back to 0. Steady on wood brown (138, 92, 51) = 42 %: never true.
- `thereIsAlwaysAnotherTry` (R-306), guard: 30 taps on brick, the first within a second, then exact and a tap: found. `best` is 83 before it, `tries` 31.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntScreenshotTest.kt`, `ScreenRig(checkAccessibility = true)` (T09). A private helper draws `LookTheme(set, LookGround.RINGING) { RingingFrame(FrameHeader(ClockText("06:31", null), "Work"), digits, waysOut) { HuntView(…) } }` with `Digits` (T15), and `RingWaysOut` with `SnoozeButton` (T25). The picture is a painted box: wood brown with a red circle.

| Picture | Shapes | Compare with |
|---|---|---|
| `hunt_start` (Match 0 %) | ALL | `ringing-color-hunt-start` |
| `hunt_wrong` (62 %, best 71 %, wood brown) | PHONE, SMALL, TURNED | `-wrong`, `large-text-small-phone-…`, `turned-…`, `without-3d-…` |
| `hunt_wrong_cobalt`, `hunt_wrong_graphite` | PHONE | `-wrong-cobalt`, `-wrong-graphite` |
| `hunt_small_end`, scrolled to the scale | SMALL | `large-text-small-phone-…-end` |
| `hunt_hold` (91 %, hold 0.6) | PHONE | `-hold`, `still-…` |
| `hunt_done` (96 %) | PHONE | `-done`; in the other sets only the strip differs |
| `hunt_too_dark`, `hunt_too_dark_offer` | PHONE | the same names |
| `hunt_flashlight` (88 %, light on) | PHONE | `-flashlight` |

- `theTwoColorsTouch` (R-300, U-33): `captureToImage()` of PAIR: #D7322B left of the middle and the seen colour right of it, no third colour between; at least 44 dp high and as wide as the slot.
- `nameAndHexOfTheTarget` (R-300): "Find: Tomato red" and "#D7322B" at font scale 1 and 1.29; at 1.3 no hex. The hex has no semantics for a screen reader.
- `theSquareFollowsThePicture` (R-301): `aimSide(358f, 356f, PictureSize(240, 320))` = 35.8 (10 % of the width), (358, 500) = 37.5 (7.5 % of the height), (420, 326, 320 × 240) = 32.6. Before, it is 10 % of the shorter side, so the second one is 35.8 instead of 37.5.
- `oneScaleSaysEverything` (R-302, V-15): "Match 62 %", "need 85 %, best 71 %" each exactly once; without a try "need 85 %". "Best so far" and "ΔE" are nowhere. That it changes at most ten times a second is guarded by T26's `theScreenHearsTenTimesASecond`.
- `everyoneReadsTheNameOfTheColor` (U-59, R-302, R-306): 62 %, wood brown, not passed: "62 %, looks like wood brown. Try something closer.", and PAIR says "Left the color to find, tomato red. Right what the camera sees, wood brown."
- `aRefusedTrySaysWhy` (R-306): `SAME_SCENE`, `LOOKS_LIKE_SCREEN` and `FLICKER` give the two sentences.
- `inTheDarkNothingCanBeTried` (R-308, U-55): "Too dark" in place of "Match", "Lock in" disabled, a tap doesn't reach `onLockIn`; with `torch = null` the sentence without the flashlight.
- `theFlashlightSaysWhatItDoes` (U-96, U-149): a switch "Flashlight", on or off as `reading.torch` says, also right after a tap that changed nothing; with null there is none.
- `everythingIsInReach` (U-52, U-75, U-139): in `Shape.ALL`, in 411 × 450 and in 320 × 640 at 200 %: "Lock in" and the flashlight are at least 48 dp high and wide. In PHONE, TURNED, UNFOLDED and TABLET both, the pair and the match lie in the window without scrolling; the picture is at least 200 and, in the last two, at most 400 dp high. In SMALL everything can be scrolled to. Today: see the three findings.
- `theScreenReaderHearsTheMatchSlowly` (R-311): MATCH is a polite live region and its description follows `reading.spoken`, not `reading.match`.
- T26's four behaviour tests stay. In `theOfferComesInABlackRoom` the button is now "Do Math instead", and a tap calls `onUseReplacement` once, with `TOO_DARK`, and never `onDone`.
- T26's `noCodeCanKeepAPicture` in HuntStateTest.kt stays green: camera frames are never stored or logged, and this task adds no line to the log (R-005).

`HuntPreviewBoundsTest.kt`, on a device; no camera needed:
- `theSquareShowsWhatIsGraded` (R-301): `HuntPicture` in a box of 358 × 356 dp, a stand-in picture of 480 × 640 with a green middle of 48 × 48, which is 24 of 240; then `turned = true` with 640 × 480 and `PictureSize(320, 240)` in a box of 420 × 326 dp. On the screenshot the green area and the inner edge of the light line around it differ by at most 2 pixels on each side.
- `colorHuntPictureStaysInItsBox`, guard (ADR-033), now with `HuntPicture`, in a square box and in one of 300 × 500 dp. `addPicture` scales by the larger of the two ratios, as `FILL_CENTER` does.

Check by hand, on an emulator started with `-camera-back imagefile:scene.png`; the script that paints a scene is in `docs/plan/tasks/T26-color-hunt-split.md`:
1. Color Hunt on Normal, scene 8A5C33 (wood brown): compare with `ringing-color-hunt-start.png`, then tap "Lock in": "… %, looks like wood brown. Try something closer." Turn the phone both ways (`adb shell settings put system user_rotation 1`, then `3`): picture left, all of it in reach.
2. `adb shell settings put system font_scale 2.0`: scroll to the scale; the two ways out stay where they are. Back to 1.0.
3. Scene 120A0A, screen off and on: "Too dark", and "Do Math instead" within 22 s without a touch. Tap it: Math, and the alarm goes on sounding.
4. The target's hex from the screen, painted, screen off and on, one tap on the picture, hands off: the ring closes, "Found it: … %", the alarm ends.
5. `adb shell uiautomator dump`: the order is title, pair, match, message, picture, buttons, ways out. `adb shell run-as com.ultimatealarm.app.debug find . -type f` before and after: no new file but those of the database and the log (R-005).

What an emulator can't show: the square on a real preview (the device test has a stand-in), a real flash, colours under real light, and how it sounds with TalkBack. The owner has no Android phone. It is looked at on the borrowed one, in the final demo with `docs/DEMO.md` after T58. Until then a wrong square would only make aiming harder; every try is still graded on the same pixels as today.

Documents: this brief. For T58 to collect: the lines "(seen)" and "(heard)"; the new words in `docs/DEMO.md`, sections 1 to 4 and 22; the result card and ΔE in ADR-026; `ColorHuntTask.kt` has no inline text left.

Done when:
- All tests above are green, and each one that isn't called a guard was seen to fail for its own reason.
- The pull request shows the pictures of the first and of the last commit side by side, and next to the design pictures named above. Every difference from the design is named.
- `grep -rn "OldHoldRing\|RingingTheme\|deltaE(" app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntTask.kt app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/CameraParts.kt domain/src/main/kotlin/com/ultimatealarm/domain/color/ColorHuntText.kt` finds nothing.
- Steps 1 to 5 by hand were done, and the pull request says what each one showed.

Found on the way: (filled in by the builder)
