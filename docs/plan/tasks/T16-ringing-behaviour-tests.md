# T16 The ringing screen is held by tests before it changes

Status: open · Wave: 2 · Depends on: T02, T07 · Size: medium

Goal: Nothing changes on the screen. From now on a test fails if a wrong answer could end the alarm, or a right one could not, and the same for snooze and the emergency stop.

Answers: Q-04, Q-12, Q-41, A-14.
No requirement of its own. The tests hold R-201, R-203, R-204, R-206 and R-400 on the screen.
Partly:
- A-09: the ringing screen gets its clock from outside. The camera challenges follow in T26 and T27, the movement sensors in T38.
- Q-01: the ringing screen and Math. Each other screen and challenge comes with its own task.
- Q-41: "Show again" and the tiles of Memory keep being found by their words until T22 gives them tags.
- A-14: `ColorHuntUi` still asks `RingingSession` for the run, because T10 changes that file at the same time; T22 ends it. `RingState` stays in the package `ring`: it is plain data, and moving it would touch the service that T12 works on.

Design: none. ADR-044 says why these tests may run without an emulator.

Decided here:
- Two commits. The first only makes the screen hold still for a picture and takes the pictures. The second does all the rest, and no picture may change. That is the proof that the screen is the same.
- The tests describe what today's screen does, so they pass from the start. They are guards. Each one is seen to fail once, with the change written beside it.
- `RingingRoot` is the one function that the activity shows and the tests show. A test of `RingingScreen` alone would not have noticed the black text of Q-12.
- Chance belongs to the ring, not to each challenge. A test hands in `ScreenRig.random()` and gets the same sums every time.
- Tests find a control by its tag, never by its words. Later tasks change every word on this screen.
- The 3 s hold reads the same clock as everything else. It can still be set by the phone, as today; T32 changes that.
- The device test rings as MAIN. A ring of kind TEST ends with the reason TEST, whatever happened on the screen, so it would prove nothing.

Change: app code is in `app/src/main/kotlin/com/ultimatealarm/app/`.

**First commit: hold still**

1. `ring/RingingSession.kt`: `class ChallengeRun(val steps: List<ResolvedChallenge>, val random: Random = Random.Default)`, `kotlin.random.Random`.
2. `ui/ringing/RingingScreen.kt`
   - New last parameter `clock: Clock = Clock.systemDefaultZone()`.
   - `Instant.now()` becomes `clock.instant()`, in both places. `LocalTime.now()` becomes `clock.instant().atZone(ZoneId.systemDefault()).toLocalTime()`: the zone is asked for each time, because a clock keeps the zone it was made in.
   - In `EscapeButton` the two `System.currentTimeMillis()` become `clock.millis()`. The key of `pointerInput` stays `timeOk`.
   - `EscapeMathDialog` takes `run.random` in place of `Random.Default`.
3. `ui/challenge/ChallengeHost.kt`: new fourth parameter `run: ChallengeRun`, in place of `RingingSession.currentRun()`; the three `?.` on it go. `MathChallenge`, `PhraseChallenge` and `MemoryChallenge` get `run.random` as their second argument.
4. `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingFrameScreenshotTest.kt` (new), see "Tests first". Record its twelve pictures and commit them. Hold `ringing_math.png` beside a screenshot of `main` on an emulator: same order, same texts, same colours.

**Second commit: the rest**

5. `ui/challenge/ChallengeRun.kt` (new, package `com.ultimatealarm.app.ui.challenge`): the class moves here from `ring/RingingSession.kt` with everything in it. Only its comment changes: "Held by [RingingSession], not by the activity" becomes "Held by the ring, not by the activity", because nothing under `ui/` may name that class. New: `fun startOver()`, see "Provides".
   - `RingingSession.restartChallenges()` becomes `run = old.startOver()`. Its two guards and `runGeneration` stay.
   - `RingingSession.currentRun()` stays, for `ColorHuntUi` only. Say so in its comment: "Only for ColorHuntUi until T22; T36 removes it."
   - If `PlainRingingActivity` (T02) names the class, its import changes and nothing else.
