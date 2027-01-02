# T38 Activity and Shake in the new look

Status: open · Wave: 6 · Depends on: T10, T22, T25 · Size: large

Goal: From two metres away you can read how many squats, steps or shakes are still to go. A pocket presses no button, and turning the phone no longer sets the count back to zero. Shake shows how hard is hard enough.

Answers:
- U-70, U-109, A-10, U-11 and U-88 (their last part, movement), A-02 (its last part), M05.
- Partly: U-15 (touches in a pocket; the vibration for each movement is turned down in `docs/design/spec.md`, so in a pocket nothing tells the count). A-09 (the movement sensors; clock and camera came with T16, T26 and T27).
- R-343, R-344, R-362. It touches R-147, R-203, R-205 and R-341.

Design:
- `docs/design/screens/`: `ringing-activity-squats-start.png`, `ringing-activity-squats-nearly-done.png`, `ringing-activity-steps-500.png`, `ringing-activity-jumping-jacks.png`, `ringing-activity-rejected.png`, `ringing-activity-done.png`, `ringing-shake-start.png`, `ringing-shake-nearly-done.png`, `turned-ringing-activity.png`, `turned-ringing-shake.png`, `large-text-small-phone-ringing-activity.png`, `large-text-small-phone-ringing-activity-end.png`, `large-text-small-phone-ringing-shake.png`.
- `docs/design/spec.md`: "Activity", "Shake, Scan text and QR / barcode". Page code: `UA.screens.activity` in `docs/design/assets/code/screens-first.js`, `.scale` in `look.css` beside it.
- Clock, name, digits and ways out are T25's. `ringing-activity-offer.png` is T51's. "Hold to snooze" in these pictures is T51's too.

Decided here:
- (seen) While the top of the phone is covered and nothing else has to be said, the line says "Uncover the top of the phone to tap". In a pocket nobody sees it. Someone whose hand or case covers the sensor would otherwise think the app hangs.
- (seen) A warning counts as one mistake, however many movements it refuses: the digits shiver once.
- (seen) A warning stays its full 3 s, also if a movement counts in between. In less time nobody can read it while moving.
- (seen) "Harder!" comes after 1.5 s of movement without a shake that counted. It goes with the next one that counts, or when the phone is still. Carrying the phone around isn't enough for it.
- (seen) The number doesn't grow with the phone's text size. It is the largest thing in the app already, and at 200 % it would no longer fit.
- (seen) Where number and "to go" don't fit side by side, "to go" stands below, as it does with three digits.
- (seen) "All done" is in `text78` and `text62`. The design's 84 isn't one of the sizes of T04.
- (seen) The last movement ends the alarm at once, without showing "All done" first. In a chain too the next challenge comes at once.
- (seen) If no movement sensor says anything for 5 s, the replacement comes, as on a phone without one. Android's switch "Sensors off" leaves the sensors there but silent, and nobody could move them.
- A short break, under 5 s, doesn't start the 30 s of a covered phone anew. A sensor that flickers could otherwise lock the screen for ever.
- Each rebuilt screen gets new counters and keeps the number. They learn the direction of gravity again within a second. A step sensor that came or went with its permission then doesn't matter.
- Shake keeps the 30 s without input (R-203). The last sentence of R-344 is about the covered phone.

What each new rule asks, who can't do it, and what they do instead:

| Rule | Who can't | What they do | Held by |
|---|---|---|---|
| No touch while the top is covered | a case, dirt or a hand on the sensor; a broken sensor | read the line and uncover it, or wait: at most 30 s after the last counted movement everything works | `aCoverThatStaysLetsGoAfter30Seconds`, `aFlickeringSensorLetsGoToo` |
| the same | a phone without that sensor | nothing is ever blocked | `withoutAProximitySensorNothingIsCovered` |
| the same | a screen reader or switch access is on | Activity and Shake become Math, where nothing is covered (voice control: T51) | `AccessibleAlternativeTest` (guard) |
| Someone who moves has a sensor that speaks | no accelerometer, or sensors switched off | the replacement comes at once, or after 5 s | `withoutASensorTheReplacementComesAtOnce`, `aSilentSensorIsNoSensor` |
| the same | no step sensor, or its permission refused | the accelerometer counts the steps | `withoutPermissionTheAccelerometerCounts` |
| Shakes must reach the limit (as today) | a weak arm; a phone in a holder | bar and "Harder!" show what is missing; the emergency stop, from the first minute; from T51 on "Do Math instead" after 2 minutes | `gentleShakingIsSaid`, T51 |
| Steps and squats are done with the body (as today) | a wheelchair, crutches, a bad knee | the same two ways; another kind or challenge in the editor | T51 |

