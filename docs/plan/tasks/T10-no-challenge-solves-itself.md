# T10 No challenge solves itself, and walking is no squat

Status: open · Wave: 2 · Depends on: T02 · Size: medium

Goal: A phone that lies on the table or stands in a dock can no longer pass Color Hunt, a word hunt, a registered text or a code by itself. Walking no longer counts as squats or jumping jacks. Whoever is up gets through more easily than today: a real object on a dark table is accepted on Hard, a charcoal object held close is no longer "too dark", a full page settles, and É counts as E.

Answers:
- E-07, E-09, E-10, E-51, E-53, U-68, U-153.
- Partly: E-25 (here the first picture that isn't too dark becomes the starting scene; T26 measures the brightness again once it is light). E-38 (here one try per aim and no endless list; T26 reports each failed try to the ring once). E-51's words "or go closer" come with T39.
- R-208, R-305, R-308 (the limit), R-309 (two signs), R-321, R-323, R-342, R-363 (two pictures, and someone there).

Design: nothing is drawn differently, except one line of text in Scan text and QR / barcode (see "Decided here"). `docs/design/spec.md` has no picture for it.

Decided here:
- What counts as a person: a finger on the challenge, one of its buttons, a counted movement, or the phone turned by at least 30° for 0.5 s since the challenge appeared. One sign holds for the whole ring, across the steps of a chain and every rebuilt screen. Someone who has solved three sums has shown that they are there.
- A touch is always enough. Movement alone would shut out phones without an accelerometer and phones in a holder. A touch alone would make someone who already walks around with the phone wonder why nothing happens.
- The sign only holds back what succeeds by itself. It never ends a challenge, never offers the replacement, and picking the phone up doesn't change the volume.
- (heard) A finger on the camera picture, or anywhere else in a camera challenge, now makes the alarm quieter for 30 s, like a key in Math. Today only its buttons do.
- (seen) In Scan text and QR / barcode the line under the picture says "Tap the picture first" while the right thing is in view and nobody has shown that they are there. Without it, someone with the phone in a holder would stand in front of it with the right word, and nothing would happen. Color Hunt needs no such line, because "Lock in" stands there and always works.
- (heard) With a screen reader the picture can be reached. It is called "Camera picture", and a double tap on it starts the search. A switch, a voice command and Enter on a keyboard do the same. Today the picture is silent, and a word hunt on a phone without a flashlight has nothing at all to press.
- After a try the aim starts again by itself only when the picture has moved: the colour in the square by ΔE 4, or the whole picture by 5 lightness units on average. Camera noise and a slow change of brightness stay below that (ΔE up to 2.2 and up to 3 units in a calculation with strong noise and with 8 steps more light).
- A picture is too dark below a mean luminance of 0.03, or below 60 % of the target's own luminance if that is lower. Only Charcoal (0.0165), Chocolate brown (0.0202), Navy (0.0204) and Burgundy (0.0282) get a lower limit.
- Hard refuses something as a screen only with two of three signs: glow, pixel pattern, flicker. A refused real object keeps a person who is up at a ringing alarm, and that is the greater harm.
- A phone that falls over counts as picked up. It still has to see the right colour or word.

What each new rule asks, who can't do it, and what they do instead:

| Rule | Who can't | What they do | Held by |
|---|---|---|---|
| Someone has to be there | no accelerometer; phone in a holder; can't lift it | one touch on the picture or on any button of the challenge | `oneTouchIsEnough`, `withoutASensorATouchIsEnough` |
| the same | can't touch the glass: screen reader, switch, voice, keyboard | activate "Camera picture" | `thePictureCanBeActivatedWithoutAFinger` |
| A new try only after the picture has moved | phone in a holder; a hand that can't aim again | hold something else in front of it, or tap "Lock in" on the same picture | `aNewAimAfterThePictureHasMoved`, `aTapAlwaysTries` |
| Walking adds no squat | can't do squats or jumping jacks | with a screen reader or switch access the alarm asks for Math (as today); the editor offers Steps; the emergency stop; from T51 on "Do Math instead" after 2 minutes | `AccessibleAlternativeTest` (guard, as today), T51 |
| Squats need the accelerometer | phone without one | the replacement comes at once, as today (`MotionSensors.start` returns false) | T38's tests |

The other changes only loosen something, so nobody loses a way through them.

Change:

1. New `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/AwakeRule.kt`: `AwakeRule` and `PickUpDetector`, signatures under "Provides".
   - `PickUpDetector` follows gravity with `LowPass3(MotionTuning.GRAVITY_ALPHA)`. 500 ms after its first sample it keeps the direction of gravity as the starting position. From then on it measures the angle between that and now. Once the angle has been at least 30° for 500 ms without a break, `add` returns true, and from then on always.
   - The starting position never moves. Otherwise a phone that is picked up slowly would count as lying still.
   - Time comes from the samples, never from a clock. A gap between two samples (the screen is rebuilt) doesn't start the 500 ms afresh if the phone is still turned after it. Turning the phone rebuilds the ringing screen, so this happens in the middle of picking it up.
   - `AwakeRule` holds its own detector and is safe from any thread (`@Synchronized`), because camera pictures come on another one.
2. `domain/src/main/kotlin/com/ultimatealarm/domain/activity/MotionTuning.kt`: `PICK_UP_ANGLE_DEG: Float = 30f`, `PICK_UP_HOLD_MS: Long = 500L`, `PICK_UP_SETTLE_MS: Long = 500L`.
3. `domain/src/main/kotlin/com/ultimatealarm/domain/color/ColorHuntEngine.kt`
   - New parameter `awake: AwakeRule` after `antiCheat`, without a default, so that nobody forgets it.
   - `onFrame`: while `!awake.isAwake`, reset the hold; `holdProgress` is 0 and `autoLock` null, while `sample`, `percent` and `tooDark` are live. Once awake the 1.5 s begin then, not before.
   - `lockIn()` is the tap. It calls `awake.touched()` first and then does what it does today. The steady aim uses a private function without that call.
   - After a try that was graded or refused, keep its sample (Lab) and its `SceneSignature`. Until the picture has moved (ΔE ≥ `MOVED_SAMPLE` or scene distance ≥ `MOVED_SCENE`), the hold stays reset. Once it has moved, forget both; a slow return to the same place is a new aim. `NoFrame`, `TooDark` and `Finished` keep nothing.
   - `start` becomes the first picture that isn't too dark. `markStartScene()` does nothing while the latest picture is too dark and leaves the earlier start as it is.
   - `onFrame` and `lockIn` use the same limit, `LightLevel.isTooDark(luminance, target.rgb)`. The engine is not thread-safe, as today: callers keep `synchronized(engine)`.
4. `domain/src/main/kotlin/com/ultimatealarm/domain/color/ColorHunt.kt`: `ColorHuntSession` keeps `best`, `last`, `failedTries` and `passed` in fields. `history` and the list go: it grew without a limit while the phone just lay there. `best` stays the first of two equal tries. Refused tries count nowhere, as today. `lockIn` uses the target's own limit.
5. `domain/src/main/kotlin/com/ultimatealarm/domain/color/Sampling.kt`: `LightLevel.limit(target)` and `isTooDark(meanLuminance, target = null)`; `const val MOVED_SAMPLE = 4.0` and `MOVED_SCENE = 5.0` beside `SteadyHold`.
6. `domain/src/main/kotlin/com/ultimatealarm/domain/color/AntiCheat.kt`: `check` counts its signs. Glow and pixel pattern → `LOOKS_LIKE_SCREEN`; flicker and one of the two → `FLICKER`; otherwise `SAME_SCENE` if the scene distance is under 8, else `OK`. `CheatVerdict` keeps its four values, and no threshold changes. Say in the comment why one sign isn't enough.
7. `domain/src/main/kotlin/com/ultimatealarm/domain/ocr/WordHunt.kt`: `findMatches` replaces `findMatch`. The rule sees each word without accents (decompose with `Normalizer.Form.NFD`, drop `\p{M}`). What is returned keeps them, as `TextNormalizer.words` gives it, so that it can be found again in the picture. `ownUi` is compared as today. `TextNormalizer` itself doesn't change, because registered text is compared through it.
8. `domain/src/main/kotlin/com/ultimatealarm/domain/ocr/TextMatching.kt`: `StabilityTracker` counts for each key in how many pictures in a row it was, drops a key that is missing once, and returns the first key in reading order that has reached `required`. With an `awake` rule it counts nothing until someone is there.
9. `domain/src/main/kotlin/com/ultimatealarm/domain/activity/StepChallenge.kt`: `forMode` in the companion object. It brings the target into 30 to 500, as `ActivityUi` does today.
10. New `app/src/main/kotlin/com/ultimatealarm/app/sensors/AwakeSign.kt`
    - `AwakeSign.watch`: returns at once if the rule is already awake. Otherwise it starts `MotionSensors(context).start(listener)`, hands each sample to `rule.onAccel`, and stops the sensor as soon as the rule is awake or the coroutine is cancelled. Without an accelerometer, or if registering throws, it returns quietly.
    - `reportsTouch(onTouch)`: a `pointerInput` that waits for a first finger with `PointerEventPass.Initial` and consumes nothing, so that buttons inside still work.
    - `reportsTouch(action, onTouch)`: the same and a `clickable` without a ripple, with `onClickLabel = action`. A finger then reports twice, when it goes down and when it lifts; that does no harm.
    - Only until T22: `@Composable internal fun rememberAwakeRule(): AwakeRule`. It takes the rule of the ring that is on and runs `watch` in a `LaunchedEffect`. The rule sits in an `internal object RingAwake` with `@Synchronized fun current(): AwakeRule`. It looks at `RingingSession.state`: another `alarmId` or `startedAt` makes a new rule, and `lastInteraction != null` counts as touched. Without a ring each call gives a new rule. `ChallengeRun` can't hold it yet, because T16 moves that class in this wave.
11. New `app/src/main/res/values/strings_camera.xml`: `camera_picture` "Camera picture", `camera_start` "start looking" (a screen reader adds "Double-tap to"), `camera_tap_first` "Tap the picture first". T26 adds its own to this file.
12. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntUi.kt`: `val awake = rememberAwakeRule()`, handed to the engine. One function `touched()` calls `awake.touched()` and `onInteract()`. The box with the picture gets `camera_picture` as its description and `reportsTouch(camera_start, ::touched)`; the outer `Column` gets `reportsTouch(::touched)`. `report()` also calls `awake.touched()` when it calls `onInteract()`. `onSuccess(engine.session.failedTries)`; the result card takes `engine.session.last?.sample`. Name and parameters of `ColorHuntUi` stay.
13. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanChallenges.kt`
    - `OcrUi` and `CodeUi` use `rememberAwakeRule()` and the two modifiers in the same way, with a `Box` around `ScanPreview` (that file stays as it is). `StabilityTracker(…, awake)` in both.
    - Word hunt: `WordHunt.findMatches(…)`, the whole set into the tracker. What is shown as matched, and framed in the picture, is `tracker.leading ?: matches.firstOrNull()`: one word, as today.
    - The line below the picture: the right thing in view and `!awake.isAwake` → `camera_tap_first`, instead of "Hold steady…" and "Got it — hold steady…". Add this text to `ownUi`, or the word hunt could read it in a mirror.
14. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/MotionChallenges.kt`, `ActivityUi`: `val steps = StepChallenge.forMode(mode, target, source)`, and `sensors.start(listener, source.takeIf { mode == ActivityMode.STEPS })`. So no step sensor runs during squats, and nothing overwrites their number.

What happens in between: a second finger or a second tap changes nothing, the rule is already awake. Turning the phone keeps the rule and the detector. Another alarm, or the same one after a snooze, is a new ring and asks again. If the process is killed, the rescued ring asks again; one touch is enough. Without the camera permission, and before the first unlock, no camera challenge runs, as today.

Provides:

Package `com.ultimatealarm.domain.challenge` (T22, T26, T27, T39, T40):

    class AwakeRule {
        val isAwake: Boolean                          // once true, always true
        fun touched()                                 // a finger, a button, a counted movement
        fun onAccel(sample: AccelSample): Boolean     // returns isAwake
    }
    class PickUpDetector { fun add(sample: AccelSample): Boolean }

Package `com.ultimatealarm.app.sensors` (T22, T26, T27, T39, T40):

    object AwakeSign { suspend fun watch(context: Context, rule: AwakeRule) }
    fun Modifier.reportsTouch(onTouch: () -> Unit): Modifier
    fun Modifier.reportsTouch(action: String, onTouch: () -> Unit): Modifier      // for the camera picture

Package `com.ultimatealarm.domain.color` (T26, T39):

    class ColorHuntEngine(target: NamedColor, passPercent: Int, antiCheat: Boolean, awake: AwakeRule,
                          hold: SteadyHold = SteadyHold(), flicker: FlickerDetector = FlickerDetector()) {
        val session: ColorHuntSession
        fun onFrame(frame: Frame, timeMillis: Long): ColorReading      // ColorReading keeps its fields
        fun markStartScene()
        fun lockIn(): LockResult
    }
    class ColorHuntSession(val target: NamedColor, val passPercent: Int) {
        val best: Attempt?;  val last: Attempt?;  val failedTries: Int;  val passed: Boolean
        fun preview(sample: Rgb): Double
        fun lockIn(sample: Rgb, sceneLuminance: Double = 1.0): Attempt?
    }
    object LightLevel {
        const val TOO_DARK: Double = 0.03
        fun limit(target: Rgb): Double
        fun isTooDark(meanLuminance: Double, target: Rgb? = null): Boolean
    }

Package `com.ultimatealarm.domain.ocr` (T27, T40):

    object WordHunt { fun findMatches(rule: WordRule, recognized: String, ownUi: Collection<String>): Set<String> }   // in reading order
    class StabilityTracker(required: Int = 3, awake: AwakeRule? = null) {
        fun update(frameKeys: Collection<String>): String?
        fun update(frameKey: String?): String?
        val leading: String?            // the key that is closest; on a tie the first in reading order
        val progress: Double            // 0..1 of `leading`
        fun reset()
    }

`StepChallenge.forMode(mode: ActivityMode, target: Int, source: StepSource?): StepChallenge?` is null unless the mode is STEPS and there is a source (T38). `strings_camera.xml` with the three names above (T26, T27, T40).

A camera challenge puts `reportsTouch(stringResource(R.string.camera_start)) { … }` on its picture and `reportsTouch { … }` on the rest of what it draws. A movement challenge doesn't, because the phone is in a pocket.

Leave alone: the moment when the brightness is measured and locked, and the watchdog of the camera (T26). The sentences of Color Hunt, "or go closer" too (T39). The offer after 60 s in scanning (T40). How loud a touch makes the alarm (T12 owns `VolumePolicy`). `ChallengeRun` and `RingingScreen.kt` (T16). The registration windows: registering needs no sign of a person. `RepCounter`, `ShakeCounter` and all existing numbers in `MotionTuning`. `CameraPreviewBoundsTest.kt` (T16 changes it in this wave; it calls `ColorHuntUi`, whose parameters stay).

Tests first: Add the new names with today's behaviour first (`AwakeRule.isAwake` starts as true, `findMatches` returns today's single word, `limit` is 0.03, `forMode` ignores the mode, and so on). Then each test fails for the reason given.

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/AwakeRuleTest.kt` (new, samples every 20 ms, gravity 9.81). First 1 s flat (0, 0, 9.81), then:
- `nobodyIsThereAtFirst`: 60 s flat → `isAwake` false. R-208. Today: true, nothing is held back.
- `oneTouchIsEnough`: `touched()` without any sample → true, and still true after 60 s flat.
- `pickedUp`: (0, 9.81, 0) → true within 1 s; turned by 40° (0, 6.31, 7.51) → true within 2 s. Green with the first names, because they are always awake; it fails as soon as `nobodyIsThereAtFirst` passes, until the detector works.
- `notPickedUp`: turned by 25° (0, 4.15, 8.89) for 10 s; by 90° for 0.3 s and back; x alternating between +3 and −3 for 60 s (vibration); x = 20 for 60 ms (a knock); x = 3 for 1 s (a slide); the trace `still_30s.csv` → each time false. Today: true.
- `turningTheScreenDoesNotLoseIt`: 90° for 0.3 s, no sample for 1.2 s, one more sample at 90° → true.

`domain/src/test/kotlin/com/ultimatealarm/domain/color/ColorHuntEngineTest.kt` (the existing tests get `AwakeRule().apply { touched() }`; pictures every 100 ms):
- `aStillWallDoesNotPassByItself`: target Light grey `#B8B8B6`, 70 %, `AwakeRule()`, all pixels `#C8C4BC`, 60 s → `autoLock` null each time, `holdProgress` 0, `session.last` null, `percent` above 90. R-305, E-09. Today it passes at 1,500 ms.
- `theAimBeginsWithTheTouch`: the same, `touched()` at 60,000 → `autoLock` at 61,500, not before. Today: at 1,500.
- `aTapIsASign`: `AwakeRule()`, one picture, `lockIn()` → passed, and `isAwake`. The first names can't show this, because their rule is awake from the start: write it once `nobodyIsThereAtFirst` is green; it then fails until `lockIn` calls `touched()`.
- `aStillPictureIsTriedOnce`: Tomato red, 70 %, touched, all pixels (180, 175, 170), 10 minutes → `failedTries` 1. E-38, R-305. Today: 375.
- `smallChangesAreNoNewAim`: the same wall for 3 s, then (188, 183, 178) for 10 s → `failedTries` 1. Today: several.
- `aNewAimAfterThePictureHasMoved`: 85 %, all pixels (163, 50, 43) for 3 s → one failed try of 73 %; then (199, 50, 43) → passes by itself with 93 %. R-305. Guard: a second aim must stay possible.
- `aTapAlwaysTries`: after the failed aim on a still picture, `lockIn()` twice → `failedTries` 3. Guard.
- `aBlackPictureIsNoStartingScene`: Hard, 93 %, first all pixels (3, 3, 3), then `markStartScene()`, then the existing `redMug`, `lockIn()` → `Rejected(SAME_SCENE)`. E-25. Today: graded.
- `aDarkTargetMayFillThePicture`: Charcoal, 70 %, all pixels `#2E2E30` → not too dark, passes by itself. All pixels (18, 18, 18) → too dark. With target Tomato red the Charcoal picture is still too dark. R-308, U-68. Today the first is too dark.
- `everyColorIsSolvedOnEveryLevel`: for each level and each colour of `Palette.forDifficulty(level)`: 64 × 48 pixels, the exact colour at x 16..48 and y 8..40 on `#E1DCD2`, `#8A5A35`, `#4A2C20` and `#22325C`, and once filling the picture. The first picture is a plain (200, 200, 200) or (60, 60, 60), whichever lies further from it by `SceneSignature.distance`. Then the picture for 1.6 s → passes by itself. R-309, E-51. Today on Hard: 21 colours refused on each of the last two backgrounds, 8 on `#8A5A35`, and Charcoal filling the picture is too dark.
- `hardModeRejectsAPhoneScreen` (changed): at x 16..48, y 8..40 columns alternate between (255, 80, 70) and (120, 40, 35), around it (12, 12, 14) → `LOOKS_LIKE_SCREEN`. Guard: two signs are still refused. `aBrightObjectInTheDarkIsNoScreen`: plain (255, 60, 50) there → `Graded`. R-309. Today: refused.
- `aSteadyHoldLocksInExactlyOnce`, `noMoreGradingAfterAPass` and `darknessBlocksLockInAndHold` ask `last`, `best` and `failedTries` instead of `history`.

`AntiCheatTest.kt` in the same folder: glow alone (the green patch) and stripes alone (the pixel picture) → `OK`; flicker alone → `OK`; glow with the flickering detector → `FLICKER`; glow with stripes → `LOOKS_LIKE_SCREEN`; the measured value of `moire` stays tested. R-309. Today each single sign is refused.

`SamplingTest.kt`: `limit` of Charcoal is 0.0165 ± 0.0002 and of Tomato red 0.03; luminance 0.02 is too dark without a target and for Tomato red, not for Charcoal. Today: 0.03 for all.

`PaletteAndHuntTest.kt`: `sessionRetriesTrackBestAndNeverAutoPass` expects `last` = worse, `best` = close and `failedTries` = the number of these three with `passed` false. `tooDarkBlocksLockIn` expects `last` null and `failedTries` 0.

`CameraEngagementTest.kt`: the rule is touched once at the start, without a `lastInteraction`. `aStillPhoneOnAStaticSceneDoesNotKeepTheAlarmQuiet` expects `failedTries` 1 in place of a list that isn't empty. The volume after 60 s stays 1. Guard for R-203: steady aims never keep the alarm quiet.

`domain/src/test/kotlin/com/ultimatealarm/domain/ocr/OcrTest.kt`:
- `accentsDoNotMatter`: "Öl" for starting with O, "École" for starting with E, "Café" for ending in e, "İçindekiler" for at least 7 letters → found, each returned with its accent. R-321, U-153. Today: none.
- `aFullPageSettles`: rule at least 4 letters, pictures "milk whole litre fresh" and "fresh litre whole milk" in turn → the third picture gives "milk". R-323, E-53. Today: never within 300 pictures.
- `aMisreadWordDoesNotSpoilTheOthers`: {milk, bread}, {mi1k, bread}, {milk, bread} → "bread" with the third.
- `nothingSettlesWhileNobodyIsThere`: `StabilityTracker(3, AwakeRule())` and 100 pictures with "coffee" → null, `progress` 0; after `touched()` the third picture gives "coffee". The same with 2 pictures and "code". R-323, R-363, E-10. Today: the third picture.
- `generatedRulesAreFindableInEverydayText` and `ownUiTextIsIgnored` use `findMatches`: not empty; empty; exactly {"washing"}. `stabilityNeedsThreeConsecutiveFrames` stays as it is: guard for the single key.

`domain/src/test/kotlin/com/ultimatealarm/domain/activity/StepChallengeTest.kt`: `stepsOnlyInTheStepsMode`: for SQUATS and JUMPING_JACKS `forMode` is null with each of the three sources. For STEPS it is null without a source and counts with one. R-342, E-07. Today it is made in every mode, and 15 detected steps end 15 squats. `TraceTest` stays green: every recorded squat, jack and walk still counts.

New `app/src/test/kotlin/com/ultimatealarm/app/sensors/AwakeSignTest.kt` (`@RunWith(AndroidJUnit4::class)`, `@Config(sdk = [35], application = Application::class)`, `createComposeRule()`):
- `aFingerAnywhereCountsAndButtonsStillWork`: `reportsTouch` around a `Button` → a click on it reports one touch and clicks.
- `thePictureCanBeActivatedWithoutAFinger`: a box with a description and `reportsTouch("start looking") {}` → `performSemanticsAction(OnClick)` reports; Enter on the focused box reports.
- `withoutASensorATouchIsEnough`: Robolectric has no accelerometer → `watch` returns, the rule isn't awake, `touched()` wakes it.
- `oneRuleForEachRing`: `RingingSession.begin(…)` → `RingAwake.current()` is the same object twice; another `startedAt` gives a new one; after `RingingSession.touch()` it is awake. End the session in `@After`.

Check by hand: an emulator as in "Running the app on this Mac" in `docs/prompts/1-review.md`, started with `-camera-back imagefile:<picture.png>`. The picture is 1280 × 960 with two lines of large black print around 360 × 480: "MILK COFFEE BREAD 123 456 789", "WHISTLE TOGETHER PAPER". Switch auto-rotate off (`adb shell settings put system accelerometer_rotation 0`).
1. An alarm with Scan text, word hunt, Easy. Let it ring and touch nothing for 2 minutes. It goes on ringing at full volume. If the asked word is in view, the line says "Tap the picture first"; otherwise ring again. Then tap the picture: it gets quieter and ends within a few seconds (`DISMISS_REQUEST reason=CHALLENGE` in the log).
2. The same without a tap: `adb emu sensor set acceleration 0:6.9:6.9` ends it within 5 s. Put it back with `0:9.81:0`.
3. Color Hunt, Easy, a plain `#C8C4BC` picture: the line around the square doesn't fill. After a tap it fills once, one result appears (or the alarm ends, if the colour fits), and it doesn't fill again. "Lock in" gives a new result each time.
4. While 1 rings, `adb shell uiautomator dump` shows a clickable node with `content-desc="Camera picture"`.
5. A registered code: the same as 1, with a picture of its QR code.

An emulator can't show whether picking up a real phone is always recognised, nor how real screens and real objects fare on Hard. Both are looked at on the borrowed phone, in the final demo with `docs/DEMO.md` after T58. Until then one touch covers the first.

Documents: only this brief. The rows in `docs/SPEC.md` and ADR-048 are written. For T58 to collect: the lines "(heard)" and "(seen)" above; `docs/DEMO.md`, whose steps for Color Hunt and word hunt now begin with a touch; `CHANGELOG.md`: "A phone that lies still can no longer end its own alarm with Color Hunt or Scan text." and "Walking no longer counts as squats.".

Done when:
- All tests above are green, and each was seen failing for the reason given, except those called a guard.
- No picture under `app/src/test/screenshots/` has changed.
- `grep -rn "findMatch(\|session.history" --include='*.kt' app domain` finds nothing.
- Steps 1 to 5 by hand ended as described; the log lines are in the pull request.

Found on the way: (filled in by the builder)