6. `ui/ringing/RingingTags.kt` (new), see "Provides". The tags go on:
   - `RingingScreen.kt`: the Snooze button; the box of the emergency stop; its line "or tap in …"; in the dialog the sum, the field and "Stop alarm"; the text "… isn't available right now — using … instead." (`NOTE`).
   - `ChallengeHost.kt`: the text "Accessibility is on: …" (`NOTE`). When both notes show, two nodes carry it; such a test asks with `onAllNodesWithTag`.
   - `ui/challenge/MathChallengeUi.kt`: the sum, the answer, the ten digits, "⌫" and "Submit". The description and the live region on these nodes stay.
7. `ui/ringing/RingingRoot.kt` (new), see "Provides". Inside, from outside to inside: `RingingTheme`, `CompositionLocalProvider(LocalChallengeServices provides services)`, `key(run)`, `RingingScreen`. `key(run)` compares the object, which is what makes a run that starts over give a fresh screen. Without it the screen after a failed snooze stays empty while the alarm rings.
8. `ring/RingingActivity.kt`
   - `@Inject lateinit var clock: Clock`.
   - `setContent` holds only: `runGeneration` as state, `val current = remember(generation) { RingingSession.challengeRun { run.steps } }`, and `RingingRoot(s, current, challengeServices, clock, actions)` with `actions` in `remember(current)`. `onSolved` calls `complete(current.steps.joinToString(",") { it.type.name }, failures, snooze)`, `onSnooze` calls `RingingService.snooze(this)`, `onEmergencyStop` calls `dismiss(it)`, `onInteract` calls `RingingSession.touch()`, all as today.
   - `CrashGuard.screen` first in `onCreate` and `CrashGuard.screenOpened()` right before `setContent` (T02) stay where they are. If the screen crashes while it is being built, this is what brings the plain one.
9. Tests in `app/src/androidTest/kotlin/com/ultimatealarm/app/`:
   - `ChainStepOnceTest.kt`: the import of `ChallengeRun`. It keeps finding the tiles by their words until T22.
   - `ChainStepStateTest.kt`, `AccessibleAlternativeNoticeTest.kt`: a `ChallengeRun` with the steps of the test as the new parameter; the second finds the notice by `NOTE`.
   - `RingingScreenFontScaleTest.kt`: `SNOOZE`, `EMERGENCY_COUNTDOWN` and `EMERGENCY_STOP` in place of the three texts. What it requires stays.
   - `SolveMathWhileRingingTest.kt` (new), see "Tests first".

Provides:

Package `com.ultimatealarm.app.ui.challenge`, `ChallengeRun.kt`:

    class ChallengeRun(val steps: List<ResolvedChallenge>, val random: Random = Random.Default) {
        // as today: chain, failures, snoozeMode, colorTarget, keepColorTarget, usesBackup, useBackup
        fun startOver(): ChallengeRun      // the same steps, failures and random; nothing solved, snoozeMode false
    }
    @Composable fun ChallengeHost(step: ResolvedChallenge, stepIndex: Int, alarm: Alarm?, run: ChallengeRun, onInteract: () -> Unit,
        assistive: Boolean = rememberAssistiveTechOn(), onSuccess: (failures: Int) -> Unit)

`RingingSession.challengeRun { }`, `restartChallenges()` and `runGeneration` keep their names and meaning. Nothing under `ui/` but `ColorHuntUi` reads `RingingSession`, and nothing new may.