Change: app code is in `app/src/main/kotlin/com/ultimatealarm/app/`, package `com.ultimatealarm.app.ui.challenge` unless it says otherwise. Three commits.

**First commit: sensors from outside, and pictures of today.**

1. `sensors/MotionSensors.kt`
   - New `interface MotionSource`, signature under "Provides". `MotionSensors` implements it. `hasAccelerometer` stays; `TraceRecorderActivity` (debug) uses this class and doesn't change.
   - `start` returns false too when `registerListener` says no for the accelerometer. A second `start` first ends the old one.
2. `MotionChallenges.kt`: `internal val LocalMotionSource = staticCompositionLocalOf<(Context) -> MotionSource> { ::MotionSensors }`, used in both tasks in place of `MotionSensors(context)`. It moves to `ActivityTask.kt` later.
3. `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/MotionStateTest.kt`: `FakeMotionSource`, see "Provides". `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ActivityScreenshotTest.kt`: pictures `activity_squats`, `activity_steps`, `shake_half` in `Shape.PHONE`, `TURNED` and `SMALL`, with the whole screen: `Ring(run)` is `RingingScreen` (T16) called as `RingingRoot` calls it, with `ringState(clock)`, `clock = ScreenRig.clockAt("06:31")`, in `LookTheme(LookSet.DAYBREAK, LookGround.RINGING)` and with `LocalMotionSource` giving the fake. They are replaced in the third commit.

**Second commit: the rules. The look stays.**

4. `domain/src/main/kotlin/com/ultimatealarm/domain/activity/Motion.kt`, two values to read, nothing else:
   - `ShakeCounter.lastG: Float`, private set: the strength of the last sample, the `g` that `add` compares with the limit. The bar must show the number that decides, not one worked out a second time.
   - `RepCounter.lastVetoMillis: Long?`, private set: time of the last refused repetition. `lastVetoed` alone can't tell an old refusal from a new one (U-109).
5. `sensors/MotionSensors.kt`: `start` also registers `Sensor.TYPE_PROXIMITY` with `SENSOR_DELAY_NORMAL` and calls `onCovered(values[0] < min(5f, sensor.maximumRange))`. Many phones only know near and far, and then far is `maximumRange`. Without the sensor, or if it can't be registered, `onCovered` never comes and `start` is still true. It needs no permission.
6. New `MotionState.kt`: `MotionKind`, `MotionRefusal`, `MotionReading`, `NoMotionException`, `MotionState`. It knows no screen and no `Context`.
   - `run(source)`: returns at once if solved. Makes new counters: STEPS `StepChallenge.forMode(ActivityMode.STEPS, goal, source.stepSource)` (T10), null is a `NoMotionException`; SQUATS, JUMPING_JACKS `RepCounter`; SHAKES `ShakeCounter(shakeThresholdG)`. Starts the source, with its step sensor only for STEPS. False is a `NoMotionException`. Then it waits until solved or cancelled.
   - In `finally`, whatever happened: `source.stop()`, `covered` false, and `reading` keeps only `done`. A cover that stayed true without its timer would lock the next screen.
   - Each counted movement: `done` grows, `state` with `done / goal`, at the goal `succeeded()`. After that nothing changes any more. Repetitions and shakes add 1. For steps `done` grows by as much as `StepChallenge.steps` has grown, because a step counter reports several steps in one event (R-341). It never passes the goal.
   - Refused: for steps when `lastMovementMillis` is new and `lastRejection` isn't null (TOO_FAST, SHAKING), for repetitions when `lastVetoMillis` is new (SHAKING). Each starts the 3 s anew. Only the first of a warning also counts as a failure in `state`.
   - Shakes: `strength` is the strongest `lastG` of the last 300 ms ÷ limit × 0.6, at most 1, rounded to 0.02 so that the screen isn't drawn for nothing. Moving: the strongest of the last 500 ms is at least a quarter of the limit. `tooGentle`: moving for 1.5 s, and no shake counted in that time.
   - Covered: true as soon as the sensor says so, false as soon as it doesn't. The 30 s begin when it is covered after at least 5 s of being free, and with each counted movement while it is covered. When they are over, `covered` is false although the sensor still says near; the next counted movement makes it true again.
   - Silent: no `onAccel` in the first 5 s of a `run` is a `NoMotionException`.
   - The 3 s, 30 s and 5 s are coroutines with `delay`, each started anew, not a loop and not the time in sensor events. A sensor that hangs sends no events, and then the screen must still become free.
