# T22 All challenges share one signature and keep their progress

Status: open · Wave: 3 · Depends on: T10, T16 · Size: large

Goal: In Math, Memory and Type a phrase nothing is lost any more when the phone is turned, unfolded or switches to dark mode while the alarm rings: not the solved sums, not the sequence, not what has been typed. Every challenge screen takes the same one parameter, and each tells the ring how far it is. Nothing looks different.

Answers:
- A-19.
- Partly: A-02 (every challenge reports its share and the chain's bar moves with it; the digits follow in T25). A-09 and A-10 (one file and one signature for each; sensors and camera come out of the screens in T38, T26 and T27). U-11 and U-88 (Math, Phrase, Memory; T26 and T27 do the same for the camera, T32 for the emergency question, T38 for movement).
- R-200, R-209. It touches R-201, R-204 and R-205.

Design: nothing is drawn differently. ADR-056 has the reasons. ADR-024, ADR-029 and ADR-036 hold.

Decided here:
- The ring keeps the challenge itself, not a copy of its numbers. A Memory sequence that is being shown, or a detector in the middle of a step, can't be written down in a few values.
- What is kept holds no screen, camera or sensor. Each rebuilt screen brings its own. Otherwise an old activity would stay in memory for the whole ring.
- The end is read from the challenge's flow, not from a redraw. With the display off nothing is redrawn, and the phone may be in a pocket.
- The share is 1 only when the challenge is solved. A phrase that is typed but not sent stops at 0.99. Otherwise the last digit (T25) would stand up although the alarm goes on.
- A second report of the same step does nothing (ADR-036). So a rebuilt screen that finds its challenge solved may report it again. It has to: the old screen may have gone in the pause before its report.
- (seen) After turning the phone, the cursor in Type a phrase stands at the end of the text. A plain text field would put it at the start, and the next letter would land before the first word.
- (seen) If the phone is turned while Memory shows its tiles, the same sequence starts once more from the first tile. On your turn it goes on where you were.
- (seen) The bar of a chain grows within a challenge. Today it moves only after a whole one.
- After a failed snooze the chain starts over (today's rule). The ring then still knows that somebody is there, but nothing counts as solved or typed.
- If Android ends the process, the rescued ring begins its challenges anew, as today.

Change:

First commit, before anything else: `math_half`, `phrase_half` and `memory_half` in `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/MathScreenshotTest.kt`, `PhraseScreenshotTest.kt` and `MemoryScreenshotTest.kt`, with `ScreenRig.shoot`, `listOf(Shape.PHONE, Shape.TURNED)` and the theme `{ RingingTheme(content = it) }`, still with today's functions and `Random(1)`, Normal:
- Math: one sum right, then the first digit of the second answer.
- Phrase: the first half of the sentence typed.
- Memory: `before` lets 6,000 ms pass (0.7 s, then 6 × 0.85 s), then three right tiles.

In these pictures, and in `KeepsProgressTest` below, the challenge stands in `Column(Modifier.verticalScroll(rememberScrollState()))`, as on today's ringing screen. With the phone on its side neither Math nor Memory fits into the height, and without the scrolling the lower keys and tiles couldn't be tapped. Tap a tile after `performScrollTo()`; `answerMath()` (T16) scrolls by itself where something can scroll.

These six pictures must be the same at the end of the task. That is the proof that only the inside has changed.

1. New `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/Challenge.kt`: `Challenge`, `ReportedChallenge`, `ReplacementReason`. `ReportedChallenge` may be called from any thread (`MutableStateFlow.update`). `progress` is held between 0 and `NEARLY` (0.99).
2. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/ChallengeState.kt`: once solved, `failed` and `progressed` return the state unchanged. Everything else stays.
3. `MathChallenge.kt`, `PhraseChallenge.kt`, `MemoryChallenge.kt` in the same folder implement `Challenge`. `state` becomes a `StateFlow`; each function sets a new value and returns what it returns today. In `PhraseChallenge` new: `fun typing(input: String)` sets the progress to `progressFor(input)`, at most `NEARLY`, without touching message, status, tries or failures. So it doesn't go through `progressed`, which sets the status to ACTIVE: the red of a wrong try would then go with the next letter, and today it stays. `submit` keeps the progress after a wrong try.
4. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeRun.kt` (made by T16)
   - `val awake: AwakeRule = AwakeRule()` as the third constructor parameter; `startOver()` hands it on.
   - For each step one `MutableStateFlow<Challenge?>`, its type and one `mutableStateOf("")`. They are made with the run, so that asking for them never writes anything. A step number outside the chain gives one shared empty flow (after the last step the screen still asks).
   - `challenge(step, type, create)`: the kept one if the type is the same, otherwise a new one; then `typed` is emptied. `@Synchronized`, because camera threads ask too.
   - `useBackup(step, reason)` keeps the first reason in a `mutableStateMapOf`, so that the screen follows by itself. `usesBackup(step)` stays and asks `backupReason`.
5. New `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/TaskArgs.kt`: `TaskArgs` and `FinishWhenSolved`.
   - `onInteract()` calls `run.awake.touched()` first and then the callback. So no challenge can forget it.
   - `FinishWhenSolved`: a `LaunchedEffect(challenge)` with `challenge.state.first { it.isDone }`, `delay(pause)`, `onDone()`. Take the newest `args` with `rememberUpdatedState`.
6. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeHost.kt`, signature under "Provides"
   - `key(run, stepIndex)` around everything, and `key(type)` around the task.
   - The replacement is `alarm?.backup` if it is Math, Phrase or Memory, otherwise Math (today's `BACKUP_SAFE`). Shown type: the replacement if `run.backupReason(stepIndex) != null`, otherwise the step's; then `AccessibleAlternatives.effectiveType`, as today.
   - Around the task a `Box` with `RingingTags.TASK`, below the notice about accessibility. That notice carries `RingingTags.NOTE` (T16).
   - For COLOR_HUNT, OCR and QR_BARCODE: `LaunchedEffect(run) { AwakeSign.watch(context, run.awake) }` (T10).
   - `onUseReplacement`: the log line `CHALLENGE_FALLBACK` with `"$type -> backup (<reason in small letters>)"`, then `run.useBackup(stepIndex, reason)`.
   - One `when` picks the screen. It is the only place that knows all eight.
7. New `MathTask.kt`, `PhraseTask.kt`, `MemoryTask.kt` in the same folder; `MathChallengeUi.kt` and `ClassicChallenges.kt` go. Same look, same texts, same tags from T16. Each: `RingingTheme`, `val challenge = remember(args.run, args.step) { args.run.challenge(args.step, MATH) { MathChallenge(DifficultyPresets.math(args.difficulty), args.run.random) } }`, `challenge.state.collectAsState()`, `FinishWhenSolved(args, challenge)`. No `onDone()` in a click.
   - Math: what is typed is `args.run.typed(args.step)`.
   - Phrase: a `TextFieldValue` in `remember`, begun with `TextRange(typed.length)`. Each accepted edit goes into `typed` and into `challenge.typing(…)`.
   - Memory: `challenge.phase` and `challenge.entered` decide, not the screen. The `LaunchedEffect` that lights the tiles runs for a new round and for a new screen, and only while the phase is SHOWING. Which tile is lit stays in the screen. Each tile gets `RingingTags.tile(n)` (n from 1) and `Lit`; "Show again" gets `SHOW_AGAIN`.
8. `MotionChallenges.kt`: `ActivityUi` → `ActivityTask(args)`, `ShakeUi` → `ShakeTask(args)`. `ScanChallenges.kt`: `OcrUi` → `TextScanTask(args)`, `CodeUi` → `CodeScanTask(args)`. `ColorHuntUi.kt`: `ColorHuntUi` → `ColorHuntTask(args)`. Each in `RingingTheme`, with `args.run.challenge(args.step, type) { ReportedChallenge() }` and `FinishWhenSolved` in place of `onSuccess`.
   - At the start each reports `progress(0f)`, unless it is solved: its own count begins anew until T26, T27 and T38.
   - Activity, Shake: `count / target` after each counted movement, `succeeded()` at the target.
   - Color Hunt: best ÷ needed after each picture; `failed()` for each step up of `engine.session.failedTries`; `succeeded()` where `onSuccess` is called today, after the 1.2 s. The colour comes from `args.run.colorTarget` and `keepColorTarget`. `RingingSession` isn't used any more.
   - Text and code: 0, then `succeeded()`.
   - Reasons: "camera" → `NO_CAMERA`; "camera stalled" → `NO_PICTURE`; "too dark" → `TOO_DARK`; "could not scan" → `CANT_SCAN`; "no sensor", "no accelerometer" → `NO_SENSOR`; "no code registered" → `NO_CODE`.
   - `rememberAwakeRule()` → `args.run.awake`. In `app/src/main/kotlin/com/ultimatealarm/app/sensors/AwakeSign.kt` that function and `RingAwake` go.
9. `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt`: the chain's bar becomes a small private composable of its own. It calls `run.stateOf(stepIndex)` and shows `chain.overall(progress)` with that `progress`. So only the bar is drawn again for each step walked, not the whole screen. (`stateOf` is a composable, so the bar's `progress` lambda can't call it.)
10. `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingTags.kt`: `TASK`, `SHOW_AGAIN`, `tile(n)`, `Lit`.
11. Device tests in `app/src/androidTest/kotlin/com/ultimatealarm/app/` ask for tags only, so that they survive the new look:
    - `ChainStepStateTest.kt`: one run with two Memory steps; waits for `SHOW_AGAIN` to be there and enabled.
    - `ChainStepOnceTest.kt`: tiles by `tile(n)`; the order from `Lit`; the end of the show is when `SHOW_AGAIN` is there and enabled.
    - `AccessibleAlternativeNoticeTest.kt`: the node `NOTE` ends above the node `TASK`.
    - `CameraPreviewBoundsTest.kt`: `ColorHuntTask(TaskArgs(…))`.

Moving texts to another file changes nothing for `HardcodedTextTest`: their number stays.

Provides:

Package `com.ultimatealarm.domain.challenge` (T25 to T27, T30 to T32, T38 to T40, T43, T51):

    interface Challenge {
        val state: StateFlow<ChallengeState>
        val share: Float get() = state.value.progress          // 0..1; 1 only when solved
    }
    class ReportedChallenge : Challenge { fun progress(share: Float);  fun failed();  fun succeeded() }
    enum class ReplacementReason { NO_CAMERA, NO_PICTURE, TOO_DARK, CANT_SCAN, NO_SENSOR, NO_CODE, ASKED }
    // MathChallenge, PhraseChallenge, MemoryChallenge: Challenge; PhraseChallenge.typing(input: String)

`ChallengeState.message` is English from `:domain` and only for the old screens. A redrawn challenge takes its words from its own strings file.

Package `com.ultimatealarm.app.ui.challenge`:

    class ChallengeRun(val steps: List<ResolvedChallenge>, val random: Random = Random.Default, val awake: AwakeRule = AwakeRule()) {
        fun <C : Challenge> challenge(step: Int, type: ChallengeType, create: () -> C): C     // for the task: the kept one, or a new one
        fun challenge(step: Int): StateFlow<Challenge?>                                       // for the frame: null until the task was opened
        fun typed(step: Int): MutableState<String>                                            // typed, not sent
        fun useBackup(step: Int, reason: ReplacementReason);  fun backupReason(step: Int): ReplacementReason?;  fun usesBackup(step: Int): Boolean
        fun startOver(): ChallengeRun                                                         // steps, failures, random, awake; nothing solved or typed
        // chain, failures, snoozeMode, colorTarget, keepColorTarget as before
    }
    @Composable fun ChallengeRun.stateOf(step: Int): ChallengeState                           // follows both flows; ChallengeState() while there is none
    class TaskArgs(val step: Int, val difficulty: Difficulty, val alarm: Alarm?, val run: ChallengeRun, val assistive: Boolean, val replacement: ChallengeType,
                   interact: () -> Unit, done: (failures: Int) -> Unit, useReplacement: (ReplacementReason) -> Unit) {
        fun onInteract()                                      // a key, a button, a counted movement: quieter (R-203), and someone is there
        fun onDone()                                          // solved; hands on the failures of run.challenge(step)
        fun onUseReplacement(reason: ReplacementReason = ReplacementReason.ASKED) }
    @Composable fun FinishWhenSolved(args: TaskArgs, challenge: Challenge, pause: Duration = Duration.ZERO)     // java.time.Duration
    @Composable fun MathTask(args: TaskArgs)                  // and PhraseTask, MemoryTask, ActivityTask, ShakeTask, ColorHuntTask, TextScanTask, CodeScanTask
    @Composable fun ChallengeHost(step: ResolvedChallenge, stepIndex: Int, alarm: Alarm?, run: ChallengeRun, onInteract: () -> Unit,
                                  assistive: Boolean = rememberAssistiveTechOn(), onSuccess: (failures: Int) -> Unit)

- A later challenge task changes its own file, never `ChallengeHost.kt`. Each challenge calls `FinishWhenSolved` once, or `onDone()` itself.
- Everything a challenge draws by chance comes from `args.run.random`. A test puts a challenge of its own there first: `run.challenge(0, MATH) { MathChallenge(params, Random(1)) }`.
- `alarm` is null when it couldn't be read; then today's defaults hold. `replacement` is what "Do … instead" leads to.
- Steady aim, recognised text and a code in view never call `onInteract` (`ChallengeInput`).

`RingingTags`: `TASK = "ring_task"`, `SHOW_AGAIN = "ring_show_again"`, `fun tile(n: Int) = "ring_tile_$n"` (1 to 9), `val Lit = SemanticsPropertyKey<Boolean>("Lit")` on every tile, true while it is lit. Screen readers don't get it. Redrawn screens keep all four.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/KeepsProgressTest.kt`, for other tests too:

    fun taskArgs(type: ChallengeType, difficulty: Difficulty = Difficulty.NORMAL, alarm: Alarm? = null,
                 run: ChallengeRun = ChallengeRun(listOf(ResolvedChallenge(type)), ScreenRig.random()), assistive: Boolean = false,
                 onInteract: () -> Unit = {}, onDone: (Int) -> Unit = {}, onUseReplacement: (ReplacementReason) -> Unit = {}): TaskArgs     // step 0, replacement Math

Leave alone: `RingingActivity`, `RingingSession` and `RingingRoot` (T16, T25). `RingingSession.currentRun()` has no caller left; T36 deletes it. `PlainRingingActivity` (T02): it uses `MathChallenge.problem` and the result of `submit()`, and both stay. The look and the words (T30, T31, T38). The share after a mistake in Memory stays as it is (T31). The word of a word hunt and the count of Activity and Shake still start again after turning (T27, T38).

Tests first: `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/KeepsProgressTest.kt` (new, class as in T07's pattern, theme `RingingTheme`), with `rig.show(theme) { Column(Modifier.verticalScroll(rememberScrollState())) { ChallengeHost(ResolvedChallenge(type), 0, null, run, {}, false) { solved += it } } }` and `rig.recreate(Shape.TURNED)`. The run stands outside the content. The first three are written before any code, against the names from T16.
- `mathKeepsTheSumAndTheDigits`: Normal, one sum right, "4" typed, turned → `QUESTION` has the same text, `ANSWER` shows "4". Then two sums right → `solved` is [0]. U-11, R-209. Today: a new sum, an empty answer, and three more to solve.
- `phraseKeepsTheTextAndTheCursor`: type the first ten letters into the one node with `hasSetTextAction()`, turned, `performTextInput` with the eleventh → the field holds the first eleven letters in order. Today: only the eleventh. With a plain text field: the eleventh stands first.
- `wrongAnswersStayCounted`: two wrong sums, turned, three right → `solved` is [2]. Today: [0].
- `memoryGoesOnWhereYouWere`: `run.challenge(0, MEMORY) { MemoryChallenge(DifficultyPresets.memory(NORMAL), Random(1)) }`, 6,000 ms, the first three tiles of `sequence` (each after `performScrollTo()`), turned → `SHOW_AGAIN` enabled at once, the last three end it. Today: a new sequence begins.
- `memoryTurnedWhileWatchingShowsItAgain`: 2,000 ms, turned, 6,000 ms: `Lit` shows the whole `sequence` in order, then it is your turn. Guard against a sequence that stands still: then the tiles would stay closed, and the alarm couldn't be ended.
- `unfoldingAndDarkModeToo`: as the first one, with `recreate(Shape.UNFOLDED)` and then `recreate()`. U-88.
- `solvedInThePauseIsStillReported`: a small content with `FinishWhenSolved(args, challenge, Duration.ofMillis(500))`; solve, 200 ms, `recreate()`, 600 ms → `onDone` came once. Without the new wait on the flow: never.
- `aStepCountsOnce`: `RingingScreen` with two Memory steps, the first solved, then turned → index 1, and `solved` is empty. Guard for ADR-036.
- `theReplacementStartsEmpty`: a run with Color Hunt, "12" in `typed(0)`, `useBackup(0, TOO_DARK)` → Math is shown, `ANSWER` is empty, `backupReason` stays `TOO_DARK` after turning, and a second `useBackup(0, ASKED)` changes nothing. R-205.
- `theChainBarMovesWithinAChallenge`: `RingingRoot` with `runOf(MATH, MATH)` (T16), one sum of three right → the first `ProgressBarRangeInfo` is 1/6 (± 0.01). A-02, R-200. Today: 0.
- `interactingShowsThatSomebodyIsThere`: `taskArgs(MATH).onInteract()` → `run.awake.isAwake`.

`app/src/test/kotlin/com/ultimatealarm/app/ring/ChallengeRunTest.kt`: `aChallengeIsMadeOnce` (two calls, the same object; another type gives a new one and empties `typed`); `askingBeyondTheChainGivesNothing`; `startingOverKeepsThePersonNotTheProgress` (the same `awake`, no challenge, no text). `aRecreatedScreenKeepsTheBackupChallenge` gets a reason. `app/src/test/kotlin/com/ultimatealarm/app/sensors/AwakeSignTest.kt`: `oneRuleForEachRing` goes and becomes `eachRingAsksAgain` in `ChallengeRunTest`: two rings, two rules.

`:domain`, in `domain/src/test/kotlin/com/ultimatealarm/domain/challenge/`:
- `PhraseAndMemoryTest.kt` is split into `PhraseChallengeTest.kt` and `MemoryChallengeTest.kt`, tests unchanged except `.state.value`. `MathChallengeTest.kt` likewise.
- `PhraseChallengeTest`: `typingMovesTheShareButNeverEnds`: the whole sentence typed, not sent → `share` 0.99, not solved; half of it → the share of `progressFor`; then `submit` → 1. R-200. Today nothing moves while typing.
- `MathChallengeTest`: `theStateCanBeFollowed`: collect `state` over one right and one wrong answer → progress 1/3 twice, failures 0 then 1.
- `ChallengeResolverTest.kt`, beside `stateTransitions`: `aReportedChallengeReachesOneOnlyWhenSolved`: `progress(1f)` → 0.99; `progress(-1f)` → 0; `failed()` keeps the share; `succeeded()` → 1, and after it `progress(0f)` and `failed()` change nothing. R-200: what each type needs and its accessible alternative are held by today's tests there and in `AccessibleAlternativeTest` (guards).

Check by hand, on an emulator as in "Running the app on this Mac" in `docs/prompts/1-review.md`, with auto-rotate off (`adb shell settings put system accelerometer_rotation 0`):
1. Ring with Math. Solve one sum, type a digit, `adb shell settings put system user_rotation 1`, then 0, then `adb shell cmd uimode night yes` and `no`. The sum and the digit stay, the sound doesn't stop (`adb shell dumpsys audio`), and after two more sums the alarm ends with `DISMISS_REQUEST reason=CHALLENGE`, once.
2. The same with Memory, turned once while it shows and once on your turn.
3. A chain of Shake and Math: shake the emulator with a loop over `adb emu sensor set acceleration 30:9.8:0`, `0:9.8:0`, `-30:9.8:0`, `0:9.8:0`. Without the pause at 0 nothing counts. The chain's bar grows with the shakes. With the display off (`adb shell input keyevent POWER`) the last shake still opens Math.
4. Color Hunt without a camera (`-camera-back none`): Math comes by itself, and turning the phone keeps the same sum.

A foldable phone is only shown by the test with its size. Nobody tries a real one before 1.0.

Documents: only this brief. The rows in `docs/SPEC.md` and ADR-056 are written. For T58 to collect, `CHANGELOG.md`: "Turning the phone while an alarm rings no longer restarts Math, Memory or Type a phrase."; the new function names in `docs/STRINGS.md`.

Done when:
- All tests above are green, and each was seen failing for the reason given, except those called a guard.
- The six pictures of the first commit and all others under `app/src/test/screenshots/` are unchanged.
- `grep -rn "MathChallengeUi\|PhraseUi\|MemoryUi\|ActivityUi\|ShakeUi\|OcrUi\|CodeUi(\|rememberAwakeRule" --include='*.kt' app` finds nothing, and `RingingSession` is imported in no file under `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/`.
- The four device tests are green on an emulator with 320 × 640.
- Steps 1 to 4 by hand ended as described; the log lines are in the pull request.

Found on the way: (filled in by the builder)