Package `com.ultimatealarm.app.ui.ringing`:

    @Composable fun RingingRoot(state: RingState, run: ChallengeRun, services: ChallengeServices, clock: Clock, actions: RingingActions,
        escape: EscapePolicy = EscapePolicy())
    class RingingActions(
        val onInteract: () -> Unit,                               // each touch of a challenge: the alarm gets quieter (R-203)
        val onSolved: (failures: Int, snooze: Boolean) -> Unit,   // after the last step, once for each run
        val onSnooze: () -> Unit,                                 // snooze without a challenge
        val onEmergencyStop: (DismissReason) -> Unit)             // ESCAPE_LONG_PRESS or ESCAPE_TIMEOUT
    object RingingTags {
        const val SNOOZE = "ring_snooze"                            // the whole button
        const val EMERGENCY_STOP = "ring_emergency_stop"            // what is held or tapped
        const val EMERGENCY_COUNTDOWN = "ring_emergency_countdown"  // "or tap in 14:59"
        const val EMERGENCY_QUESTION = "ring_emergency_question"    // the sum in the dialog
        const val EMERGENCY_ANSWER = "ring_emergency_answer"
        const val EMERGENCY_SUBMIT = "ring_emergency_submit"
        const val NOTE = "ring_note"                                // why another challenge stands here
        const val QUESTION = "ring_question"                        // its text is the sum: "76 + 32 = ?"
        const val ANSWER = "ring_answer"                            // what has been typed
        const val DELETE = "ring_key_delete"
        const val SUBMIT = "ring_key_submit"
        fun key(n: Int): String = "ring_key_$n" }

- The same run object gives the same step, failures and replacement again, also in a new activity. `RingingRoot` knows no service, no activity and no Hilt.
- Later tasks add parameters to `RingingRoot` and actions to `RingingActions` only with a default (T17, T25, T43). An action may default to `{}` only if leaving it out can't make a ring silent or end it.
- Whoever redraws one of these controls puts the same tag on the new one. If a shared part has a tag of its own, this one goes on a box around it.

For tests, at the top of `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreenBehaviourTest.kt`, for other test classes too:

    fun ringState(clock: Clock, alarm: Alarm? = Alarm(schedule = AlarmSchedule(LocalTime.of(6, 30))), rungFor: Duration = Duration.ZERO,
                  kind: AlarmEventKind = AlarmEventKind.MAIN, locked: Boolean = false): RingState      // alarmId 1, startedAt = now - rungFor
    fun runOf(vararg types: ChallengeType): ChallengeRun         // with ScreenRig.random()
    class Recorded { var touched: Int; val solved: MutableList<Pair<Int, Boolean>>; var snoozed: Int
        val stopped: MutableList<DismissReason>; val actions: RingingActions }
    fun ComposeTestRule.answerMath(wrong: Boolean = false)       // one sum: reads QUESTION, types with key(n), presses SUBMIT
    fun ComposeTestRule.holdEmergencyStop(ms: Long = 3_100)      // finger down, mainClock.advanceTimeBy(ms), finger up

- `answerMath` understands +, − (U+2212) and ×, also "a × b + c × d" of Hard; `wrong` types the answer plus 1. Normal and Easy need three right answers, Hard four.
- Both call `performScrollTo()` before they touch a node, because today's keys and buttons can lie below the edge, but only if the node has an ancestor that scrolls (`hasAnyAncestor(hasScrollAction())`). Without one Compose throws. So they stay as they are when T22 shows a challenge in a column of its own, and when T25's ways out no longer scroll.
- A task that changes the way through the screen changes the steps of a test, never what it requires.

Leave alone:
- The look, every word and the order on the screen. `HardcodedTextTest` keeps its number.
- `RingingService.kt` (T12), `ColorHuntUi.kt`, `ScanChallenges.kt`, `MotionChallenges.kt` (T10), `ClassicChallenges.kt`.
- What today's screen does that isn't good: the finished challenge disappears and the buttons jump up (T25), Math begins anew after turning (T22), an alarm that loads late is never shown (T43). Hold none of these in a test.

Tests first. All of them are guards. After the word "Broken by" stands the change that makes each fail; make it, see the message, take it back, and list in the pull request what you saw.