7. `MotionChallenges.kt`: both tasks use it, see 8. `setActivityIdleWindow(true)` and `(false)` stay in Activity as they are.

**Third commit: the look.** `MotionChallenges.kt` is deleted.

8. New `ActivityTask.kt` with `ActivityTask(args)`, `MotionView`, `MotionTags`, `LocalMotionSource`, and new `ShakeTask.kt` with `ShakeTask(args)` and the bar.
   - State: `args.run.challenge(args.step, ACTIVITY) { MotionState(kind, goal) }`. `kind` from `args.alarm?.activityMode`, otherwise STEPS. `goal`: for STEPS `args.alarm?.activitySteps` or the preset's, 30 to 500; otherwise the preset's `reps`. Shake: `MotionState(SHAKES, params.shakes, params.thresholdG)`.
   - `LaunchedEffect(challenge)`: `challenge.run(source)`; on `NoMotionException` `LocalLog.w("ACTIVITY", "no motion source")` and `args.onUseReplacement(NO_SENSOR)`, once.
   - Another effect follows `reading.done` and calls `args.onInteract()` for each rise, not for the first value: a turned phone is no movement. It works with the display off too, because it doesn't wait for a frame. Nothing else calls `onInteract`, no touch either: cloth touches as well.
   - `FinishWhenSolved(args, challenge)`, then `MotionView(kind, goal, reading, covered)`.
9. `MotionView`: one call `FrameSlots(FrameLayout.MOVE, message, ignoresTouch = covered && !solved, title = …) { … }`. T25 does the rest: hop, shiver, and no touch for the ways out.
   - Title, centred, `text24`: "Walk 60 steps", "Do 15 squats, phone in hand", "Do 15 jumping jacks, phone in a pocket", "Shake the phone hard".
   - Below each other, 18 dp apart, in WIDE and LOW (`LocalFrameShape`) 12 dp, with 12 dp more at both sides in TALL and WIDE:
     1. The number still to go and "to go" on one baseline, 11 dp apart, centred, always left to right. Number: `count200`, from 100 on `count164` with "to go" below it; in WIDE `count120`, in LOW `count104`. Both are drawn with their size in dp (`style.copy(fontSize = 200.dp.toSp())`, "to go" 36 dp), the number with a line height of 0.86 em. Measure: if the row is too wide, "to go" goes below; if the number alone is too wide, take the next smaller size.
     2. `StepSegments(done, goal)` (T21).
     3. Shake only: "How hard" in `text16Heavy`, 14 dp, then the bar: 18 dp high, corner 9, outline 2 dp in `ink`, filled with `ink` from the left, at least 18 dp. At 60 % of its width the mark: 4 × 32 dp, corner 2, `ink`, with 2 dp of `ground` around it. It follows `strength` directly, without an animation.
   - Solved: "All done" in `text78`, in WIDE and LOW `text62`, also in dp, in the same height as the number, so that nothing jumps.
   - Message, the first that fits: solved `Right` "Done" · covered `Hint` "Uncover the top of the phone to tap" · refused `Wrong`, see below · too gentle `Hint` "Harder!" · otherwise null. With null the frame has room for "Quieter while you work" (T51).
   - Spoken: the number "39 to go" as one stop, a polite live region as today. The bar has no stop: who hears the screen gets Math.
   - Nothing vibrates (R-147). The alarm's own vibration would end with it.
10. New `app/src/main/res/values/strings_activity.xml`: `activity_steps` "Walk %1$d steps" · `activity_squats` "Do %1$d squats, phone in hand" · `activity_jacks` "Do %1$d jumping jacks, phone in a pocket" · `activity_to_go` "to go" · `activity_to_go_spoken` "%1$d to go" · `activity_all_done` "All done" · `activity_done` "Done" · `activity_shaking_steps` "That looks like shaking. Walk with the phone." · `activity_shaking_reps` "That looks like shaking. Do the real exercise." · `activity_too_fast` "Too fast. Walk normally." · `activity_covered` "Uncover the top of the phone to tap" · `shake_title` "Shake the phone hard" · `shake_strength` "How hard" · `shake_harder` "Harder!".

What comes in between: turning, unfolding, dark mode and the display going off and on keep the number. While the emergency question covers the challenge (T32), the sensors stop, nothing is covered, and the number stays. Another alarm, a snooze or a killed process is a new ring and begins at the start, as today. Before the first unlock it is always Math (R-205).

Provides:

    // com.ultimatealarm.app.sensors
    interface MotionListener { …as before…;  fun onCovered(covered: Boolean) = Unit }            // never called without a proximity sensor
    interface MotionSource {
        val stepSource: StepSource?                                                              // null: this phone can't count steps
        fun start(target: MotionListener, steps: StepSource? = null): Boolean                    // false without an accelerometer
        fun stop() }
    class MotionSensors(context: Context) : MotionSource
    // com.ultimatealarm.app.ui.challenge
    enum class MotionKind { STEPS, SQUATS, JUMPING_JACKS, SHAKES };  enum class MotionRefusal { SHAKING, TOO_FAST }
    data class MotionReading(val done: Int = 0, val refusal: MotionRefusal? = null, val strength: Float = 0f, val tooGentle: Boolean = false)
    class NoMotionException : Exception
    class MotionState(val kind: MotionKind, val goal: Int, shakeThresholdG: Float = 0f) : Challenge {
        val reading: StateFlow<MotionReading>;  val covered: StateFlow<Boolean>;  suspend fun run(source: MotionSource) }
    @Composable fun ActivityTask(args: TaskArgs);  @Composable fun ShakeTask(args: TaskArgs)
    @Composable internal fun MotionView(kind: MotionKind, goal: Int, reading: MotionReading, covered: Boolean)
    internal val LocalMotionSource: ProvidableCompositionLocal<(Context) -> MotionSource>
    internal object MotionTags { const val LEFT = "motion_left"; const val STRENGTH = "motion_strength" }
    // MotionStateTest.kt, for other tests too
    internal class FakeMotionSource(override val stepSource: StepSource? = STEP_DETECTOR, val works: Boolean = true, val silent: Boolean = false) : MotionSource {
        fun play(samples: List<AccelSample>, stepEvery: Long? = null);  fun step(tMillis: Long);  fun counter(tMillis: Long, total: Float)
        fun cover(on: Boolean);  val started: StepSource?;  val stopped: Boolean }

- `FakeMotionSource` sends one sample of a still phone when it starts, unless it is `silent`: `AccelSample(-20, 0f, 0f, 9.81f)`. Its time lies before the recordings, which begin at 0, and gravity is on z, as in the recordings of shaking, lying still and walking in the hand. With gravity on y the change of direction would look like movement there, and "Harder!" would come for a phone that lies still. `walk_pocket_60_steps.csv` has it on y and gives 56 steps after this sample, not 60.
- `play(samples, stepEvery)` sends a step at 0 ms, between the samples, and then one every so many milliseconds.
- For T51: the kind of movement is `MotionState.kind`. The offer, "Louder", "Quieter" and holding to snooze are not in these files.

Leave alone: every limit in `MotionTuning.kt`, until real recordings exist (ADR-028). `StepChallenge.kt`, `ChallengeHost.kt`, `ChallengeServices.kt`, everything in `ui/ringing/`. The number of steps in the editor (T46).

Tests first:

`MotionStateTest.kt`, in `runTest`. `trace(name)` reads `File("../domain/src/test/resources/traces", name)`. Each test collects `reading` and `state` into lists, in `backgroundScope` with `UnconfinedTestDispatcher(testScheduler)`: `play` doesn't suspend, so whoever only looks afterwards sees the last value and can't say "was true" or "never above".
- `theCountSurvivesARebuiltScreen`: SQUATS, goal 15: `squats_10.csv`, 9 done; cancel; `run` with a new source, the same trace: solved, `done` 15. R-344, U-11, U-88. Today each screen begins at 0.
- `everyRecordingReachesItsGoal`: twice in a row, with new sources: JUMPING_JACKS 15 (`jumping_jacks_15.csv` gives 14), STEPS 60 with ACCELEROMETER (`walk_pocket_60_steps.csv`), SHAKES 40 at 2.0 g (`shake_40_at_4hz.csv`). `share` never falls, is 1 only at the end, and `done` never passes the goal.
- `stepsDontCountAsSquats`: SQUATS, 40 times `step`: 0 done, `started` null. Guard for E-07 (T10).
- `aSourceThatChangesGoesOnCounting`: 10 steps with STEP_DETECTOR, then a source with ACCELEROMETER and the walk: more than 10.
- `aStepCounterCreditsEveryStep`: STEPS, `FakeMotionSource(STEP_COUNTER)`: `counter(0, 10_000f)`: 0 done, it is only the start; `counter(2_500, 10_005f)`: 5 done, `failures` 0. R-341. With one step for each event it would be 1.
- `theReasonGoesAfterThreeSeconds`: STEPS, `hand_shake_20s.csv` with `stepEvery = 500`: SHAKING, `done` 1, `failures` 1. 2,900 ms later still SHAKING, 200 ms later null. 40 steps 100 ms apart: TOO_FAST. R-343, U-109. Today it stays until the next step that counts.
- `shakesForEachDifficulty`: the presets are 20 at 1.6 g, 40 at 2.0, 70 at 2.5. R-362. Guard: today's test only wants 20 or more.
- `gentleShakingIsSaid`: `shake_40_at_4hz.csv` at 2.5 g: `done` 0, `tooGentle` was true, `strength` never above 0.58. At 2.0 g: 40, never too gentle, `strength` reaches at least 0.7. `walk_hand_40_steps.csv` and `still_30s.csv` at 1.6 g: never too gentle. R-362, U-70. Today nothing is said.
- `aCoveredPhoneIsFreeAtOnce`: cover: true; uncover: false. R-344, U-15.
- `aCoverThatStaysLetsGoAfter30Seconds`: cover; 29,900 ms: true; 30,100 ms: false; one step: true; 30,100 ms later: false. And: cover, 20 s, one step, 20 s: still true. R-344.
- `aFlickeringSensorLetsGoToo`: six times 4 s covered and 1 s free, cover again, 1 s: false. Then 6 s free and covered: true.
- `aScreenThatGoesTakesTheCoverWithIt`: cover, cancel: `covered` false, `stopped` true, `done` unchanged.
- `aSilentSensorIsNoSensor`: `silent`: after 5,100 ms `NoMotionException`; with `works = false` at once; STEPS with `stepSource = null` at once; with one sample never.

In the same file, class `MotionSensorsTest` with Robolectric's `ShadowSensorManager`:
- `nearIsCovered`: proximity with `maximumRange` 5: 0 → true, 5 → false; with 1: 0 → true, 1 → false; with 8: 6 → false.
- `withoutAProximitySensorNothingIsCovered`: `start` is true, `onCovered` never comes.
- `withoutPermissionTheAccelerometerCounts`: step detector and accelerometer there, permission refused: `stepSource` is ACCELEROMETER. Guard. Without an accelerometer `start` is false. Guard.

`domain/src/test/kotlin/com/ultimatealarm/domain/activity/StepChallengeTest.kt`
- `shakeCounterSaysHowHard`: in `shakeNeedsADirectionReversal`'s way: still: `lastG` under 0.05; `push(20f)`: 2.0 ± 0.05.
- `aRefusedRepetitionHasATime`: jumping jacks on `bounce_3hz_20s.csv`, read as in `TraceTest`: 2 counted, `lastVetoMillis` at least 19,000. On `still_30s.csv` null. `TraceTest` stays as it is and green (R-342, R-343, R-362).