`RingingFrameScreenshotTest.kt`, set up like every test class with the rig (T07), `listOf(Shape.PHONE, Shape.TURNED, Shape.SMALL)`, theme `{ it() }` since `RingingRoot` brings its own. In the first commit the content is `RingingTheme { RingingScreen(…) }`, in the second `RingingRoot(…)`. State and run are made inside the content with `remember`, so every shape gets the same sums.
- `ringing_math`: one Math challenge. `ringing_chain`: Math, then Memory: "Challenge 1 of 2". `ringing_snooze_asks`: `snooze = SnoozePolicy(challengeToSnooze = true)` and `run.snoozeMode = true`: "Complete the challenge to snooze".
- `ringing_emergency`: `before` opens the dialog with `performSemanticsAction(SemanticsActions.OnLongClick)` and one `mainClock.advanceTimeByFrame()`. Holding would let 3 s pass and change the countdown. In the first commit the button is found by its description "Hold 3 s for emergency stop".
- Files: each name alone, with `_turned` and with `_small`. Broken by: two dp more padding in `RingingScreen`.

`RingingScreenBehaviourTest.kt` (new), `rig.show({ it() }) { RingingRoot(state, run, ChallengeServices.None, rig.clock, recorded.actions) }`; state and run stand outside the content:

| Test | Steps, and what has to be true | Broken by |
|---|---|---|
| `aWrongAnswerNeverEndsTheRing` (R-204) | `runOf(MATH)`, three wrong: `solved` empty, `QUESTION` still there. Then three right: `solved` is `[(3, false)]` | `if (state.isDone)` in `MathChallengeUi` becomes `if (true)` |
| `theRightAnswersEndItOnce` | three right: `[(0, false)]`, nothing in `stopped`, `snoozed` 0 | no call of `onSolved` |
| `aChainNeedsEveryStep` (R-201) | `runOf(MATH, MATH)`, three right: `solved` empty, `run.chain.index` 1. Three more: `[(0, false)]` | `if (chain.isComplete)` in `RingingScreen` becomes `if (true)` |
| `snoozeWithoutAChallenge` (R-400) | tap `SNOOZE`: `snoozed` 1, `solved` empty | the click no longer calls `onSnooze` |
| `snoozeAsksForTheChallenge` (R-400) | `SnoozePolicy(challengeToSnooze = true)`, tap `SNOOZE`: `snoozed` 0, `SNOOZE` is gone. Three right: `[(0, true)]` | the two branches of the click swapped |
| `noSnoozeLeft` (R-400) | `snoozeCount = 3`, and `alarm = null`: no node `SNOOZE` | `snoozeAllowed` is always true |
| `holdingAsksASum` (R-206) | `holdEmergencyStop(2_500)`: no `EMERGENCY_QUESTION`. `holdEmergencyStop()`: it is there. Wrong answer: `stopped` empty. Right: `[ESCAPE_LONG_PRESS]` | `==` in `EscapeMathDialog` becomes `!=` |
| `aScreenReaderOpensTheSumToo` (R-206) | `performSemanticsAction(OnLongClick)` on `EMERGENCY_STOP`: `EMERGENCY_QUESTION` is there | the semantics without `onLongClick` |
| `afterFifteenMinutesOneTapEndsIt` (R-206) | `rungFor` 14 min 57 s, tap: `stopped` empty. 4 s later, tap: `[ESCAPE_TIMEOUT]` | `if (timeOk)` in `EscapeButton` becomes `if (true)` |
| `theScreenFollowsItsClock` (A-09) | at the start "06:30" and "or tap in 15:00"; after `mainClock.advanceTimeBy(61_000)` "06:31" and a countdown that begins with "or tap in 13:5" | one of the three readings is `Instant.now()` again. Today's screen can't pass: it shows the computer's time |
| `turningKeepsTheStep` (R-201) | `runOf(MATH, MATH)`, three right, `rig.recreate(Shape.TURNED)`: "Challenge 2 of 2", `run.chain.index` 1. Three more: `[(0, false)]` | `RingingRoot` makes its own run |
| `aRunThatStartsOverGivesAFreshScreen` (R-201) | snooze with a challenge, three right: `[(0, true)]`. The state in the content becomes `run.startOver()`: `QUESTION` and `SNOOZE` are there again | `key(run)` gone |
| `eachKeyIsReported` (R-203) | tap `key(1)`: `touched` is 1 | `onInteract()` gone from the keys |