`ActivityScreenshotTest.kt`, with `Ring(run)`; the challenge is put there first, as in T22, for example `run.challenge(0, ACTIVITY) { MotionState(SQUATS, 15) }`.
- `theNumberSaysWhatIsLeft`: 15 squats, 9 done: LEFT says "6 to go". R-344. Today "9 / 15".
- `aCoveredPhoneCantBeSnoozedOrStopped`: cover; tap on SNOOZE, `holdEmergencyStop()`: nothing; MESSAGE "Uncover the top of the phone to tap"; uncover: both work. The same with Shake. R-344, U-15. Today both work in a pocket.
- `turningKeepsTheNumber`: 9 squats, `recreate(Shape.TURNED)`, then `Shape.UNFOLDED`: "6 to go", and the next squat counts. R-344, R-362 (with Shake).
- `eachMovementIsInput`: `ActivityTask(taskArgs(ACTIVITY, onInteract = …))`, three steps 600 ms apart: 3 calls; a rebuilt screen adds none; a tap on the number adds none.
- `theLastOneEndsTheAlarm`: `onSolved` once, also if more steps come.
- `withoutASensorTheReplacementComesAtOnce`: `works = false`, for squats and for Shake: `onUseReplacement` once with NO_SENSOR. Guard.
- `louderAfter20Seconds`: a `ChallengeServices` that writes down `setActivityIdleWindow`: true while Activity is there, false after it; never with Shake. R-344, R-203. Guard; the volume itself is held by T12.
- `theNumberFits`: 500, 120, 99 and 1 to go, in `Shape.ALL`, in 360 × 740 and 568 × 320 dp: LEFT lies whole in the window, none of its texts is cut (`TextLayoutResult.hasVisualOverflow`), both ways out are whole.

Pictures in `app/src/test/screenshots/`: `activity_squats` (6 to go) and `shake_harder` in `Shape.ALL`; `activity_start`, `activity_jacks`, `activity_steps_500` (340 to go), `activity_rejected`, `activity_covered`, `activity_done`, `shake_start`, `activity_squats_cobalt`, `activity_squats_graphite`, `shake_harder_cobalt`, `shake_harder_graphite` upright. Those of the first commit that have no successor go with their files. Every picture that shows Activity or Shake is recorded anew with its own test and looked at; only title, number, bars and message may differ. Merge `main` in first if T43 came before: it changes the head of every whole-screen picture, and a picture that is new here would fail only after the merge.

Check by hand, beyond step 6 of `docs/prompts/4-build.md`, on the emulator. Its sensors: `adb emu sensor set acceleration x:y:z`, `adb emu sensor set proximity 0` (covered) and `1`.
1. Ring with squats. A loop of `0:7.5:0` for 0.6 s, `0:12:0` for 0.6 s and `0:9.8:0` for 1 s is one squat. After five turn the phone (`adb shell settings put system user_rotation 1`): the number stays. The last one ends the alarm, silent at once (`adb shell dumpsys audio`).
2. `proximity 0`: a tap on Snooze and a hold on the emergency stop do nothing, and the line says why. `proximity 1`: both work at once. `proximity 0` again, and wait 31 s without moving: the emergency stop opens. Write down the seconds.
3. Shake on Hard: a loop of `15:9.8:0`, `0:9.8:0`, `-15:9.8:0`, `0:9.8:0`, each 0.1 s: "Harder!" and the bar below its mark. With 30 in place of 15 it counts. With the display off (`adb shell input keyevent POWER`) it goes on counting and ends the alarm.
4. Emergency stop, wrong answer, back: the number is as it was.
5. `adb shell pm revoke com.ultimatealarm.app.debug android.permission.ACTIVITY_RECOGNITION` before the ring: steps are counted by the accelerometer. The emulator has no body: real squats, steps, shakes and a real pocket are checked on the borrowed phone before 1.0 ("For the borrowed phone" in `docs/plan/plan.md`, item 5).

Documents: only this brief. R-343, R-344 and R-362 in `docs/SPEC.md` and ADR-063 in `docs/DECISIONS.md` are written. For T58 to collect: `CHANGELOG.md` "Activity and Shake show how many are left in numbers you can read across the room, keep them when the phone turns, and ignore touches in a pocket."; the new names for `docs/STRINGS.md`; `docs/DEMO.md`: the pocket, and "Harder!"; the number in `HardcodedTextTest` can go down.

Done when:
- All tests above are green, and each but the guards was seen failing for the reason given.
- `grep -rn "MotionSensors(" app/src/main` finds only the class itself and `sensors/AwakeSign.kt` (T10), and nothing in `ui/`; `MotionChallenges.kt` is gone; `grep -rn "CircularProgressIndicator\|RingingTheme" app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ActivityTask.kt app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ShakeTask.kt` finds nothing.
- `git diff origin/main...HEAD` shows no change in `MotionTuning.kt`, `TraceTest.kt` and the recordings.
- Steps 1 to 5 by hand ended as described. The seconds of step 2 are in the pull request, with the pictures beside the design's.

Found on the way: (filled in by the builder)