`RingingThemeTest.kt` (same folder): `theSumIsReadable` takes the place of the test there. It shows `RingingRoot` with `runOf(MATH)`, reads the colour of `QUESTION` and of `ANSWER` from their text layout (`SemanticsActions.GetTextLayoutResult`, `layoutInput.style.color`), and requires a contrast of at least 4.5 to `MaterialTheme.colorScheme.background` of `UltimateAlarmTheme(dark = true)`, which a `show` before it reads. The contrast function of T07 stays. Broken by: `UltimateAlarmTheme(dark = true)` in place of `RingingTheme` in `RingingRoot`. That is the mistake of Q-12, and the old test passed with it.

`app/src/test/kotlin/com/ultimatealarm/app/ring/ChallengeRunTest.kt`: `startingOverKeepsFailuresAndChance`: a run with two steps, one solved, failures 2, `snoozeMode` true, `startOver()`: the same steps in order, index 0, failures 2, `snoozeMode` false, `random` the same object. Doesn't compile before. The seven tests there stay as they are.

`SolveMathWhileRingingTest.kt` (device, the app's real activity and service):
- `setUp`: `uiAutomation` in the first line (T01's rule), the notification permission from API 33, `RingingService.ring(context, -31, AlarmEventKind.MAIN)`, wait for `RingingSession.isRinging`, then `ActivityScenario.launch(MainActivity::class.java)`, which hands over to the ringing screen. The service itself may not open a screen from here. A negative id means no alarm is stored: Math on Normal.
- `onlyTheRightAnswersEndTheRing`: with `createEmptyComposeRule()` wait for `QUESTION` (20 s). One wrong answer: still ringing, and no new line with `DISMISS_REQUEST`. Three right ones: within 20 s `isRinging` is false, and there is one new line `DISMISS_REQUEST reason=CHALLENGE`.
- The lines are counted before and after in the app's own log, `logs/ultimate-alarm.log` and `logs/ultimate-alarm.log.1` in the `filesDir` of `createDeviceProtectedStorageContext()`. The test runs in the app's process, so this works without `run-as`.
- It can't use the helpers above, which are in the other source set. It has its own short one for sums with +, − and ×.
- `tearDown` as in `AlarmFiresTest`: stop with `DismissReason.TEST` if it still rings, and wait.
- Broken by: `onSolved` in `RingingActivity` doing nothing. Then the test fails after 20 s.

Check by hand, on an emulator, because tags and the new root must not change anything there:
1. "Test my alarm" from the app: solve it with one wrong answer in between. It ends after the third right one.
2. An alarm with a snooze that asks for a challenge: Snooze, solve, it is silent and comes back after its time.
3. Hold "Hold 3 s for emergency stop": the bar fills, the sum comes, "Cancel" leads back, the alarm never stops sounding. Solve it: silent.
4. Turn the phone in the second step of a chain: the second step is still there.
5. A new ring after each of these. The screen starts at the first step.

Documents: only this brief. For T58 to collect: `docs/ROADMAP.md`, "Emulator playtest fixes", says that `RingingThemeTest` holds the fix. That is true only from here on, because the test now opens `RingingRoot`.

Done when:
- The twelve pictures of the first commit are unchanged at the end, and no old picture changed.
- Every row of the table was seen to fail with its change, and the pull request says so.
- `SolveMathWhileRingingTest` is green on API 26, 31, 34 and 37.
- `grep -rn "RingingSession" app/src/main/kotlin/com/ultimatealarm/app/ui` finds only `ColorHuntUi.kt`, and what T10 needs until T22.
- `grep -rn "Instant.now\|LocalTime.now\|currentTimeMillis\|Random.Default" app/src/main/kotlin/com/ultimatealarm/app/ui/ringing` finds nothing.

Found on the way:
